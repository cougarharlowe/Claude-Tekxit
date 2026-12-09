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

    public static final float NW = 112;
    public static final float NH = 40;
    public static final float JW = 7;
    public static final float GAP = 92;
    public static final float VGAP = 26;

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
                // A pipe joint sits in the gap after what feeds it, not in a column of its own.
                int want = layer.get(l.from) + (f.boxes.get(l.to).junction ? 0 : 1);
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
            if (!b.junction) {
                cols.get(b.layer).add(b);
            }
        }
        // Machines that feed each machine, looking through pipe joints.
        Map<Integer, List<Integer>> anyPred = new HashMap<>();
        Map<Integer, List<Integer>> anyNext = new HashMap<>();
        for (Plan.Node n : plan.nodes) {
            anyPred.put(n.id, new ArrayList<>());
            anyNext.put(n.id, new ArrayList<>());
        }
        for (Plan.Link l : plan.links) {
            if (anyPred.containsKey(l.to) && anyPred.containsKey(l.from)) {
                anyPred.get(l.to).add(l.from);
                anyNext.get(l.from).add(l.to);
            }
        }
        Map<Integer, List<Integer>> feeders = new HashMap<>();
        for (Box b : f.boxes.values()) {
            List<Integer> out = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            List<Integer> todo = new ArrayList<>(anyPred.get(b.node.id));
            while (!todo.isEmpty()) {
                int p = todo.remove(todo.size() - 1);
                if (!seen.add(p)) {
                    continue;
                }
                Box pb = f.boxes.get(p);
                if (pb == null) {
                    continue;
                }
                if (pb.junction) {
                    todo.addAll(anyPred.get(p));
                } else {
                    out.add(p);
                }
            }
            feeders.put(b.node.id, out);
        }
        // Order each column by where its suppliers sit (a few sweeps).
        Map<Integer, Float> pos = new HashMap<>();
        for (List<Box> col : cols) {
            for (int i = 0; i < col.size(); i++) {
                pos.put(col.get(i).node.id, (float) i);
            }
        }
        for (int sweep = 0; sweep < 4; sweep++) {
            for (int c = 1; c < cols.size(); c++) {
                List<Box> col = cols.get(c);
                Map<Integer, Float> bary = new HashMap<>();
                for (Box b : col) {
                    float sum = 0;
                    int count = 0;
                    for (int p : feeders.get(b.node.id)) {
                        Box pb = f.boxes.get(p);
                        if (pb != null && pb.layer < c && pos.containsKey(p)) {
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
        // Columns are centred on the tallest one, so lines between them stay short.
        int tallest = 0;
        for (List<Box> col : cols) {
            tallest = Math.max(tallest, col.size());
        }
        float fullH = tallest * (NH + VGAP) - VGAP;
        for (int c = 0; c < cols.size(); c++) {
            List<Box> col = cols.get(c);
            float colH = col.size() * (NH + VGAP) - VGAP;
            float y = (fullH - colH) / 2;
            for (Box b : col) {
                b.row = Math.round(pos.get(b.node.id));
                b.x = c * (NW + GAP);
                b.y = y;
                y += NH + VGAP;
            }
        }
        // Pipe joints: in the gap after their column, level with what they join.
        Map<Integer, Integer> depth = new HashMap<>();
        for (Box b : f.boxes.values()) {
            if (b.junction) {
                int d = 0;
                for (int p : anyPred.get(b.node.id)) {
                    Box pb = f.boxes.get(p);
                    if (pb != null && pb.junction && pb.layer == b.layer) {
                        d = 1;
                    }
                }
                depth.put(b.node.id, d);
                b.x = b.layer * (NW + GAP) + NW + GAP * (d == 0 ? 0.3F : 0.55F) - JW / 2;
                b.y = fullH / 2;
            }
        }
        for (int pass = 0; pass < 6; pass++) {
            for (Box b : f.boxes.values()) {
                if (!b.junction) {
                    continue;
                }
                float sum = 0;
                int count = 0;
                for (int o : anyPred.get(b.node.id)) {
                    Box ob = f.boxes.get(o);
                    if (ob != null) {
                        sum += ob.cy();
                        count++;
                    }
                }
                for (int o : anyNext.get(b.node.id)) {
                    Box ob = f.boxes.get(o);
                    if (ob != null) {
                        sum += ob.cy();
                        count++;
                    }
                }
                if (count > 0) {
                    b.y = sum / count - JW / 2;
                }
            }
        }
        f.width = Math.max(NW, cols.size() * (NW + GAP) - GAP);
        f.height = Math.max(NH, fullH);
        // Routes: out of the right side, into the left side; lines going back run under the chart.
        Map<Integer, Integer> intoCount = new HashMap<>();
        Map<Integer, Integer> gapCount = new HashMap<>();
        int backRow = 0;
        for (Plan.Link l : plan.links) {
            Box a = f.boxes.get(l.from);
            Box b = f.boxes.get(l.to);
            if (a == null || b == null) {
                continue;
            }
            int k = intoCount.merge(l.to, 1, Integer::sum) - 1;
            float ax = a.junction ? a.x + a.w / 2 : a.x + a.w;
            float ay = a.cy();
            float bx = b.junction ? b.x + b.w / 2 : b.x;
            float by = b.cy() + (b.junction ? 0 : Math.max(-12, Math.min(12, (k % 5 - 2) * 5)));
            if (bx > ax + 2) {
                if (Math.abs(ay - by) < 0.5F) {
                    f.routes.put(l.id, new float[]{ax, ay, bx, by});
                } else if (b.junction) {
                    f.routes.put(l.id, new float[]{ax, ay, bx, ay, bx, by});
                } else if (a.junction) {
                    f.routes.put(l.id, new float[]{ax, ay, ax, by, bx, by});
                } else {
                    // Spread the vertical runs that share a gap so they don't sit on each other.
                    int g = gapCount.merge(a.layer, 1, Integer::sum) - 1;
                    float mx = ax + GAP * 0.78F - (g % 6) * 5;
                    f.routes.put(l.id, new float[]{ax, ay, mx, ay, mx, by, bx, by});
                }
            } else {
                float under = f.height + 14 + (backRow++ % 8) * 6;
                f.routes.put(l.id, new float[]{ax, ay, ax + 8, ay, ax + 8, under, bx - 8, under, bx - 8, by, bx, by});
            }
        }
        if (backRow > 0) {
            f.height += 14 + Math.min(8, backRow) * 6;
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
