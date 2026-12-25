package tekxit.projectbench.sim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a plan takes to build: its machines, and its pipes in blocks. The plan is flat, so pipes that go up or down take a few more. */
public final class PartsList {

    public static final class Part {
        public final String name;
        /** Blocks. */
        public final int count;
        /** How the blocks are split up, or empty. */
        public final String note;
        public final boolean pipe;

        Part(String name, int count, String note, boolean pipe) {
            this.name = name;
            this.count = count;
            this.note = note;
            this.pipe = pipe;
        }
    }

    private PartsList() {
    }

    /** Machines first, then pipes, the most of each on top. */
    public static List<Part> of(Plan plan) {
        Catalog cat = Catalog.get();
        Map<String, int[]> machines = new LinkedHashMap<>();
        Map<String, Integer> pipes = new LinkedHashMap<>();
        for (Plan.Node n : plan.nodes) {
            Catalog.Machine m = cat.machine(n.machine);
            if (m == null) {
                continue;
            }
            if (m.isJunction()) {
                Plan.Link on = null;
                for (Plan.Link l : plan.links) {
                    if (l.to == n.id || l.from == n.id && on == null) {
                        on = l;
                    }
                }
                if (on != null) {
                    add(pipes, cat, on, 1);
                }
                continue;
            }
            int[] s = Plan.size(n);
            // An exchanger is a row of blocks; a tank of another mod counts once, with its size in the name.
            String name = m.resizable && s[0] * s[1] > 1 ? m.name + " " + Math.max(s[0], s[1]) + " × " + Math.min(s[0], s[1]) : m.name;
            int[] c = machines.computeIfAbsent(name, k -> new int[2]);
            c[0]++;
            c[1] += m.lengthFromParam ? s[0] * s[1] : 1;
        }
        for (Plan.Link l : plan.links) {
            add(pipes, cat, l, l.cells());
        }
        List<Part> out = new ArrayList<>();
        for (Map.Entry<String, int[]> e : machines.entrySet()) {
            int[] c = e.getValue();
            out.add(new Part(e.getKey(), c[1], c[1] == c[0] ? "" : "for " + c[0], false));
        }
        for (Map.Entry<String, Integer> e : pipes.entrySet()) {
            out.add(new Part(e.getKey(), e.getValue(), "", true));
        }
        out.sort((a, b) -> a.pipe != b.pipe ? (a.pipe ? 1 : -1) : Integer.compare(b.count, a.count));
        return out;
    }

    private static void add(Map<String, Integer> pipes, Catalog cat, Plan.Link l, int blocks) {
        Catalog.PipeType p = cat.pipe(l.resource, l.pipe);
        if (blocks > 0 && !p.id.equals("direct") && !p.family.equals("laser")) {
            pipes.merge(name(p), blocks, Integer::sum);
        }
    }

    /** "Stone fluid pipe", "Golden Kinesis pipe", "Other mod's cable". */
    private static String name(Catalog.PipeType p) {
        int at = p.name.indexOf(" (");
        String s = at < 0 ? p.name : p.name.substring(0, at);
        if (p.id.equals("other")) {
            return s;
        }
        return s + (p.family.equals("fluid") || p.family.equals("item") ? " " + p.family + " pipe" : " pipe");
    }
}
