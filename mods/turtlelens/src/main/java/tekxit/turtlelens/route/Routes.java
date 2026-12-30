package tekxit.turtlelens.route;

import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.TurtleLens;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Server routes for turtles (lensRoute): a path through air in loaded chunks, planned on the real blocks.
 * <ul>
 * <li>Never loads a chunk: a cell in an unloaded chunk is a wall, and the answer says so if that was the cause.</li>
 * <li>Never digs: only air (and replaceable plants or snow, never liquids unless asked) is walkable.</li>
 * <li>Planning runs on the server tick in slices, with a node budget per tick shared by every turtle
 * (routeNodesPerTick), so twenty turtles asking at once queue up instead of stalling the server.</li>
 * <li>A planned path is reserved for that turtle. Other turtles plan around it. A lower computer id has right of
 * way: its plan may cross a higher id's reservation, and the higher one is told to plan again.</li>
 * <li>Cells behind the turtle are released as it moves (checked every second), and all of it is released when the
 * route is done, times out, the turtle is broken or unloaded, or the server restarts (reservations live in memory).</li>
 * </ul>
 */
public final class Routes {

    private Routes() {
    }

    private static final EnumFacing[] DIRS = { EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST, EnumFacing.UP, EnumFacing.DOWN };
    private static final char[] LETTER = { 'N', 'S', 'E', 'W', 'U', 'D' };

    /** cell -> who holds it. */
    private static final Map<Long, Hold> HOLDS = new HashMap<>();
    /** computer id -> its active route. */
    private static final Map<Integer, Route> ROUTES = new HashMap<>();
    private static final ArrayDeque<Job> QUEUE = new ArrayDeque<>();
    private static int nextJob = 1;
    private static long ticks;

    private static final class Hold {
        final int id;
        final long until;

        Hold(int id, long until) {
            this.id = id;
            this.until = until;
        }
    }

    static final class Route {
        final int id;
        final ITurtleAccess turtle;
        final World world;
        final List<Long> cells;
        int index;
        final long deadline;
        boolean replan;
        String why;

        Route(int id, ITurtleAccess turtle, List<Long> cells, long deadline) {
            this.id = id;
            this.turtle = turtle;
            this.world = turtle.getWorld();
            this.cells = cells;
            this.deadline = deadline;
        }
    }

    public static final class Options {
        public boolean liquids;
        public int maxNodes = 150000;
        public int maxLength = 1024;
        public boolean reserve = true;
        /** cells to treat as solid (a turtle that cannot move, a cell that refused us) */
        public java.util.Set<Long> avoid = new java.util.HashSet<>();
    }

    /** id of a turtle asked to move -> who asked and until when (ticks). */
    private static final Map<Integer, long[]> ASKED = new HashMap<>();

    private static final class Job {
        final int job;
        final int id;
        final IComputerAccess computer;
        final ITurtleAccess turtle;
        final World world;
        final long start, goal;
        final Options o;
        final PriorityQueue<long[]> open = new PriorityQueue<>((a, b) -> Long.compare(a[1], b[1]));
        final Map<Long, Integer> g = new HashMap<>();
        final Map<Long, Long> parent = new HashMap<>();
        final Map<Long, Byte> cell = new HashMap<>();
        int nodes;
        boolean hitUnloaded, hitReserved;
        int reservedBy = -1;
        final long made = System.nanoTime();
        long spentNanos;

        Job(int job, int id, IComputerAccess computer, ITurtleAccess turtle, BlockPos goal, Options o) {
            this.job = job;
            this.id = id;
            this.computer = computer;
            this.turtle = turtle;
            this.world = turtle.getWorld();
            this.start = turtle.getPosition().toLong();
            this.goal = goal.toLong();
            this.o = o;
            g.put(start, 0);
            open.add(new long[] { start, h(start) * 10L });
        }

        long h(long p) {
            BlockPos a = BlockPos.fromLong(p), b = BlockPos.fromLong(goal);
            return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ());
        }
    }

    /** Lua thread: queue a plan. The answer comes as the event lens_route(job, ok, result or reason). */
    public static synchronized int request(IComputerAccess computer, ITurtleAccess turtle, BlockPos goal, Options o) {
        int job = nextJob++;
        // a new request replaces the turtle's old route and its reservations
        drop(computer.getID());
        QUEUE.add(new Job(job, computer.getID(), computer, turtle, goal, o));
        return job;
    }

    /** Server tick. */
    public static synchronized void tick() {
        ticks++;
        int budget = LensConfig.routeNodesPerTick;
        long t0 = System.nanoTime();
        while (budget > 0 && !QUEUE.isEmpty()) {
            Job j = QUEUE.peek();
            long s = System.nanoTime();
            int used = step(j, budget);
            j.spentNanos += System.nanoTime() - s;
            budget -= Math.max(1, used);
            if (j.open == null || finished.contains(j.job)) {
                QUEUE.poll();
                finished.remove(j.job);
            }
            if (System.nanoTime() - t0 > LensConfig.routeMillisPerTick * 1_000_000L) break;
        }
        if (ticks % 20 == 0) follow();
    }

    private static final java.util.Set<Integer> finished = new java.util.HashSet<>();

    /** Runs up to `budget` nodes of a job. Returns the nodes used. */
    private static int step(Job j, int budget) {
        int used = 0;
        BlockPos goalPos = BlockPos.fromLong(j.goal);
        if (j.nodes == 0) {
            String bad = goalProblem(j, goalPos);
            if (bad != null) {
                answer(j, false, bad);
                return 1;
            }
        }
        while (used < budget) {
            long[] top = j.open.poll();
            if (top == null) {
                answer(j, false, noRouteReason(j));
                return used + 1;
            }
            long p = top[0];
            if (p == j.goal) {
                found(j);
                return used + 1;
            }
            used++;
            j.nodes++;
            if (j.nodes > j.o.maxNodes) {
                answer(j, false, "no route found within " + j.o.maxNodes + " steps of searching" + hint(j));
                return used;
            }
            int gp = j.g.get(p);
            if (gp >= j.o.maxLength) continue;
            BlockPos bp = BlockPos.fromLong(p);
            Long par = j.parent.get(p);
            int fromDir = par == null ? -1 : dirBetween(BlockPos.fromLong(par), bp);
            for (int d = 0; d < 6; d++) {
                BlockPos np = bp.offset(DIRS[d]);
                long n = np.toLong();
                if (!walkable(j, np, n)) continue;
                // ten per step, plus two for a turn: straight runs are cheaper for a turtle;
                // a cell with a turtle in it costs more (it may move, or it may be parked)
                int cost = gp + 10 + (fromDir >= 0 && fromDir != d && d < 4 && fromDir < 4 ? 2 : 0)
                    + (cellKind(j, np) == 4 ? 60 : 0) + (heldByLower(j, n) ? 40 : 0);
                Integer old = j.g.get(n);
                if (old != null && old <= cost) continue;
                j.g.put(n, cost);
                j.parent.put(n, p);
                j.open.add(new long[] { n, cost + j.h(n) * 10L });
            }
        }
        return used;
    }

    private static int dirBetween(BlockPos a, BlockPos b) {
        for (int d = 0; d < 6; d++) if (a.offset(DIRS[d]).equals(b)) return d;
        return -1;
    }

    @Nullable
    private static String goalProblem(Job j, BlockPos goal) {
        if (goal.getY() < 1 || goal.getY() > 254) return "the target is outside the world";
        if (j.start == j.goal) return null;
        if (!j.world.isBlockLoaded(goal)) return "the target " + str(goal) + " is in a chunk that is not loaded";
        Byte c = cellKind(j, goal);
        if (c == 1) return "the target " + str(goal) + " is " + j.world.getBlockState(goal).getBlock().getRegistryName() + ", not air";
        if (c == 4) { // a turtle on the target: fine if it can move (it leaves or is asked aside on arrival), refused if it has no fuel
            TileEntity te = j.world.getTileEntity(goal);
            ITurtleAccess them = te instanceof TileTurtle ? ((TileTurtle) te).getAccess() : null;
            if (them != null && them.isFuelNeeded() && them.getFuelLevel() <= 0)
                return "the target " + str(goal) + " has turtle " + ((TileTurtle) te).getComputerID() + " in it, with no fuel";
        }
        if (c == 3) return "the target " + str(goal) + " is a liquid (pass liquids = true to allow it)";
        return null;
    }

    private static String str(BlockPos p) {
        return p.getX() + "," + p.getY() + "," + p.getZ();
    }

    private static String hint(Job j) {
        StringBuilder b = new StringBuilder();
        if (j.hitUnloaded) b.append("; part of the way is in chunks that are not loaded");
        if (j.hitReserved) b.append("; part of the way is reserved by turtle ").append(j.reservedBy).append(", try again soon");
        return b.toString();
    }

    private static String noRouteReason(Job j) {
        return "no air route to " + str(BlockPos.fromLong(j.goal)) + " (travel never digs)" + hint(j);
    }

    /** 0 walkable, 1 solid, 2 unloaded, 3 liquid. Cached per job. */
    private static byte cellKind(Job j, BlockPos p) {
        long k = p.toLong();
        Byte c = j.cell.get(k);
        if (c != null) return c;
        byte r;
        if (p.getY() < 1 || p.getY() > 254) r = 1;
        else if (!j.world.isBlockLoaded(p)) r = 2;
        else {
            IBlockState st = j.world.getBlockState(p);
            Block b = st.getBlock();
            TileEntity te = b.hasTileEntity(st) ? j.world.getTileEntity(p) : null;
            if (te instanceof TileTurtle) r = 4;
            else if (st.getMaterial().isLiquid()) r = 3;
            else if (b.isAir(st, j.world, p)) r = 0;
            else if (b.isReplaceable(j.world, p) && !st.getMaterial().blocksMovement()) r = 0;
            else r = 1;
        }
        j.cell.put(k, r);
        return r;
    }

    private static boolean heldByLower(Job j, long k) {
        Hold h = HOLDS.get(k);
        return h != null && h.id < j.id && h.until > ticks;
    }

    private static boolean walkable(Job j, BlockPos p, long k) {
        if (k == j.goal) {
            byte c = cellKind(j, p);
            return c == 0 || c == 4 || (c == 3 && j.o.liquids); // 4: a movable turtle (goalProblem refused one with no fuel)
        }
        byte c = cellKind(j, p);
        if (c == 2) {
            j.hitUnloaded = true;
            return false;
        }
        if (c == 1) return false;
        if (c == 3 && !j.o.liquids) return false;
        if (j.o.avoid.contains(k)) return false;
        Hold h = HOLDS.get(k);
        if (h != null && h.id != j.id && h.until > ticks) {
            // right of way: a lower computer id may cross a higher id's reservation
            // a lower id's reserved cell is not refused (waiting on whole-route holds locked up full tunnels): it costs
            // more, and if we meet there the higher number gives way as usual
            if (h.id < j.id) {
                j.hitReserved = true;
                j.reservedBy = h.id;
            }
        }
        return true;
    }

    private static void found(Job j) {
        List<Long> path = new ArrayList<>();
        long p = j.goal;
        while (p != j.start) {
            path.add(0, p);
            Long par = j.parent.get(p);
            if (par == null) break;
            p = par;
        }
        StringBuilder moves = new StringBuilder();
        BlockPos prev = BlockPos.fromLong(j.start);
        char last = 0;
        int run = 0;
        for (long c : path) {
            BlockPos bp = BlockPos.fromLong(c);
            char m = LETTER[dirBetween(prev, bp)];
            if (m == last) run++;
            else {
                if (last != 0) moves.append(last).append(run > 1 ? String.valueOf(run) : "");
                last = m;
                run = 1;
            }
            prev = bp;
        }
        if (last != 0) moves.append(last).append(run > 1 ? String.valueOf(run) : "");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("moves", moves.toString());
        out.put("length", path.size());
        out.put("fuel", path.size());
        out.put("searched", j.nodes);
        out.put("ms", Math.round(j.spentNanos / 100_000.0) / 10.0);
        List<Integer> bumped = new ArrayList<>();
        if (j.o.reserve && !path.isEmpty()) {
            long deadline = ticks + path.size() * 16L + 20L * 120;
            Route r = new Route(j.id, j.turtle, path, deadline);
            for (int i = 0; i < path.size(); i++) {
                long c = path.get(i);
                Hold h = HOLDS.get(c);
                if (h != null && h.id != j.id && h.until > ticks) {
                    Route other = ROUTES.get(h.id);
                    if (other != null && !other.replan) {
                        other.replan = true;
                        other.why = "turtle " + j.id + " has right of way through " + str(BlockPos.fromLong(c));
                        bumped.add(h.id);
                    }
                }
                HOLDS.put(c, new Hold(j.id, ticks + i * 16L + 20L * 120));
            }
            ROUTES.put(j.id, r);
        }
        if (!bumped.isEmpty()) out.put("bumped", bumped);
        int ahead = 0;
        for (Route other : ROUTES.values()) {
            if (other.id == j.id) continue;
            java.util.Set<Long> rest = new java.util.HashSet<>(other.cells.subList(Math.min(other.index, other.cells.size()), other.cells.size()));
            for (int i = 0; i < Math.min(12, path.size()); i++) if (rest.contains(path.get(i))) { ahead++; break; }
        }
        // spaced departures: two seconds for each turtle still to pass through the first cells of my way
        if (ahead > 0) out.put("startIn", 2 * ahead);
        answer(j, true, out);
    }

    private static void answer(Job j, boolean ok, Object result) {
        finished.add(j.job);
        try {
            j.computer.queueEvent("lens_route", new Object[] { j.job, ok, result });
        } catch (RuntimeException e) {
            // the computer was turned off or detached; nothing to tell
        }
    }

    /** Every second: release cells the turtles have passed, and routes whose turtle is gone or late. */
    private static void follow() {
        Iterator<Map.Entry<Integer, Route>> it = ROUTES.entrySet().iterator();
        while (it.hasNext()) {
            Route r = it.next().getValue();
            boolean gone;
            BlockPos at;
            try {
                at = r.turtle.getPosition();
                TileEntity te = r.world.isBlockLoaded(at) ? r.world.getTileEntity(at) : null;
                gone = !(te instanceof TileTurtle) || ((TileTurtle) te).getAccess() != r.turtle;
            } catch (RuntimeException e) {
                gone = true;
                at = null;
            }
            if (gone || ticks > r.deadline) {
                release(r, r.cells.size());
                it.remove();
                continue;
            }
            long here = at.toLong();
            for (int i = r.index; i < Math.min(r.cells.size(), r.index + 64); i++) {
                if (r.cells.get(i) == here) {
                    release(r, i);
                    r.index = i;
                    break;
                }
            }
        }
        HOLDS.values().removeIf(h -> h.until <= ticks);
    }

    private static void release(Route r, int upTo) {
        for (int i = 0; i < upTo && i < r.cells.size(); i++) {
            long c = r.cells.get(i);
            Hold h = HOLDS.get(c);
            if (h != null && h.id == r.id) HOLDS.remove(c);
        }
    }

    /** lensRouteDone(): the walk is over (arrived or gave up); everything is released. */
    /** The turtle moved aside (or gave up trying): forget that it was asked. */
    /** id of a turtle that cannot give way -> { the turtle it cannot give way to, until (ticks) }: that one gives way instead. */
    private static final Map<Integer, long[]> NOYIELD = new HashMap<>();

    /** "ahead" while turtle `other` still has `cell` ahead on its route (or is planning), "past" once it is on a route
     *  without it or standing on it, "none" when it has no route (stopped, waiting or finished somewhere else). */
    public static synchronized String stillToPass(int other, long cell) {
        for (Job j : QUEUE) if (j.id == other) return "ahead";
        Route r = ROUTES.get(other);
        if (r == null) return "none";
        if (r.turtle.getPosition().toLong() == cell) return "past";
        for (int i = r.index; i < r.cells.size(); i++) if (r.cells.get(i) == cell) return "ahead";
        return "past";
    }

    public static synchronized void cannotYield(int id, int other) {
        NOYIELD.put(id, new long[] { other, ticks + 20 * 60 });
    }

    private static boolean saidCannotYield(int id, int other) {
        long[] v = NOYIELD.get(id);
        return v != null && v[0] == other && v[1] > ticks;
    }

    public static synchronized void answered(int id) {
        ASKED.remove(id);
    }

    public static synchronized boolean drop(int id) {
        Route r = ROUTES.remove(id);
        if (r != null) release(r, r.cells.size());
        HOLDS.values().removeIf(h -> h.id == id);
        return r != null;
    }

    /** lensRouteState(): whether the turtle should plan again, and why. */
    public static synchronized Map<String, Object> state(int id) {
        Map<String, Object> out = new LinkedHashMap<>();
        Route r = ROUTES.get(id);
        out.put("active", r != null);
        if (r != null) {
            out.put("index", r.index);
            out.put("length", r.cells.size());
            out.put("replan", r.replan);
            if (r.why != null) out.put("why", r.why);
        }
        int queued = 0;
        for (Job j : QUEUE) if (j.id == id) queued++;
        if (queued > 0) out.put("queued", queued);
        return out;
    }

    /**
     * lensBlocked(dir): who stands in the way, and what to do. A lower id waits for a higher one to step aside;
     * a higher id steps aside (the answer names a free direction: left, right, up or down) and plans again.
     */
    public static synchronized Map<String, Object> blocked(int myId, ITurtleAccess me, EnumFacing towards) {
        Map<String, Object> out = new LinkedHashMap<>();
        World w = me.getWorld();
        BlockPos at = me.getPosition().offset(towards);
        if (!w.isBlockLoaded(at)) {
            out.put("what", "unloaded");
            return out;
        }
        TileEntity te = w.getTileEntity(at);
        if (!(te instanceof TileTurtle)) {
            out.put("what", String.valueOf(w.getBlockState(at).getBlock().getRegistryName()));
            out.put("turtle", false);
            return out;
        }
        int other = ((TileTurtle) te).getComputerID();
        String label = ((TileTurtle) te).getLabel();
        out.put("turtle", true);
        out.put("id", other);
        if (label != null) out.put("name", label);
        ITurtleAccess them = ((TileTurtle) te).getAccess();
        Route theirs = ROUTES.get(other);
        boolean parked = theirs == null;
        boolean noFuel = them != null && them.isFuelNeeded() && them.getFuelLevel() <= 0;
        out.put("parked", parked);
        if (noFuel) out.put("cannotMove", "turtle " + other + " has no fuel");
        // a parked, waiting or finished turtle always moves aside when asked; between two moving ones, the higher number yields
        boolean iYield = !parked && myId > other;
        // the one that should give way said it cannot (a dead end on my goal, say): then I give way, and it does not
        if (!parked && saidCannotYield(other, myId)) iYield = true;
        if (saidCannotYield(myId, other)) iYield = false;
        out.put("yield", iYield);
        Route mine = ROUTES.get(myId);
        if (theirs != null && !theirs.cells.isEmpty()) {
            out.put("myCellIsTheirGoal", theirs.cells.get(theirs.cells.size() - 1) == me.getPosition().toLong());
            BlockPos tg = BlockPos.fromLong(theirs.cells.get(theirs.cells.size() - 1));
            Map<String, Object> g = new HashMap<>();
            g.put("x", tg.getX()); g.put("y", tg.getY()); g.put("z", tg.getZ());
            out.put("theirGoal", g);
        }
        if (iYield) {
            String aside = aside(w, me.getPosition(), me.getDirection(), theirs);
            if (aside != null) out.put("aside", aside);
            else out.put("why", "no free cell to step aside into");
        } else {
            ASKED.put(other, new long[] { myId, ticks + 100 });
            if (theirs != null && !theirs.replan) {
                theirs.replan = true;
                theirs.why = "turtle " + myId + " is waiting for you to step aside at " + str(me.getPosition());
            }
            if (mine != null && mine.cells.size() > 0) out.put("myGoal", str(BlockPos.fromLong(mine.cells.get(mine.cells.size() - 1))));
        }
        return out;
    }

    /**
     * lensAside(): whether this turtle stands on a cell reserved by a lower id (it is in the way), and a free
     * direction to step into that nobody has reserved.
     */
    public static synchronized Map<String, Object> asideFor(int id, ITurtleAccess me) {
        Map<String, Object> out = new LinkedHashMap<>();
        BlockPos p = me.getPosition();
        Hold h = HOLDS.get(p.toLong());
        boolean inWay = false;
        for (int d = -1; d < 6; d++) {
            BlockPos c = d < 0 ? p : p.offset(DIRS[d]);
            Hold x = HOLDS.get(c.toLong());
            if (x != null && x.id < id && x.until > ticks && (d < 0 || c.equals(p))) inWay = true;
        }
        if (h != null && h.id < id && h.until > ticks) {
            out.put("inTheWayOf", h.id);
        }
        out.put("inTheWay", inWay);
        long[] asked = ASKED.get(id);
        if (asked != null && asked[1] > ticks) {
            out.put("asked", (int) asked[0]);
            inWay = true;
            out.put("inTheWay", true);
        }
        // off every other turtle's way: a step back along a one-wide tunnel is no way aside
        java.util.Set<Long> ways = new java.util.HashSet<>();
        for (Route r : ROUTES.values()) {
            if (r.id == id) continue;
            for (int i = r.index; i < r.cells.size(); i++) ways.add(r.cells.get(i));
        }
        String a = aside(me.getWorld(), p, me.getDirection(), ways, true);
        if (a != null) out.put("aside", a);
        return out;
    }

    /** A free cell next to `p`, not on the other turtle's path: left, right, up, down, then back. */
    @Nullable
    private static String aside(World w, BlockPos p, EnumFacing facing, @Nullable Route theirs) {
        java.util.Set<Long> path = new java.util.HashSet<>();
        if (theirs != null) for (int i = theirs.index; i < theirs.cells.size(); i++) path.add(theirs.cells.get(i));
        // giving way on the move: only a side cell counts (back or forward is along the way; backing out is the
        // turtle's own job, along its trail)
        return aside(w, p, facing, path, false);
    }

    @Nullable
    private static String aside(World w, BlockPos p, EnumFacing facing, java.util.Set<Long> path, boolean along) {
        Object[][] tries = { { "left", facing.rotateYCCW() }, { "right", facing.rotateY() }, { "up", EnumFacing.UP },
            { "down", EnumFacing.DOWN }, { "back", facing.getOpposite() }, { "forward", facing } };
        for (Object[] t : tries) {
            if (!along && ("back".equals(t[0]) || "forward".equals(t[0]))) continue;
            BlockPos c = p.offset((EnumFacing) t[1]);
            if (!w.isBlockLoaded(c) || path.contains(c.toLong())) continue;
            IBlockState st = w.getBlockState(c);
            if (st.getMaterial().isLiquid()) continue;
            if (!st.getBlock().isAir(st, w, c)) continue;
            Hold h = HOLDS.get(c.toLong());
            if (h != null && h.until > ticks) continue;
            return (String) t[0];
        }
        return null;
    }

    public static synchronized void clear() {
        HOLDS.clear();
        ROUTES.clear();
        ASKED.clear();
        NOYIELD.clear();
        QUEUE.clear();
        finished.clear();
    }

    public static synchronized String status() {
        return ROUTES.size() + " routes, " + HOLDS.size() + " reserved cells, " + QUEUE.size() + " plans waiting";
    }

    static {
        TurtleLens.LOGGER.debug("Turtle Lens routes ready");
    }
}
