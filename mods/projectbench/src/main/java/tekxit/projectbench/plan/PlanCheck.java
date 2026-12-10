package tekxit.projectbench.plan;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server side: how far a world plan is built. Same rules as the ghost colours: done = right block
 * and meta, missing = air where the plan has a block, wrong = another block, facing = right block
 * with another meta (usually facing), extra = a block where the plan has air (still to dig out).
 * Structure void in a plan means "leave whatever is there" and is skipped. Parts in unloaded
 * chunks are counted as unloaded. Must run on the server thread.
 */
public final class PlanCheck {

    public static final int KIND_MISSING = 0;
    public static final int KIND_WRONG = 1;
    public static final int KIND_FACING = 2;
    public static final int KIND_EXTRA = 3;
    private static final String[] KINDS = {"missing", "wrong", "facing", "extra"};

    /** Surveys kept between checks, dropped when the plan's version changes. */
    private static final Map<String, Survey> SURVEYS = new HashMap<>();
    private static final Map<String, Long> VERSIONS = new HashMap<>();

    public static final class Result {
        public int done;
        public int missing;
        public int wrong;
        public int facing;
        public int extra;
        public int unloaded;
        /** Blocks the plan has (not counting its air), in the layers looked at. */
        public int total;
        /** The first positions still to fix, lowest first. */
        public final List<Map<Object, Object>> todo = new ArrayList<>();
    }

    private PlanCheck() {
    }

    public static void clear() {
        SURVEYS.clear();
        VERSIONS.clear();
    }

    @Nullable
    private static Survey survey(WorldPlan p) {
        Long v = VERSIONS.get(p.name);
        Survey s = SURVEYS.get(p.name);
        if (s == null || v == null || v != p.version) {
            s = SurveyStore.load(p.name);
            if (s == null) {
                return null;
            }
            SURVEYS.put(p.name, s);
            VERSIONS.put(p.name, p.version);
        }
        return s;
    }

    /**
     * @param limit       how many positions to list in todo (0 for none)
     * @param onlyY       a world height to look at only that layer, or null for the plan's shown layers
     *                    (all layers when allLayers is true)
     * @param wantKinds   which kinds go into todo (bit 1 << KIND_...)
     */
    @Nullable
    public static Result check(WorldPlan p, int limit, @Nullable Integer onlyY, boolean allLayers, int wantKinds) {
        Survey s = survey(p);
        if (s == null) {
            return null;
        }
        World world = DimensionManager.getWorld(p.dimension);
        Result r = new Result();
        if (world == null) {
            r.unloaded = s.countNonAir();
            r.total = r.unloaded;
            return r;
        }
        Placement pl = new Placement(p.origin, p.rotation, p.mirror, s.sizeX, s.sizeY, s.sizeZ);
        int n = s.palette.size();
        IBlockState[] want = new IBlockState[n];
        boolean[] air = new boolean[n];
        boolean[] ignore = new boolean[n];
        for (int i = 0; i < n; i++) {
            want[i] = pl.transform(s.palette.get(i));
            air[i] = want[i].getBlock() == Blocks.AIR;
            // Structure void means "leave whatever is there", as in vanilla structure files.
            ignore[i] = want[i].getBlock() == Blocks.STRUCTURE_VOID;
        }
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            if (onlyY != null) {
                if (p.origin.getY() + y != onlyY) {
                    continue;
                }
            } else if (!allLayers && !WorldPlanStore.isLayerShown(p, y)) {
                continue;
            }
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    if (ignore[idx]) {
                        continue;
                    }
                    BlockPos local = pl.toLocal(x, y, z);
                    wp.setPos(p.origin.getX() + local.getX(), p.origin.getY() + local.getY(), p.origin.getZ() + local.getZ());
                    if (!air[idx]) {
                        r.total++;
                    }
                    if (!world.isBlockLoaded(wp)) {
                        if (!air[idx]) {
                            r.unloaded++;
                        }
                        continue;
                    }
                    IBlockState have = world.getBlockState(wp);
                    boolean mcAir = world.isAirBlock(wp);
                    int kind = -1;
                    if (!mcAir && air[idx]) {
                        r.extra++;
                        kind = KIND_EXTRA;
                    } else if (!mcAir) {
                        if (have.getBlock() != want[idx].getBlock()) {
                            r.wrong++;
                            kind = KIND_WRONG;
                        } else if (have.getBlock().getMetaFromState(have) != want[idx].getBlock().getMetaFromState(want[idx])) {
                            r.facing++;
                            kind = KIND_FACING;
                        } else {
                            r.done++;
                        }
                    } else if (!air[idx]) {
                        r.missing++;
                        kind = KIND_MISSING;
                    }
                    if (kind >= 0 && r.todo.size() < limit && (wantKinds & (1 << kind)) != 0) {
                        r.todo.add(entry(wp, kind, want[idx], have));
                    }
                }
            }
        }
        return r;
    }

    private static Map<Object, Object> entry(BlockPos pos, int kind, IBlockState want, IBlockState have) {
        Map<Object, Object> m = new LinkedHashMap<>();
        m.put("x", pos.getX());
        m.put("y", pos.getY());
        m.put("z", pos.getZ());
        m.put("kind", KINDS[kind]);
        ResourceLocation id = want.getBlock().getRegistryName();
        m.put("block", id == null ? "minecraft:air" : id.toString());
        m.put("meta", want.getBlock().getMetaFromState(want));
        m.put("state", want.toString());
        if (kind == KIND_WRONG || kind == KIND_FACING || kind == KIND_EXTRA) {
            ResourceLocation h = have.getBlock().getRegistryName();
            m.put("has", h == null ? "minecraft:air" : h.toString());
            m.put("hasState", have.toString());
        }
        return m;
    }

    public static Map<Object, Object> toLua(Result r) {
        Map<Object, Object> m = new LinkedHashMap<>();
        m.put("done", r.done);
        m.put("missing", r.missing);
        m.put("wrong", r.wrong);
        m.put("facing", r.facing);
        m.put("extra", r.extra);
        m.put("unloaded", r.unloaded);
        m.put("total", r.total);
        m.put("percent", r.total == 0 ? 100 : Math.round(r.done * 1000.0 / r.total) / 10.0);
        Map<Object, Object> todo = new LinkedHashMap<>();
        for (int i = 0; i < r.todo.size(); i++) {
            todo.put(i + 1, r.todo.get(i));
        }
        m.put("todo", todo);
        return m;
    }

    public static int kindsOf(String names) {
        if (names == null || names.isEmpty() || "all".equalsIgnoreCase(names)) {
            return 0xF;
        }
        int k = 0;
        for (String part : names.split("[,; ]+")) {
            for (int i = 0; i < KINDS.length; i++) {
                if (KINDS[i].equalsIgnoreCase(part)) {
                    k |= 1 << i;
                }
            }
        }
        return k == 0 ? 0xF : k;
    }
}
