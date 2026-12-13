package tekxit.turtlelens.machine;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.items.IItemHandler;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.TurtleLens;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The "pattern click": making AE2 patterns without a player, shared by the Lens Modem turtle (lensPattern,
 * lensPatternInfo) and the Lens Link block (pattern, patternInfo). This class reads the Lua recipe table and
 * has no AE2 in it, so it loads in a pack without AE2; the work is in compat.ae2.PatternMaker.
 */
public final class Patterns {

    /** The AE2 side, loaded by name only when AE2 is there. */
    public interface Maker {
        /** Uses exactly one blank pattern from the buffer and puts the encoded pattern back in it, or changes nothing. */
        Map<String, Object> encode(WorldServer world, BlockPos pos, EnumFacing face, Spec spec, IItemHandler buffer) throws ScreenException;

        Map<String, Object> info(WorldServer world, ItemStack pattern) throws ScreenException;
    }

    /** A recipe as the program asked for it. Slots are 0-based here, -1 = pick one. */
    public static final class Spec {
        public boolean crafting = true;
        /** Nine entries, EMPTY where the grid is empty. */
        public final ItemStack[] inputs = new ItemStack[9];
        public final List<ItemStack> outputs = new ArrayList<>();
        /** Null when the program did not say. */
        @Nullable
        public Boolean substitute;
        public int blankSlot = -1, intoSlot = -1;
    }

    private static Maker maker;

    private Patterns() {
    }

    private static Maker maker() throws ScreenException {
        if (!LensConfig.allowPatterns) throw new ScreenException("Making patterns is turned off in turtlelens.cfg");
        if (maker != null) return maker;
        if (!Loader.isModLoaded("appliedenergistics2")) throw new ScreenException("AE2 is not installed");
        try {
            maker = (Maker) Class.forName("tekxit.turtlelens.compat.ae2.PatternMaker").newInstance();
        } catch (Throwable t) {
            TurtleLens.LOGGER.error("The AE2 pattern part did not load", t);
            throw new ScreenException("The AE2 pattern part did not load: " + t);
        }
        return maker;
    }

    /** pattern(spec): true plus what was made, or nil plus the reason. */
    public static Object[] encode(ILuaContext ctx, World w, BlockPos pos, EnumFacing face, String by, Map<?, ?> table,
                                  Supplier<IItemHandler> buffer) throws LuaException, InterruptedException {
        Spec spec = spec(table);
        return ctx.executeMainThreadTask(() -> {
            try {
                Maker m = maker();
                if (!LensConfig.allowScreenActions) throw new ScreenException("Screen actions are turned off in turtlelens.cfg");
                String why = MachineView.blocked(w, pos);
                if (why != null) throw new ScreenException(why);
                Map<String, Object> made = m.encode((WorldServer) w, pos, face, spec, buffer.get());
                TurtleLens.LOGGER.info("{} made a pattern at {} {} {}: {}", by, pos.getX(), pos.getY(), pos.getZ(), made.get("outputs"));
                return new Object[] { true, MachineView.toLua(made) };
            } catch (ScreenException e) {
                return new Object[] { null, e.getMessage() };
            } catch (RuntimeException | LinkageError e) {
                TurtleLens.LOGGER.error("Making a pattern failed", e);
                return new Object[] { null, "making the pattern failed: " + e };
            }
        });
    }

    /** patternInfo(slot): what an encoded pattern in the buffer does. slot is 1-based. */
    public static Object[] info(ILuaContext ctx, World w, int slot, Supplier<IItemHandler> buffer) throws LuaException, InterruptedException {
        return ctx.executeMainThreadTask(() -> {
            try {
                Maker m = maker();
                IItemHandler b = buffer.get();
                if (slot < 1 || slot > b.getSlots()) throw new ScreenException("No slot " + slot);
                return new Object[] { MachineView.toLua(m.info((WorldServer) w, b.getStackInSlot(slot - 1))) };
            } catch (ScreenException e) {
                return new Object[] { null, e.getMessage() };
            } catch (RuntimeException | LinkageError e) {
                return new Object[] { null, "reading the pattern failed: " + e };
            }
        });
    }

    // ---------- reading the recipe table ----------

    private static Spec spec(Map<?, ?> t) throws LuaException {
        Spec s = new Spec();
        Arrays.fill(s.inputs, ItemStack.EMPTY);
        Object mode = t.get("mode");
        if ("processing".equals(mode)) s.crafting = false;
        else if (mode != null && !"crafting".equals(mode)) throw new LuaException("mode must be \"crafting\" or \"processing\"");
        if (!(t.get("inputs") instanceof Map)) throw new LuaException("inputs must be a table of up to 9 items (false = empty square)");
        boolean any = false;
        for (Map.Entry<?, ?> e : ((Map<?, ?>) t.get("inputs")).entrySet()) {
            int i = index(e.getKey(), 9, "inputs");
            ItemStack st = item(e.getValue(), "inputs[" + i + "]");
            if (s.crafting && st.getCount() > 1) throw new LuaException("inputs[" + i + "]: a crafting pattern has one item per square");
            s.inputs[i - 1] = st;
            any |= !st.isEmpty();
        }
        if (!any) throw new LuaException("inputs is empty");
        Object out = t.get("outputs");
        if (out instanceof Map) {
            ItemStack[] o = new ItemStack[3];
            Arrays.fill(o, ItemStack.EMPTY);
            for (Map.Entry<?, ?> e : ((Map<?, ?>) out).entrySet()) {
                int i = index(e.getKey(), 3, "outputs");
                o[i - 1] = item(e.getValue(), "outputs[" + i + "]");
            }
            for (ItemStack st : o) if (!st.isEmpty()) s.outputs.add(st);
        } else if (out != null) {
            throw new LuaException("outputs must be a table of up to 3 items");
        }
        if (!s.crafting && s.outputs.isEmpty()) throw new LuaException("a processing pattern needs outputs");
        if (s.crafting && s.outputs.size() > 1) throw new LuaException("a crafting pattern has one output");
        Object sub = t.get("substitute");
        if (sub instanceof Boolean) s.substitute = (Boolean) sub;
        else if (sub != null) throw new LuaException("substitute must be true or false");
        s.blankSlot = slot(t, "blankSlot");
        s.intoSlot = slot(t, "intoSlot");
        return s;
    }

    private static int index(Object key, int max, String what) throws LuaException {
        double d = key instanceof Number ? ((Number) key).doubleValue() : 0;
        if (d != Math.floor(d) || d < 1 || d > max) throw new LuaException(what + " are numbered 1 to " + max + ", not " + key);
        return (int) d;
    }

    private static int slot(Map<?, ?> t, String name) throws LuaException {
        Object o = t.get(name);
        if (o == null) return -1;
        if (!(o instanceof Number) || ((Number) o).intValue() < 1) throw new LuaException(name + " must be a slot number from 1");
        return ((Number) o).intValue() - 1;
    }

    /** {name=, meta=, count=, nbt=}: a new stack made from the name. It never comes out of any inventory. */
    private static ItemStack item(Object o, String where) throws LuaException {
        if (o == null || Boolean.FALSE.equals(o)) return ItemStack.EMPTY;
        if (!(o instanceof Map)) throw new LuaException(where + " must be a table with a name, or false");
        Map<?, ?> m = (Map<?, ?>) o;
        if (!(m.get("name") instanceof String)) throw new LuaException(where + " needs a name");
        String name = (String) m.get("name");
        ResourceLocation id = new ResourceLocation(name);
        Item it = Item.REGISTRY.containsKey(id) ? Item.REGISTRY.getObject(id) : null;
        if (it == null) throw new LuaException(where + ": no item called " + name);
        int meta = number(m, "meta", 0, where), count = number(m, "count", 1, where);
        if (count < 1 || count > 64) throw new LuaException(where + ": count must be 1 to 64");
        if (meta < 0 || meta >= Short.MAX_VALUE) throw new LuaException(where + ": meta must be the exact number, 0 or more");
        ItemStack st = new ItemStack(it, count, meta);
        if (st.isEmpty()) throw new LuaException(where + ": no item called " + name);
        Object nbt = m.get("nbt");
        if (nbt instanceof String) {
            try {
                st.setTagCompound(JsonToNBT.getTagFromJson((String) nbt));
            } catch (NBTException e) {
                throw new LuaException(where + ": nbt is not readable: " + e.getMessage());
            }
        } else if (nbt != null) {
            throw new LuaException(where + ": nbt must be text like {Damage:1}");
        }
        return st;
    }

    private static int number(Map<?, ?> m, String name, int def, String where) throws LuaException {
        Object o = m.get(name);
        if (o == null) return def;
        if (!(o instanceof Number)) throw new LuaException(where + ": " + name + " must be a number");
        return ((Number) o).intValue();
    }
}
