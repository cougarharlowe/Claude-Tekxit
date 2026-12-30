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
import tekxit.projectbench.client.MaterialList;
import tekxit.projectbench.network.PacketPlacedPlans;
import tekxit.projectbench.survey.BuildCheck;
import tekxit.projectbench.survey.PartIdentity;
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
        public int unverified;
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
                old == null ? 0 : old.layer, SurveyStore.stamp(name), old == null || old.ghost, old != null && old.watch, false, old != null && old.edit);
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

    /** Store a changed shown plan and tell everyone. */
    public static PlacedPlan putShown(PlacedPlan p) throws PlanException {
        data().put(p);
        syncAll();
        return p;
    }

    public static WorldServer worldFor(int dim) throws PlanException {
        return world(dim);
    }

    /** Draw the ghost or not; the plan stays placed either way (for progress, turtles and the watch). */
    public static PlacedPlan ghost(String raw, boolean on) throws PlanException {
        String name = existing(raw);
        PlacedPlans d = data();
        PlacedPlan p = d.get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        p = p.withGhost(on);
        d.put(p);
        syncAll();
        return p;
    }

    /** Watch a shown plan: alerts when it is finished, when a finished build changes, and when it is whole again. */
    public static PlacedPlan watch(String raw, boolean on) throws PlanException {
        String name = existing(raw);
        PlacedPlans d = data();
        PlacedPlan p = d.get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        p = p.withWatch(on);
        d.put(p);
        WATCH_STATE.remove(name);
        syncAll();
        return p;
    }

    /** Drift watch: what each watched plan last looked like (cells wrong), so a change is told once. */
    private static final Map<String, Integer> WATCH_STATE = new HashMap<>();
    private static int watchTurn;

    /** One watched plan per call, in turn. */
    private static void checkWatched(PlacedPlans d) {
        List<PlacedPlan> watched = new ArrayList<>();
        for (PlacedPlan p : d.snapshot()) {
            if (p.watch) {
                watched.add(p);
            }
        }
        if (watched.isEmpty()) {
            return;
        }
        PlacedPlan p = watched.get(Math.floorMod(watchTurn++, watched.size()));
        Progress r;
        try {
            r = progress(p.survey);
        } catch (PlanException e) {
            return;
        }
        if (r.unloaded > 0 || r.unverified > 0) {
            return; // can't tell; try again when its chunks are loaded
        }
        int bad = r.total - r.done;
        Integer last = WATCH_STATE.put(p.survey, bad);
        if (bad == 0) {
            if (!p.finished) {
                d.put(p.withFinished(true));
                Alerts.send("done", p.survey, "Plan " + p.survey + " is finished (" + r.total + " blocks)");
            } else if (last != null && last > 0) {
                Alerts.send("whole", p.survey, "Plan " + p.survey + " is whole again");
            }
            return;
        }
        if (p.finished && (last == null || bad > last)) {
            StringBuilder where = new StringBuilder();
            try {
                World w = world(p.dimension);
                for (Job j : jobs(p.survey, 3)) {
                    IBlockState now = w.getBlockState(j.pos);
                    where.append(where.length() == 0 ? "" : "; ").append(j.pos.getX()).append(' ').append(j.pos.getY()).append(' ')
                            .append(j.pos.getZ()).append(" should be ").append("dig".equals(j.kind) ? "empty" : j.block)
                            .append(", is ").append(now.getBlock() == Blocks.AIR ? "empty" : nameOf(now));
                }
            } catch (PlanException ignored) {
                // just the count then
            }
            Alerts.send("drift", p.survey, "Plan " + p.survey + ": " + bad + " block(s) no longer match" + (where.length() > 0 ? " - " + where : ""));
        }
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
                    classify(w, at, s, s.blocks[s.index(x, y, z)], r);
                }
            }
        }
        return r;
    }

    /** Returns the job kind for one cell, or null when right or unverified; counts it in r if given. */
    @Nullable
    private static String classify(World w, BlockPos at, Survey s, int idx, @Nullable Progress r) {
        BuildCheck check = BuildCheck.at(w, at, s.palette.get(idx), s.paletteFaces.get(idx), s, idx);
        if (check == BuildCheck.UNKNOWN) {
            if (r != null) r.unverified++;
            return null;
        }
        String kind = check.job;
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
                    String kind = classify(w, at, s, s.blocks[s.index(x, y, z)], null);
                    if (kind != null) {
                        out.add(new Job(at.toImmutable(), kind, nameOf(want), want.getBlock().getMetaFromState(want)));
                    }
                }
            }
        }
        return out;
    }

    /** Blocks still to place (empty cells and wrong blocks) in the whole shown plan, by "mod:block:meta", from loaded chunks. */
    public static Map<String, Integer> materials(String raw) throws PlanException {
        String name = existing(raw);
        PlacedPlan p = data().get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        Survey s = survey(name);
        World w = world(p.dimension);
        Map<String, Integer> out = new java.util.TreeMap<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    IBlockState want = s.getState(x, y, z);
                    if (Survey.isIgnored(want) || want.getBlock() == Blocks.AIR) {
                        continue;
                    }
                    at.setPos(p.anchor.getX() + x, p.anchor.getY() + y, p.anchor.getZ() + z);
                    if (!w.isBlockLoaded(at)) {
                        continue;
                    }
                    String kind = classify(w, at, s, s.blocks[s.index(x, y, z)], null);
                    if ("place".equals(kind) || "replace".equals(kind)) {
                        out.merge(nameOf(want) + ":" + want.getBlock().getMetaFromState(want), 1, Integer::sum);
                    }
                }
            }
        }
        return out;
    }

    /** The item that places a block, as "mod:item@damage" (Plethora's findItem form), or null if it has none. */
    @Nullable
    public static String itemKey(IBlockState state) {
        return itemKey(tekxit.projectbench.client.MaterialList.itemFor(state));
    }

    @Nullable
    public static String itemKey(net.minecraft.item.ItemStack st) {
        if (st.isEmpty() || st.getItem().getRegistryName() == null) {
            return null;
        }
        return st.getItem().getRegistryName() + "@" + st.getItemDamage();
    }

    public static final class OrderPreview {
        public int unidentified;
        public final Map<String, Integer> confirmed = new java.util.TreeMap<>();
        public final Map<String, Integer> unchecked = new java.util.TreeMap<>();

        private void count(String key, int units, BuildCheck check) {
            if (check == BuildCheck.UNKNOWN) unchecked.merge(key, units, Integer::sum);
            else if (check == BuildCheck.PLACE || check == BuildCheck.REPLACE) confirmed.merge(key, units, Integer::sum);
        }

        public Map<String, Integer> combined() {
            Map<String, Integer> items = new java.util.TreeMap<>(confirmed);
            unchecked.forEach((key, count) -> items.merge(key, count, Integer::sum));
            return items;
        }
    }

    /** Preserve the conservative flat map used by existing ComputerCraft scripts. */
    public static Map<String, Integer> itemsNeeded(String raw) throws PlanException {
        return orderPreview(raw).combined();
    }

    public static OrderPreview orderPreview(String raw) throws PlanException {
        String name = existing(raw);
        PlacedPlan p = data().get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        return orderPreview(survey(name), world(p.dimension), p.anchor);
    }

    public static OrderPreview orderPreview(Survey s, World w, BlockPos anchor) {
        String[] keys = new String[s.palette.size()];
        for (int i = 0; i < keys.length; i++) {
            IBlockState st = s.palette.get(i);
            keys[i] = Survey.isIgnored(st) || st.getBlock() == Blocks.AIR ? null : itemKey(s.itemFor(i));
        }
        OrderPreview out = new OrderPreview();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    if (keys[idx] == null) {
                        IBlockState state = s.palette.get(idx);
                        if (state.getBlock().hasTileEntity(state) && PartIdentity.supports(state)) out.unidentified++;
                        continue;
                    }
                    at.setPos(anchor.getX() + x, anchor.getY() + y, anchor.getZ() + z);
                    boolean loaded = BuildCheck.canInspect(w, at);
                    if (s.paletteParts.containsKey(idx)) {
                        PartIdentity.materials(s, idx, w, at, true, loaded, (key, check) -> out.count(key, 1, check));
                        continue;
                    }
                    IBlockState want = s.palette.get(idx);
                    BuildCheck check = loaded ? BuildCheck.at(w, at, want, s.paletteFaces.get(idx), s, idx) : BuildCheck.UNKNOWN;
                    out.count(keys[idx], MaterialList.unitsFor(want), check);
                }
            }
        }
        return out;
    }

    /** One palette entry of a turtle build job (build.lua's format). */
    public static final class BuildEntry {
        public String item;
        public int damage = -1;
        public String block;
        public int bmeta = -1;
        public String face;
    }

    /** The shown plan as a turtle build job: palette and run-length layers, in world coordinates. */
    public static final class BuildJob {
        public String name;
        public int x0;
        public int z0;
        public int w;
        public int d;
        public final List<BuildEntry> palette = new ArrayList<>();
        public final Map<Integer, String> layers = new java.util.LinkedHashMap<>();
        public final List<String> noItem = new ArrayList<>();
    }

    @SuppressWarnings({"rawtypes"})
    public static BuildJob buildJob(String raw) throws PlanException {
        String name = existing(raw);
        PlacedPlan p = data().get(name);
        if (p == null) {
            throw new PlanException("Plan '" + name + "' is not shown");
        }
        Survey s = survey(name);
        BuildJob job = new BuildJob();
        job.name = name;
        job.x0 = p.anchor.getX();
        job.z0 = p.anchor.getZ();
        job.w = s.sizeX;
        job.d = s.sizeZ;
        int[] pal = new int[s.palette.size()];   // survey palette -> job palette (1-based, 0 = keep)
        for (int i = 0; i < pal.length; i++) {
            IBlockState st = s.palette.get(i);
            if (Survey.isIgnored(st)) {
                continue;
            }
            BuildEntry e = new BuildEntry();
            if (st.getBlock() == Blocks.AIR) {
                e.item = "minecraft:air";
                e.block = "minecraft:air";
            } else {
                net.minecraft.item.ItemStack it = s.itemFor(i);
                if (it.isEmpty() || it.getItem().getRegistryName() == null) {
                    job.noItem.add(nameOf(st));
                    continue; // nothing places it: leave those cells alone
                }
                e.item = it.getItem().getRegistryName().toString();
                e.damage = it.getItemDamage();
                e.block = nameOf(st);
                net.minecraft.block.properties.IProperty facing = tekxit.projectbench.util.BlockStateHelper.getProperty(st, "facing");
                Object f = facing == null ? null : st.getValue(facing);
                if (s.paletteFaces.containsKey(i)) {
                    f = net.minecraft.util.EnumFacing.byName(s.paletteFaces.get(i)); // facing kept in the machine's data
                }
                if (f instanceof net.minecraft.util.EnumFacing && ((net.minecraft.util.EnumFacing) f).getAxis().isHorizontal()) {
                    e.face = ((net.minecraft.util.EnumFacing) f).getName();
                } else {
                    e.bmeta = st.getBlock().getMetaFromState(st);
                }
            }
            job.palette.add(e);
            pal[i] = job.palette.size();
        }
        for (int y = 0; y < s.sizeY; y++) {
            StringBuilder sb = new StringBuilder();
            int prev = -1;
            int count = 0;
            boolean any = false;
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int v = pal[s.blocks[s.index(x, y, z)]];
                    any |= v != 0;
                    if (v == prev) {
                        count++;
                    } else {
                        if (prev >= 0) {
                            sb.append(sb.length() == 0 ? "" : ",").append(count).append(':').append(prev);
                        }
                        prev = v;
                        count = 1;
                    }
                }
            }
            sb.append(sb.length() == 0 ? "" : ",").append(count).append(':').append(prev);
            if (any) {
                job.layers.put(p.anchor.getY() + y, sb.toString());
            }
        }
        return job;
    }

    /**
     * A Planning Bench layout as a placeable plan. The layout comes from a built-in template
     * (template = "refinery"), else from the Planning Document in the player's hand or on a Planning
     * Bench (or Simulation Station) within 8 blocks of near.
     */
    public static tekxit.projectbench.sim.LineToPlan.Result fromLayout(String raw, @Nullable String template, World world, BlockPos near,
                                                                       @Nullable net.minecraft.item.ItemStack held, String author) throws PlanException {
        String name = SurveyStore.cleanName(raw);
        if (name == null) {
            throw new PlanException("That name can't be used");
        }
        tekxit.projectbench.sim.Plan layout = null;
        if (template != null) {
            for (tekxit.projectbench.sim.Templates.Entry e : tekxit.projectbench.sim.Templates.list()) {
                if (e.id().equalsIgnoreCase(template) || e.name.equalsIgnoreCase(template)) {
                    layout = e.load();
                }
            }
            if (layout == null) {
                throw new PlanException("No layout called " + template + " (have: " + String.join(", ", tekxit.projectbench.sim.LineToPlan.templates()) + ")");
            }
        } else if (held != null && held.getItem() instanceof tekxit.projectbench.item.ItemPlanningDocument) {
            layout = tekxit.projectbench.item.ItemPlanningDocument.getPlan(held);
        } else {
            double best = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.getAllInBoxMutable(near.add(-8, -8, -8), near.add(8, 8, 8))) {
                net.minecraft.tileentity.TileEntity te = world.getTileEntity(p);
                if (te instanceof tekxit.projectbench.block.TileDocumentHolder && ((tekxit.projectbench.block.TileDocumentHolder) te).hasDocument()) {
                    double d = p.distanceSq(near);
                    if (d < best) {
                        best = d;
                        layout = ((tekxit.projectbench.block.TileDocumentHolder) te).getPlan();
                    }
                }
            }
            if (layout == null) {
                throw new PlanException("Hold a Planning Document, stand near a Planning Bench with one on it, or name a layout ("
                        + String.join(", ", tekxit.projectbench.sim.LineToPlan.templates()) + ")");
            }
        }
        if (layout.nodes.isEmpty()) {
            throw new PlanException("That layout is empty");
        }
        tekxit.projectbench.sim.LineToPlan.Result r = tekxit.projectbench.sim.LineToPlan.convert(layout, name, author, near);
        r.survey.dimension = world.provider.getDimension();
        try {
            SurveyStore.save(r.survey);
        } catch (java.io.IOException e) {
            throw new PlanException("Could not save: " + e.getMessage());
        }
        return r;
    }

    /** Survey a box in the world into a plan (Schematica's /schematicaSave). */
    public static Survey save(String raw, World world, BlockPos a, BlockPos b, String author) throws PlanException {
        String name = SurveyStore.cleanName(raw);
        if (name == null) {
            throw new PlanException("That name can't be used");
        }
        int sx = Math.abs(a.getX() - b.getX()) + 1;
        int sy = Math.abs(a.getY() - b.getY()) + 1;
        int sz = Math.abs(a.getZ() - b.getZ()) + 1;
        if (Math.max(sx, Math.max(sy, sz)) > tekxit.projectbench.PBConfig.maxSurveySide || (long) sx * sy * sz > tekxit.projectbench.PBConfig.maxSurveyVolume) {
            throw new PlanException("Too big: " + sx + " x " + sy + " x " + sz + " (limits in the Project Bench config)");
        }
        Survey s = Survey.capture(world, a, b, name, author);
        try {
            SurveyStore.save(s);
        } catch (java.io.IOException e) {
            throw new PlanException("Could not save: " + e.getMessage());
        }
        return s;
    }

    /** Move a plan's file into surveys/removed/ (nothing is deleted; move it back to restore). */
    public static void delete(String raw) throws PlanException {
        String name = existing(raw);
        hide(name);
        java.io.File from = new java.io.File(SurveyStore.folder(), name + SurveyStore.EXTENSION);
        java.io.File dir = new java.io.File(SurveyStore.folder(), "removed");
        dir.mkdirs();
        java.io.File to = new java.io.File(dir, name + "-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date()) + SurveyStore.EXTENSION);
        if (!from.renameTo(to)) {
            throw new PlanException("Could not move " + from + " to " + to);
        }
        SurveyStore.clearCache();
    }

    /** Swap every "from" block for "to" in a plan (Schematica's /schematicaReplace). Blocks as mod:block or mod:block:meta. */
    @SuppressWarnings("deprecation")
    public static int replace(String raw, String from, String to) throws PlanException {
        String name = existing(raw);
        Survey s = survey(name);
        IBlockState toState = parseState(to);
        String[] f = from.split(":");
        net.minecraft.block.Block fromBlock = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new ResourceLocation(f[0] + ":" + (f.length > 1 ? f[1] : "")));
        if (fromBlock == null) {
            throw new PlanException("Unknown block " + from);
        }
        int fromMeta = f.length > 2 ? Integer.parseInt(f[2]) : -1;
        boolean[] hit = new boolean[s.palette.size()];
        for (int i = 0; i < hit.length; i++) {
            IBlockState st = s.palette.get(i);
            hit[i] = st.getBlock() == fromBlock && (fromMeta < 0 || st.getBlock().getMetaFromState(st) == fromMeta);
        }
        int idx = s.palette.indexOf(toState);
        if (idx < 0) {
            idx = s.palette.size();
            s.palette.add(toState);
        }
        int n = 0;
        for (int i = 0; i < s.blocks.length; i++) {
            if (s.blocks[i] < hit.length && hit[s.blocks[i]]) {
                s.blocks[i] = idx;
                n++;
            }
        }
        if (n > 0) {
            try {
                SurveyStore.save(s);
            } catch (java.io.IOException e) {
                throw new PlanException("Could not save: " + e.getMessage());
            }
            SURVEYS.remove(name);
        }
        return n;
    }

    @SuppressWarnings("deprecation")
    public static IBlockState parseState(String text) throws PlanException {
        String[] p = text.split(":");
        String id = p.length == 1 ? "minecraft:" + p[0] : p[0] + ":" + p[1];
        net.minecraft.block.Block b = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (b == null || (b == Blocks.AIR && !id.equals("minecraft:air"))) {
            throw new PlanException("Unknown block " + text);
        }
        try {
            return p.length > 2 ? b.getStateFromMeta(Integer.parseInt(p[2])) : b.getDefaultState();
        } catch (NumberFormatException e) {
            throw new PlanException("Bad meta in " + text);
        }
    }

    /** A turned or flipped copy of a plan, saved as NAME_tN; returns the new name. */
    public static String transform(String raw, boolean rotate, net.minecraft.util.EnumFacing axis) throws PlanException {
        String name = existing(raw);
        Survey t = rotate ? tekxit.projectbench.survey.SurveyTransform.rotate(survey(name), axis)
                : tekxit.projectbench.survey.SurveyTransform.flip(survey(name), axis);
        String base = name.replaceFirst("_t[0-9]+$", "");
        if (base.length() > 42) {
            base = base.substring(0, 42);
        }
        for (int i = 1; i < 1000; i++) {
            String n = base + "_t" + i;
            if (!SurveyStore.exists(n)) {
                t.name = n;
                try {
                    SurveyStore.save(t);
                } catch (java.io.IOException e) {
                    throw new PlanException("Could not save: " + e.getMessage());
                }
                return n;
            }
        }
        throw new PlanException("Too many turned copies of " + name);
    }

    /** The plan as a Schematica ".schematic" file. */
    public static byte[] export(String raw) throws PlanException {
        try {
            return tekxit.projectbench.survey.SchematicFormats.writeAlpha(survey(existing(raw)));
        } catch (java.io.IOException e) {
            throw new PlanException("Could not write: " + e.getMessage());
        }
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
                ProjectBench.NETWORK.sendTo(new tekxit.projectbench.network.PacketCapabilities(), (EntityPlayerMP) event.player);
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
        if (ticks % (20 * tekxit.projectbench.PBConfig.watchSeconds) < 100) {
            checkWatched(d);
        }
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
        WATCH_STATE.clear();
        SURVEYS.clear();
        SURVEY_STAMPS.clear();
    }
}
