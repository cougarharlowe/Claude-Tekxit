package tekxit.projectbench.sim;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The flow chart's layout, "in order" like the refinery page: machines in columns by how far down the
 * line they are, each column ordered so that few lines cross. A line that has to pass a column gets a
 * lane of its own between the machines there, and the gap between two columns is as wide as the
 * up-and-down pieces in it need, so no line runs through a machine or on top of another line. Lines
 * out of the same pipe joint share a lane until they part. Only fluids and items set the order; power
 * and laser lines are fitted in. Units are chart pixels before zoom.
 */
public final class FlowLayout {

    public static final float NW = 108;
    public static final float NH = 40;
    public static final float JW = 7;

    /** Between two machines in a column. */
    private static final float BOX_GAP = 26;
    /** Between a passing line and what's above or below it. */
    private static final float LINE_GAP = 13;
    /** Between two lines on the same side of a machine. */
    private static final float PORT_GAP = 8;
    /** Between two up-and-down pieces. */
    private static final float TRACK = 9;
    /** From a machine to the first up-and-down piece. */
    private static final float STUB = 12;
    /** Room for a flow number on a level piece. */
    private static final float ROOM = 42;
    /** Between parts of the plan that aren't joined. */
    private static final float PART_GAP = 40;

    public static final class Box {
        public final Plan.Node node;
        public final boolean junction;
        /** Column of a machine; a pipe joint sits in the gap after this column. */
        public int layer;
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
    public final Map<Integer, float[]> routes = new LinkedHashMap<>();
    /** Links joined through pipe joints carry the same number here. */
    public final Map<Integer, Integer> nets = new HashMap<>();
    /** Where lines part away from a pipe joint: x, y and the link whose colour the dot takes. */
    public final List<float[]> dots = new ArrayList<>();
    public float width;
    public float height;

    private FlowLayout() {
    }

    // ------------------------------------------------------------------ parts of the chart

    /** Something in a column: a machine, or a line passing by. */
    private static final class Item {
        @Nullable
        final Box box;
        final float half;
        /** Where it starts out in the column: the machine's (or line's) place on the map. */
        final float mapX;
        final float mapY;
        /** Middle. */
        float y;
        final List<Port> left = new ArrayList<>();
        final List<Port> right = new ArrayList<>();

        Item(@Nullable Box box, float mapX, float mapY) {
            this.box = box;
            this.half = box == null ? 0 : box.h / 2;
            this.mapX = mapX;
            this.mapY = mapY;
        }
    }

    /** Where a line meets a machine or a lane. */
    private static final class Port {
        final Item item;
        final int link;
        Wire wire;
        /** From the item's middle. */
        float off;

        Port(Item item, int link) {
            this.item = item;
            this.link = link;
        }

        float y() {
            return item.y + off;
        }

        /** Joins a wire, on its side toward the column after the gap or the one before. */
        void join(Wire w, boolean after) {
            wire = w;
            (after ? w.root().right : w.root().left).add(this);
        }
    }

    /** Lines that are one inside a gap: an up-and-down piece and what it joins on both sides. */
    private static final class Wire {
        final int gap;
        /** On the column before the gap, and on the one after it. */
        final List<Port> left = new ArrayList<>();
        final List<Port> right = new ArrayList<>();
        final List<Box> joints = new ArrayList<>();
        /** Set when this one was merged into another. */
        @Nullable
        Wire into;
        float lo;
        float hi;
        float x;

        Wire(int gap) {
            this.gap = gap;
        }

        Wire root() {
            Wire w = this;
            while (w.into != null) {
                w = w.into;
            }
            return w;
        }

        void range() {
            lo = Float.MAX_VALUE;
            hi = -Float.MAX_VALUE;
            for (Port p : left) {
                lo = Math.min(lo, p.y());
                hi = Math.max(hi, p.y());
            }
            for (Port p : right) {
                lo = Math.min(lo, p.y());
                hi = Math.max(hi, p.y());
            }
            if (lo > hi) {
                lo = 0;
                hi = 0;
            }
        }

        boolean bent() {
            return hi - lo > 0.5F;
        }

        /** Straight across the gap, so everything else on both sides keeps clear of it anyway. */
        boolean straight() {
            return !bent() && !left.isEmpty() && !right.isEmpty();
        }

        /** What's across the gap; with nothing there (two machines in one column), what's on this side. */
        List<Port> across(boolean before) {
            List<Port> far = before ? left : right;
            return !far.isEmpty() ? far : before ? right : left;
        }

        /** How long and how crooked it is. */
        float cost() {
            float[] ys = new float[left.size() + right.size()];
            int n = 0;
            for (Port p : left) {
                ys[n++] = p.y();
            }
            for (Port p : right) {
                ys[n++] = p.y();
            }
            if (n < 2) {
                return 0;
            }
            Arrays.sort(ys);
            float c = ys[n - 1] - ys[0];
            for (int i = 1; i < n; i++) {
                if (ys[i] - ys[i - 1] > 0.5F) {
                    c += 14;
                }
            }
            return c;
        }
    }

    /** The way of one link: from a machine or joint, over its lanes, to a machine or joint. */
    private static final class Way {
        final Plan.Link link;
        final Box a;
        final Box b;
        @Nullable
        Port start;
        @Nullable
        Port end;
        final List<Item> lanes = new ArrayList<>();
        final List<Wire> wires = new ArrayList<>();
        boolean fromLeft;

        Way(Plan.Link link, Box a, Box b) {
            this.link = link;
            this.a = a;
            this.b = b;
        }
    }

    // ------------------------------------------------------------------ whole plan

    public static FlowLayout of(Plan plan) {
        Catalog cat = Catalog.get();
        FlowLayout f = new FlowLayout();
        Map<Integer, Integer> root = new HashMap<>();
        for (Plan.Node n : plan.nodes) {
            Catalog.Machine m = cat.machine(n.machine);
            f.boxes.put(n.id, new Box(n, m != null && m.isJunction()));
            root.put(n.id, n.id);
        }
        List<Plan.Link> links = new ArrayList<>();
        for (Plan.Link l : plan.links) {
            if (l.from != l.to && f.boxes.containsKey(l.from) && f.boxes.containsKey(l.to)) {
                links.add(l);
                root.put(find(root, l.from), find(root, l.to));
            }
        }
        layers(cat, f.boxes, links);
        // Parts that aren't joined go under each other, the biggest first; single machines last.
        Map<Integer, List<Box>> parts = new LinkedHashMap<>();
        for (Box b : f.boxes.values()) {
            parts.computeIfAbsent(find(root, b.node.id), k -> new ArrayList<>()).add(b);
        }
        List<List<Box>> big = new ArrayList<>();
        List<Box> alone = new ArrayList<>();
        for (List<Box> part : parts.values()) {
            if (part.size() == 1) {
                alone.addAll(part);
            } else {
                big.add(part);
            }
        }
        big.sort((p, q) -> Integer.compare(q.size(), p.size()));
        float y = 0;
        for (List<Box> part : big) {
            Set<Integer> ids = new HashSet<>();
            for (Box b : part) {
                ids.add(b.node.id);
            }
            List<Plan.Link> own = new ArrayList<>();
            for (Plan.Link l : links) {
                if (ids.contains(l.from)) {
                    own.add(l);
                }
            }
            y = new Part(cat, f, part, own).lay(y) + PART_GAP;
        }
        float right = Math.max(f.width, 4 * (NW + BOX_GAP));
        float x = 0;
        for (Box b : alone) {
            if (x > 0 && x + b.w > right) {
                x = 0;
                y += NH + BOX_GAP;
            }
            b.x = x;
            b.y = y;
            x += NW + BOX_GAP;
            f.width = Math.max(f.width, b.x + b.w);
        }
        f.height = Math.max(NH, alone.isEmpty() ? y - PART_GAP : y + NH);
        f.width = Math.max(NW, f.width);
        return f;
    }

    private static int find(Map<Integer, Integer> root, int id) {
        int r = id;
        while (root.get(r) != r) {
            r = root.get(r);
        }
        while (root.get(id) != r) {
            id = root.put(id, r);
        }
        return r;
    }

    private static boolean material(Catalog c, Plan.Link l) {
        Catalog.Resource r = c.resource(l.resource);
        return r == null || "fluid".equals(r.kind) || "item".equals(r.kind);
    }

    // ------------------------------------------------------------------ columns

    /** Puts every machine in a column: after all it's fed by, and as near as can be to what it feeds. */
    private static void layers(Catalog cat, Map<Integer, Box> boxes, List<Plan.Link> links) {
        Map<Integer, List<Integer>> next = new LinkedHashMap<>();
        Set<Integer> fed = new HashSet<>();
        Set<Integer> piped = new HashSet<>();
        for (int id : boxes.keySet()) {
            next.put(id, new ArrayList<>());
        }
        for (Plan.Link l : links) {
            if (material(cat, l)) {
                next.get(l.from).add(l.to);
                fed.add(l.to);
                piped.add(l.from);
                piped.add(l.to);
            }
        }
        // Lines that close a loop don't count (found depth-first from the sources).
        Set<Long> back = new HashSet<>();
        Map<Integer, Integer> state = new HashMap<>();
        for (int id : boxes.keySet()) {
            if (!fed.contains(id)) {
                dfs(id, next, state, back);
            }
        }
        for (int id : boxes.keySet()) {
            dfs(id, next, state, back);
        }
        List<Box[]> order = new ArrayList<>();
        for (Plan.Link l : links) {
            if (material(cat, l) && !back.contains(key(l.from, l.to))) {
                order.add(new Box[]{boxes.get(l.from), boxes.get(l.to)});
            }
        }
        // Machines joined only by power (an engine with no fuel line) go by that, if it makes no loop.
        for (Plan.Link l : links) {
            if (!material(cat, l) && (!piped.contains(l.from) || !piped.contains(l.to)) && !reaches(order, boxes.get(l.to), boxes.get(l.from))) {
                order.add(new Box[]{boxes.get(l.from), boxes.get(l.to)});
            }
        }
        for (int pass = 0; pass <= boxes.size(); pass++) {
            boolean moved = false;
            for (Box[] e : order) {
                int want = e[0].layer + step(e);
                if (e[1].layer < want) {
                    e[1].layer = want;
                    moved = true;
                }
            }
            if (!moved) {
                break;
            }
        }
        // So far everything sits as far left as it goes. Move what shortens the lines when moved right.
        Map<Box, List<Box[]>> out = new HashMap<>();
        Map<Box, List<Box[]>> in = new HashMap<>();
        for (Box b : boxes.values()) {
            out.put(b, new ArrayList<>());
            in.put(b, new ArrayList<>());
        }
        for (Box[] e : order) {
            out.get(e[0]).add(e);
            in.get(e[1]).add(e);
        }
        for (int pass = 0; pass < 12; pass++) {
            boolean moved = false;
            Set<Box> done = new HashSet<>();
            for (Box b : boxes.values()) {
                if (done.contains(b)) {
                    continue;
                }
                // All that hangs together without slack moves as one.
                Set<Box> group = new LinkedHashSet<>();
                List<Box> todo = new ArrayList<>();
                todo.add(b);
                while (!todo.isEmpty()) {
                    Box q = todo.remove(todo.size() - 1);
                    if (!group.add(q)) {
                        continue;
                    }
                    for (Box[] e : out.get(q)) {
                        if (slack(e) == 0) {
                            todo.add(e[1]);
                        }
                    }
                    for (Box[] e : in.get(q)) {
                        if (slack(e) == 0) {
                            todo.add(e[0]);
                        }
                    }
                }
                done.addAll(group);
                moved |= shift(group, out, in);
            }
            for (Box b : boxes.values()) {
                Set<Box> one = new HashSet<>();
                one.add(b);
                moved |= shift(one, out, in);
            }
            if (!moved) {
                break;
            }
        }
    }

    /** Moves machines right or left as far as their lines let them, if that makes the lines shorter. */
    private static boolean shift(Set<Box> group, Map<Box, List<Box[]>> out, Map<Box, List<Box[]>> in) {
        int outs = 0;
        int ins = 0;
        int right = Integer.MAX_VALUE;
        int left = Integer.MAX_VALUE;
        for (Box b : group) {
            for (Box[] e : out.get(b)) {
                if (!group.contains(e[1])) {
                    outs++;
                    right = Math.min(right, slack(e));
                }
            }
            for (Box[] e : in.get(b)) {
                if (!group.contains(e[0])) {
                    ins++;
                    left = Math.min(left, slack(e));
                }
            }
        }
        int by = outs > ins ? right : ins > outs ? -left : 0;
        if (by == 0) {
            return false;
        }
        for (Box b : group) {
            b.layer += by;
        }
        return true;
    }

    private static int step(Box[] e) {
        return e[1].junction ? 0 : 1;
    }

    private static int slack(Box[] e) {
        return e[1].layer - e[0].layer - step(e);
    }

    private static boolean reaches(List<Box[]> order, Box from, Box to) {
        Set<Box> seen = new HashSet<>();
        seen.add(from);
        boolean grew = true;
        while (grew && !seen.contains(to)) {
            grew = false;
            for (Box[] e : order) {
                grew |= seen.contains(e[0]) && seen.add(e[1]);
            }
        }
        return seen.contains(to);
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

    // ------------------------------------------------------------------ one joined part

    /** Lays out machines that are joined to each other. */
    private static final class Part {
        private final FlowLayout f;
        private final List<Box> own;
        private final List<Way> ways = new ArrayList<>();
        private final List<List<Item>> cols = new ArrayList<>();
        /** By gap: [0] is left of the first column. */
        private final List<List<Wire>> gaps = new ArrayList<>();
        private int items;

        Part(Catalog cat, FlowLayout f, List<Box> own, List<Plan.Link> links) {
            this.f = f;
            this.own = own;
            int first = Integer.MAX_VALUE;
            int last = Integer.MIN_VALUE;
            for (Box b : own) {
                // A joint at the far left still needs the column its gap comes after.
                first = Math.min(first, b.layer);
                last = Math.max(last, b.layer);
            }
            for (int c = first; c <= last; c++) {
                cols.add(new ArrayList<>());
            }
            for (int g = first - 1; g <= last; g++) {
                gaps.add(new ArrayList<>());
            }
            Map<Integer, Integer> lines = new HashMap<>();
            for (Plan.Link l : links) {
                lines.merge(l.from, 1, Integer::sum);
                lines.merge(-1 - l.to, 1, Integer::sum);
            }
            Map<Box, Item> items = new HashMap<>();
            Map<Box, Wire> joints = new HashMap<>();
            List<Wire> wires = new ArrayList<>();
            for (Box b : own) {
                b.layer -= first;
                if (b.junction) {
                    Wire w = new Wire(b.layer);
                    w.joints.add(b);
                    joints.put(b, w);
                    wires.add(w);
                } else {
                    int most = Math.max(lines.getOrDefault(b.node.id, 0), lines.getOrDefault(-1 - b.node.id, 0));
                    b.h = Math.max(NH, (most - 1) * PORT_GAP + 14);
                    Item it = new Item(b, b.node.x, b.node.y);
                    items.put(b, it);
                    cols.get(b.layer).add(it);
                }
            }
            // Lines out of one joint share their pieces; every other line has its own.
            Map<Integer, Map<Integer, Wire>> pieces = new HashMap<>();
            Map<Integer, Map<Integer, Item>> lanes = new HashMap<>();
            for (Plan.Link l : links) {
                Box a = f.boxes.get(l.from);
                Box b = f.boxes.get(l.to);
                Way way = new Way(l, a, b);
                ways.add(way);
                int gap = a.layer;
                int goal = b.junction ? b.layer : b.layer - 1;
                // Beside each other in a column, or power for something further left: out of the left side.
                way.fromLeft = !a.junction && gap > goal && (!b.junction && a.layer == b.layer || !material(cat, l));
                if (way.fromLeft) {
                    gap--;
                }
                int key = a.junction ? -1 - a.node.id : l.id;
                Map<Integer, Wire> mine = pieces.computeIfAbsent(key, k -> new HashMap<>());
                Map<Integer, Item> passing = lanes.computeIfAbsent(key, k -> new HashMap<>());
                Wire w;
                if (a.junction) {
                    w = joints.get(a);
                    mine.put(gap, w);
                } else {
                    w = new Wire(gap);
                    wires.add(w);
                    mine.put(gap, w);
                    Item it = items.get(a);
                    way.start = new Port(it, l.id);
                    way.start.join(w, way.fromLeft);
                    (way.fromLeft ? it.left : it.right).add(way.start);
                }
                way.wires.add(w);
                while (gap != goal) {
                    boolean on = goal > gap;
                    int col = on ? gap + 1 : gap;
                    int to = on ? gap + 1 : gap - 1;
                    Wire then = mine.get(to);
                    if (then == null) {
                        then = new Wire(to);
                        wires.add(then);
                        mine.put(to, then);
                    }
                    Item lane = passing.get(col);
                    if (lane == null) {
                        lane = new Item(null, (a.node.x + b.node.x) / 2.0F, (a.node.y + b.node.y) / 2.0F);
                        passing.put(col, lane);
                        cols.get(col).add(lane);
                        Port p = new Port(lane, l.id);
                        p.join(on ? w : then, true);
                        lane.left.add(p);
                        Port q = new Port(lane, l.id);
                        q.join(on ? then : w, false);
                        lane.right.add(q);
                    }
                    way.lanes.add(lane);
                    way.wires.add(then);
                    w = then;
                    gap = to;
                }
                if (b.junction) {
                    merge(joints.get(b), w);
                } else {
                    Item it = items.get(b);
                    way.end = new Port(it, l.id);
                    way.end.join(w, true);
                    it.left.add(way.end);
                }
            }
            for (Wire w : wires) {
                if (w.into == null) {
                    gaps.get(w.gap + 1).add(w);
                }
            }
            for (List<Item> col : cols) {
                this.items += col.size();
                for (Item it : col) {
                    for (Port p : it.left) {
                        p.wire = p.wire.root();
                    }
                    for (Port p : it.right) {
                        p.wire = p.wire.root();
                    }
                }
            }
        }

        private static void merge(Wire a, Wire b) {
            Wire to = a.root();
            Wire from = b.root();
            if (to != from) {
                to.left.addAll(from.left);
                to.right.addAll(from.right);
                to.joints.addAll(from.joints);
                from.into = to;
            }
        }

        /** Lays the part out from this height down; returns where it ends. */
        float lay(float top) {
            order();
            heights();
            float[] x = columns();
            float lo = Float.MAX_VALUE;
            for (List<Item> col : cols) {
                for (Item it : col) {
                    lo = Math.min(lo, it.y - Math.max(it.half, 4));
                }
            }
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    w.range();
                    if (!w.left.isEmpty() || !w.right.isEmpty()) {
                        lo = Math.min(lo, w.lo - 4);
                    }
                }
            }
            float down = lo == Float.MAX_VALUE ? 0 : top - lo;
            float bottom = top + JW;
            for (int c = 0; c < cols.size(); c++) {
                for (Item it : cols.get(c)) {
                    it.y += down;
                    bottom = Math.max(bottom, it.y + Math.max(it.half, 4));
                    if (it.box != null) {
                        it.box.x = x[c];
                        it.box.y = it.y - it.half;
                    }
                }
            }
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    w.range();
                    if (w.left.isEmpty() && w.right.isEmpty()) {
                        // Joints with nothing but each other.
                        w.lo = (top + bottom) / 2;
                        w.hi = w.lo;
                    }
                }
            }
            joints(x);
            routes();
            return bottom;
        }

        // ---- which machine above which

        private void order() {
            int sweeps = items > 500 ? 4 : items > 150 ? 8 : 14;
            List<List<Item>> best = null;
            float bestCost = Float.MAX_VALUE;
            for (int start = 0; start < 3; start++) {
                final int by = start;
                List<List<Item>> found = null;
                float foundCost = Float.MAX_VALUE;
                for (List<Item> col : cols) {
                    if (by > 0) {
                        col.sort((a, b) -> Float.compare(by == 1 ? a.mapY : a.mapX, by == 1 ? b.mapY : b.mapX));
                    }
                    stack(col);
                }
                for (int sweep = 0; sweep < sweeps; sweep++) {
                    boolean on = sweep % 2 == 0;
                    for (int i = 0; i < cols.size(); i++) {
                        List<Item> col = cols.get(on ? i : cols.size() - 1 - i);
                        Map<Item, Float> want = new HashMap<>();
                        for (Item it : col) {
                            want.put(it, pull(it, on));
                        }
                        col.sort((a, b) -> Float.compare(want.get(a), want.get(b)));
                        stack(col);
                    }
                    float cost = cost();
                    if (cost < foundCost - 0.01F) {
                        foundCost = cost;
                        found = copy();
                    }
                }
                restore(found);
                swap(items > 500 ? 2 : 12);
                float cost = cost();
                if (cost < bestCost - 0.01F) {
                    bestCost = cost;
                    best = copy();
                }
                if (items > 500) {
                    break;
                }
            }
            restore(best);
        }

        private List<List<Item>> copy() {
            List<List<Item>> out = new ArrayList<>();
            for (List<Item> col : cols) {
                out.add(new ArrayList<>(col));
            }
            return out;
        }

        private void restore(@Nullable List<List<Item>> order) {
            for (int c = 0; c < cols.size(); c++) {
                if (order != null) {
                    cols.set(c, order.get(c));
                }
                stack(cols.get(c));
            }
        }

        /** Packs a column around the middle line, in its order. */
        private static void stack(List<Item> col) {
            float y = 0;
            for (int i = 0; i < col.size(); i++) {
                y += i == 0 ? 0 : apart(col.get(i - 1), col.get(i));
                col.get(i).y = y;
            }
            for (Item it : col) {
                it.y -= y / 2;
            }
        }

        private static float apart(Item a, Item b) {
            return a.half + b.half + (a.box != null && b.box != null ? BOX_GAP : LINE_GAP);
        }

        /** Where the lines on one side of an item come from, on average. */
        private static float pull(Item it, boolean fromLeft) {
            float sum = 0;
            int n = 0;
            for (Port p : fromLeft ? it.left : it.right) {
                for (Port o : p.wire.across(fromLeft)) {
                    if (o.item != it) {
                        sum += o.item.y;
                        n++;
                    }
                }
            }
            return n == 0 ? it.y : sum / n;
        }

        /** Crossings first, then length. */
        private float cost() {
            float c = 0;
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    w.range();
                    c += (w.hi - w.lo) * 0.0005F;
                }
                for (int i = 0; i < gap.size(); i++) {
                    for (int j = i + 1; j < gap.size(); j++) {
                        c += Math.min(crossings(gap.get(i), gap.get(j)), crossings(gap.get(j), gap.get(i)));
                    }
                }
            }
            return c;
        }

        /** How often two wires in a gap cross when a's up-and-down piece is left of b's. */
        private static int crossings(Wire a, Wire b) {
            int n = 0;
            for (Port p : a.right) {
                n += p.y() > b.lo + 0.1F && p.y() < b.hi - 0.1F ? 1 : 0;
            }
            for (Port p : b.left) {
                n += p.y() > a.lo + 0.1F && p.y() < a.hi - 0.1F ? 1 : 0;
            }
            return n;
        }

        /** Swaps neighbours in a column while that takes out crossings, or shortens lines. */
        private void swap(int passes) {
            for (int pass = 0; pass < passes; pass++) {
                boolean better = false;
                for (List<Item> col : cols) {
                    for (int i = 0; i + 1 < col.size(); i++) {
                        Item a = col.get(i);
                        Item b = col.get(i + 1);
                        float ay = a.y;
                        float by = b.y;
                        float before = tangle(a, b);
                        b.y = ay - a.half + b.half;
                        a.y = by + b.half - a.half;
                        if (tangle(a, b) < before - 0.001F) {
                            col.set(i, b);
                            col.set(i + 1, a);
                            better = true;
                        } else {
                            a.y = ay;
                            b.y = by;
                        }
                    }
                }
                if (!better) {
                    return;
                }
            }
        }

        /** Crossings between the lines of two neighbours, plus a little for length. */
        private static float tangle(Item a, Item b) {
            float n = 0;
            for (int side = 0; side < 2; side++) {
                List<Port> ps = side == 0 ? a.left : a.right;
                List<Port> qs = side == 0 ? b.left : b.right;
                for (Port p : ps) {
                    p.wire.range();
                    n += (p.wire.hi - p.wire.lo) * 0.0005F;
                }
                for (Port q : qs) {
                    q.wire.range();
                    n += (q.wire.hi - q.wire.lo) * 0.0005F;
                    for (Port p : ps) {
                        if (p.wire != q.wire) {
                            n += Math.min(crossings(p.wire, q.wire), crossings(q.wire, p.wire));
                        }
                    }
                }
            }
            return n;
        }

        // ---- how high everything sits

        private void heights() {
            ports();
            int last = cols.size() - 1;
            int rounds = items > 500 ? 3 : 8;
            for (int round = 0; round < rounds; round++) {
                for (int c = 1; c <= last; c++) {
                    settle(cols.get(c), true, false);
                }
                for (int c = last - 1; c >= 0; c--) {
                    settle(cols.get(c), false, true);
                }
                if (round == rounds / 2) {
                    ports();
                }
            }
            for (int round = 0; round < rounds; round++) {
                for (List<Item> col : cols) {
                    settle(col, true, true);
                }
            }
            ports();
            for (int pass = 0; pass < 6 && straighten(); pass++) {
                ports();
            }
            slide(true);
            slide(false);
            straighten();
            // Whole pixels, so nothing is a hair off level.
            for (List<Item> col : cols) {
                for (Item it : col) {
                    it.y = Math.round(it.y);
                    for (Port p : it.left) {
                        p.off = Math.round(p.off);
                    }
                    for (Port p : it.right) {
                        p.off = Math.round(p.off);
                    }
                }
            }
            straighten();
            for (int pass = 0; pass < 4 && nudge(); pass++) {
                straighten();
            }
        }

        /** Orders the lines on each side of a machine by where they go, so they don't cross at the machine. */
        private void ports() {
            for (List<Item> col : cols) {
                for (Item it : col) {
                    if (it.box != null) {
                        spreadPorts(it.left);
                        spreadPorts(it.right);
                    }
                }
            }
        }

        private static void spreadPorts(List<Port> side) {
            if (side.size() < 2) {
                for (Port p : side) {
                    p.off = 0;
                }
                return;
            }
            Map<Port, Float> to = new HashMap<>();
            for (Port p : side) {
                to.put(p, others(p));
            }
            side.sort((p, q) -> Float.compare(to.get(p), to.get(q)));
            for (int i = 0; i < side.size(); i++) {
                side.get(i).off = (i - (side.size() - 1) / 2.0F) * PORT_GAP;
            }
        }

        /** Middle height of what else a port's wire joins. */
        private static float others(Port p) {
            float sum = 0;
            int n = 0;
            for (Port o : p.wire.left) {
                if (o.item != p.item) {
                    sum += o.y();
                    n++;
                }
            }
            for (Port o : p.wire.right) {
                if (o.item != p.item) {
                    sum += o.y();
                    n++;
                }
            }
            return n == 0 ? p.item.y : sum / n;
        }

        /** Moves a column's items as near to level with what they're joined to as their neighbours let them. */
        private static void settle(List<Item> col, boolean byLeft, boolean byRight) {
            int n = col.size();
            if (n == 0) {
                return;
            }
            double[] want = new double[n];
            double[] weight = new double[n];
            for (int i = 0; i < n; i++) {
                Item it = col.get(i);
                double sum = it.y * 0.05D;
                double w = 0.05D;
                for (int side = 0; side < 2; side++) {
                    if (side == 0 ? !byLeft : !byRight) {
                        continue;
                    }
                    for (Port p : side == 0 ? it.left : it.right) {
                        for (Port o : p.wire.across(side == 0)) {
                            if (o.item == it) {
                                continue;
                            }
                            // Long lines keep straight before anything else.
                            double k = it.box == null && o.item.box == null ? 8 : it.box == null || o.item.box == null ? 2 : 1;
                            sum += (o.y() - p.off) * k;
                            w += k;
                        }
                    }
                }
                want[i] = sum / w;
                weight[i] = w;
            }
            // Weighted fit in order: items that would overlap move together as one block.
            double[] off = new double[n];
            double[] mean = new double[n];
            double[] mass = new double[n];
            int[] start = new int[n + 1];
            int blocks = 0;
            for (int i = 0; i < n; i++) {
                off[i] = i == 0 ? 0 : off[i - 1] + apart(col.get(i - 1), col.get(i));
                start[blocks] = i;
                mean[blocks] = want[i] - off[i];
                mass[blocks] = weight[i];
                blocks++;
                while (blocks > 1 && mean[blocks - 2] > mean[blocks - 1]) {
                    double m = mass[blocks - 2] + mass[blocks - 1];
                    mean[blocks - 2] = (mean[blocks - 2] * mass[blocks - 2] + mean[blocks - 1] * mass[blocks - 1]) / m;
                    mass[blocks - 2] = m;
                    blocks--;
                }
            }
            start[blocks] = n;
            for (int b = 0; b < blocks; b++) {
                for (int i = start[b]; i < start[b + 1]; i++) {
                    col.get(i).y = (float) (mean[b] + off[i]);
                }
            }
        }

        /** Takes out bends: moves a machine or a whole passing line level with what it joins, where there's room. */
        private boolean straighten() {
            boolean any = false;
            Map<Item, int[]> at = new HashMap<>();
            for (int c = 0; c < cols.size(); c++) {
                for (int i = 0; i < cols.get(c).size(); i++) {
                    at.put(cols.get(c).get(i), new int[]{c, i});
                }
            }
            for (List<Item> col : cols) {
                for (Item it : col) {
                    List<Item> run = run(it);
                    float up = Float.MAX_VALUE;
                    float down = Float.MAX_VALUE;
                    Set<Wire> wires = new LinkedHashSet<>();
                    for (Item r : run) {
                        int[] p = at.get(r);
                        List<Item> own = cols.get(p[0]);
                        if (p[1] > 0) {
                            up = Math.min(up, r.y - own.get(p[1] - 1).y - apart(own.get(p[1] - 1), r));
                        }
                        if (p[1] + 1 < own.size()) {
                            down = Math.min(down, own.get(p[1] + 1).y - r.y - apart(r, own.get(p[1] + 1)));
                        }
                        for (Port q : r.left) {
                            wires.add(q.wire);
                        }
                        for (Port q : r.right) {
                            wires.add(q.wire);
                        }
                    }
                    float before = 0;
                    for (Wire w : wires) {
                        before += w.cost();
                    }
                    // Every step that puts one of its lines level with something that line joins.
                    Set<Float> moves = new LinkedHashSet<>();
                    for (Item r : run) {
                        for (int side = 0; side < 2; side++) {
                            for (Port p : side == 0 ? r.left : r.right) {
                                for (Port o : p.wire.left) {
                                    moves.add(o.y() - p.y());
                                }
                                for (Port o : p.wire.right) {
                                    moves.add(o.y() - p.y());
                                }
                            }
                        }
                    }
                    float best = 0;
                    float bestCost = before - 0.1F;
                    for (float by : moves) {
                        if (by < -up || by > down || by == 0) {
                            continue;
                        }
                        float cost = 0;
                        for (Item r : run) {
                            r.y += by;
                        }
                        for (Wire w : wires) {
                            cost += w.cost();
                        }
                        for (Item r : run) {
                            r.y -= by;
                        }
                        if (cost < bestCost) {
                            bestCost = cost;
                            best = by;
                        }
                    }
                    if (best != 0) {
                        for (Item r : run) {
                            r.y += best;
                        }
                        any = true;
                    }
                }
            }
            return any;
        }

        /** A machine by itself, or a passing line with the pieces of it that are level with each other. */
        private static List<Item> run(Item it) {
            List<Item> run = new ArrayList<>();
            run.add(it);
            for (int i = 0; it.box == null && i < run.size(); i++) {
                for (int side = 0; side < 2; side++) {
                    for (Port p : side == 0 ? run.get(i).left : run.get(i).right) {
                        for (Port o : side == 0 ? p.wire.left : p.wire.right) {
                            if (o.item.box == null && Math.abs(o.item.y - it.y) < 0.5F && !run.contains(o.item)) {
                                run.add(o.item);
                            }
                        }
                    }
                }
            }
            return run;
        }

        /** Slides lines along the side of their machine to take out small steps. */
        private void slide(boolean leftSides) {
            for (List<Item> col : cols) {
                for (Item it : col) {
                    List<Port> side = leftSides ? it.left : it.right;
                    if (it.box == null || side.isEmpty()) {
                        continue;
                    }
                    int n = side.size();
                    float room = it.half - 6;
                    float gap = n < 2 ? 0 : Math.min(PORT_GAP, 2 * room / (n - 1));
                    float[] y = new float[n];
                    for (int i = 0; i < n; i++) {
                        Port p = side.get(i);
                        float near = Float.MAX_VALUE;
                        for (Port o : leftSides ? p.wire.left : p.wire.right) {
                            float by = o.y() - it.y;
                            if (Math.abs(by) <= room && Math.abs(by - p.off) < Math.abs(near - p.off)) {
                                near = by;
                            }
                        }
                        y[i] = near == Float.MAX_VALUE ? p.off : near;
                    }
                    for (int i = 0; i < n; i++) {
                        y[i] = Math.max(y[i], i == 0 ? -room : y[i - 1] + gap);
                    }
                    for (int i = n - 1; i >= 0; i--) {
                        y[i] = Math.min(y[i], i == n - 1 ? room : y[i + 1] - gap);
                        side.get(i).off = y[i];
                    }
                }
            }
        }

        /**
         * One line reaching the gap at the same height as another one leaves it would look like a single
         * line, so one of the two moves over a little. True when something moved.
         */
        private boolean nudge() {
            boolean any = false;
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    w.range();
                }
                for (Wire a : gap) {
                    for (Wire b : gap) {
                        if (a == b || a.straight() || b.straight()) {
                            continue;
                        }
                        for (Port p : a.left) {
                            for (Port q : b.right) {
                                for (int by = 4; by < 8 && Math.abs(p.y() - q.y()) < 3; by++) {
                                    any |= nudge(p, by) || nudge(q, by) || nudge(p, -by) || nudge(q, -by);
                                }
                            }
                        }
                    }
                }
            }
            return any;
        }

        /** Moves a line up or down if it stays clear of every other line, and level where it is level now. */
        private boolean nudge(Port p, float by) {
            List<Item> run = p.item.box != null ? new ArrayList<>() : run(p.item);
            List<Port> moving = new ArrayList<>();
            if (p.item.box != null) {
                if (Math.abs(p.off + by) > p.item.half - 4) {
                    return false;
                }
                moving.add(p);
            }
            for (Item it : run) {
                moving.addAll(it.left);
                moving.addAll(it.right);
            }
            for (Port m : moving) {
                float y = m.y() + by;
                for (Wire w : gaps.get(m.wire.gap + 1)) {
                    for (int side = 0; side < 2; side++) {
                        for (Port o : side == 0 ? w.left : w.right) {
                            if (!moving.contains(o) && (Math.abs(o.y() - y) < 4 || w == m.wire && Math.abs(o.y() - m.y()) < 0.5F)) {
                                return false;
                            }
                        }
                    }
                }
            }
            for (List<Item> col : cols) {
                for (Item it : run) {
                    int at = col.indexOf(it);
                    if (at > 0 && it.y + by < col.get(at - 1).y + col.get(at - 1).half + 6
                            || at >= 0 && at + 1 < col.size() && it.y + by > col.get(at + 1).y - col.get(at + 1).half - 6) {
                        return false;
                    }
                }
            }
            if (run.isEmpty()) {
                p.off += by;
            }
            for (Item it : run) {
                it.y += by;
            }
            return true;
        }

        // ---- left to right

        /** Gives every up-and-down piece a track and every gap its width; returns where the columns start. */
        private float[] columns() {
            float[] x = new float[cols.size() + 1];
            float at = 0;
            for (int g = 0; g < gaps.size(); g++) {
                List<Wire> gap = gaps.get(g);
                List<Wire> bent = new ArrayList<>();
                boolean joins = false;
                boolean enters = false;
                for (Wire w : gap) {
                    w.range();
                    if (w.bent()) {
                        bent.add(w);
                    }
                    joins |= w.left.size() > 1;
                    for (Port p : w.right) {
                        enters |= p.item.box != null;
                    }
                }
                int[] level = tracks(bent);
                int levels = 0;
                for (int l : level) {
                    levels = Math.max(levels, l + 1);
                }
                boolean first = g == 0;
                boolean last = g == gaps.size() - 1;
                float before = first ? JW : joins && !last ? ROOM : STUB;
                float after = last ? JW : enters && !first ? ROOM : STUB;
                for (int i = 0; i < bent.size(); i++) {
                    bent.get(i).x = at + before + level[i] * TRACK + 1;
                }
                if (!gap.isEmpty()) {
                    at += before + Math.max(0, levels - 1) * TRACK + 2 + after;
                } else if (!first && !last) {
                    at += 2 * STUB;
                }
                x[g] = at;
                at += last ? 0 : NW;
            }
            f.width = Math.max(f.width, at);
            return x;
        }

        /** Orders the up-and-down pieces of a gap for few crossings; pieces that don't meet share a track. */
        private static int[] tracks(List<Wire> bent) {
            int n = bent.size();
            int[] level = new int[n];
            if (n < 2) {
                return level;
            }
            int[][] cost = new int[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (i != j) {
                        Wire a = bent.get(i);
                        Wire b = bent.get(j);
                        cost[i][j] = 10 * crossings(a, b) + 1000 * overlaps(a, b)
                                // Lines that come together do so late, so there's room for their numbers.
                                + (a.left.size() > a.right.size() && b.left.size() <= b.right.size() ? 1 : 0);
                    }
                }
            }
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                order.add(i);
            }
            for (int pass = 0; pass < 12; pass++) {
                boolean moved = false;
                for (int i = 0; i < n; i++) {
                    int was = order.indexOf(i);
                    order.remove(was);
                    int here = 0;
                    for (int j : order) {
                        here += cost[i][j];
                    }
                    int best = Integer.MAX_VALUE;
                    int bestAt = was;
                    for (int k = 0; k <= order.size(); k++) {
                        if (here < best || here == best && k == was) {
                            best = here;
                            bestAt = k;
                        }
                        if (k < order.size()) {
                            here += cost[order.get(k)][i] - cost[i][order.get(k)];
                        }
                    }
                    order.add(bestAt, i);
                    moved |= bestAt != was;
                }
                if (!moved) {
                    break;
                }
            }
            for (int k = 0; k < n; k++) {
                Wire w = bent.get(order.get(k));
                for (int j = 0; j < k; j++) {
                    Wire u = bent.get(order.get(j));
                    if (u.lo - PORT_GAP < w.hi && w.lo - PORT_GAP < u.hi) {
                        level[order.get(k)] = Math.max(level[order.get(k)], level[order.get(j)] + 1);
                    }
                }
            }
            return level;
        }

        /** Level pieces that would lie on each other with a's up-and-down piece left of b's. */
        private static int overlaps(Wire a, Wire b) {
            int n = 0;
            for (Port p : a.right) {
                for (Port q : b.left) {
                    n += Math.abs(p.y() - q.y()) < 3 ? 1 : 0;
                }
            }
            return n;
        }

        // ---- joints and routes

        /** Pipe joints sit on their wire, level with a line they join. */
        private void joints(float[] x) {
            Map<Box, List<Float>> level = new HashMap<>();
            Map<Box, List<Box>> beside = new HashMap<>();
            for (Way way : ways) {
                if (way.a.junction) {
                    if (way.lanes.isEmpty() && way.b.junction) {
                        beside.computeIfAbsent(way.a, k -> new ArrayList<>()).add(way.b);
                    } else {
                        level.computeIfAbsent(way.a, k -> new ArrayList<>()).add(way.lanes.isEmpty() ? way.end.y() : way.lanes.get(0).y);
                    }
                }
                if (way.b.junction) {
                    if (way.lanes.isEmpty() && way.a.junction) {
                        beside.computeIfAbsent(way.b, k -> new ArrayList<>()).add(way.a);
                    } else {
                        level.computeIfAbsent(way.b, k -> new ArrayList<>()).add(way.lanes.isEmpty() ? way.start.y() : way.lanes.get(way.lanes.size() - 1).y);
                    }
                }
            }
            for (int g = 0; g < gaps.size(); g++) {
                for (Wire w : gaps.get(g)) {
                    for (Box j : w.joints) {
                        j.y = (w.lo + w.hi) / 2;
                    }
                    for (int pass = 0; pass < 4; pass++) {
                        for (Box j : w.joints) {
                            List<Float> ys = new ArrayList<>(level.getOrDefault(j, new ArrayList<>()));
                            int lines = ys.size();
                            for (Box o : beside.getOrDefault(j, new ArrayList<>())) {
                                ys.add(o.y);
                            }
                            if (ys.isEmpty()) {
                                continue;
                            }
                            float mid = median(ys);
                            // Level with one of its own lines, where the branch really is.
                            float near = lines == 0 ? mid : Float.MAX_VALUE;
                            for (int i = 0; i < lines; i++) {
                                if (Math.abs(ys.get(i) - mid) < Math.abs(near - mid)) {
                                    near = ys.get(i);
                                }
                            }
                            j.y = near;
                        }
                    }
                    float left = g == 0 ? 0 : x[g - 1] + NW;
                    float right = x[g];
                    List<Box> line = w.bent() ? new ArrayList<>() : inOrder(w.joints);
                    for (Box j : w.joints) {
                        int at = line.indexOf(j);
                        float mid;
                        if (w.bent()) {
                            mid = w.x;
                        } else if (w.right.isEmpty() && !w.left.isEmpty()) {
                            // A line that ends at its joint stays on its side, clear of the up-and-down pieces.
                            mid = left + 5 + at * (JW + 3);
                        } else if (w.left.isEmpty() && !w.right.isEmpty()) {
                            mid = right - 5 - (line.size() - 1 - at) * (JW + 3);
                        } else {
                            mid = left + (right - left) * (at + 1) / (line.size() + 1);
                        }
                        j.x = mid - JW / 2;
                        j.y -= JW / 2;
                    }
                }
            }
        }

        private static float median(List<Float> ys) {
            List<Float> sorted = new ArrayList<>(ys);
            sorted.sort(null);
            int n = sorted.size();
            return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2;
        }

        /** Joints on a straight line, in the order the flow passes them. */
        private List<Box> inOrder(List<Box> joints) {
            List<Box> out = new ArrayList<>();
            List<Box> left = new ArrayList<>(joints);
            while (!left.isEmpty()) {
                Box pick = left.get(0);
                for (Box j : left) {
                    boolean fed = false;
                    for (Way way : ways) {
                        fed |= way.b == j && left.contains(way.a);
                    }
                    if (!fed) {
                        pick = j;
                        break;
                    }
                }
                left.remove(pick);
                out.add(pick);
            }
            return out;
        }

        private void routes() {
            // Lines that hang together through joints and shared lanes are one net.
            Map<Wire, Wire> net = new HashMap<>();
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    net.put(w, w);
                }
            }
            for (List<Item> col : cols) {
                for (Item it : col) {
                    if (it.box == null) {
                        net.put(top(net, it.left.get(0).wire), top(net, it.right.get(0).wire));
                    }
                }
            }
            for (Way way : ways) {
                List<float[]> pts = new ArrayList<>();
                float y;
                if (way.start != null) {
                    y = way.start.y();
                    pts.add(new float[]{way.a.x + (way.fromLeft ? 0 : way.a.w), y});
                } else {
                    y = way.a.cy();
                    pts.add(new float[]{way.a.x + way.a.w / 2, y});
                }
                for (int i = 0; i < way.wires.size(); i++) {
                    Wire w = way.wires.get(i).root();
                    float then = i < way.lanes.size() ? way.lanes.get(i).y : way.end != null ? way.end.y() : way.b.cy();
                    if (Math.abs(then - y) > 0.5F) {
                        pts.add(new float[]{w.x, y});
                        pts.add(new float[]{w.x, then});
                        y = then;
                    }
                }
                pts.add(way.end != null ? new float[]{way.b.x, y} : new float[]{way.b.x + way.b.w / 2, y});
                f.routes.put(way.link.id, tidy(pts));
            }
            // Number the nets by one of their links.
            Map<Wire, Integer> number = new HashMap<>();
            for (Way way : ways) {
                Wire t = top(net, way.wires.get(0).root());
                f.nets.put(way.link.id, number.computeIfAbsent(t, k -> way.link.id));
            }
            for (List<Wire> gap : gaps) {
                for (Wire w : gap) {
                    if (w.bent()) {
                        forks(w);
                    }
                }
            }
        }

        private static Wire top(Map<Wire, Wire> net, Wire w) {
            while (net.get(w) != w) {
                w = net.get(w);
            }
            return w;
        }

        /** Marks where a wire parts with no joint drawn there. */
        private void forks(Wire w) {
            List<Port> all = new ArrayList<>(w.left);
            all.addAll(w.right);
            List<Float> seen = new ArrayList<>();
            for (Box j : w.joints) {
                seen.add(j.cy());
            }
            for (Port p : all) {
                float y = p.y();
                boolean drawn = false;
                for (float s : seen) {
                    drawn |= Math.abs(s - y) < 0.5F;
                }
                if (drawn) {
                    continue;
                }
                seen.add(y);
                int arms = (y > w.lo + 0.5F ? 1 : 0) + (y < w.hi - 0.5F ? 1 : 0);
                for (int side = 0; side < 2; side++) {
                    for (Port q : side == 0 ? w.left : w.right) {
                        if (Math.abs(q.y() - y) < 0.5F) {
                            arms++;
                            break;
                        }
                    }
                }
                if (arms > 2) {
                    f.dots.add(new float[]{w.x, y, p.link});
                }
            }
        }

        /** Without points in the middle of a straight piece, and without steps back on itself. */
        private static float[] tidy(List<float[]> pts) {
            List<float[]> out = new ArrayList<>();
            for (float[] p : pts) {
                int n = out.size();
                if (n > 0 && Math.abs(out.get(n - 1)[0] - p[0]) < 0.01F && Math.abs(out.get(n - 1)[1] - p[1]) < 0.01F) {
                    continue;
                }
                if (n > 1) {
                    float[] a = out.get(n - 2);
                    float[] b = out.get(n - 1);
                    if (Math.abs(a[0] - b[0]) < 0.01F && Math.abs(b[0] - p[0]) < 0.01F || Math.abs(a[1] - b[1]) < 0.01F && Math.abs(b[1] - p[1]) < 0.01F) {
                        out.remove(n - 1);
                    }
                }
                out.add(p);
            }
            float[] arr = new float[out.size() * 2];
            for (int i = 0; i < out.size(); i++) {
                arr[i * 2] = out.get(i)[0];
                arr[i * 2 + 1] = out.get(i)[1];
            }
            return arr;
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
