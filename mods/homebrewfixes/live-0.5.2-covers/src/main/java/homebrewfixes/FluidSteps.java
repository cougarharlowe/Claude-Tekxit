package homebrewfixes;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * F16 fluid deposit steps. Holds the "fluid=step" list from homebrewfixes.cfg (enderio.fluidDepositStepList) and
 * answers "how many mB may this target take" for EnderIO's Ender fluid conduits
 * (see mixin/enderio/EnderLiquidConduitNetworkStepMixin).
 *
 * Self-contained: only HBConfig and HBState are used, so this class and its mixin can be built on top of any
 * homebrewfixes version.
 */
public final class FluidSteps {
    /** fluid name -> step, parsed once */
    private static Map<String, Integer> byName;
    /** Fluid object -> step (0 = no step); filled on first sight of each fluid, so a lookup is one identity-map get */
    private static final Map<Fluid, Integer> CACHE = new IdentityHashMap<>();
    private static Fluid lastFluid;
    private static int lastStep;

    /** counters, read by the test command / log line */
    public static long steppedOffers, steppedFills, refusedBelowStep, shortFills;

    /** step in mB for this stack's fluid, or 0 when the fluid has no step (stock behaviour) */
    public static int step(FluidStack stack) {
        if (stack == null) return 0;
        Fluid f = stack.getFluid();
        if (f == null) return 0;
        if (f == lastFluid) return lastStep;
        Integer s = CACHE.get(f);
        if (s == null) {
            Integer v = names().get(f.getName());
            s = v != null ? v : 0;
            CACHE.put(f, s);
        }
        lastFluid = f;
        lastStep = s;
        return s;
    }

    /** largest whole multiple of step that is <= amount */
    public static int roundDown(int amount, int step) {
        if (amount <= 0) return 0;
        return amount - amount % step;
    }

    private static synchronized Map<String, Integer> names() {
        if (byName != null) return byName;
        Map<String, Integer> m = new HashMap<>();
        String list = HBConfig.getString("enderio.fluidDepositStepList");
        for (String part : list.split(",")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            int eq = p.lastIndexOf('=');
            if (eq <= 0) {
                HBState.LOG.warn("[F16] ignoring '{}' in enderio.fluidDepositStepList (want fluidname=step)", p);
                continue;
            }
            try {
                int step = Integer.parseInt(p.substring(eq + 1).trim());
                if (step > 1) m.put(p.substring(0, eq).trim(), step);
                else HBState.LOG.warn("[F16] ignoring '{}': step must be 2 or more", p);
            } catch (NumberFormatException e) {
                HBState.LOG.warn("[F16] ignoring '{}' in enderio.fluidDepositStepList (step is not a number)", p);
            }
        }
        HBState.LOG.info("[F16] Ender fluid conduits move these fluids only in whole steps: {}", m);
        byName = m;
        return m;
    }

    private FluidSteps() {}
}
