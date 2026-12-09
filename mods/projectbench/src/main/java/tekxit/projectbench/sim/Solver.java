package tekxit.projectbench.sim;

import tekxit.projectbench.sim.Catalog.Machine;
import tekxit.projectbench.sim.Catalog.Mode;
import tekxit.projectbench.sim.Catalog.PipeType;
import tekxit.projectbench.sim.Catalog.Resource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Steady-state flow through a plan, the way the refinery map page worked it out: every machine runs
 * as fast as its inputs, its own speed and its outlets allow; every pipe carries at most its
 * capacity. Found by passing "what can be sent" forward and "what would be taken" backward until
 * nothing changes. A pipe or machine that is full while more waits behind it is a bottleneck.
 */
public final class Solver {

    private static final double INF = 1e12;
    private static final double EPS = 1e-7;
    private static final int ROUNDS = 80;

    public static final class NodeResult {
        public final Plan.Node node;
        @Nullable
        public final Machine machine;
        @Nullable
        public final Mode mode;
        public double rate;
        public double cycles;
        public final Map<String, Double> in = new LinkedHashMap<>();
        public final Map<String, Double> out = new LinkedHashMap<>();
        public final Map<String, Double> free = new LinkedHashMap<>();
        public boolean passthrough;
        public boolean sink;
        public boolean layout;
        /** Running flat out while more waits upstream. */
        public boolean bottleneck;
        /** Could run faster but an output has nowhere to go. */
        public boolean blocked;
        /** Something needed has no pipe in. */
        public String problem = "";
        /** For a bottleneck: how much more of its main input waits behind it (per tick). */
        public double held;

        NodeResult(Plan.Node node, @Nullable Machine machine, @Nullable Mode mode) {
            this.node = node;
            this.machine = machine;
            this.mode = mode;
        }

        public boolean active() {
            return node.on && machine != null && !layout;
        }
    }

    public static final class LinkResult {
        public final Plan.Link link;
        public final PipeType pipe;
        public double cap;
        /** Start optimistic (as if primed), so loops like an engine burning the fuel it helps make can run. */
        public double offer = INF;
        public double want = INF;
        public double flow;
        /** What could be sent if everything downstream took all it was given. */
        public double potential;
        /** What the source side could push in with no pipe limit (per tick). */
        public double behind;
        /** For a bottleneck: how much more waits behind it (per tick). */
        public double held;
        public boolean bottleneck;

        LinkResult(Plan.Link link, PipeType pipe) {
            this.link = link;
            this.pipe = pipe;
            this.cap = pipe.cap <= 0 ? INF : pipe.cap;
        }

        public boolean limited() {
            return cap < INF / 2;
        }
    }

    public static final class Total {
        public final Resource resource;
        public double made;
        public double used;

        Total(Resource resource) {
            this.resource = resource;
        }

        public double net() {
            return made - used;
        }
    }

    public final Plan plan;
    public final Catalog catalog;
    public final Map<Integer, NodeResult> nodes = new LinkedHashMap<>();
    public final Map<Integer, LinkResult> links = new LinkedHashMap<>();
    public final Map<String, Total> totals = new LinkedHashMap<>();
    /** What sets the pace: the worst bottleneck, as a sentence; empty if none. */
    public String headline = "";

    private boolean supplyOnly;
    private final Map<Integer, List<LinkResult>> inLinks = new HashMap<>();
    private final Map<Integer, List<LinkResult>> outLinks = new HashMap<>();

    private Solver(Plan plan, Catalog catalog) {
        this.plan = plan;
        this.catalog = catalog;
    }

    /**
     * Engines burning fuel the plan itself makes (gas from the distillers it powers) form a loop that
     * would settle anywhere. So engines are first taken as fuelled ("primed", as if their tanks were
     * full) and the plan is solved; then each engine is held to what its fuel really supports and the
     * plan is solved again, until nothing changes.
     */
    public static Solver solve(Plan plan) {
        Map<Integer, Double> primed = new HashMap<>();
        Solver s = null;
        for (int outer = 0; outer < 12; outer++) {
            s = new Solver(plan, Catalog.get());
            s.primed.putAll(primed);
            s.setup();
            s.run();
            s.finish();
            boolean changed = false;
            for (Map.Entry<Integer, Double> e : s.primed.entrySet()) {
                NodeResult n = s.nodes.get(e.getKey());
                double supported = n == null ? 0 : s.fuelSupported(n);
                if (!Double.isNaN(supported) && supported < e.getValue() - 1e-6) {
                    primed.put(e.getKey(), Math.max(0, supported));
                    changed = true;
                } else {
                    primed.put(e.getKey(), e.getValue());
                }
            }
            if (!changed) {
                break;
            }
        }
        return s;
    }

    /** Engines (power out, fuel in): their top speed for this pass, regardless of the fuel offered. */
    private final Map<Integer, Double> primed = new HashMap<>();

    private boolean makesPower(NodeResult r) {
        boolean power = false;
        for (String k : r.out.keySet()) {
            Resource res = catalog.resource(k);
            if (res != null && ("power".equals(res.kind) || "rf".equals(res.kind))) {
                power = true;
            }
        }
        if (!power) {
            return false;
        }
        for (String k : r.in.keySet()) {
            Resource res = catalog.resource(k);
            if (res != null && !"power".equals(res.kind) && !"rf".equals(res.kind) && !"laser".equals(res.kind)) {
                return true;
            }
        }
        return false;
    }

    private void setup() {
        for (Plan.Node n : plan.nodes) {
            Machine m = catalog.machine(n.machine);
            Mode md = m == null ? null : m.mode(n.mode);
            NodeResult r = new NodeResult(n, m, md);
            if (md != null) {
                r.rate = md.rate;
                r.in.putAll(md.in);
                r.out.putAll(md.out);
                r.free.putAll(md.free);
                r.passthrough = md.passthrough;
                r.sink = md.sink;
                r.layout = md.layout;
                if (md.param != null) {
                    double shown = Double.isNaN(n.param) ? md.param.def : n.param;
                    double used = md.param.used(shown);
                    if ("rate".equals(md.param.target)) {
                        r.rate = used;
                    } else if (md.param.target.startsWith("in:")) {
                        r.in.put(md.param.target.substring(3), used);
                    }
                }
            }
            if (!r.active()) {
                r.rate = 0;
            }
            if (makesPower(r) && !primed.containsKey(n.id)) {
                primed.put(n.id, r.rate);
            }
            nodes.put(n.id, r);
            inLinks.put(n.id, new ArrayList<>());
            outLinks.put(n.id, new ArrayList<>());
        }
        for (Plan.Link l : plan.links) {
            if (!nodes.containsKey(l.from) || !nodes.containsKey(l.to)) {
                continue;
            }
            LinkResult lr = new LinkResult(l, catalog.pipe(l.resource, l.pipe));
            links.put(l.id, lr);
            outLinks.get(l.from).add(lr);
            inLinks.get(l.to).add(lr);
        }
    }

    private List<LinkResult> ins(NodeResult n, String res) {
        List<LinkResult> out = new ArrayList<>();
        for (LinkResult l : inLinks.get(n.node.id)) {
            if (l.link.resource.equals(res)) {
                out.add(l);
            }
        }
        return out;
    }

    private List<LinkResult> outs(NodeResult n, String res) {
        List<LinkResult> out = new ArrayList<>();
        for (LinkResult l : outLinks.get(n.node.id)) {
            if (l.link.resource.equals(res)) {
                out.add(l);
            }
        }
        return out;
    }

    private static double sumOffer(List<LinkResult> ls) {
        double s = 0;
        for (LinkResult l : ls) {
            s += Math.min(l.offer, l.cap);
        }
        return s;
    }

    private static double sumWant(List<LinkResult> ls) {
        double s = 0;
        for (LinkResult l : ls) {
            s += l.pipe.voids ? l.cap : Math.min(l.want, l.cap);
        }
        return Math.min(s, INF);
    }

    /** Share an amount over pipes, each taking at most its limit, evenly otherwise. */
    private static double[] share(double total, double[] limits) {
        int n = limits.length;
        double[] got = new double[n];
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> Double.compare(limits[a], limits[b]));
        double left = total;
        for (int k = 0; k < n; k++) {
            int i = order[k];
            double even = left / (n - k);
            got[i] = Math.max(0, Math.min(limits[i], even));
            left -= got[i];
        }
        return got;
    }

    private void run() {
        // First, supply only: how much could reach each pipe if nothing downstream held back. Demand is
        // then shared out by that, so a machine that has been offered little isn't starved for good.
        supplyOnly = true;
        iterate();
        supplyOnly = false;
        for (LinkResult l : links.values()) {
            l.potential = Math.min(l.offer, l.cap);
            l.offer = INF;
            l.want = INF;
        }
        iterate();
        for (LinkResult l : links.values()) {
            double want = l.pipe.voids ? l.cap : l.want;
            l.flow = Math.max(0, Math.min(l.offer, Math.min(want, l.cap)));
        }
        settle();
    }

    /**
     * Offers and wants are what could move; flows must also add up: nothing leaves a junction or a
     * machine that didn't arrive, and nothing arrives that isn't passed on or used. Only ever lowers
     * flows, so it settles.
     */
    private void settle() {
        for (int round = 0; round < ROUNDS * 2; round++) {
            double change = 0;
            for (NodeResult n : nodes.values()) {
                change += settle(n);
            }
            if (change < EPS) {
                break;
            }
        }
    }

    private double settle(NodeResult n) {
        double change = 0;
        List<LinkResult> allIn = inLinks.get(n.node.id);
        List<LinkResult> allOut = outLinks.get(n.node.id);
        if (!n.active()) {
            for (LinkResult l : allIn) {
                change += limit(Collections.singletonList(l), 0);
            }
            for (LinkResult l : allOut) {
                change += limit(Collections.singletonList(l), 0);
            }
            return change;
        }
        if (n.passthrough || (n.sink && n.in.isEmpty())) {
            if (n.sink) {
                for (LinkResult l : allOut) {
                    change += limit(Collections.singletonList(l), 0);
                }
                return change;
            }
            List<String> res = resourcesIn(allIn);
            for (LinkResult l : allOut) {
                if (!res.contains(l.link.resource)) {
                    change += limit(Collections.singletonList(l), 0);
                }
            }
            for (String r : res) {
                List<LinkResult> in = ins(n, r);
                List<LinkResult> out = outs(n, r);
                double inSum = sumFlow(in);
                double outSum = sumFlow(out);
                if (out.isEmpty()) {
                    continue; // a tank with nothing taking from it stores what comes in
                }
                change += limit(out, inSum);
                change += limit(in, outSum);
            }
            return change;
        }
        double c = n.rate;
        for (Map.Entry<String, Double> e : n.in.entrySet()) {
            if (e.getValue() > 0) {
                c = Math.min(c, (sumFlow(ins(n, e.getKey())) + n.free.getOrDefault(e.getKey(), 0.0D)) / e.getValue());
            }
        }
        for (Map.Entry<String, Double> e : n.out.entrySet()) {
            if (e.getValue() > 0) {
                c = Math.min(c, sumFlow(outs(n, e.getKey())) / e.getValue());
            }
        }
        c = Math.max(0, c);
        for (Map.Entry<String, Double> e : n.in.entrySet()) {
            change += limit(ins(n, e.getKey()), Math.max(0, c * e.getValue() - n.free.getOrDefault(e.getKey(), 0.0D)));
        }
        for (Map.Entry<String, Double> e : n.out.entrySet()) {
            change += limit(outs(n, e.getKey()), c * e.getValue());
        }
        for (LinkResult l : allIn) {
            if (!n.in.containsKey(l.link.resource)) {
                change += limit(Collections.singletonList(l), 0);
            }
        }
        for (LinkResult l : allOut) {
            if (!n.out.containsKey(l.link.resource)) {
                change += limit(Collections.singletonList(l), 0);
            }
        }
        return change;
    }

    private static double sumFlow(List<LinkResult> ls) {
        double s = 0;
        for (LinkResult l : ls) {
            s += l.flow;
        }
        return s;
    }

    /**
     * Lower these pipes' flows so they add up to at most total, shared evenly as pipes split in game:
     * pipes that carry little (an engine's fuel line) keep theirs, the big ones (a tank's) give way.
     */
    private static double limit(List<LinkResult> ls, double total) {
        double sum = sumFlow(ls);
        if (sum <= total + EPS || sum <= 0) {
            return 0;
        }
        double[] now = new double[ls.size()];
        for (int i = 0; i < now.length; i++) {
            now[i] = ls.get(i).flow;
        }
        double[] got = share(Math.max(0, total), now);
        double change = 0;
        for (int i = 0; i < now.length; i++) {
            change += now[i] - got[i];
            ls.get(i).flow = got[i];
        }
        return change;
    }

    private void iterate() {
        for (int round = 0; round < ROUNDS; round++) {
            double change = 0;
            for (NodeResult n : nodes.values()) {
                change += step(n);
            }
            if (round > 4 && change < EPS) {
                break;
            }
        }
    }

    /** For a primed engine: the cycles the fuel offered to it supports, or NaN if it is offered all it wants. */
    private double fuelSupported(NodeResult n) {
        double supported = n.rate;
        boolean shortOfFuel = false;
        for (Map.Entry<String, Double> e : n.in.entrySet()) {
            Resource res = catalog.resource(e.getKey());
            if (e.getValue() <= 0 || res == null || "power".equals(res.kind) || "rf".equals(res.kind) || "laser".equals(res.kind)) {
                continue;
            }
            double flow = n.free.getOrDefault(e.getKey(), 0.0D);
            double want = flow;
            List<LinkResult> in = ins(n, e.getKey());
            if (in.isEmpty() && flow <= 0) {
                return 0;
            }
            for (LinkResult l : in) {
                flow += Math.min(l.offer, l.cap);
                want += Math.min(l.want, l.cap);
            }
            if (flow < want - 1e-6) {
                shortOfFuel = true;
            }
            supported = Math.min(supported, flow / e.getValue());
        }
        return shortOfFuel ? supported : Double.NaN;
    }

    /** One node: update the offers on its outgoing pipes and the wants on its incoming pipes. */
    private double step(NodeResult n) {
        double change = 0;
        List<LinkResult> allIn = inLinks.get(n.node.id);
        List<LinkResult> allOut = outLinks.get(n.node.id);
        if (!n.active()) {
            for (LinkResult l : allOut) {
                change += set(l, true, 0);
            }
            for (LinkResult l : allIn) {
                change += set(l, false, 0);
            }
            return change;
        }
        if (n.passthrough || (n.sink && n.in.isEmpty())) {
            // Pass each resource straight on (a pure sink, or a tank with nothing taking from it, stores it).
            for (String res : resourcesIn(allIn)) {
                List<LinkResult> in = ins(n, res);
                List<LinkResult> out = n.sink ? Collections.<LinkResult>emptyList() : outs(n, res);
                double offered = sumOffer(in);
                double wanted = out.isEmpty() ? INF : sumWant(out);
                change += spread(out, true, Math.min(offered, INF));
                if (!supplyOnly) {
                    change += spread(in, false, wanted);
                }
            }
            return change;
        }
        // A machine. How many cycles could the inputs feed, and how many could the outputs drain?
        Map<String, Double> supplyCycles = new HashMap<>();
        double cIn = n.rate;
        for (Map.Entry<String, Double> e : n.in.entrySet()) {
            double need = e.getValue();
            if (need <= 0) {
                continue;
            }
            double avail = sumOffer(ins(n, e.getKey())) + n.free.getOrDefault(e.getKey(), 0.0D);
            double c = avail / need;
            supplyCycles.put(e.getKey(), c);
            cIn = Math.min(cIn, c);
        }
        Double prime = primed.get(n.node.id);
        if (prime != null) {
            cIn = Math.min(n.rate, prime);
        }
        double cOut = n.rate;
        for (Map.Entry<String, Double> e : n.out.entrySet()) {
            if (e.getValue() <= 0) {
                continue;
            }
            cOut = Math.min(cOut, sumWant(outs(n, e.getKey())) / e.getValue());
        }
        // Offers: what the inputs allow (downstream decides how much it takes).
        for (Map.Entry<String, Double> e : n.out.entrySet()) {
            change += spread(outs(n, e.getKey()), true, Math.min(cIn, n.rate) * e.getValue());
        }
        if (supplyOnly) {
            return change;
        }
        // Wants: what the machine would take of each input if that input were plentiful.
        for (Map.Entry<String, Double> e : n.in.entrySet()) {
            double c = cOut;
            for (Map.Entry<String, Double> o : supplyCycles.entrySet()) {
                if (!o.getKey().equals(e.getKey())) {
                    c = Math.min(c, o.getValue());
                }
            }
            double want = Math.max(0, c * e.getValue() - n.free.getOrDefault(e.getKey(), 0.0D));
            change += spread(ins(n, e.getKey()), false, want);
        }
        // Pipes into this machine carrying something it doesn't use: it takes nothing.
        for (LinkResult l : allIn) {
            if (!n.in.containsKey(l.link.resource)) {
                change += set(l, false, 0);
            }
        }
        for (LinkResult l : allOut) {
            if (!n.out.containsKey(l.link.resource)) {
                change += set(l, true, 0);
            }
        }
        return change;
    }

    private static List<String> resourcesIn(List<LinkResult> ls) {
        List<String> out = new ArrayList<>();
        for (LinkResult l : ls) {
            if (!out.contains(l.link.resource)) {
                out.add(l.link.resource);
            }
        }
        return out;
    }

    /** Spread an offer (forward) over pipes by what each would take, or a want (backward) by what each offers. */
    private double spread(List<LinkResult> ls, boolean offer, double total) {
        if (ls.isEmpty()) {
            return 0;
        }
        double[] limits = new double[ls.size()];
        for (int i = 0; i < limits.length; i++) {
            LinkResult l = ls.get(i);
            double other = offer ? (l.pipe.voids || supplyOnly ? l.cap : l.want) : l.potential;
            limits[i] = Math.min(l.cap, other);
        }
        double[] got = share(total, limits);
        double left = total;
        for (double g : got) {
            left -= g;
        }
        // More than the other side asks for (or offers): share the rest out too, up to each pipe's
        // capacity, so a machine held back elsewhere can speed up once that clears.
        if (left > EPS) {
            // Only to pipes whose other end takes (or gives) anything at all, unless none does.
            boolean any = false;
            for (double lim : limits) {
                any |= lim > EPS;
            }
            double[] room = new double[got.length];
            for (int i = 0; i < room.length; i++) {
                room[i] = any && limits[i] <= EPS ? 0 : Math.max(0, ls.get(i).cap - got[i]);
            }
            double[] extra = share(left, room);
            for (int i = 0; i < got.length; i++) {
                got[i] += extra[i];
                left -= extra[i];
            }
        }
        // Whatever still can't be placed shows as offered/wanted on the first pipe, so a full pipe
        // reads as a bottleneck rather than as nothing waiting.
        double change = 0;
        for (int i = 0; i < got.length; i++) {
            double v = got[i];
            if (left > EPS && i == 0) {
                v += Math.min(left, INF);
            }
            change += set(ls.get(i), offer, v);
        }
        return change;
    }

    private static double set(LinkResult l, boolean offer, double v) {
        double old = offer ? l.offer : l.want;
        if (offer) {
            l.offer = v;
        } else {
            l.want = v;
        }
        return Math.abs(Math.min(old, INF) - Math.min(v, INF));
    }

    private void finish() {
        for (NodeResult n : nodes.values()) {
            if (!n.active() || n.passthrough || (n.sink && n.in.isEmpty())) {
                for (LinkResult l : inLinks.get(n.node.id)) {
                    if (n.active() && n.sink) {
                        total(l.link.resource).used += 0; // stored, not used
                    }
                }
                continue;
            }
            // Actual cycles from the flows that really happen.
            double c = n.rate;
            for (Map.Entry<String, Double> e : n.in.entrySet()) {
                if (e.getValue() > 0) {
                    double got = 0;
                    for (LinkResult l : ins(n, e.getKey())) {
                        got += l.flow;
                    }
                    got += n.free.getOrDefault(e.getKey(), 0.0D);
                    c = Math.min(c, got / e.getValue());
                    if (ins(n, e.getKey()).isEmpty() && !n.free.containsKey(e.getKey())) {
                        n.problem = "needs " + name(e.getKey());
                    }
                }
            }
            double cDrain = n.rate;
            for (Map.Entry<String, Double> e : n.out.entrySet()) {
                if (e.getValue() > 0) {
                    double sent = 0;
                    for (LinkResult l : outs(n, e.getKey())) {
                        sent += l.flow;
                    }
                    cDrain = Math.min(cDrain, sent / e.getValue());
                    if (outs(n, e.getKey()).isEmpty() && n.problem.isEmpty()) {
                        n.problem = name(e.getKey()) + " has nowhere to go";
                    }
                }
            }
            n.cycles = Math.max(0, Math.min(c, cDrain));
            n.blocked = !n.in.isEmpty() && cDrain + EPS < c;
            for (Map.Entry<String, Double> e : n.out.entrySet()) {
                total(e.getKey()).made += n.cycles * e.getValue();
            }
            for (Map.Entry<String, Double> e : n.in.entrySet()) {
                total(e.getKey()).used += Math.max(0, n.cycles * e.getValue() - n.free.getOrDefault(e.getKey(), 0.0D));
            }
            // Flat out while more is waiting upstream.
            if (n.rate > 0 && n.cycles >= n.rate - 1e-6 && !n.in.isEmpty()) {
                boolean allMore = true;
                for (Map.Entry<String, Double> e : n.in.entrySet()) {
                    double pot = potentialIn(n, e.getKey()) + n.free.getOrDefault(e.getKey(), 0.0D);
                    if (pot <= n.cycles * e.getValue() + 1e-4) {
                        allMore = false;
                    }
                }
                n.bottleneck = allMore;
            }
        }
        for (LinkResult l : links.values()) {
            if (l.pipe.voids) {
                total(l.link.resource).used += l.flow;
            }
            l.behind = supplyBehind(l);
            l.bottleneck = l.limited() && l.flow >= l.cap - 1e-6 && l.behind > l.flow + 1e-4;
        }
        // Headline: the bottleneck holding back the most.
        double worst = 0;
        for (LinkResult l : links.values()) {
            if (l.bottleneck) {
                double held = Math.min(l.behind, 1e6) - l.flow;
                l.held = held;
                if (held > worst) {
                    worst = held;
                    Resource r = catalog.resource(l.link.resource);
                    headline = "The " + l.pipe.name + " pipe of " + (r == null ? l.link.resource : r.name) + " sets the pace";
                }
            }
        }
        for (NodeResult n : nodes.values()) {
            if (n.bottleneck && n.machine != null) {
                double held = 0;
                for (Map.Entry<String, Double> e : n.in.entrySet()) {
                    held = Math.max(held, Math.min(potentialIn(n, e.getKey()), 1e6) - n.cycles * e.getValue());
                }
                n.held = held;
                if (held > worst) {
                    worst = held;
                    headline = label(n) + " sets the pace";
                }
            }
        }
    }

    /** What could arrive of a resource if the machine took all it was sent: the most the pipes were offered. */
    private double potentialIn(NodeResult n, String res) {
        double s = 0;
        for (LinkResult l : ins(n, res)) {
            s += Math.max(l.potential, Math.min(l.offer, l.cap));
        }
        return s;
    }

    /** What the pipe's source could push into it if it weren't limited: its supply potential before the cap. */
    private double supplyBehind(LinkResult l) {
        NodeResult from = nodes.get(l.link.from);
        if (from == null) {
            return 0;
        }
        if (from.passthrough) {
            return from.active() ? potentialIn(from, l.link.resource) : 0;
        }
        if (from.in.isEmpty() && from.rate > 0 && from.out.containsKey(l.link.resource)) {
            return from.rate * from.out.get(l.link.resource);
        }
        Double per = from.out.get(l.link.resource);
        if (per == null) {
            return 0;
        }
        double c = from.rate;
        for (Map.Entry<String, Double> e : from.in.entrySet()) {
            if (e.getValue() > 0) {
                c = Math.min(c, (potentialIn(from, e.getKey()) + from.free.getOrDefault(e.getKey(), 0.0D)) / e.getValue());
            }
        }
        double total = c * per;
        // Split over the source's pipes of this resource, as the flow is.
        List<LinkResult> siblings = outs(from, l.link.resource);
        if (siblings.size() <= 1) {
            return total;
        }
        double others = 0;
        for (LinkResult o : siblings) {
            if (o != l) {
                others += o.flow;
            }
        }
        return Math.max(0, total - others);
    }

    private Total total(String res) {
        Total t = totals.get(res);
        if (t == null) {
            Resource r = catalog.resource(res);
            if (r == null) {
                r = new Resource(res, res, "fluid", 0xA9A69E, "mB/t");
            }
            t = new Total(r);
            totals.put(res, t);
        }
        return t;
    }

    private String name(String res) {
        Resource r = catalog.resource(res);
        return r == null ? res : r.name;
    }

    public static String label(NodeResult n) {
        if (!n.node.label.isEmpty()) {
            return n.node.label;
        }
        return n.machine == null ? n.node.machine : n.machine.name;
    }

    /** The machine's main throughput and its most, in the unit of its first input (or output). */
    @Nullable
    public String throughput(NodeResult n) {
        if (n.machine == null || n.layout) {
            return null;
        }
        Map<String, Double> main = !n.in.isEmpty() && !hasOnlyPower(n.in) ? n.in : n.out;
        if (main.isEmpty()) {
            double f = 0;
            for (LinkResult l : inLinks.get(n.node.id)) {
                f += l.flow;
            }
            String res = inLinks.get(n.node.id).isEmpty() ? null : inLinks.get(n.node.id).get(0).link.resource;
            Resource r = res == null ? null : catalog.resource(res);
            return r == null ? "" : fmt(r.display(f)) + " " + r.unit + " in";
        }
        String res = null;
        for (String k : main.keySet()) {
            Resource r = catalog.resource(k);
            if (r != null && !"power".equals(r.kind) && !"laser".equals(r.kind) && !"rf".equals(r.kind)) {
                res = k;
                break;
            }
        }
        if (res == null) {
            res = main.keySet().iterator().next();
        }
        Resource r = catalog.resource(res);
        double per = main.get(res);
        if (r == null) {
            return null;
        }
        return fmt(r.display(n.cycles * per)) + " of " + fmt(r.display(n.rate * per)) + " " + r.unit;
    }

    private boolean hasOnlyPower(Map<String, Double> m) {
        for (String k : m.keySet()) {
            Resource r = catalog.resource(k);
            if (r != null && !"power".equals(r.kind) && !"laser".equals(r.kind) && !"rf".equals(r.kind)) {
                return false;
            }
        }
        return true;
    }

    public List<LinkResult> linksInto(int node) {
        List<LinkResult> l = inLinks.get(node);
        return l == null ? Collections.<LinkResult>emptyList() : l;
    }

    public List<LinkResult> linksOutOf(int node) {
        List<LinkResult> l = outLinks.get(node);
        return l == null ? Collections.<LinkResult>emptyList() : l;
    }

    /** Short number like the refinery page: 2 decimals under 10, 1 decimal above, ∞ for no limit. */
    public static String fmt(double v) {
        if (v >= INF / 2 || Double.isInfinite(v)) {
            return "∞";
        }
        if (Double.isNaN(v)) {
            return "-";
        }
        double a = Math.abs(v);
        String s;
        if (a >= 100000) {
            s = String.format("%.0f", v);
        } else if (a >= 10) {
            s = String.format("%.1f", v);
        } else {
            s = String.format("%.2f", v);
        }
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s;
    }
}
