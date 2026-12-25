package tekxit.projectbench.sim;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Finds the blocks for a pipe on the plan: the shortest tidy way from one machine to another, around
 * every other machine. It stays a block away from other pipes and machines where it can, because
 * BuildCraft pipes join whatever they touch, and crosses another pipe only when there is no way past.
 *
 * Rectangles are {x0, y0, x1, y1} with the far corner exclusive, like {@link Plan#rect}.
 */
public final class PipeRouter {

    /** What a bend costs, in blocks: few bends beat a slightly shorter zigzag. */
    private static final float TURN = 0.9F;
    /** What going over another pipe's block costs. */
    private static final float CROSS = 4.0F;
    /** What each neighbouring pipe or machine costs. */
    private static final float BESIDE = 0.8F;
    /** What taking up one block of the pipe as it lies costs, so a moved machine keeps the way you drew. */
    private static final float CUT = 0.35F;
    /** How far a way round may leave the area between the two ends. */
    private static final int MARGIN = 10;
    private static final int MAX_CELLS = 160_000;

    /** East, south, west, north. */
    private static final int[] DX = {1, 0, -1, 0};
    private static final int[] DY = {0, 1, 0, -1};

    private PipeRouter() {
    }

    /** The part of the plan a search looks at. */
    private static final class Grid {
        final int x0;
        final int y0;
        final int w;
        final int h;
        final boolean[] solid;
        final float[] extra;

        Grid(int x0, int y0, int x1, int y1) {
            this.x0 = x0;
            this.y0 = y0;
            this.w = x1 - x0;
            this.h = y1 - y0;
            this.solid = new boolean[w * h];
            this.extra = new float[w * h];
        }

        int at(int x, int y) {
            return x < x0 || y < y0 || x >= x0 + w || y >= y0 + h ? -1 : (y - y0) * w + x - x0;
        }

        void add(int x, int y, float cost) {
            int i = at(x, y);
            if (i >= 0) {
                extra[i] = Math.min(CROSS + 2 * BESIDE, extra[i] + cost);
            }
        }
    }

    /** True when two rectangles share a side (corners don't count: pipes don't join diagonally). */
    public static boolean touching(int[] a, int[] b) {
        boolean overX = a[0] < b[2] && b[0] < a[2];
        boolean overY = a[1] < b[3] && b[1] < a[3];
        return overX && (a[3] == b[1] || b[3] == a[1]) || overY && (a[2] == b[0] || b[2] == a[0]);
    }

    /**
     * Blocks from a to b as x, y pairs; empty when the two touch, null when there is no way.
     *
     * @param skipLink the pipe being laid again, which doesn't get in its own way (-1 for none)
     */
    @Nullable
    public static int[] route(Plan plan, int[] a, int[] b, int skipLink) {
        if (touching(a, b)) {
            return new int[0];
        }
        int[] way = search(plan, a, b, null, null, skipLink, MARGIN);
        return way != null ? way : search(plan, a, b, null, null, skipLink, MARGIN * 5);
    }

    /**
     * Lays the end of a pipe again after the machine there moved, turned or changed size. Keeps the
     * blocks as they lie up to where the new way joins on, and takes up what's left over.
     *
     * @param far  the end that stayed
     * @param near the end that moved, where it is now
     * @param old  the pipe's blocks in order from far to near
     * @return the new blocks from far to near, or null when there is no way
     */
    @Nullable
    static int[] relay(Plan plan, int[] far, int[] near, int[] old, int skipLink) {
        if (touching(far, near)) {
            return new int[0];
        }
        // What the machine now sits on is no longer pipe, nor is anything behind it.
        int keep = 0;
        while (keep + 1 < old.length && !inside(near, old[keep], old[keep + 1])) {
            keep += 2;
        }
        int[] lies = Arrays.copyOf(old, keep);
        if (keep == 0) {
            return route(plan, far, near, skipLink);
        }
        int[] way = search(plan, near, far, lies, far, skipLink, MARGIN);
        return way != null ? way : search(plan, near, far, lies, far, skipLink, MARGIN * 5);
    }

    static boolean inside(int[] r, int x, int y) {
        return x >= r[0] && x < r[2] && y >= r[1] && y < r[3];
    }

    /**
     * Cheapest way from a to b. With lies (a pipe's blocks in order from "far"), the search goes out
     * from the moved end (a) and may join on at any of those blocks; the answer then runs from far to a.
     */
    @Nullable
    private static int[] search(Plan plan, int[] a, int[] b, @Nullable int[] lies, @Nullable int[] far, int skipLink, int margin) {
        int x0 = Math.min(a[0], b[0]);
        int y0 = Math.min(a[1], b[1]);
        int x1 = Math.max(a[2], b[2]);
        int y1 = Math.max(a[3], b[3]);
        if (lies != null) {
            for (int k = 0; k + 1 < lies.length; k += 2) {
                x0 = Math.min(x0, lies[k]);
                y0 = Math.min(y0, lies[k + 1]);
                x1 = Math.max(x1, lies[k] + 1);
                y1 = Math.max(y1, lies[k + 1] + 1);
            }
        }
        x0 = Math.max(-Plan.LIMIT, x0 - margin);
        y0 = Math.max(-Plan.LIMIT, y0 - margin);
        x1 = Math.min(Plan.LIMIT, x1 + margin);
        y1 = Math.min(Plan.LIMIT, y1 + margin);
        if (x1 <= x0 || y1 <= y0 || (long) (x1 - x0) * (y1 - y0) > MAX_CELLS) {
            return null;
        }
        Grid g = grid(plan, a, b, skipLink, x0, y0, x1, y1);
        int cells = g.w * g.h;
        // Which block of the pipe as it lies is on each cell (+1; 0 = none).
        int[] joint = null;
        if (lies != null) {
            joint = new int[cells];
            for (int k = 0; k + 1 < lies.length; k += 2) {
                int i = g.at(lies[k], lies[k + 1]);
                if (i >= 0 && !g.solid[i]) {
                    joint[i] = k / 2 + 1;
                }
            }
        }
        float[] cost = new float[cells * 4];
        Arrays.fill(cost, Float.MAX_VALUE);
        int[] from = new int[cells * 4];
        Arrays.fill(from, -1);
        // Entries: {state, finished}. A finished entry has its last bend and joining costs added.
        PriorityQueue<float[]> open = new PriorityQueue<>((p, q) -> Float.compare(p[0], q[0]));
        for (int d = 0; d < 4; d++) {
            int side = d == 0 || d == 2 ? a[3] - a[1] : a[2] - a[0];
            for (int s = 0; s < side; s++) {
                int x = d == 0 ? a[2] : d == 2 ? a[0] - 1 : a[0] + s;
                int y = d == 1 ? a[3] : d == 3 ? a[1] - 1 : a[1] + s;
                int i = g.at(x, y);
                if (i < 0 || g.solid[i]) {
                    continue;
                }
                float c = 1 + (joint != null && joint[i] > 0 ? 0 : g.extra[i]) + offCentre(s, side);
                if (c < cost[i * 4 + d]) {
                    cost[i * 4 + d] = c;
                    open.add(new float[]{c, i * 4 + d, 0});
                }
            }
        }
        int blocks = lies == null ? 0 : lies.length / 2;
        while (!open.isEmpty()) {
            float[] top = open.poll();
            int state = (int) top[1];
            int i = state >> 2;
            int d = state & 3;
            int x = g.x0 + i % g.w;
            int y = g.y0 + i / g.w;
            if (top[2] != 0) {
                return joint != null && joint[i] > 0 ? join(g, from, state, lies, joint[i] - 1) : walk(g, from, state, lies != null);
            }
            if (top[0] > cost[state] + 1e-4F) {
                continue;
            }
            if (joint != null && joint[i] > 0) {
                // On the pipe as it lies: join on here.
                int k = joint[i] - 1;
                int bx = k > 0 ? lies[k * 2 - 2] : x;
                int by = k > 0 ? lies[k * 2 - 1] : y;
                boolean straight = k > 0 ? bx - x == DX[d] && by - y == DY[d] : far != null && inside(far, x + DX[d], y + DY[d]);
                open.add(new float[]{top[0] + (straight ? 0 : TURN) + CUT * (blocks - 1 - k), state, 1});
                continue;
            }
            // Beside the other machine: done, with one more bend if the pipe has to turn into it.
            for (int e = 0; e < 4; e++) {
                if (inside(b, x + DX[e], y + DY[e])) {
                    int side = e == 0 || e == 2 ? b[3] - b[1] : b[2] - b[0];
                    int s = e == 0 || e == 2 ? y - b[1] : x - b[0];
                    open.add(new float[]{top[0] + (e == d ? 0 : TURN) + offCentre(s, side) + CUT * blocks, state, 1});
                }
            }
            for (int e = 0; e < 4; e++) {
                if (e == (d ^ 2)) {
                    continue; // never straight back
                }
                int j = g.at(x + DX[e], y + DY[e]);
                if (j < 0 || g.solid[j]) {
                    continue;
                }
                float c = top[0] + 1 + (joint != null && joint[j] > 0 ? 0 : g.extra[j]) + (e == d ? 0 : TURN);
                int next = j * 4 + e;
                if (c < cost[next] - 1e-5F) {
                    cost[next] = c;
                    from[next] = state;
                    open.add(new float[]{c, next, 0});
                }
            }
        }
        return null;
    }

    /** Pipes meet a big machine in the middle of its side when nothing speaks against it. */
    private static float offCentre(int s, int side) {
        return Math.abs(s - (side - 1) / 2.0F) * 0.12F;
    }

    private static Grid grid(Plan plan, int[] a, int[] b, int skipLink, int x0, int y0, int x1, int y1) {
        Grid g = new Grid(x0, y0, x1, y1);
        for (Plan.Link l : plan.links) {
            if (l.id == skipLink) {
                continue;
            }
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                int x = l.path[k];
                int y = l.path[k + 1];
                g.add(x, y, CROSS);
                for (int d = 0; d < 4; d++) {
                    g.add(x + DX[d], y + DY[d], BESIDE);
                }
            }
        }
        for (Plan.Node n : plan.nodes) {
            int[] r = Plan.rect(n);
            if (!Arrays.equals(r, a) && !Arrays.equals(r, b)) {
                for (int x = r[0]; x < r[2]; x++) {
                    g.add(x, r[1] - 1, BESIDE);
                    g.add(x, r[3], BESIDE);
                }
                for (int y = r[1]; y < r[3]; y++) {
                    g.add(r[0] - 1, y, BESIDE);
                    g.add(r[2], y, BESIDE);
                }
            }
            solid(g, r);
        }
        solid(g, a);
        solid(g, b);
        return g;
    }

    private static void solid(Grid g, int[] r) {
        for (int y = Math.max(r[1], g.y0); y < Math.min(r[3], g.y0 + g.h); y++) {
            for (int x = Math.max(r[0], g.x0); x < Math.min(r[2], g.x0 + g.w); x++) {
                g.solid[g.at(x, y)] = true;
            }
        }
    }

    /** The searched blocks in walking order, or turned round (the moved end was the start). */
    @Nullable
    private static int[] walk(Grid g, int[] from, int state, boolean turnRound) {
        int count = 0;
        for (int s = state; s >= 0; s = from[s]) {
            count++;
        }
        if (count > Plan.MAX_PATH) {
            return null;
        }
        int[] out = new int[count * 2];
        int k = turnRound ? 0 : count - 1;
        for (int s = state; s >= 0; s = from[s]) {
            int i = s >> 2;
            out[k * 2] = g.x0 + i % g.w;
            out[k * 2 + 1] = g.y0 + i / g.w;
            k += turnRound ? 1 : -1;
        }
        return out;
    }

    /** The pipe as it lies up to block k, then the new blocks to the moved end. */
    @Nullable
    private static int[] join(Grid g, int[] from, int state, int[] lies, int k) {
        int count = 0;
        for (int s = from[state]; s >= 0; s = from[s]) {
            count++;
        }
        if (k + 1 + count > Plan.MAX_PATH) {
            return null;
        }
        int[] out = Arrays.copyOf(lies, (k + 1 + count) * 2);
        int at = (k + 1) * 2;
        for (int s = from[state]; s >= 0; s = from[s]) {
            int i = s >> 2;
            out[at++] = g.x0 + i % g.w;
            out[at++] = g.y0 + i / g.w;
        }
        return out;
    }
}
