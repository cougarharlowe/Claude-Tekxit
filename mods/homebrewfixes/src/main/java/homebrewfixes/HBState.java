package homebrewfixes;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Shared state and logger for the fixes (kept outside the mixin classes on purpose). */
public final class HBState {
    public static final Logger LOG = LogManager.getLogger("HomebrewFixes");
    public static int animaniaSkipped = 0;
    /** F1: advancement-list size after Animania's last real run; -1 = not run on this server yet */
    public static int animaniaSizeAfterRun = -1;
    /** F4: per-dimension "is Ruins allowed here" (read from ruins.txt once per server start) */
    public static final java.util.Map<Integer, Boolean> ruinsAllowed = new java.util.concurrent.ConcurrentHashMap<>();

    /** Called when a (dedicated or single-player) server stops, so the next world starts clean. */
    public static void resetPerServerState() {
        animaniaSizeAfterRun = -1;
        ruinsAllowed.clear();
    }

    private HBState() {}
}
