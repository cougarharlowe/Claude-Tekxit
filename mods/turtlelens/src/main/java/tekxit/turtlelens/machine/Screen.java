package tekxit.turtlelens.machine;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One opened machine screen. Open it, read or work it, close it, all inside one server tick.
 * Slot numbers are the screen's own numbers (the same ones a player's mouse would use); the player
 * inventory part of a screen is never listed or touched.
 */
final class Screen implements AutoCloseable {

    /** A protection (land claim) refused the click. */
    static final class Protected extends RuntimeException {
        Protected(String why) {
            super(why);
        }
    }

    final LensFakePlayer player;
    final Container container;
    final ScreenListener listener = new ScreenListener();
    final String mod;
    final int guiId;
    final String title;
    private final WorldServer world;
    private final BlockPos pos;
    private final EnumFacing side;

    private Screen(LensFakePlayer player, Container container, WorldServer world, BlockPos pos, EnumFacing side) {
        this.player = player;
        this.container = container;
        this.mod = player.capturedMod;
        this.guiId = player.capturedId;
        this.title = player.capturedTitle;
        this.world = world;
        this.pos = pos;
        this.side = side;
        container.addListener(listener);
    }

    /**
     * Right-clicks the block with an empty hand as the lens player standing in front of the given side.
     * Returns null when the block opened no screen.
     */
    @Nullable
    static Screen open(WorldServer world, BlockPos pos, EnumFacing side) {
        return open(world, pos, side, null);
    }

    /** Blocks that opened no screen when clicked: read-only looks never click them again. */
    private static final java.util.Set<String> NO_SCREEN = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    static boolean knownNoScreen(IBlockState state) {
        net.minecraft.util.ResourceLocation id = state.getBlock().getRegistryName();
        return id != null && NO_SCREEN.contains(id + ":" + state.getBlock().getMetaFromState(state));
    }

    /**
     * As {@link #open(WorldServer, BlockPos, EnumFacing)}. If the click opened no screen but the block handed the
     * empty hand an item (a drying rack, a flower pot, a pedestal), the item is given back: first to the block, by
     * clicking again with it, then to the buffer, else dropped in front of the block. The stand-in is never reset
     * while it holds anything.
     */
    @Nullable
    static Screen open(WorldServer world, BlockPos pos, EnumFacing side, @Nullable IItemHandler buffer) {
        LensFakePlayer p = LensFakePlayer.get(world);
        p.reset();
        BlockPos stand = pos.offset(side);
        p.setPositionAndRotation(stand.getX() + 0.5, stand.getY() + 0.5 - p.getEyeHeight() + 0.5, stand.getZ() + 0.5,
            side.getOpposite().getHorizontalAngle(), side == EnumFacing.UP ? 90 : side == EnumFacing.DOWN ? -90 : 0);
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        float hx = 0.5f + side.getXOffset() * 0.5f, hy = 0.5f + side.getYOffset() * 0.5f, hz = 0.5f + side.getZOffset() * 0.5f;
        // the same check a player's click goes through: land claims and protection mods can say no
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock ev = net.minecraftforge.common.ForgeHooks.onRightClickBlock(
            p, EnumHand.MAIN_HAND, pos, side, new net.minecraft.util.math.Vec3d(pos.getX() + hx, pos.getY() + hy, pos.getZ() + hz));
        if (ev.isCanceled() || ev.getUseBlock() == net.minecraftforge.fml.common.eventhandler.Event.Result.DENY) {
            p.reset();
            throw new Protected("A land claim or protection refused opening this block");
        }
        block.onBlockActivated(world, pos, state, p, EnumHand.MAIN_HAND, side, hx, hy, hz);
        if (p.captured == null && p.openContainer != null && p.openContainer != p.inventoryContainer) {
            // mods that build the screen themselves and set it on the player (IC2 and others)
            p.captured = p.openContainer;
            net.minecraft.util.ResourceLocation id = block.getRegistryName();
            p.capturedMod = id == null ? "?" : id.getNamespace();
        }
        if (p.captured == null) {
            net.minecraft.util.ResourceLocation id = block.getRegistryName();
            if (id != null) NO_SCREEN.add(id + ":" + block.getMetaFromState(state));
            handBack(p, world, pos, side, buffer, hx, hy, hz);
            p.reset();
            return null;
        }
        p.openContainer = p.captured;
        return new Screen(p, p.captured, world, pos, side);
    }

    private boolean isMachineSlot(Slot s) {
        return s.inventory != player.inventory;
    }

    Slot machineSlot(int number) throws ScreenException {
        if (number < 0 || number >= container.inventorySlots.size()) throw new ScreenException("No slot " + number + " on this screen");
        Slot s = container.getSlot(number);
        if (!isMachineSlot(s)) throw new ScreenException("Slot " + number + " is the player's own inventory, not the machine's");
        return s;
    }

    /** Pushes pending changes through, so the progress bars are current. */
    void refresh() {
        try {
            container.detectAndSendChanges();
        } catch (Throwable t) {
            // a mod that insists on a real player: the slots are still readable
        }
    }

    /** The guide's entry for this screen, if the lens has been taught it. */
    @Nullable
    ScreenGuide.Entry guide() {
        net.minecraft.util.ResourceLocation id = world.getBlockState(pos).getBlock().getRegistryName();
        return ScreenGuide.find(id == null ? null : id.toString(), container.getClass().getName());
    }

    Map<String, Object> read() {
        refresh();
        ScreenGuide.Entry g = guide();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("open", true);
        out.put("mod", mod);
        if (guiId >= 0) out.put("guiId", guiId);
        if (title != null) out.put("title", title);
        out.put("container", container.getClass().getName());
        List<Object> slots = new ArrayList<>();
        int filled = 0;
        for (Slot s : container.inventorySlots) {
            if (!isMachineSlot(s)) continue;
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("slot", s.slotNumber);
            e.put("x", s.xPos);
            e.put("y", s.yPos);
            String role = g == null ? null : g.slots.get(s.slotNumber);
            if (role != null) e.put("role", role);
            if (ghost(s)) e.put("ghost", true);
            ItemStack st = s.getStack();
            if (!st.isEmpty()) {
                filled++;
                MachineView.describeStack(st, e);
            }
            slots.add(e);
        }
        out.put("slots", slots);
        out.put("filled", filled);
        List<Object> bars = new ArrayList<>();
        Map<Integer, String> names = vanillaNames();
        if (g != null) names.putAll(g.bars);
        for (Map.Entry<Integer, Integer> p : listener.props.entrySet()) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("id", p.getKey());
            e.put("value", p.getValue());
            String n = names.get(p.getKey());
            if (n != null) e.put("name", n);
            bars.add(e);
        }
        out.put("bars", bars);
        Map<String, Object> synced = syncedFields();
        if (!synced.isEmpty()) out.put("fields", synced);
        Integer pct = g != null && g.progress != null ? guided(g.progress) : progress();
        if (pct != null) out.put("progress", pct);
        if (g != null && g.note != null) out.put("note", g.note);
        out.put("known", g != null || !vanillaNames().isEmpty());
        return out;
    }

    private Map<Integer, String> vanillaNames() {
        Map<Integer, String> n = new LinkedHashMap<>();
        if (container instanceof ContainerFurnace) {
            n.put(0, "burnTime");
            n.put(1, "fuelTime");
            n.put(2, "cookTime");
            n.put(3, "cookTotal");
        } else if (container instanceof ContainerBrewingStand) {
            n.put(0, "brewTime");
            n.put(1, "fuel");
        }
        return n;
    }

    @Nullable
    private Integer guided(int[] p) {
        Map<Integer, Integer> v = listener.props;
        if (p.length == 1) return v.containsKey(p[0]) ? Math.max(0, Math.min(100, v.get(p[0]))) : null;
        int cur = v.getOrDefault(p[0], 0), total = v.getOrDefault(p[1], 0);
        return total > 0 ? (int) Math.max(0, Math.min(100, (long) cur * 100 / total)) : 0;
    }

    /**
     * Screens that keep named machine fields in step with the player's screen (IC2's getNetworkedFields and
     * the like): those names with their current values, read from the machine.
     */
    Map<String, Object> syncedFields() {
        Map<String, Object> out = new LinkedHashMap<>();
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(pos);
        if (te == null) return out;
        java.util.List<?> names = null;
        for (String m : new String[] { "getNetworkedFields", "getNetworkFields", "getSyncedFields" }) {
            try {
                java.lang.reflect.Method meth = container.getClass().getMethod(m);
                Object r = meth.invoke(container);
                if (r instanceof java.util.List) {
                    names = (java.util.List<?>) r;
                    break;
                }
            } catch (Throwable ignored) {
            }
        }
        if (names == null) return out;
        for (Object n : names) {
            String name = String.valueOf(n);
            Object v = fieldValue(te, name);
            if (v instanceof Number || v instanceof Boolean || v instanceof String) out.put(name, v);
            else if (v != null) out.put(name, v.toString());
            if (out.size() >= 32) break;
        }
        return out;
    }

    @Nullable
    static Object fieldValue(Object o, String name) {
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            try {
                java.lang.reflect.Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException ignored) {
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    /** Percent done when the screen makes it clear; a guess from two bars otherwise. */
    @Nullable
    private Integer progress() {
        Map<Integer, Integer> p = listener.props;
        if (container instanceof ContainerFurnace) {
            int cook = p.getOrDefault(2, 0), total = p.getOrDefault(3, 0);
            return total > 0 ? cook * 100 / total : 0;
        }
        if (container instanceof ContainerBrewingStand) {
            int t = p.getOrDefault(0, 0);
            return t > 0 ? (400 - t) * 100 / 400 : 0;
        }
        if (p.size() == 2) {
            List<Integer> v = new ArrayList<>(p.values());
            int a = v.get(0), b = v.get(1);
            if (b > 0 && a >= 0 && a <= b) return a * 100 / b;
        }
        return null;
    }

    // ---------- working the screen ----------

    /**
     * A slot that only shows a picture of an item (a filter, a recipe grid, a preview of the result). Items must
     * never go in or come out of one this way: a real item put in would be lost, and one taken out would be made
     * from nothing (AE2 Stuff's encoder refills its preview for free). Mods name these classes plainly.
     */
    /** Everything the stand-in holds, taken out of it. */
    private static List<ItemStack> holding(LensFakePlayer p) {
        List<ItemStack> all = new ArrayList<>(p.drops);
        p.drops.clear();
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
            ItemStack st = p.inventory.getStackInSlot(i);
            if (!st.isEmpty()) all.add(st.copy());
        }
        p.inventory.clear();
        return all;
    }

    /** Puts back what a no-screen click handed over. Returns how many items had to be dropped. */
    static int handBack(LensFakePlayer p, WorldServer world, BlockPos pos, EnumFacing side, @Nullable IItemHandler buffer,
                        float hx, float hy, float hz) {
        List<ItemStack> got = holding(p);
        if (got.isEmpty()) return 0;
        if (got.size() == 1) {
            // the block gave exactly one stack: offer it straight back, the way a player would put it back
            p.inventory.currentItem = 0;
            p.setHeldItem(EnumHand.MAIN_HAND, got.get(0));
            try {
                IBlockState state = world.getBlockState(pos);
                state.getBlock().onBlockActivated(world, pos, state, p, EnumHand.MAIN_HAND, side, hx, hy, hz);
            } catch (Throwable ignored) {
            }
            got = holding(p);
            if (p.openContainer != p.inventoryContainer) {
                try {
                    p.openContainer.onContainerClosed(p);
                } catch (Throwable ignored) {
                }
                got.addAll(holding(p));
            }
        }
        int dropped = 0;
        BlockPos at = pos.offset(side);
        for (ItemStack st : got) {
            ItemStack rest = buffer == null ? st : insert(buffer, -1, st, false);
            if (!rest.isEmpty()) {
                dropped += rest.getCount();
                InventoryHelper.spawnItemStack(world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, rest);
            }
        }
        if (!got.isEmpty()) tekxit.turtlelens.TurtleLens.LOGGER.info("Lens gave back {} stack(s) a click took from {} at {}", got.size(),
            world.getBlockState(pos).getBlock().getRegistryName(), pos);
        return dropped;
    }

    static boolean ghost(Slot s) {
        for (Class<?> k = s.getClass(); k != null && k != Slot.class; k = k.getSuperclass()) {
            String n = k.getSimpleName();
            if (n.contains("Fake") || n.contains("Phantom") || n.contains("Ghost") || n.contains("FalseCopy") || n.contains("SlotPreview")) return true;
        }
        return false;
    }

    private static void real(Slot s, int number) throws ScreenException {
        if (ghost(s)) throw new ScreenException("Slot " + number + " only shows a picture of an item; nothing can go in or out of it");
    }

    /** How many of this stack the slot could take right now. */
    static int room(Slot slot, ItemStack moving) {
        if (moving.isEmpty() || !slot.isItemValid(moving)) return 0;
        int limit = Math.min(slot.getItemStackLimit(moving), moving.getMaxStackSize());
        ItemStack dest = slot.getStack();
        if (dest.isEmpty()) return Math.min(moving.getCount(), limit);
        if (!ItemHandlerHelper.canItemStacksStack(dest, moving)) return 0;
        return Math.max(0, Math.min(moving.getCount(), limit - dest.getCount()));
    }

    /** Puts up to stack.count into the slot; returns how many went in. */
    static int place(Slot slot, ItemStack moving) {
        int k = room(slot, moving);
        if (k <= 0) return 0;
        ItemStack dest = slot.getStack();
        ItemStack now;
        if (dest.isEmpty()) {
            now = moving.copy();
            now.setCount(k);
        } else {
            now = dest.copy();
            now.grow(k);
        }
        slot.putStack(now);
        slot.onSlotChanged();
        return k;
    }

    /** Machine slot to machine slot, as a player dragging the stack. */
    int move(int from, int to, int count) throws ScreenException {
        Slot a = machineSlot(from), b = machineSlot(to);
        real(a, from);
        real(b, to);
        ItemStack s = a.getStack();
        if (s.isEmpty()) return 0;
        if (!a.canTakeStack(player)) throw new ScreenException("Slot " + from + " won't let items be taken");
        ItemStack probe = s.copy();
        probe.setCount(Math.min(count, s.getCount()));
        int k = room(b, probe);
        if (k <= 0) throw new ScreenException("Slot " + to + " won't take " + s.getDisplayName());
        ItemStack taken = a.decrStackSize(k);
        a.onTake(player, taken);
        int placed = place(b, taken);
        if (placed < taken.getCount()) {
            ItemStack rest = taken.copy();
            rest.setCount(taken.getCount() - placed);
            if (place(a, rest) < rest.getCount()) player.drops.add(rest);
        }
        return placed;
    }

    /** From the actor's own inventory (turtle or Lens Link buffer) into a machine slot. */
    int put(IItemHandler buffer, int bufSlot, int to, int count) throws ScreenException {
        Slot b = machineSlot(to);
        real(b, to);
        if (bufSlot < 0 || bufSlot >= buffer.getSlots()) throw new ScreenException("No buffer slot " + (bufSlot + 1));
        ItemStack src = buffer.getStackInSlot(bufSlot);
        if (src.isEmpty()) return 0;
        ItemStack probe = src.copy();
        probe.setCount(Math.min(count, src.getCount()));
        int k = room(b, probe);
        if (k <= 0) throw new ScreenException("Slot " + to + " won't take " + src.getDisplayName());
        ItemStack got = buffer.extractItem(bufSlot, k, false);
        int placed = place(b, got);
        if (placed < got.getCount()) {
            ItemStack rest = got.copy();
            rest.setCount(got.getCount() - placed);
            rest = buffer.insertItem(bufSlot, rest, false);
            if (!rest.isEmpty()) player.drops.add(rest);
        }
        return placed;
    }

    /** From a machine slot into the actor's inventory; bufSlot -1 = first slot with room. */
    int take(int from, IItemHandler buffer, int bufSlot, int count) throws ScreenException {
        Slot a = machineSlot(from);
        real(a, from);
        ItemStack s = a.getStack();
        if (s.isEmpty()) return 0;
        if (!a.canTakeStack(player)) throw new ScreenException("Slot " + from + " won't let items be taken");
        ItemStack probe = s.copy();
        probe.setCount(Math.min(count, s.getCount()));
        int fits = probe.getCount() - insert(buffer, bufSlot, probe, true).getCount();
        if (fits <= 0) throw new ScreenException("No room for " + s.getDisplayName());
        ItemStack taken = a.decrStackSize(fits);
        a.onTake(player, taken);
        a.onSlotChanged();
        ItemStack rest = insert(buffer, bufSlot, taken, false);
        if (!rest.isEmpty()) player.drops.add(rest);
        return taken.getCount() - rest.getCount();
    }

    static ItemStack insert(IItemHandler buffer, int bufSlot, ItemStack stack, boolean simulate) {
        if (bufSlot >= 0) return buffer.insertItem(bufSlot, stack, simulate);
        ItemStack rest = stack;
        for (int i = 0; i < buffer.getSlots() && !rest.isEmpty(); i++) rest = buffer.insertItem(i, rest, simulate);
        return rest;
    }

    /** A screen button that uses Minecraft's standard button message (enchanting table style). */
    boolean button(int id) {
        return container.enchantItem(player, id);
    }

    /**
     * Closes the screen like a player pressing Escape. Anything the screen hands back (a crafting grid
     * empties itself on close) goes to the buffer, or onto the floor at the machine if there is no room.
     */
    int close(@Nullable IItemHandler buffer) {
        try {
            container.removeListener(listener);
        } catch (Throwable ignored) {
        }
        try {
            container.onContainerClosed(player);
        } catch (Throwable ignored) {
        }
        List<ItemStack> back = new ArrayList<>(player.drops);
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack st = player.inventory.getStackInSlot(i);
            if (!st.isEmpty()) back.add(st.copy());
        }
        int spilled = 0;
        BlockPos at = pos.offset(side);
        for (ItemStack st : back) {
            ItemStack rest = buffer == null ? st : insert(buffer, -1, st, false);
            if (!rest.isEmpty()) {
                spilled += rest.getCount();
                InventoryHelper.spawnItemStack(world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, rest);
            }
        }
        player.reset();
        return spilled;
    }

    @Override
    public void close() {
        close(null);
    }
}
