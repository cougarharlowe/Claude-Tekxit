package tekxit.projectbench.plan;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Undo for builds: a snapshot is the world inside a shown plan's box, saved before work starts
 * (turtles take one automatically through planserver), in projectbench/snapshots/PLAN/DATE.pbs.
 * Undo puts the blocks back as they were in a snapshot, after first taking a new snapshot, so an
 * undo can itself be undone. Nothing is ever deleted.
 *
 * Undo only touches blocks that differ from the snapshot. It never touches computers and turtles,
 * or blocks inside a no-dig zone. A container it replaces drops what it holds; a container it puts
 * back comes back empty (so nothing is doubled).
 */
public final class Snapshots {

    public static final class Result {
        public String snapshot;
        public String before;
        public int changed;
        public int skipped;
        public int unloaded;
    }

    private Snapshots() {
    }

    private static File folder(String plan) throws PlanControl.PlanException {
        File root = DimensionManager.getCurrentSaveRootDirectory();
        if (root == null) {
            throw new PlanControl.PlanException("No world is loaded");
        }
        File dir = new File(new File(new File(root, "projectbench"), "snapshots"), plan);
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new PlanControl.PlanException("Can't create " + dir);
        }
        return dir;
    }

    /** Snapshot names, oldest first. */
    public static List<String> list(String raw) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        List<String> out = new ArrayList<>();
        File[] files = folder(plan).listFiles((d, n) -> n.endsWith(SurveyStore.EXTENSION));
        if (files != null) {
            for (File f : files) {
                out.add(f.getName().substring(0, f.getName().length() - SurveyStore.EXTENSION.length()));
            }
        }
        out.sort(String::compareTo);
        return out;
    }

    /** Save the world inside the shown plan's box; returns the snapshot's name. */
    public static String take(String raw, String why) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        PlacedPlan p = PlanControl.shown(plan);
        if (p == null) {
            throw new PlanControl.PlanException("Plan '" + plan + "' is not shown");
        }
        Survey s = PlanControl.survey(plan);
        World w = PlanControl.worldFor(p.dimension);
        BlockPos b = p.anchor.add(s.sizeX - 1, s.sizeY - 1, s.sizeZ - 1);
        String name = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
        if (why != null && !why.isEmpty()) {
            name += "-" + why.replaceAll("[^A-Za-z0-9_\\-]", "_");
        }
        File f = new File(folder(plan), name + SurveyStore.EXTENSION);
        int n = 1;
        while (f.exists()) {
            f = new File(folder(plan), name + "-" + (++n) + SurveyStore.EXTENSION);
        }
        Survey snap = Survey.capture(w, p.anchor, b, plan, "snapshot");
        try (OutputStream out = new FileOutputStream(f)) {
            CompressedStreamTools.writeCompressed(snap.writeToNBT(), out);
        } catch (IOException e) {
            throw new PlanControl.PlanException("Could not save the snapshot: " + e.getMessage());
        }
        return f.getName().substring(0, f.getName().length() - SurveyStore.EXTENSION.length());
    }

    /** Put the blocks back as they were in a snapshot (the newest if name is null). */
    public static Result undo(String raw, String snapName) throws PlanControl.PlanException {
        String plan = PlanControl.existing(raw);
        PlacedPlan p = PlanControl.shown(plan);
        if (p == null) {
            throw new PlanControl.PlanException("Plan '" + plan + "' is not shown");
        }
        List<String> names = list(plan);
        if (names.isEmpty()) {
            throw new PlanControl.PlanException("No snapshots of " + plan);
        }
        String pick = snapName;
        if (pick == null) {
            pick = names.get(names.size() - 1);
        } else if (!names.contains(pick)) {
            throw new PlanControl.PlanException("No snapshot " + pick + " of " + plan + " (have: " + String.join(", ", names) + ")");
        }
        Survey snap;
        try (InputStream in = new FileInputStream(new File(folder(plan), pick + SurveyStore.EXTENSION))) {
            snap = Survey.readFromNBT(CompressedStreamTools.readCompressed(in));
        } catch (IOException | RuntimeException e) {
            throw new PlanControl.PlanException("Could not read snapshot " + pick + ": " + e.getMessage());
        }
        BlockPos origin = snap.origin;
        if (!origin.equals(p.anchor)) {
            throw new PlanControl.PlanException("Snapshot " + pick + " was taken with the plan at " + origin.getX() + " " + origin.getY()
                    + " " + origin.getZ() + "; show it there again to undo");
        }
        World w = PlanControl.worldFor(p.dimension);
        Result r = new Result();
        r.snapshot = pick;
        r.before = take(plan, "before-undo");
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < snap.sizeY; y++) {
            for (int z = 0; z < snap.sizeZ; z++) {
                for (int x = 0; x < snap.sizeX; x++) {
                    IBlockState want = snap.getState(x, y, z);
                    if (Survey.isIgnored(want)) {
                        continue;
                    }
                    at.setPos(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (!w.isBlockLoaded(at)) {
                        r.unloaded++;
                        continue;
                    }
                    IBlockState have = w.getBlockState(at);
                    if (have.getBlock() == want.getBlock() && have.getBlock().getMetaFromState(have) == want.getBlock().getMetaFromState(want)) {
                        continue;
                    }
                    ResourceLocation rl = have.getBlock().getRegistryName();
                    if ((rl != null && rl.getNamespace().equals("computercraft"))
                            || MarkerControl.zoneAt(p.dimension, at) != null) {
                        r.skipped++;
                        continue;
                    }
                    // Flag 3: neighbours hear of it, so cables, pipes and multiblocks reconnect.
                    w.setBlockState(at, want, 3);
                    NBTTagCompound tag = snap.tileAt(x, y, z);
                    if (tag != null) {
                        TileEntity te = w.getTileEntity(at);
                        if (te != null) {
                            NBTTagCompound copy = tag.copy();
                            for (String k : Arrays.asList("Items", "Inventory", "inventory", "items")) {
                                copy.removeTag(k);
                            }
                            // Modded machines keep items under many names (inv, input, patterns, upgrades):
                            // never put back what they held, or undo would copy items.
                            tekxit.projectbench.survey.ModCompat.stripItems(copy);
                            copy.setInteger("x", at.getX());
                            copy.setInteger("y", at.getY());
                            copy.setInteger("z", at.getZ());
                            try {
                                te.readFromNBT(copy);
                                te.markDirty();
                                IBlockState now = w.getBlockState(at);
                                w.notifyBlockUpdate(at, now, now, 3);
                            } catch (RuntimeException e) {
                                // the block is back; its settings could not be
                            }
                        }
                    }
                    r.changed++;
                }
            }
        }
        return r;
    }
}
