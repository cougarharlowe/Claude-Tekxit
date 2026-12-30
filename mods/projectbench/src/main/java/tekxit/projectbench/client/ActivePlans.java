package tekxit.projectbench.client;

import net.minecraft.client.resources.I18n;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** A local choice. A missing pin pauses assistance until it returns or the player clears it. */
public final class ActivePlans {
    private static final List<GhostRenderer.Ghost> choices = new ArrayList<>();
    private static final List<GhostRenderer.Ghost> active = new ArrayList<>();
    private static String pinned;
    private static String pinnedName;
    private static long conflictUntil;

    private ActivePlans() {}

    static void update(Collection<GhostRenderer.Ghost> ghosts) {
        choices.clear();
        choices.addAll(ghosts);
        active.clear();
        for (GhostRenderer.Ghost g : choices) {
            if (pinned == null || pinned.equals(g.source)) active.add(g);
        }
    }

    static List<GhostRenderer.Ghost> choices() { return choices; }

    static List<GhostRenderer.Ghost> active() { return active; }

    static void select(GhostRenderer.Ghost g) {
        pinned = g == null ? null : g.source;
        pinnedName = g == null ? null : g.survey;
        conflictUntil = 0;
        update(new ArrayList<>(choices));
        BuildGuide.clearTarget();
    }

    static void reset() {
        choices.clear();
        active.clear();
        pinned = pinnedName = null;
        conflictUntil = 0;
    }

    static boolean selected(GhostRenderer.Ghost g) { return pinned != null && pinned.equals(g.source); }

    public static void conflict() { conflictUntil = System.currentTimeMillis() + 2000; }

    static void hud(List<String> lines) {
        if (GhostRenderer.isMuted()) return;
        if (pinned != null) {
            lines.add(I18n.format(active.isEmpty() ? "projectbench.active.paused" : "projectbench.active.pinned", pinnedName));
        } else if (System.currentTimeMillis() < conflictUntil) {
            lines.add(I18n.format("projectbench.active.conflict"));
        }
    }
}
