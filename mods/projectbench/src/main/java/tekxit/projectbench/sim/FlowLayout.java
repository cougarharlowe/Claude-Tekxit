package tekxit.projectbench.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The flow chart's layout, "in order" like the refinery page: machines in columns by how far down the
 * line they are (sources on the left), each column ordered to keep lines short. Only fluids and items
 * set the order; power and laser lines are drawn on top. Units are chart pixels before zoom.
 */
public final class FlowLayout {

    public static final float NW = 104;
    public static final float NH = 38;
    public static final float JW = 8;
    public static final float GAP = 56;
    public static final float VGAP = 16;

    public static final class Box {
        public final Plan.Node node;
        public final boolean junction;
        public int layer;
        public int row;
        public float x;
        public float y;
        public float w;
        public float h;

        Box(Plan.Node node, boolean junction) {
            this.node = node;
            this.junction = junction;
            this.w = junction ? JW : NW;
            this.h = junction ? JW : NH;
        }

        public float cy() {
            return y + h / 2;
        }
    }

    public final Map<Integer, Box> boxes = new LinkedHashMap<>();
    /** Route of each link as x, y pairs. */
    public final Map<Integer, float[]> routes = new HashMap<>();
    public float width;
    public float height;

    private FlowLayout() {
    }

    private static boolean material(Catalog c, String res) {
        Catalog.Resource r = c.resource(res);
        return r == null || "fluid".equals(r.kind) || "item".equals(r.kind);
    }

    public static FlowLayout of(Plan plan) {
        Catalog cat = Catalog.get();
        FlowLayout f = new FlowLayout();
        Map<Integer, List<Integer>> succ = new HashMap<>();
        Map<Integer, List<Integer>> pred = new HashMap<>();
        for (Plan.Node n : plan.nodes) {
            Catalog.Machine m = cat.machine(n.machine);
            f.boxes.put(n.id, new Box(n, m != null && m.isJunction()));
            succ.put(n.id, new ArrayList<>());
            pred.put(n.id, new ArrayList<>());
        }
        for (Plan.Link l : plan.links) {
            if (material(cat, l.resource) && succ.containsKey(l.from) && succ.containsKey(l.to)) {
                succ.get(l.from).add(l.to);
                pred.get(l.to).add(l.from);
            }
        }
        // Drop the links that close loops (found depth-first from the sources), then longest path.
        Set<Long> back = new HashSet<>();
        Map<Integer, Integer> state = new HashMap<>();
        List<Integer> order = new ArrayList<>();
        for (Plan.Node n : plan.nodes) {
            if (pred.get(n.id).isEmpty()) {
                order.add(n.id);
            }
        }
        for (Plan.Node n : plan.nodes) {
            if (!order.contains(n.id)) {
                order.add(n.id);
            }
        }
        for (int start : order) {
            dfs(start, succ, state, back);
        }
        Map<Integer, Integer> layer = new HashMap<>();
        for (Plan.Node n : plan.nodes) {
            layer.put(n.id, 0);
        }
        for (int pass = 0; pass < plan.nodes.size() + 1; pass++) {
            boolean changed = false;
            for (Plan.Link l : plan.links) {
                if (!succ.containsKey(l.from) || !succ.containsKey(l.to) || !material(cat, l.resource) || back.contains(key(l.from, l.to))) {
                    continue;
                }
                int want = layer.get(l.from) + 1;
                if (layer.get(l.to) < want) {
                    layer.put(l.to, want);
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }
        // Machines joined only by power (an engine with no fuel line): just before what they power.
        for (Plan.Node n : plan.nodes) {
            if (succ.get(n.id).isEmpty() && pred.get(n.id).isEmpty()) {
                int best = -1;
                for (Plan.Link l : plan.links) {
                    if (l.from == n.id && layer.containsKey(l.to)) {
                        best = Math.max(best, layer.get(l.to) - 1);
                    }
                }
                layer.put(n.id, Math.max(0, best));
            }
        }
        int layers = 0;
        for (Box b : f.boxes.values()) {
            b.layer = layer.get(b.node.id);
            layers = Math.max(layers, b.layer + 1);
        }
        List<List<Box>> cols = new ArrayList<>();
        for (int i = 0; i < layers; i++) {
            cols.add(new ArrayList<>());
        }
        for (Box b : f.boxes.values()) {
            cols.get(b.layer).add(b);
        }
        // Two sweeps: order each column by where its suppliers sit.
        Map<Integer, Float> pos = new HashMap<>();
        for (List<Box> col : cols) {
            for (int i = 0; i < col.size(); i++) {
                pos.put(col.get(i).node.id, (float) i);
            }
        }
        Map<Integer, List<Integer>> anyPred = new HashMap<>();
        for (Plan.Node n : plan.nodes) {
            anyPred.put(n.id, new ArrayList<>());
        }
        for (Plan.Link l : plan.links) {
            if (anyPred.containsKey(l.to) && anyPred.containsKey(l.from)) {
                anyPred.get(l.to).add(l.from);
            }
        }
        for (int sweep = 0; sweep < 3; sweep++) {
            for (int c = 1; c < cols.size(); c++) {
                List<Box> col = cols.get(c);
                Map<Integer, Float> bary = new HashMap<>();
                for (Box b : col) {
                    float sum = 0;
                    int count = 0;
                    for (int p : anyPred.get(b.node.id)) {
                        Box pb = f.boxes.get(p);
                        if (pb != null && pb.layer < c) {
                            sum += pos.get(p);
                            count++;
                        }
                    }
                    bary.put(b.node.id, count == 0 ? pos.get(b.node.id) : sum / count);
                }
                col.sort((a, b) -> Float.compare(bary.get(a.node.id), bary.get(b.node.id)));
                for (int i = 0; i < col.size(); i++) {
                    pos.put(col.get(i).node.id, (float) i);
                }
            }
        }
        float maxH = 0;
        for (int c = 0; c < cols.size(); c++) {
            float y = 0;
            for (Box b : cols.get(c)) {
                b.row = Math.round(pos.get(b.node.id));
                b.x = c * (NW + GAP) + (b.junction ? (NW - JW) / 2 : 0);
                b.y = y + (b.junction ? (NH - JW) / 2 : 0);
                y += NH + VGAP;
            }
            maxH = Math.max(maxH, y);
        }
        f.width = Math.max(NW, cols.size() * (NW + GAP) - GAP);
        f.height = Math.max(NH, maxH - VGAP);
        // Routes: out of the right side, into the left side; lines going back run under the chart.
        Map<Integer, Integer> intoCount = new HashMap<>();
        int backRow = 0;
        for (Plan.Link l : plan.links) {
            Box a = f.boxes.get(l.from);
            Box b = f.boxes.get(l.to);
            if (a == null || b == null) {
                continue;
            }
            int k = intoCount.merge(l.to, 1, Integer::sum) - 1;
            float ax = a.x + a.w;
            float ay = a.cy();
            float bx = b.x;
            float by = b.cy() + (b.junction ? 0 : Math.min(10, (k % 5 - 2) * 4));
            if (bx > ax + 8) {
                float mx = bx - GAP / 2 + (k % 5 - 2) * 3;
                if (b.junction || mx <= ax) {
                    mx = (ax + bx) / 2;
                }
                f.routes.put(l.id, new float[]{ax, ay, mx, ay, mx, by, bx, by});
            } else {
                float under = f.height + 12 + (backRow++ % 8) * 5;
                f.routes.put(l.id, new float[]{ax, ay, ax + 8, ay, ax + 8, under, bx - 8, under, bx - 8, by, bx, by});
            }
        }
        if (backRow > 0) {
            f.height += 12 + Math.min(8, backRow) * 5;
        }
        return f;
    }

    private static long key(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }

    private static void dfs(int start, Map<Integer, List<Integer>> succ, Map<Integer, Integer> state, Set<Long> back) {
        if (state.containsKey(start)) {
            return;
        }
        // Iterative depth-first search: 1 = on the stack, 2 = done.
        List<int[]> stack = new ArrayList<>();
        stack.add(new int[]{start, 0});
        state.put(start, 1);
        while (!stack.isEmpty()) {
            int[] top = stack.get(stack.size() - 1);
            List<Integer> next = succ.get(top[0]);
            if (top[1] < next.size()) {
                int v = next.get(top[1]++);
                Integer s = state.get(v);
                if (s == null) {
                    state.put(v, 1);
                    stack.add(new int[]{v, 0});
                } else if (s == 1) {
                    back.add(key(top[0], v));
                }
            } else {
                state.put(top[0], 2);
                stack.remove(stack.size() - 1);
            }
        }
    }

    /** The midpoint of the route's longest piece, for the flow / cap label. */
    public static float[] labelPoint(float[] p) {
        float best = -1;
        float[] m = {p.length > 1 ? p[0] : 0, p.length > 1 ? p[1] : 0};
        for (int i = 0; i + 3 < p.length; i += 2) {
            float len = Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
            if (len > best) {
                best = len;
                m = new float[]{(p[i] + p[i + 2]) / 2, (p[i + 1] + p[i + 3]) / 2};
            }
        }
        return m;
    }
}
