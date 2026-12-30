package tekxit.turtlelens.machine;

import java.util.Map;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.IItemHandler;
import tekxit.turtlelens.live.LiveFeed;

import javax.annotation.Nullable;
import java.util.function.Supplier;

import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.optInt;

/**
 * The Lua side of machine screens, shared by the Lens Modem turtle and the Lens Link block.
 * Calls run on the server thread. Failures come back Lua style: nil plus a reason.
 */
public final class LuaScreens {

    private LuaScreens() {
    }

    public static Object[] view(ILuaContext ctx, World w, BlockPos pos, @Nullable EnumFacing face, String channel, String by)
        throws LuaException, InterruptedException {
        return view(ctx, w, pos, face, channel, by, () -> null);
    }

    /** buffer: where anything a click hands out goes back (the turtle or the link's buffer). */
    public static Object[] view(ILuaContext ctx, World w, BlockPos pos, @Nullable EnumFacing face, String channel, String by,
                                Supplier<IItemHandler> buffer) throws LuaException, InterruptedException {
        return view(ctx, w, pos, face, channel, by, buffer, false);
    }

    /** full = false (the Lua default): screen slots list only the filled ones, empty ones as "empty" ranges. */
    public static Object[] view(ILuaContext ctx, World w, BlockPos pos, @Nullable EnumFacing face, String channel, String by,
                                Supplier<IItemHandler> buffer, boolean full) throws LuaException, InterruptedException {
        return ctx.executeMainThreadTask(() -> new Object[] { MachineView.toLua(shorten(MachineView.view(w, pos, face, channel, by, buffer.get()), full)) });
    }

    /** Lua options table {full = true} -> true. */
    public static boolean full(Object[] args, int i) {
        if (args.length <= i || !(args[i] instanceof Map)) return false;
        return Boolean.TRUE.equals(((Map<?, ?>) args[i]).get("full"));
    }

    /**
     * The short answer: the slot list keeps only slots with an item (with their role and picture flag),
     * the rest become "empty" = "0-3,7,9-11" (screen slot numbers) and "slotCount". Everything else is unchanged.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> shorten(Map<String, Object> view, boolean full) {
        if (full || view == null) return view;
        Object sc = view.get("screen");
        if (!(sc instanceof Map)) return view;
        Map<String, Object> screen = new java.util.LinkedHashMap<>((Map<String, Object>) sc);
        Object sl = screen.get("slots");
        if (!(sl instanceof java.util.List)) return view;
        java.util.List<Object> kept = new java.util.ArrayList<>();
        java.util.List<Integer> empty = new java.util.ArrayList<>();
        for (Object o : (java.util.List<Object>) sl) {
            Map<String, Object> e = (Map<String, Object>) o;
            if (e.containsKey("item")) {
                Map<String, Object> k = new java.util.LinkedHashMap<>(e);
                k.remove("x");
                k.remove("y");
                kept.add(k);
            } else {
                empty.add(((Number) e.get("slot")).intValue());
            }
        }
        screen.put("slots", kept);
        screen.put("slotCount", ((java.util.List<Object>) sl).size());
        screen.put("empty", ranges(empty));
        Map<String, Object> out = new java.util.LinkedHashMap<>(view);
        out.put("screen", screen);
        out.put("short", "only filled slots; call with {full = true} for every slot and its place on the screen");
        return out;
    }

    static String ranges(java.util.List<Integer> n) {
        StringBuilder b = new StringBuilder();
        int i = 0;
        while (i < n.size()) {
            int a = n.get(i), j = i;
            while (j + 1 < n.size() && n.get(j + 1) == n.get(j) + 1) j++;
            if (b.length() > 0) b.append(',');
            b.append(a);
            if (j > i) b.append('-').append(n.get(j));
            i = j + 1;
        }
        return b.toString();
    }

    public static Object[] act(ILuaContext ctx, World w, BlockPos pos, @Nullable EnumFacing face, String channel, String by,
                               MachineView.Action action, Supplier<IItemHandler> buffer) throws LuaException, InterruptedException {
        return ctx.executeMainThreadTask(() -> {
            try {
                return new Object[] { MachineView.toLua(shorten(MachineView.act(w, pos, face, channel, by, action, buffer.get()), action.full)) };
            } catch (ScreenException e) {
                return new Object[] { null, e.getMessage() };
            }
        });
    }

    /** An options table at args[i] with full = true gives the full answer. */
    public static MachineView.Action withFull(MachineView.Action a, Object[] args, int i) {
        a.full = full(args, i);
        return a;
    }

    /** move(from, to[, count]) starting at args[i]. */
    public static MachineView.Action move(Object[] args, int i) throws LuaException {
        return new MachineView.Action(MachineView.Kind.MOVE, getInt(args, i), getInt(args, i + 1), optInt(args, i + 2, 64));
    }

    /** put(bufferSlot, slot[, count]); bufferSlot is 1-based in Lua. */
    public static MachineView.Action put(Object[] args, int i) throws LuaException {
        return new MachineView.Action(MachineView.Kind.PUT, getInt(args, i) - 1, getInt(args, i + 1), optInt(args, i + 2, 64));
    }

    /** take(slot[, bufferSlot[, count]]); bufferSlot 1-based, 0 or nil = first slot with room. */
    public static MachineView.Action take(Object[] args, int i) throws LuaException {
        return new MachineView.Action(MachineView.Kind.TAKE, getInt(args, i), optInt(args, i + 1, 0) - 1, optInt(args, i + 2, 64));
    }

    public static MachineView.Action button(Object[] args, int i) throws LuaException {
        return new MachineView.Action(MachineView.Kind.BUTTON, getInt(args, i), 0, 1);
    }

    /** watch(seconds[, everyTicks]) starting at args[i]. */
    public static Object[] watch(ILuaContext ctx, World w, BlockPos pos, @Nullable EnumFacing face, String channel, String by,
                                 Object[] args, int i) throws LuaException, InterruptedException {
        int seconds = optInt(args, i, 60), every = optInt(args, i + 1, 20);
        return ctx.executeMainThreadTask(() -> {
            String why = MachineView.blocked(w, pos);
            if (why != null) return new Object[] { null, why };
            try {
                LiveFeed.watch(channel, by, (WorldServer) w, pos, face, seconds, every);
                return new Object[] { channel };
            } catch (IllegalStateException e) {
                return new Object[] { null, e.getMessage() };
            }
        });
    }
}
