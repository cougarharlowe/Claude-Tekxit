package tekxit.projectbench.survey;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.DimensionManager;
import tekxit.projectbench.ProjectBench;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Surveys live on the server, in the world's own folder: world/projectbench/surveys/NAME.pbs
 * (gzip-compressed NBT). Server side only.
 */
public final class SurveyStore {

    public static final String EXTENSION = ".pbs";

    /** Summaries and client copies, keyed by name, dropped when the file changes. */
    private static final Map<String, Cached> CACHE = new HashMap<>();

    private static final class Cached {
        final long modified;
        final SurveySummary summary;
        byte[] clientBytes;

        Cached(long modified, SurveySummary summary) {
            this.modified = modified;
            this.summary = summary;
        }
    }

    private SurveyStore() {
    }

    @Nullable
    private static Cached cached(String name) {
        File f = new File(folder(), name + EXTENSION);
        if (!f.isFile()) {
            CACHE.remove(name);
            return null;
        }
        Cached c = CACHE.get(name);
        if (c != null && c.modified == f.lastModified()) {
            return c;
        }
        Survey s = load(name);
        if (s == null) {
            return null;
        }
        c = new Cached(f.lastModified(), SurveySummary.of(s));
        CACHE.put(name, c);
        return c;
    }

    @Nullable
    public static SurveySummary summary(String name) {
        Cached c = cached(name);
        return c == null ? null : c.summary;
    }

    public static List<SurveySummary> summaries() {
        List<SurveySummary> out = new ArrayList<>();
        for (String n : list()) {
            SurveySummary s = summary(n);
            if (s != null) {
                out.add(s);
            }
        }
        return out;
    }

    /**
     * The survey as players' games get it: compressed NBT without tile entity data, so chest
     * contents inside a surveyed area never leave the server.
     */
    @Nullable
    public static byte[] clientBytes(String name) {
        Cached c = cached(name);
        if (c == null) {
            return null;
        }
        if (c.clientBytes == null) {
            Survey s = load(name);
            if (s == null) {
                return null;
            }
            NBTTagCompound tag = s.writeToNBT();
            // Only text the printer copies (signs, command blocks) goes to players; chest contents stay here.
            net.minecraft.nbt.NBTTagList keep = new net.minecraft.nbt.NBTTagList();
            net.minecraft.nbt.NBTTagList all = tag.getTagList("Tiles", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < all.tagCount(); i++) {
                NBTTagCompound t = all.getCompoundTagAt(i);
                String id = t.getString("id");
                if (id.equals("minecraft:sign") || id.endsWith("command_block")) {
                    keep.appendTag(t);
                }
            }
            tag.setTag("Tiles", keep);
            tag.removeTag("Entities");
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                CompressedStreamTools.writeCompressed(tag, bos);
                c.clientBytes = bos.toByteArray();
            } catch (IOException e) {
                ProjectBench.LOGGER.error("Could not pack survey {}", name, e);
                return null;
            }
        }
        return c.clientBytes;
    }

    /** Forget everything cached; the next look reads the files again. */
    public static void clearCache() {
        CACHE.clear();
    }

    public static File folder() {
        File root = DimensionManager.getCurrentSaveRootDirectory();
        if (root == null) {
            throw new IllegalStateException("No world is loaded");
        }
        File dir = new File(new File(root, "projectbench"), "surveys");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IllegalStateException("Can't create " + dir);
        }
        return dir;
    }

    /** Letters, digits, space, dash, dot and underscore; at most 48 characters; null if nothing is left. */
    @Nullable
    public static String cleanName(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.replaceAll("[^A-Za-z0-9 _.\\-]", "_").trim();
        while (s.startsWith(".")) {
            s = s.substring(1);
        }
        if (s.length() > 48) {
            s = s.substring(0, 48).trim();
        }
        return s.isEmpty() ? null : s;
    }

    /** The survey file's last change time, or 0 if there is no such survey. */
    public static long stamp(String name) {
        File f = new File(folder(), name + EXTENSION);
        return f.isFile() ? f.lastModified() : 0L;
    }

    public static boolean exists(String name) {
        return new File(folder(), name + EXTENSION).isFile();
    }

    /** Give an uploaded file a distinct name without losing the suffix to cleanName's limit. */
    public static String availableName(String name, java.util.function.Predicate<String> exists) throws IOException {
        if (!exists.test(name)) return name;
        for (int i = 2; i <= 9999; i++) {
            String suffix = "-" + i;
            String candidate = name.substring(0, Math.min(name.length(), 48 - suffix.length())).trim() + suffix;
            if (!exists.test(candidate)) return candidate;
        }
        throw new IOException("Too many copies of " + name);
    }

    public static void save(Survey survey) throws IOException {
        File target = new File(folder(), survey.name + EXTENSION);
        File tmp = new File(folder(), survey.name + EXTENSION + ".tmp");
        try (OutputStream out = new FileOutputStream(tmp)) {
            CompressedStreamTools.writeCompressed(survey.writeToNBT(), out);
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        CACHE.remove(survey.name);
    }

    @Nullable
    public static Survey load(String name) {
        File f = new File(folder(), name + EXTENSION);
        if (!f.isFile()) {
            return null;
        }
        try (InputStream in = new FileInputStream(f)) {
            NBTTagCompound tag = CompressedStreamTools.readCompressed(in);
            return Survey.readFromNBT(tag);
        } catch (IOException | RuntimeException e) {
            ProjectBench.LOGGER.error("Could not read survey {}", f, e);
            return null;
        }
    }

    /**
     * Schematica, MCEdit, WorldEdit or structure block files dropped into the surveys folder become
     * plans; the originals move to surveys/imported/.
     */
    private static void importDropped() {
        File[] dropped = folder().listFiles((dir, n) -> n.toLowerCase().endsWith(".schematic") || n.toLowerCase().endsWith(".nbt"));
        if (dropped == null) {
            return;
        }
        for (File f : dropped) {
            String name = cleanName(f.getName().replaceFirst("(?i)\\.(schematic|nbt)$", ""));
            if (name == null || exists(name)) {
                continue;
            }
            try {
                byte[] bytes = java.nio.file.Files.readAllBytes(f.toPath());
                Survey s = SchematicFormats.readFile(bytes, name);
                save(s);
                File dir = new File(folder(), "imported");
                dir.mkdirs();
                if (!f.renameTo(new File(dir, f.getName()))) {
                    ProjectBench.LOGGER.warn("Imported {} but could not move it to {}", f, dir);
                }
                ProjectBench.LOGGER.info("Imported {} as plan {} ({} x {} x {})", f.getName(), name, s.sizeX, s.sizeY, s.sizeZ);
            } catch (IOException | RuntimeException e) {
                ProjectBench.LOGGER.error("Could not import {}", f, e);
            }
        }
    }

    public static List<String> list() {
        importDropped();
        List<String> names = new ArrayList<>();
        File[] files = folder().listFiles((dir, n) -> n.endsWith(EXTENSION));
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                names.add(n.substring(0, n.length() - EXTENSION.length()));
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }
}
