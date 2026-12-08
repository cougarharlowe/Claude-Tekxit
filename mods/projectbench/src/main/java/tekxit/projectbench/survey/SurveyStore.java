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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Surveys live on the server, in the world's own folder: world/projectbench/surveys/NAME.pbs
 * (gzip-compressed NBT). Server side only.
 */
public final class SurveyStore {

    public static final String EXTENSION = ".pbs";

    private SurveyStore() {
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

    public static boolean exists(String name) {
        return new File(folder(), name + EXTENSION).isFile();
    }

    public static void save(Survey survey) throws IOException {
        File target = new File(folder(), survey.name + EXTENSION);
        File tmp = new File(folder(), survey.name + EXTENSION + ".tmp");
        try (OutputStream out = new FileOutputStream(tmp)) {
            CompressedStreamTools.writeCompressed(survey.writeToNBT(), out);
        }
        if (target.exists() && !target.delete()) {
            throw new IOException("Can't replace " + target);
        }
        if (!tmp.renameTo(target)) {
            throw new IOException("Can't rename " + tmp + " to " + target);
        }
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

    public static List<String> list() {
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
