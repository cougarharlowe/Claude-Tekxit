package tekxit.projectbench.plan;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.network.PacketPlacedPlans;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Server side of plans shown in the world: show, hide, layers, and how far the build has got.
 * Used by the /pbplan command and by the Projection Bench's ComputerCraft peripheral. Every
 * method runs on the server thread.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlanControl {

    /** Thrown with a message for the player or the computer. */
    public static final class PlanException extends Exception {
        public PlanException(String message) {
            super(message);
        }
    }

    /** One cell that still needs work, in world coordinates. */
    public static final class Job {
        public final BlockPos pos;
        /** "place" (empty, needs a block), "replace" (wrong block), "turn" (right block, wrong facing), "dig" (should be air). */
        public final String kind;
        public final String block;
        public final int meta;

        Job(BlockPos pos, String kind, String block, int meta) {
            this.pos = pos;
            this.kind = kind;
            this.block = block;
            this.meta = meta;
        }
    }

    public static final class Progress {
        public int total;
        public int done;
        public int missing;
        public int wrong;
        public int wrongFacing;
        public int shouldBeEmpty;
        public int unloaded;
    }

    private static final Map<String, Survey> SURVEYS = new HashMap<>();
    private static final Map<String, Long> SURVEY_STAMPS = new HashMap<>();
    private static int ticks;

    private PlanControl() {
    }

    private static MinecraftServer server() throws PlanException {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s == null) {
            throw new PlanException("No server is running");
        }
        return s;
    }

    private static PlacedPlans data() throws PlanException {
        return PlacedPlans.get(server().getWorld(0));
    }

    /** A survey name as stored on disk, or an error naming what was asked for. */
    public static String existing(String raw) throws PlanException {
        String name = SurveyStore.cleanName(raw);
        if (name == null || !SurveyStore.exists(name)) {
            throw new PlanException("No plan called '" + raw + "'");
        }
        return name;
    }

    /** The survey, loaded on the server and kept until its file changes. */
    public static Survey survey(String name) throws PlanException {
        long stamp = SurveyStore.stamp(name);
        Survey s = SURVEYS.get(name);
        Long had = SURVEY_STAMPS.get(name);
        if (s == null || had == null || had != stamp) {
            s = SurveyStore.load(name);
            if (s == null) {
                throw new PlanException("Plan '" + name + "' could not be read (see the server log)");
            }
            SURVEYS.put(name, s);
            SURVEY_STAMPS.put(name, stamp);
        }
        return s;
    }

    public static List<String> available() {
        return SurveyStore.list();
    }

    public static List<PlacedPlan> shown() throws PlanException {
        return data().snapshot();
    }

    @Nullable
    public static PlacedPlan shown(String name) throws PlanException {
        return data().get(name);
    }

    /**
     * Show a plan in the world for everyone.
     *
     * @param anchor low corner; null puts it where it was surveyed or drawn (its origin)
     */
    public static PlacedPlan show(String raw, @Nullable BlockPos anchor, int dimension) throws PlanException {
        String name = existing(raw);
        Survey s = survey(name);
        PlacedPlans d = data();
        if (d.get(name) == null && d.all().size() >= PlacedPlans.MAX_SHOWN) {
            throw new PlanException("Already showing " + PlacedPlans.MAX_SHOWN + " plans; hide one first");
        }
        BlockPos at = anchor != null ? anchor : s.origin;
        if (at.getY() < 0 || at.getY() + s.sizeY > 256) {
            throw new PlanException("Plan '" + name + "' would reach outside the world's height at y " + at.getY());
        }
        PlacedPlan old = d.get(name);
        PlacedPlan p = new PlacedPlan(name, dimension, at, old == null ? PlacedPlan.LAYERS_ALL : old.layerMode,
                old == null ? 0 : old.layer, SurveyStore.stamp(name));
        d.put(p);
        syncAll();
        return p;
    }

    public static boolean hide(String raw) throws PlanException {
        String name = SurveyStore.cleanName(raw);
        boolean had = name != null && data().remove(name);
        if (had) {
            syncAll();
        }
        return had;
    }

    public static int hideAll() throws PlanException {
        int n = data().clear();
        syncAll();
        return n;
    }

    /** Layers counted from the plan's bottom: mode all, single (just that layer) or below (that layer and all under it). */
    public static PlacedPlan layers(String raw, int mode, int layer) throws PlanException {
        String name = existing(raw);
        PlacedPlans d = data();
        PlacedPlan p = d.get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        Survey s = survey(name);
        int l = Math.max(0, Math.min(layer, s.sizeY - 1));
        p = p.withLayers(mode, l);
        d.put(p);
        syncAll();
        return p;
    }

    private static WorldServer world(int dim) throws PlanException {
        WorldServer w = DimensionManager.getWorld(dim);
        if (w == null) {
            throw new PlanException("Dimension " + dim + " is not loaded");
        }
        return w;
    }

    private static String nameOf(IBlockState st) {
        ResourceLocation rl = st.getBlock().getRegistryName();
        return rl == null ? "minecraft:air" : rl.toString();
    }

    /** Compare the shown plan with the world, as the ghost's colours do (layer setting ignored: the whole plan). */
    public static Progress progress(String raw) throws PlanException {
        String name = existing(raw);
        PlacedPlan p = data().get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        Survey s = survey(name);
        World w = world(p.dimension);
        Progress r = new Progress();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    IBlockState want = s.getState(x, y, z);
                    if (Survey.isIgnored(want)) {
                        continue;
                    }
                    at.setPos(p.anchor.getX() + x, p.anchor.getY() + y, p.anchor.getZ() + z);
                    r.total++;
                    if (!w.isBlockLoaded(at)) {
                        r.unloaded++;
                        continue;
                    }
                    classify(w, at, want, r);
                }
            }
        }
        return r;
    }

    /** Returns the job kind for one cell, or null when the cell is right; counts it in r if given. */
    @Nullable
    private static String classify(World w, BlockPos at, IBlockState want, @Nullable Progress r) {
        boolean wantAir = want.getBlock() == Blocks.AIR;
        boolean isAir = w.isAirBlock(at);
        String kind = null;
        if (isAir) {
            if (!wantAir) {
                kind = "place";
            }
        } else if (wantAir) {
            kind = "dig";
        } else {
            IBlockState have = w.getBlockState(at);
            if (have.getBlock() != want.getBlock()) {
                kind = "replace";
            } else if (have.getBlock().getMetaFromState(have) != want.getBlock().getMetaFromState(want)) {
                kind = "turn";
            }
        }
        if (r != null) {
            if (kind == null) {
                r.done++;
            } else if (kind.equals("place")) {
                r.missing++;
            } else if (kind.equals("dig")) {
                r.shouldBeEmpty++;
            } else if (kind.equals("replace")) {
                r.wrong++;
            } else {
                r.wrongFacing++;
            }
        }
        return kind;
    }

    /**
     * The cells that still need work, bottom layer first, at most limit of them; only layers the
     * shown plan's layer setting shows, and only loaded chunks.
     */
    public static List<Job> jobs(String raw, int limit) throws PlanException {
        String name = existing(raw);
        PlacedPlan p = data().get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        Survey s = survey(name);
        World w = world(p.dimension);
        List<Job> out = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY && out.size() < limit; y++) {
            if (!p.showLayer(y)) {
                continue;
            }
            for (int z = 0; z < s.sizeZ && out.size() < limit; z++) {
                for (int x = 0; x < s.sizeX && out.size() < limit; x++) {
                    IBlockState want = s.getState(x, y, z);
                    if (Survey.isIgnored(want)) {
                        continue;
                    }
                    at.setPos(p.anchor.getX() + x, p.anchor.getY() + y, p.anchor.getZ() + z);
                    if (!w.isBlockLoaded(at)) {
                        continue;
                    }
                    String kind = classify(w, at, want, null);
                    if (kind != null) {
                        out.add(new Job(at.toImmutable(), kind, nameOf(want), want.getBlock().getMetaFromState(want)));
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ keeping players' games up to date

    public static void syncAll() {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s == null) {
            return;
        }
        PacketPlacedPlans packet = new PacketPlacedPlans(PlacedPlans.get(s.getWorld(0)).snapshot());
        ProjectBench.NETWORK.sendToAll(packet);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (s != null) {
                ProjectBench.NETWORK.sendTo(new PacketPlacedPlans(PlacedPlans.get(s.getWorld(0)).snapshot()), (EntityPlayerMP) event.player);
            }
        }
    }

    /** Every 5 seconds: if a shown plan's file was replaced (a new version dropped in), tell everyone to fetch it again. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % 100 != 0) {
            return;
        }
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s == null) {
            return;
        }
        PlacedPlans d = PlacedPlans.get(s.getWorld(0));
        boolean changed = false;
        for (PlacedPlan p : d.snapshot()) {
            long stamp;
            try {
                stamp = SurveyStore.stamp(p.survey);
            } catch (RuntimeException e) {
                return;
            }
            if (stamp != p.stamp) {
                d.restamp(p.withStamp(stamp));
                changed = true;
            }
        }
        if (changed) {
            syncAll();
        }
    }

    public static void serverStopped() {
        SURVEYS.clear();
        SURVEY_STAMPS.clear();
    }
}
