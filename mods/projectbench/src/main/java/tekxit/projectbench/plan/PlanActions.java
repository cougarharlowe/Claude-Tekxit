package tekxit.projectbench.plan;

import net.minecraft.util.math.BlockPos;
import tekxit.projectbench.item.ItemBlueprint;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the /pb command and the ComputerCraft peripheral both do with world plans, in one place.
 * Every method must run on the server thread. Errors come back as PlanException with a message a
 * player can read.
 */
public final class PlanActions {

    public static final int MAX_TODO = 4096;

    public static class PlanException extends Exception {
        public PlanException(String message) {
            super(message);
        }
    }

    private PlanActions() {
    }

    public static WorldPlan plan(String name) throws PlanException {
        WorldPlan p = WorldPlanStore.get(name);
        if (p == null) {
            throw new PlanException("No world plan called " + name + " (see the list of plans)");
        }
        return p;
    }

    public static WorldPlan show(String name, @Nullable Integer y, String who) throws PlanException {
        plan(name);
        if (y != null) {
            WorldPlanStore.setLayers(name, ItemBlueprint.LAYERS_SINGLE, y, who);
        }
        return WorldPlanStore.setShown(name, true, who);
    }

    public static WorldPlan hide(String name, String who) throws PlanException {
        plan(name);
        return WorldPlanStore.setShown(name, false, who);
    }

    /** mode: "all", "single" (only layer y) or "below" (everything up to y). */
    public static WorldPlan layers(String name, String mode, @Nullable Integer y, String who) throws PlanException {
        WorldPlan p = plan(name);
        int m = WorldPlan.layerModeOf(mode);
        if (m != ItemBlueprint.LAYERS_ALL && y == null) {
            throw new PlanException("Give a height (y) for " + mode);
        }
        int worldY = y == null ? p.origin.getY() : y;
        if (y != null && (y < p.origin.getY() || y >= p.origin.getY() + p.sizeY)) {
            throw new PlanException(p.name + " runs from y " + p.origin.getY() + " to " + (p.origin.getY() + p.sizeY - 1));
        }
        return WorldPlanStore.setLayers(name, m, worldY, who);
    }

    public static PlanCheck.Result progress(String name, int limit, @Nullable Integer y, boolean allLayers, int kinds) throws PlanException {
        WorldPlan p = plan(name);
        PlanCheck.Result r = PlanCheck.check(p, Math.max(0, Math.min(limit, MAX_TODO)), y, allLayers, kinds);
        if (r == null) {
            throw new PlanException("Can't read the blocks of " + name);
        }
        return r;
    }

    public static Map<Object, Object> describe(WorldPlan p) {
        Map<Object, Object> m = new LinkedHashMap<>();
        m.put("name", p.name);
        m.put("x", p.origin.getX());
        m.put("y", p.origin.getY());
        m.put("z", p.origin.getZ());
        BlockPos far = p.origin.add(p.placement().worldSizeX() - 1, p.sizeY - 1, p.placement().worldSizeZ() - 1);
        m.put("x2", far.getX());
        m.put("y2", far.getY());
        m.put("z2", far.getZ());
        m.put("dimension", p.dimension);
        m.put("sizeX", p.placement().worldSizeX());
        m.put("sizeY", p.sizeY);
        m.put("sizeZ", p.placement().worldSizeZ());
        m.put("rotation", p.rotation);
        m.put("mirror", p.mirror);
        m.put("shown", p.shown);
        m.put("layers", WorldPlan.layerModeName(p.layerMode));
        m.put("layerY", p.origin.getY() + p.layer);
        m.put("note", p.note);
        m.put("by", p.by);
        return m;
    }

    public static Map<Object, Object> describeAll(List<WorldPlan> plans) {
        Map<Object, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < plans.size(); i++) {
            m.put(i + 1, describe(plans.get(i)));
        }
        return m;
    }
}
