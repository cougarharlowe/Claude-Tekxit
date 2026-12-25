package tekxit.projectbench.sim;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Edits that keep a plan buildable: pipes follow a machine that moves, go around one that lands on
 * them, and become one pipe again when the branch between two halves goes.
 */
public final class PlanEdit {

    /** A pipe's blocks and type, to start again from the same shape at every step of a drag. */
    private static final class Laid {
        final int[] path;
        final String pipe;

        Laid(int[] path, String pipe) {
            this.path = path;
            this.pipe = pipe;
        }
    }

    /** How every pipe of a plan lies at one moment. */
    public static final class Pipes {
        private final Map<Integer, Laid> laid = new HashMap<>();

        private Pipes(Plan plan) {
            for (Plan.Link l : plan.links) {
                laid.put(l.id, new Laid(l.path, l.pipe));
            }
        }

        public void putBack(Plan plan) {
            for (Plan.Link l : plan.links) {
                Laid was = laid.get(l.id);
                if (was != null) {
                    l.path = was.path;
                    l.pipe = was.pipe;
                }
            }
        }
    }

    private PlanEdit() {
    }

    public static Pipes pipes(Plan plan) {
        return new Pipes(plan);
    }

    /**
     * After a machine was moved, turned or resized: lays the ends of its pipes again, and takes other
     * pipes around it. Returns how many pipes found no way (they keep the blocks they had).
     *
     * @param pipe the pipe type for power that ran straight between touching machines until now
     */
    public static int settle(Plan plan, Plan.Node moved, String pipe) {
        int stuck = 0;
        int[] near = Plan.rect(moved);
        for (Plan.Link l : plan.links) {
            boolean out = l.from == moved.id;
            if (!out && l.to != moved.id) {
                continue;
            }
            Plan.Node other = plan.node(out ? l.to : l.from);
            if (other == null || "laser".equals(kind(l.resource))) {
                continue; // a laser needs no pipe
            }
            // Blocks run from the machine that stayed to the one that moved.
            int[] old = out ? turnRound(l.path) : l.path;
            int[] now = PipeRouter.relay(plan, Plan.rect(other), near, old, l.id);
            if (now == null) {
                stuck++;
                continue;
            }
            l.path = out ? turnRound(now) : now;
            boolean power = "power".equals(kind(l.resource)) || "rf".equals(kind(l.resource));
            if (power && l.path.length == 0) {
                l.pipe = "direct";
            } else if (l.path.length > 0 && "direct".equals(l.pipe)) {
                l.pipe = pipeOrFirst(l.resource, pipe);
            }
        }
        for (Plan.Link l : plan.links) {
            if (l.from != moved.id && l.to != moved.id && !goAround(plan, l, moved)) {
                stuck++;
            }
        }
        return stuck;
    }

    /**
     * Takes a pipe around the machine that sits on its blocks: this one, or with null any but its own
     * two ends. (A plan copied from a real base can have pipes passing over other machines; those stay
     * as they are unless asked.) False when there is no way around; that part then stays as it was.
     */
    public static boolean goAround(Plan plan, Plan.Link l, @Nullable Plan.Node only) {
        Plan.Node a = plan.node(l.from);
        Plan.Node b = plan.node(l.to);
        if (a == null || b == null) {
            return true;
        }
        for (int guard = 0; guard < 16; guard++) {
            int first = -1;
            int last = -1;
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                boolean covered = only != null ? Plan.covers(only, l.path[k], l.path[k + 1]) : coveredByOther(plan, l, l.path[k], l.path[k + 1]);
                if (covered && first < 0) {
                    first = k;
                }
                if (covered) {
                    last = k;
                } else if (first >= 0) {
                    break;
                }
            }
            if (first < 0) {
                return true;
            }
            // Leave one block earlier and come back one later: pipes join machines they run along.
            if (first >= 4) {
                first -= 2;
            }
            if (last + 6 < l.path.length) {
                last += 2;
            }
            int[] before = first == 0 ? Plan.rect(a) : cell(l.path, first - 2);
            int[] after = last + 2 >= l.path.length ? Plan.rect(b) : cell(l.path, last + 2);
            int[] way = PipeRouter.route(plan, before, after, l.id);
            if (way == null || first + way.length + l.path.length - last - 2 > Plan.MAX_PATH * 2) {
                return false;
            }
            int[] path = new int[first + way.length + l.path.length - last - 2];
            System.arraycopy(l.path, 0, path, 0, first);
            System.arraycopy(way, 0, path, first, way.length);
            System.arraycopy(l.path, last + 2, path, first + way.length, l.path.length - last - 2);
            l.path = withoutLoops(path);
        }
        return false;
    }

    private static boolean coveredByOther(Plan plan, Plan.Link l, int x, int y) {
        for (Plan.Node n : plan.nodes) {
            if (n.id != l.from && n.id != l.to && Plan.covers(n, x, y)) {
                return true;
            }
        }
        return false;
    }

    private static int[] cell(int[] path, int k) {
        return new int[]{path[k], path[k + 1], path[k] + 1, path[k + 1] + 1};
    }

    /** A pipe that comes back to a block it was on already takes the short cut there. */
    public static int[] withoutLoops(int[] path) {
        List<int[]> out = new ArrayList<>();
        for (int k = 0; k + 1 < path.length; k += 2) {
            for (int i = 0; i < out.size(); i++) {
                if (out.get(i)[0] == path[k] && out.get(i)[1] == path[k + 1]) {
                    out.subList(i, out.size()).clear();
                    break;
                }
            }
            out.add(new int[]{path[k], path[k + 1]});
        }
        int[] arr = new int[out.size() * 2];
        for (int i = 0; i < out.size(); i++) {
            arr[i * 2] = out.get(i)[0];
            arr[i * 2 + 1] = out.get(i)[1];
        }
        return arr;
    }

    /**
     * Junctions left with one pipe in and one out, of the same kind, have nothing to join any more:
     * the two pipes become one again. Call it after a pipe or machine was removed.
     */
    public static void healJunctions(Plan plan) {
        for (Plan.Node n : new ArrayList<>(plan.nodes)) {
            Catalog.Machine m = Catalog.get().machine(n.machine);
            if (m == null || !m.isJunction()) {
                continue;
            }
            Plan.Link in = null;
            Plan.Link out = null;
            int count = 0;
            for (Plan.Link l : plan.links) {
                if (l.to == n.id) {
                    in = l;
                    count++;
                } else if (l.from == n.id) {
                    out = l;
                    count++;
                }
            }
            if (count == 0) {
                plan.removeNode(n.id);
                continue;
            }
            if (count != 2 || in == null || out == null || in.from == out.to || !in.resource.equals(out.resource)
                    || !in.pipe.equals(out.pipe) || in.path.length + out.path.length + 2 > Plan.MAX_PATH * 2) {
                continue;
            }
            int[] path = Arrays.copyOf(in.path, in.path.length + 2 + out.path.length);
            path[in.path.length] = n.x;
            path[in.path.length + 1] = n.y;
            System.arraycopy(out.path, 0, path, in.path.length + 2, out.path.length);
            in.path = path;
            in.to = out.to;
            plan.removeNode(n.id);
        }
    }

    /** A second machine like this one at x, y, on the same pipes: from the same places, to the same places. */
    public static Plan.Node second(Plan plan, Plan.Node n, int x, int y) {
        Plan.Node c = plan.addNode(n.machine, n.mode, x, y);
        c.label = nextLabel(plan, n.label);
        c.rot = n.rot;
        c.w = n.w;
        c.h = n.h;
        c.param = n.param;
        for (Plan.Link l : new ArrayList<>(plan.links)) {
            if (plan.links.size() >= Plan.MAX_LINKS) {
                break;
            }
            if (l.to == n.id) {
                plan.addLink(l.from, c.id, l.resource, l.pipe);
            } else if (l.from == n.id) {
                plan.addLink(c.id, l.to, l.resource, l.pipe);
            }
        }
        return c;
    }

    /** The next name in a row: "Cooler 1" to "Cooler 2", "Distiller B" to "Distiller C", else "Name 2". */
    public static String nextLabel(Plan plan, String label) {
        if (label.isEmpty()) {
            return "";
        }
        int at = label.lastIndexOf(' ');
        String stem = at < 0 ? label : label.substring(0, at);
        String tail = at < 0 ? "" : label.substring(at + 1);
        boolean number = tail.matches("[0-9]{1,3}");
        boolean letter = tail.matches("[A-Z]");
        if (!number && !letter) {
            stem = label;
        }
        int next = number ? Integer.parseInt(tail) + 1 : letter ? tail.charAt(0) - 'A' + 1 : 2;
        for (; next < 1000; next++) {
            if (letter && next > 25) {
                return "";
            }
            String name = stem + " " + (letter ? String.valueOf((char) ('A' + next)) : String.valueOf(next));
            if (name.length() > Plan.MAX_LABEL) {
                return "";
            }
            boolean used = false;
            for (Plan.Node n : plan.nodes) {
                used |= name.equals(n.label);
            }
            if (!used) {
                return name;
            }
        }
        return "";
    }

    private static int[] turnRound(int[] path) {
        int[] out = new int[path.length];
        for (int k = 0; k + 1 < path.length; k += 2) {
            out[path.length - 2 - k] = path[k];
            out[path.length - 1 - k] = path[k + 1];
        }
        return out;
    }

    @Nullable
    private static String kind(String resource) {
        Catalog.Resource r = Catalog.get().resource(resource);
        return r == null ? null : r.kind;
    }

    private static String pipeOrFirst(String resource, String pipe) {
        String first = null;
        for (Catalog.PipeType p : Catalog.get().pipesFor(resource)) {
            if (p.id.equals(pipe)) {
                return p.id;
            }
            if (first == null && !p.id.equals("direct")) {
                first = p.id;
            }
        }
        return first == null ? "direct" : first;
    }
}
