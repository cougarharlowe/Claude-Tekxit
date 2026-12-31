package tekxit.projectbench.sim;

import tekxit.projectbench.sim.Catalog.PipeType;
import tekxit.projectbench.sim.Catalog.Resource;

import javax.annotation.Nullable;

/**
 * What a fix would really give, worked out on a copy of the plan: how fast that step runs then, and
 * what sets the pace after it.
 */
public final class WhatIf {

    /** The step's flow without and with the fix (per tick). */
    public final double now;
    public final double then;
    private final Resource resource;
    /** What sets the pace with the fix in, as a sentence; empty if nothing does. */
    private final String next;
    /** It is the same step that sets the pace then. */
    private final boolean same;

    private WhatIf(double now, double then, Resource resource, String next, boolean same) {
        this.now = now;
        this.then = then;
        this.resource = resource;
        this.next = next;
        this.same = same;
    }

    /** A second machine beside this one, on the same pipes. Null when its speed can't be told. */
    @Nullable
    public static WhatIf second(Solver s, int node) {
        Solver.NodeResult n = s.nodes.get(node);
        Resource r = n == null ? null : s.mainResource(n);
        if (r == null) {
            return null;
        }
        Plan p = s.plan.copy();
        Plan.Node c = PlanEdit.second(p, p.node(node), n.node.x, n.node.y);
        Solver after = Solver.solve(p);
        double then = after.mainFlow(after.nodes.get(node)) + after.mainFlow(after.nodes.get(c.id));
        return new WhatIf(s.mainFlow(n), then, r, after.headline, after.paceNode == node || after.paceNode == c.id);
    }

    /** Another type of pipe on the same blocks. */
    @Nullable
    public static WhatIf pipe(Solver s, int link, PipeType better) {
        Solver.LinkResult l = s.links.get(link);
        Resource r = l == null ? null : s.catalog.resource(l.link.resource);
        if (r == null) {
            return null;
        }
        Plan p = s.plan.copy();
        p.link(link).pipe = better.id;
        Solver after = Solver.solve(p);
        return new WhatIf(l.flow, after.links.get(link).flow, r, after.headline, after.paceLink == link);
    }

    /** "A second one beside it lifts this from 1.88 to 2.09 mB/t. After that Water in sets the pace." */
    public String text(String what) {
        String then = next.startsWith("The ") ? "the " + next.substring(4) : next;
        if (this.then < now * 1.005) {
            return what + " gives nothing more on its own" + (same || next.isEmpty() ? "." : ": " + then + " too.");
        }
        return what + " lifts this from " + Solver.fmt(resource.display(now)) + " to " + Solver.fmt(resource.display(this.then))
                + " " + resource.unit + ". " + (next.isEmpty() ? "After that nothing holds the flow back."
                : same ? "It still sets the pace then." : "After that " + then + ".");
    }
}
