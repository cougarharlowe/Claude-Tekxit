package tekxit.projectbench.plan;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.PartIdentity;
import tekxit.projectbench.survey.SurveyStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Editing a plan from the game.
 * <ul>
 * <li>Edit mode ({@code /pbplan edit <plan> on}): every block a player places or breaks inside the
 * shown plan changes the plan at once (the file is saved within a second and everyone's ghost
 * follows). Turtles and machines don't count. Each change is written to
 * projectbench/edits/PLAN.log.</li>
 * <li>Take edits ({@code /pbplan takeedits <plan> [save-as]}): everything in the plan's box that is
 * different from the snapshot taken when edit mode was turned on (or the last take) goes into the
 * plan, whoever or whatever changed it.</li>
 * </ul>
 * Before a plan file is changed the first time in an edit session, its old version is copied to
 * surveys/history/PLAN-DATE.pbs. Nothing is deleted.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlanEdits {

    public static final String BASE = "edit-base";

    public static final class Taken {
        public String plan;
        public int changed;
        public String history;
        public String base;
    }

    private static final Set<String> DIRTY = new LinkedHashSet<>();
    private static final Set<String> BACKED_UP = new LinkedHashSet<>();
    private static int ticks;

    private PlanEdits() {
    }

    private static File dir(String sub) throws PlanControl.PlanException {
        File root = DimensionManager.getCurrentSaveRootDirectory();
        if (root == null) {
            throw new PlanControl.PlanException("No world is loaded");
        }
        File d = sub.equals("history") ? new File(SurveyStore.folder(), "history") : new File(new File(root, "projectbench"), sub);
        if (!d.isDirectory() && !d.mkdirs()) {
            throw new PlanControl.PlanException("Can't create " + d);
        }
        return d;
    }

    private static String now() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
    }

    /** Copy the plan's file to surveys/history/ (once per edit session); returns the copy's name. */
    public static String backup(String plan) throws PlanControl.PlanException {
        File from = new File(SurveyStore.folder(), plan + SurveyStore.EXTENSION);
        String name = plan + "-" + now();
        File to = new File(dir("history"), name + SurveyStore.EXTENSION);
        try {
            Files.copy(from.toPath(), to.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
        } catch (IOException e) {
            throw new PlanControl.PlanException("Could not keep the old version: " + e.getMessage());
        }
        BACKED_UP.add(plan);
        return name;
    }

    /** Old versions of a plan, oldest first. */
    public static List<String> history(String raw) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        List<String> out = new ArrayList<>();
        File[] files = dir("history").listFiles((d, n) -> n.startsWith(plan + "-") && n.endsWith(SurveyStore.EXTENSION));
        if (files != null) {
            for (File f : files) {
                out.add(f.getName().substring(0, f.getName().length() - SurveyStore.EXTENSION.length()));
            }
        }
        Collections.sort(out);
        return out;
    }

    public static PlacedPlan setEdit(String raw, boolean on) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        PlacedPlan p = PlanControl.shown(plan);
        if (p == null) {
            throw new PlanControl.PlanException("Plan '" + plan + "' is not shown");
        }
        if (on && !p.edit) {
            Snapshots.take(plan, BASE);
            BACKED_UP.remove(plan);
        }
        if (!on) {
            saveNow(plan);
        }
        return PlanControl.putShown(p.withEdit(on));
    }

    // ------------------------------------------------------------------ live edits

    private static void edit(World world, BlockPos pos, IBlockState now, String who) {
        PlacedPlans d = PlacedPlans.get(world.getMinecraftServer().getWorld(0));
        int dim = world.provider.getDimension();
        for (PlacedPlan p : d.snapshot()) {
            if (!p.edit || p.dimension != dim) {
                continue;
            }
            Survey s;
            try {
                s = PlanControl.survey(p.survey);
            } catch (PlanControl.PlanException e) {
                continue;
            }
            int x = pos.getX() - p.anchor.getX();
            int y = pos.getY() - p.anchor.getY();
            int z = pos.getZ() - p.anchor.getZ();
            if (x < 0 || y < 0 || z < 0 || x >= s.sizeX || y >= s.sizeY || z >= s.sizeZ) {
                continue;
            }
            IBlockState old = s.getState(x, y, z);
            String parts = PartIdentity.read(world, pos, now);
            if (old == now && (parts == null || parts.equals(s.paletteParts.get(s.blocks[s.index(x, y, z)])))) {
                continue;
            }
            try {
                if (!BACKED_UP.contains(p.survey)) {
                    backup(p.survey);
                }
            } catch (PlanControl.PlanException e) {
                ProjectBench.LOGGER.warn("Edit mode: {}", e.getMessage());
                continue; // never change a plan whose old version couldn't be kept
            }
            boolean tile = now.getBlock().hasTileEntity(now);
            set(s, x, y, z, now, tile ? tekxit.projectbench.survey.ModCompat.pickItem(world, pos, now) : null,
                    tile ? tekxit.projectbench.survey.ModCompat.tileFacing(world, pos, now) : null, parts);
            DIRTY.add(p.survey);
            log(p.survey, who + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + describe(old) + " -> " + describe(now));
        }
    }

    /** Sets one cell, keeping which item placed it (a pipe's type) and a machine's facing. */
    private static void set(Survey s, int x, int y, int z, IBlockState st, @javax.annotation.Nullable String item,
                            @javax.annotation.Nullable String face, @javax.annotation.Nullable String parts) {
        item = PartIdentity.primary(item, parts);
        int i = -1;
        for (int k = 0; k < s.palette.size() && i < 0; k++) {
            if (s.palette.get(k) == st && java.util.Objects.equals(s.paletteItems.get(k), item)
                    && java.util.Objects.equals(s.paletteParts.get(k), parts)
                    && java.util.Objects.equals(s.paletteFaces.get(k), face)) {
                i = k;
            }
        }
        if (i < 0) {
            i = s.palette.size();
            s.palette.add(st);
            if (parts != null) s.paletteParts.put(i, parts);
            if (item != null) {
                s.paletteItems.put(i, item);
            }
            if (face != null) {
                s.paletteFaces.put(i, face);
            }
        }
        s.blocks[s.index(x, y, z)] = i;
    }

    private static String describe(IBlockState st) {
        if (Survey.isIgnored(st)) {
            return "(not in plan)";
        }
        ResourceLocation rl = st.getBlock().getRegistryName();
        return (rl == null ? "?" : rl.toString()) + ":" + st.getBlock().getMetaFromState(st);
    }

    private static void log(String plan, String line) {
        try (FileWriter w = new FileWriter(new File(dir("edits"), plan + ".log"), true)) {
            w.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + " " + line + "\n");
        } catch (IOException | PlanControl.PlanException e) {
            ProjectBench.LOGGER.warn("Could not write the edit log for {}", plan);
        }
    }

    private static void saveNow(String plan) {
        if (!DIRTY.remove(plan)) {
            return;
        }
        try {
            SurveyStore.save(PlanControl.survey(plan));
        } catch (IOException | PlanControl.PlanException e) {
            ProjectBench.LOGGER.error("Edit mode: could not save {}", plan, e);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.PlaceEvent event) {
        if (event.getWorld().isRemote || event.getPlayer() == null || event.getPlayer() instanceof FakePlayer) {
            return;
        }
        if (event instanceof BlockEvent.MultiPlaceEvent) {
            for (BlockSnapshot snap : ((BlockEvent.MultiPlaceEvent) event).getReplacedBlockSnapshots()) {
                edit(event.getWorld(), snap.getPos(), event.getWorld().getBlockState(snap.getPos()), event.getPlayer().getName());
            }
        } else {
            edit(event.getWorld(), event.getPos(), event.getPlacedBlock(), event.getPlayer().getName());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getWorld().isRemote || event.getPlayer() == null || event.getPlayer() instanceof FakePlayer) {
            return;
        }
        edit(event.getWorld(), event.getPos(), Blocks.AIR.getDefaultState(), event.getPlayer().getName());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % 20 != 0 || DIRTY.isEmpty()) {
            return;
        }
        for (String plan : new ArrayList<>(DIRTY)) {
            saveNow(plan);
        }
    }

    // ------------------------------------------------------------------ take edits

    /**
     * Put into the plan every block in its box that differs from the edit base (the snapshot taken
     * when edit mode was turned on, or at the last take; else the newest snapshot).
     *
     * @param saveAs null: change the plan itself (its old version goes to history); else a new plan
     */
    public static Taken take(String raw, String saveAs) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        PlacedPlan p = PlanControl.shown(plan);
        if (p == null) {
            throw new PlanControl.PlanException("Plan '" + plan + "' is not shown");
        }
        List<String> snaps = Snapshots.list(plan);
        String base = null;
        for (String n : snaps) {
            if (n.contains(BASE)) {
                base = n;
            }
        }
        if (base == null && !snaps.isEmpty()) {
            base = snaps.get(snaps.size() - 1);
        }
        if (base == null) {
            throw new PlanControl.PlanException("No snapshot to compare with: turn edit mode on (or take a snapshot) before making changes");
        }
        Survey before;
        try (InputStream in = new FileInputStream(new File(new File(new File(new File(DimensionManager.getCurrentSaveRootDirectory(),
                "projectbench"), "snapshots"), plan), base + SurveyStore.EXTENSION))) {
            before = Survey.readFromNBT(CompressedStreamTools.readCompressed(in));
        } catch (IOException | RuntimeException e) {
            throw new PlanControl.PlanException("Could not read snapshot " + base + ": " + e.getMessage());
        }
        if (!before.origin.equals(p.anchor)) {
            throw new PlanControl.PlanException("The plan was moved since snapshot " + base + "; turn edit mode off and on again");
        }
        saveNow(plan);
        Survey s = PlanControl.survey(plan);
        World w = PlanControl.worldFor(p.dimension);
        Taken t = new Taken();
        t.base = base;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        List<int[]> changed = new ArrayList<>();
        List<IBlockState> states = new ArrayList<>();
        List<String[]> extra = new ArrayList<>(); // per change: placing item, machine facing
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    at.setPos(p.anchor.getX() + x, p.anchor.getY() + y, p.anchor.getZ() + z);
                    if (!w.isBlockLoaded(at)) {
                        continue;
                    }
                    IBlockState now = w.getBlockState(at);
                    IBlockState was = before.getState(x, y, z);
                    boolean same = now.getBlock() == was.getBlock() && now.getBlock().getMetaFromState(now) == was.getBlock().getMetaFromState(was);
                    IBlockState planned = s.getState(x, y, z);
                    String parts = now.getBlock().hasTileEntity(now) ? PartIdentity.read(w, at, now) : null;
                    if (parts != null && !parts.equals(before.paletteParts.get(before.blocks[before.index(x, y, z)]))) same = false;
                    if (!same && (planned != now || (parts != null && !parts.equals(s.paletteParts.get(s.blocks[s.index(x, y, z)]))))) {
                        changed.add(new int[]{x, y, z});
                        states.add(now);
                        boolean tile = now.getBlock().hasTileEntity(now);
                        BlockPos here = at.toImmutable();
                        extra.add(new String[]{tile ? tekxit.projectbench.survey.ModCompat.pickItem(w, here, now) : null,
                                tile ? tekxit.projectbench.survey.ModCompat.tileFacing(w, here, now) : null, parts});
                    }
                }
            }
        }
        t.changed = changed.size();
        String target = saveAs == null ? plan : SurveyStore.cleanName(saveAs);
        if (target == null) {
            throw new PlanControl.PlanException("That name can't be used");
        }
        if (changed.isEmpty() && saveAs == null) {
            t.plan = plan;
            return t;
        }
        if (saveAs == null) {
            t.history = backup(plan);
        } else if (SurveyStore.exists(target)) {
            throw new PlanControl.PlanException("There is already a plan called " + target);
        }
        Survey out = saveAs == null ? s : SurveyStore.load(plan);
        if (out == null) {
            throw new PlanControl.PlanException("Could not read " + plan);
        }
        out.name = target;
        for (int i = 0; i < changed.size(); i++) {
            int[] c = changed.get(i);
            set(out, c[0], c[1], c[2], states.get(i), extra.get(i)[0], extra.get(i)[1], extra.get(i)[2]);
            log(target, "take-edits " + (p.anchor.getX() + c[0]) + " " + (p.anchor.getY() + c[1]) + " " + (p.anchor.getZ() + c[2]) + " -> " + describe(states.get(i)));
        }
        try {
            SurveyStore.save(out);
        } catch (IOException e) {
            throw new PlanControl.PlanException("Could not save: " + e.getMessage());
        }
        if (saveAs == null) {
            Snapshots.take(plan, BASE); // the next take starts from here
        }
        t.plan = target;
        return t;
    }
}
