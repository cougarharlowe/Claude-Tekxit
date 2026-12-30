package tekxit.turtlelens;

import dan200.computercraft.api.lua.ArgumentHelper;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.peripheral.modem.ModemState;
import dan200.computercraft.shared.peripheral.modem.wireless.WirelessModemPeripheral;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.LuaScreens;
import tekxit.turtlelens.machine.Patterns;
import tekxit.turtlelens.place.Placer;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static dan200.computercraft.api.lua.ArgumentHelper.optInt;
import static dan200.computercraft.api.lua.ArgumentHelper.optString;
import static dan200.computercraft.api.lua.ArgumentHelper.optTable;

/**
 * The Lens Modem peripheral: CC's ender modem (type "modem", so rednet.open works) plus lens methods.
 * Facing numbers match the turtle programs: 0 north, 1 east, 2 south, 3 west.
 */
public class LensPeripheral extends WirelessModemPeripheral {

    private static final String[] LENS_METHODS = { "lensPose", "lensLook", "lensScan", "lensSketch", "lensPhoto", "lensInfo",
        "lensMachine", "lensMachineMove", "lensMachinePut", "lensMachineTake", "lensMachineButton", "lensWatch", "lensUnwatch", "lensPlace", "lensRotate", "lensFacing", "lensPattern", "lensPatternInfo",
        "lensRoute", "lensRouteState", "lensRouteDone", "lensBlocked", "lensAside", "lensAnswered", "lensHistory", "lensCannotYield", "lensStillToPass" };

    private final ITurtleAccess turtle;
    private long lastPicture;

    public LensPeripheral(ITurtleAccess turtle) {
        super(new ModemState(), true);
        this.turtle = turtle;
    }

    @Nonnull
    @Override
    public World getWorld() {
        return turtle.getWorld();
    }

    @Nonnull
    @Override
    public Vec3d getPosition() {
        BlockPos p = turtle.getPosition();
        return new Vec3d(p.getX(), p.getY(), p.getZ());
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other || (other instanceof LensPeripheral && ((LensPeripheral) other).turtle == turtle);
    }

    @Nonnull
    @Override
    public String[] getMethodNames() {
        String[] modem = super.getMethodNames();
        String[] all = Arrays.copyOf(modem, modem.length + LENS_METHODS.length);
        System.arraycopy(LENS_METHODS, 0, all, modem.length, LENS_METHODS.length);
        return all;
    }

    @Override
    public Object[] callMethod(@Nonnull IComputerAccess computer, @Nonnull ILuaContext context, int method, @Nonnull Object[] args)
        throws LuaException, InterruptedException {
        int modemCount = super.getMethodNames().length;
        if (method < modemCount) return super.callMethod(computer, context, method, args);
        switch (LENS_METHODS[method - modemCount]) {
            case "lensPose":
                return context.executeMainThreadTask(() -> new Object[] { pose() });
            case "lensLook": {
                int range = clamp(optInt(args, 0, 32), 1, LensConfig.maxRange);
                return context.executeMainThreadTask(() -> new Object[] { look(range) });
            }
            case "lensScan": {
                int radius = clamp(optInt(args, 0, 4), 1, LensConfig.maxScanRadius);
                Scanner.Filter filter = Scanner.filter(optTable(args, 1, null));
                return context.executeMainThreadTask(() -> new Object[] { Scanner.scan(turtle.getWorld(), turtle.getPosition(), radius, filter) });
            }
            case "lensSketch": {
                cooldown();
                Map<?, ?> opts = optTable(args, 0, new HashMap<>());
                return Sketcher.run(context, turtle, computer.getID(), opts);
            }
            case "lensPhoto": {
                cooldown();
                Map<?, ?> opts = optTable(args, 0, new HashMap<>());
                Object[] res = context.executeMainThreadTask(() -> new Object[] { PhotoService.request(computer, turtle, opts) });
                return res;
            }
            case "lensInfo": {
                Map<String, Object> info = new HashMap<>();
                info.put("version", Tags.VERSION);
                info.put("maxRange", LensConfig.maxRange);
                info.put("maxScanRadius", LensConfig.maxScanRadius);
                info.put("sketchMaxWidth", LensConfig.sketchMaxWidth);
                info.put("sketchMaxHeight", LensConfig.sketchMaxHeight);
                info.put("cooldownSeconds", LensConfig.cooldownSeconds);
                info.put("photoPlayers", String.join(",", LensConfig.photoPlayers));
                info.put("screens", LensConfig.allowScreens);
                info.put("screenActions", LensConfig.allowScreenActions);
                info.put("liveFeed", LensConfig.liveFeed);
                info.put("placing", LensConfig.allowPlacing);
                info.put("patterns", LensConfig.allowPatterns);
                return new Object[] { info };
            }
            case "lensMachine": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.view(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer), turtle::getItemHandler,
                    LuaScreens.full(args, 1));
            }
            case "lensMachineMove": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.act(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer),
                    LuaScreens.withFull(LuaScreens.move(args, 1), args, 4), turtle::getItemHandler);
            }
            case "lensMachinePut": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.act(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer),
                    LuaScreens.withFull(LuaScreens.put(args, 1), args, 4), turtle::getItemHandler);
            }
            case "lensMachineTake": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.act(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer),
                    LuaScreens.withFull(LuaScreens.take(args, 1), args, 4), turtle::getItemHandler);
            }
            case "lensMachineButton": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.act(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer),
                    LuaScreens.withFull(LuaScreens.button(args, 1), args, 2), turtle::getItemHandler);
            }
            case "lensWatch": {
                EnumFacing d = dir(args, 0);
                return LuaScreens.watch(context, turtle.getWorld(), target(d), d.getOpposite(), channel(computer), by(computer), args, 1);
            }
            case "lensUnwatch":
                return new Object[] { LiveFeed.unwatch(channel(computer)) };
            case "lensPlace": {
                EnumFacing d = dir(args, 0);
                int slot = ArgumentHelper.getInt(args, 1) - 1;
                Placer.Options o;
                try {
                    o = Placer.options(optTable(args, 2, null));
                } catch (Placer.Refused r) {
                    throw new LuaException(r.getMessage());
                }
                final Placer.Options opts = o;
                return context.executeMainThreadTask(() -> {
                    try {
                        return new Object[] { Placer.place((WorldServer) turtle.getWorld(), turtle.getPosition(), d,
                            turtle.getDirection(), turtle.getItemHandler(), slot, opts) };
                    } catch (Placer.Refused r) {
                        return new Object[] { null, r.getMessage() };
                    }
                });
            }
            case "lensRotate": {
                EnumFacing d = dir(args, 0);
                EnumFacing want = EnumFacing.byName(ArgumentHelper.getString(args, 1).toLowerCase());
                if (want == null) throw new LuaException("Facing must be north, south, east, west, up or down");
                return context.executeMainThreadTask(() -> {
                    try {
                        return new Object[] { Placer.rotate((WorldServer) turtle.getWorld(), target(d), want) };
                    } catch (Placer.Refused r) {
                        return new Object[] { null, r.getMessage() };
                    }
                });
            }
            case "lensFacing": {
                EnumFacing d = dir(args, 0);
                return context.executeMainThreadTask(() -> new Object[] { Placer.facing((WorldServer) turtle.getWorld(), target(d)) });
            }
            case "lensPattern": {
                EnumFacing d = dir(args, 0);
                return Patterns.encode(context, turtle.getWorld(), target(d), d.getOpposite(), by(computer),
                    ArgumentHelper.getTable(args, 1), turtle::getItemHandler);
            }
            case "lensPatternInfo":
                return Patterns.info(context, turtle.getWorld(), ArgumentHelper.getInt(args, 0), turtle::getItemHandler);
            case "lensRoute": {
                int x = ArgumentHelper.getInt(args, 0), y = ArgumentHelper.getInt(args, 1), z = ArgumentHelper.getInt(args, 2);
                Map<?, ?> o = optTable(args, 3, new HashMap<>());
                tekxit.turtlelens.route.Routes.Options opts = new tekxit.turtlelens.route.Routes.Options();
                opts.liquids = Boolean.TRUE.equals(o.get("liquids"));
                if (o.get("reserve") instanceof Boolean) opts.reserve = (Boolean) o.get("reserve");
                if (o.get("maxLength") instanceof Number) opts.maxLength = clamp(((Number) o.get("maxLength")).intValue(), 1, 4096);
                opts.maxNodes = LensConfig.routeMaxNodes;
                if (o.get("avoid") instanceof Map) {
                    for (Object v : ((Map<?, ?>) o.get("avoid")).values()) {
                        if (v instanceof Map) {
                            Map<?, ?> c = (Map<?, ?>) v;
                            Object cx = c.get(1.0), cy = c.get(2.0), cz = c.get(3.0);
                            if (cx instanceof Number && cy instanceof Number && cz instanceof Number) {
                                opts.avoid.add(new net.minecraft.util.math.BlockPos(((Number) cx).intValue(), ((Number) cy).intValue(), ((Number) cz).intValue()).toLong());
                            }
                        }
                    }
                }
                return new Object[] { tekxit.turtlelens.route.Routes.request(computer, turtle, new net.minecraft.util.math.BlockPos(x, y, z), opts) };
            }
            case "lensRouteState":
                return new Object[] { tekxit.turtlelens.route.Routes.state(computer.getID()) };
            case "lensRouteDone":
                return new Object[] { tekxit.turtlelens.route.Routes.drop(computer.getID()) };
            case "lensStillToPass": {
                int other = ArgumentHelper.getInt(args, 0);
                BlockPos c = new BlockPos(ArgumentHelper.getInt(args, 1), ArgumentHelper.getInt(args, 2), ArgumentHelper.getInt(args, 3));
                return new Object[] { tekxit.turtlelens.route.Routes.stillToPass(other, c.toLong()) };
            }
            case "lensCannotYield": {
                int other = ArgumentHelper.getInt(args, 0);
                tekxit.turtlelens.route.Routes.cannotYield(computer.getID(), other);
                return new Object[] { true };
            }
            case "lensAnswered":
                tekxit.turtlelens.route.Routes.answered(computer.getID());
                return new Object[] { true };
            case "lensHistory": {
                Map<?, ?> line = ArgumentHelper.getTable(args, 0);
                Map<String, Object> m = new java.util.LinkedHashMap<>();
                for (Map.Entry<?, ?> e : line.entrySet()) m.put(String.valueOf(e.getKey()), e.getValue());
                m.put("computer", computer.getID());
                m.put("logged", System.currentTimeMillis());
                History.add(m);
                return new Object[] { true };
            }
            case "lensAside": {
                int id = computer.getID();
                return context.executeMainThreadTask(() -> new Object[] { tekxit.turtlelens.route.Routes.asideFor(id, turtle) });
            }
            case "lensBlocked": {
                EnumFacing d = dir(args, 0);
                int id = computer.getID();
                return context.executeMainThreadTask(() -> new Object[] { tekxit.turtlelens.route.Routes.blocked(id, turtle, d) });
            }
            default:
                throw new LuaException("Unknown method");
        }
    }

    /** "front" (default), "up" or "down", the same words as turtle.inspect / inspectUp / inspectDown. */
    private EnumFacing dir(Object[] args, int i) throws LuaException {
        String d = optString(args, i, "front");
        switch (d) {
            case "front": case "forward": return turtle.getDirection();
            case "up": case "top": return EnumFacing.UP;
            case "down": case "bottom": return EnumFacing.DOWN;
            default: throw new LuaException("Direction must be front, up or down, not " + d);
        }
    }

    private BlockPos target(EnumFacing d) {
        return turtle.getPosition().offset(d);
    }

    private static String channel(IComputerAccess computer) {
        return "turtle-" + computer.getID();
    }

    private static String by(IComputerAccess computer) {
        return "turtle " + computer.getID();
    }

    private void cooldown() throws LuaException {
        long now = System.currentTimeMillis();
        long wait = lastPicture + LensConfig.cooldownSeconds * 1000L - now;
        if (wait > 0) throw new LuaException("Lens is cooling down, try again in " + (wait / 1000 + 1) + " s");
        lastPicture = now;
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** 0 north, 1 east, 2 south, 3 west (the turtle programs' numbering). */
    static int facingNumber(EnumFacing f) {
        switch (f) {
            case EAST: return 1;
            case SOUTH: return 2;
            case WEST: return 3;
            default: return 0;
        }
    }

    private Map<String, Object> pose() {
        BlockPos p = turtle.getPosition();
        EnumFacing f = turtle.getDirection();
        Map<String, Object> out = new HashMap<>();
        out.put("x", p.getX());
        out.put("y", p.getY());
        out.put("z", p.getZ());
        out.put("f", facingNumber(f));
        out.put("facing", f.getName());
        out.put("dim", turtle.getWorld().provider.getDimension());
        out.put("fuel", turtle.getFuelLevel());
        return out;
    }

    private Map<String, Object> look(int range) {
        World world = turtle.getWorld();
        BlockPos start = turtle.getPosition();
        EnumFacing f = turtle.getDirection();
        for (int d = 1; d <= range; d++) {
            BlockPos p = start.offset(f, d);
            if (!world.isBlockLoaded(p)) {
                Map<String, Object> out = new HashMap<>();
                out.put("distance", d);
                out.put("name", "unloaded");
                return out;
            }
            IBlockState state = world.getBlockState(p);
            if (!world.isAirBlock(p)) {
                Map<String, Object> out = Scanner.describe(world, p, state);
                out.put("distance", d);
                return out;
            }
        }
        Map<String, Object> out = new HashMap<>();
        out.put("distance", range);
        out.put("name", "air");
        return out;
    }
}
