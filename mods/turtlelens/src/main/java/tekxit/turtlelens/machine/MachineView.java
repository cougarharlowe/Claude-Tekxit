package tekxit.turtlelens.machine;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.live.LiveFeed;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a computer sees when it looks at a machine: the block, its energy, tanks and item slots, and,
 * where the machine has a screen, that screen as a player would see it (slots in their places, progress
 * bars). Also the hands-on part: move items between screen slots, put items in, take them out, press
 * a button. Everything here runs on the server thread.
 *
 * Every look is also handed to the live feed (world/turtlelens/live/), so Claude and the Energy Control
 * cards see the same thing the computer saw.
 */
public final class MachineView {

    private static final Map<String, Object[]> CACHE = new HashMap<>();

    private MachineView() {
    }

    public enum Kind { MOVE, PUT, TAKE, BUTTON }

    /** One thing to do on a screen. Slots are screen slot numbers; buffer slots are 0-based here. */
    public static final class Action {
        final Kind kind;
        final int a, b, count;
        /** Lua asked for the full answer ({full = true}). */
        public boolean full;

        public Action(Kind kind, int a, int b, int count) {
            this.kind = kind;
            this.a = a;
            this.b = b;
            this.count = count;
        }
    }

    public static void forget() {
        CACHE.clear();
        LensFakePlayer.forget();
    }

    /** Looks at the machine and records it on the live feed under the given channel. */
    public static Map<String, Object> view(World world, BlockPos pos, @Nullable EnumFacing from, String channel, String by) {
        return view(world, pos, from, channel, by, null);
    }

    /** As view, with the computer's own inventory as the place to hand back anything a click gives out. */
    public static Map<String, Object> view(World world, BlockPos pos, @Nullable EnumFacing from, String channel, String by,
                                           @Nullable IItemHandler buffer) {
        Map<String, Object> out = look(world, pos, from, by, buffer);
        LiveFeed.record(channel, by, out);
        return out;
    }

    /** For Energy Control panels: a fresh look at most once a second per block, not put on the feed. */
    public static Map<String, Object> viewCached(World world, BlockPos pos, String by) {
        String key = world.provider.getDimension() + ":" + pos.toLong();
        long now = world.getTotalWorldTime();
        Object[] hit = CACHE.get(key);
        if (hit != null && now - (Long) hit[0] < 20) {
            @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) hit[1];
            return m;
        }
        Map<String, Object> out = look(world, pos, null, by);
        if (CACHE.size() > 256) CACHE.clear();
        CACHE.put(key, new Object[] { now, out });
        return out;
    }

    /** Works the screen, then looks again and records the result. */
    public static Map<String, Object> act(World world, BlockPos pos, @Nullable EnumFacing from, String channel, String by,
                                          Action action, @Nullable IItemHandler buffer) throws ScreenException {
        if (!LensConfig.allowScreenActions) throw new ScreenException("Screen actions are turned off in turtlelens.cfg");
        String why = blocked(world, pos);
        if (why != null) throw new ScreenException(why);
        EnumFacing side = from != null ? from : EnumFacing.UP;
        Screen s;
        try {
            s = Screen.open((WorldServer) world, pos, side, buffer);
        } catch (Screen.Protected t) {
            throw new ScreenException(t.getMessage());
        }
        if (s == null) throw new ScreenException("This block opened no screen");
        int done;
        boolean pressed = false;
        int spilled;
        try {
            switch (action.kind) {
                case MOVE:
                    done = s.move(action.a, action.b, action.count);
                    break;
                case PUT:
                    if (buffer == null) throw new ScreenException("Nothing to put from");
                    done = s.put(buffer, action.a, action.b, action.count);
                    break;
                case TAKE:
                    if (buffer == null) throw new ScreenException("Nowhere to put what is taken");
                    done = s.take(action.a, buffer, action.b, action.count);
                    break;
                default:
                    pressed = s.button(action.a);
                    done = pressed ? 1 : 0;
            }
            s.refresh();
        } finally {
            spilled = s.close(buffer);
        }
        Map<String, Object> out = look(world, pos, from, by);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("action", action.kind.name().toLowerCase());
        result.put("moved", done);
        if (action.kind == Kind.BUTTON) result.put("pressed", pressed);
        if (spilled > 0) result.put("spilled", spilled);
        out.put("result", result);
        LiveFeed.record(channel, by, out);
        return out;
    }

    /** Null when the lens may open this block's screen, otherwise the reason in plain words. */
    @Nullable
    public static String blocked(World world, BlockPos pos) {
        if (!(world instanceof WorldServer)) return "Not on the server";
        if (!world.isBlockLoaded(pos)) return "That block is not loaded";
        if (!LensConfig.allowScreens) return "Opening screens is turned off in turtlelens.cfg";
        IBlockState state = world.getBlockState(pos);
        ResourceLocation id = state.getBlock().getRegistryName();
        String name = id == null ? "" : id.toString();
        for (String deny : LensConfig.screenDenylist) {
            if (deny.isEmpty()) continue;
            if (deny.endsWith(":*") ? name.startsWith(deny.substring(0, deny.length() - 1)) : name.equals(deny)) {
                return name + " is on the lens deny list (it does something when clicked)";
            }
        }
        if (world.getTileEntity(pos) == null) return "That block has no machine inside";
        return null;
    }

    /** A look that is not recorded (watches record only when something changed). */
    public static Map<String, Object> lookOnly(World world, BlockPos pos, @Nullable EnumFacing from, String by) {
        return look(world, pos, from, by, null);
    }

    private static Map<String, Object> look(World world, BlockPos pos, @Nullable EnumFacing from, String by) {
        return look(world, pos, from, by, null);
    }

    private static Map<String, Object> look(World world, BlockPos pos, @Nullable EnumFacing from, String by, @Nullable IItemHandler buffer) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!world.isBlockLoaded(pos)) {
            // never read across into a chunk that is not loaded: reading it would load (or even generate) it
            out.put("block", "unloaded");
            out.put("x", pos.getX());
            out.put("y", pos.getY());
            out.put("z", pos.getZ());
            out.put("dim", world.provider.getDimension());
            out.put("time", System.currentTimeMillis());
            out.put("by", by);
            out.put("screen", reason("That block is not loaded"));
            return out;
        }
        IBlockState state = world.getBlockState(pos);
        ResourceLocation id = state.getBlock().getRegistryName();
        out.put("block", id == null ? "unknown" : id.toString());
        out.put("meta", state.getBlock().getMetaFromState(state));
        out.put("name", state.getBlock().getLocalizedName());
        out.put("x", pos.getX());
        out.put("y", pos.getY());
        out.put("z", pos.getZ());
        out.put("dim", world.provider.getDimension());
        out.put("time", System.currentTimeMillis());
        out.put("by", by);
        TileEntity te = world.getTileEntity(pos);
        if (te == null) {
            out.put("screen", reason("No machine here"));
            return out;
        }
        out.put("tile", te.getClass().getName());
        capabilities(te, from, out);
        numbers(te, out);
        String why = blocked(world, pos);
        if (why != null) {
            out.put("screen", reason(why));
            return out;
        }
        Screen s = null;
        try {
            if (Screen.knownNoScreen(state)) {
                out.put("screen", reason("This block has no screen"));
                return out;
            }
            s = Screen.open((WorldServer) world, pos, from != null ? from : EnumFacing.UP, buffer);
            out.put("screen", s == null ? reason("This block has no screen") : s.read());
            ScreenGuide.Entry g = ScreenGuide.find(id == null ? null : id.toString(), s == null ? "" : s.container.getClass().getName());
            explain(g, out);
        } catch (Screen.Protected t) {
            out.put("screen", reason(t.getMessage()));
        } catch (Throwable t) {
            out.put("screen", reason("The screen would not open here: " + t));
        } finally {
            if (s != null) s.close(buffer);
        }
        return out;
    }

    /** Adds "meanings" (what each saved number is) and, when the guide knows the pair, "progress" in %. */
    @SuppressWarnings("unchecked")
    private static void explain(@Nullable ScreenGuide.Entry g, Map<String, Object> out) {
        if (g == null || !(out.get("numbers") instanceof Map)) return;
        Map<String, Object> nums = (Map<String, Object>) out.get("numbers");
        Map<String, Object> meanings = new LinkedHashMap<>();
        for (String k : nums.keySet()) if (g.numbers.containsKey(k)) meanings.put(k, g.numbers.get(k));
        if (!meanings.isEmpty()) out.put("meanings", meanings);
        if (g.progressNumbers != null && nums.get(g.progressNumbers[0]) instanceof Number && nums.get(g.progressNumbers[1]) instanceof Number) {
            double cur = ((Number) nums.get(g.progressNumbers[0])).doubleValue(), tot = ((Number) nums.get(g.progressNumbers[1])).doubleValue();
            out.put("progress", tot > 0 ? (int) Math.max(0, Math.min(100, cur * 100 / tot)) : 0);
        }
    }

    private static Map<String, Object> reason(String why) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("open", false);
        m.put("why", why);
        return m;
    }

    private static void capabilities(TileEntity te, @Nullable EnumFacing from, Map<String, Object> out) {
        try {
            IEnergyStorage e = te.hasCapability(CapabilityEnergy.ENERGY, from) ? te.getCapability(CapabilityEnergy.ENERGY, from) : null;
            if (e == null && te.hasCapability(CapabilityEnergy.ENERGY, null)) e = te.getCapability(CapabilityEnergy.ENERGY, null);
            if (e != null) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("stored", e.getEnergyStored());
                m.put("capacity", e.getMaxEnergyStored());
                m.put("unit", "FE");
                out.put("energy", m);
            }
        } catch (Throwable ignored) {
        }
        try {
            IFluidHandler f = te.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
                ? te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null) : null;
            if (f != null) {
                List<Object> tanks = new ArrayList<>();
                for (IFluidTankProperties t : f.getTankProperties()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    FluidStack fs = t.getContents();
                    if (fs != null && fs.getFluid() != null) {
                        m.put("fluid", fs.getFluid().getName());
                        m.put("label", fs.getLocalizedName());
                        m.put("amount", fs.amount);
                    } else {
                        m.put("amount", 0);
                    }
                    m.put("capacity", t.getCapacity());
                    tanks.add(m);
                }
                if (!tanks.isEmpty()) out.put("tanks", tanks);
            }
        } catch (Throwable ignored) {
        }
        try {
            IItemHandler h = te.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
                ? te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null) : null;
            if (h != null) {
                int used = 0;
                for (int i = 0; i < h.getSlots(); i++) if (!h.getStackInSlot(i).isEmpty()) used++;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("slots", h.getSlots());
                m.put("used", used);
                out.put("inventory", m);
            }
        } catch (Throwable ignored) {
        }
    }

    /** The machine's saved numbers (progress, energy, burn time...) straight from its data, top level only. */
    private static void numbers(TileEntity te, Map<String, Object> out) {
        if (!LensConfig.showSavedNumbers) return;
        try {
            NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
            Map<String, Object> nums = new LinkedHashMap<>();
            for (String k : tag.getKeySet()) {
                if (k.equals("x") || k.equals("y") || k.equals("z")) continue;
                NBTBase b = tag.getTag(k);
                if (b instanceof NBTPrimitive) {
                    byte t = b.getId();
                    nums.put(k, t == 5 || t == 6 ? (Object) ((NBTPrimitive) b).getDouble() : (Object) ((NBTPrimitive) b).getLong());
                }
                if (nums.size() >= 32) break;
            }
            if (!nums.isEmpty()) out.put("numbers", nums);
        } catch (Throwable ignored) {
        }
    }

    static void describeStack(ItemStack st, Map<String, Object> e) {
        ResourceLocation id = st.getItem().getRegistryName();
        e.put("item", id == null ? "unknown" : id.toString());
        e.put("meta", st.getMetadata());
        e.put("count", st.getCount());
        e.put("label", st.getDisplayName());
        if (st.getMaxStackSize() != 64) e.put("stackSize", st.getMaxStackSize());
        if (st.isItemStackDamageable()) {
            e.put("damage", st.getItemDamage());
            e.put("maxDamage", st.getMaxDamage());
        }
    }

    /** Lua wants 1-based tables, not lists. Converts a view, deep. */
    @SuppressWarnings("unchecked")
    public static Object toLua(Object v) {
        if (v instanceof Map) {
            Map<Object, Object> m = new LinkedHashMap<>();
            for (Map.Entry<Object, Object> e : ((Map<Object, Object>) v).entrySet()) m.put(e.getKey(), toLua(e.getValue()));
            return m;
        }
        if (v instanceof List) {
            Map<Object, Object> m = new LinkedHashMap<>();
            int i = 1;
            for (Object o : (List<Object>) v) m.put(i++, toLua(o));
            return m;
        }
        return v;
    }
}
