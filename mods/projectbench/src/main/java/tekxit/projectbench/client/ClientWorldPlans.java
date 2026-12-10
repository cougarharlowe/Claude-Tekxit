package tekxit.projectbench.client;

import tekxit.projectbench.plan.WorldPlan;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The world plans the server told us about. GhostRenderer draws the shown ones in place. */
public final class ClientWorldPlans {

    private static List<WorldPlan> plans = Collections.emptyList();
    private static final Map<String, Long> VERSIONS = new HashMap<>();

    private ClientWorldPlans() {
    }

    static void receive(List<WorldPlan> list) {
        for (WorldPlan p : list) {
            Long old = VERSIONS.put(p.name, p.version);
            if (old != null && old != p.version) {
                ClientSurveyCache.forget(p.name); // its blocks changed on the server
            }
        }
        plans = Collections.unmodifiableList(new ArrayList<>(list));
        GhostRenderer.markAllDirty();
    }

    public static List<WorldPlan> all() {
        return plans;
    }

    @Nullable
    public static WorldPlan get(String name) {
        for (WorldPlan p : plans) {
            if (p.name.equals(name)) {
                return p;
            }
        }
        return null;
    }

    static void clear() {
        plans = Collections.emptyList();
        VERSIONS.clear();
    }
}
