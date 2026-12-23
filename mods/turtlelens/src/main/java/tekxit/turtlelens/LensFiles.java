package tekxit.turtlelens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.common.DimensionManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Everything this mod writes lives in &lt;world&gt;/turtlelens/, where Claude reads it from the PC:
 * &lt;computer id&gt;/&lt;time&gt;-sketch.png and .json, &lt;computer id&gt;/&lt;time&gt;-photo.png, turtles.json,
 * notes.json and registry/. Files are written to a temporary name and moved into place.
 */
public final class LensFiles {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private LensFiles() {
    }

    public static File root() {
        File world = DimensionManager.getCurrentSaveRootDirectory();
        File dir = new File(world, "turtlelens");
        dir.mkdirs();
        return dir;
    }

    /** Path relative to the world folder, the form given back to Lua and to Claude. */
    public static String relative(File f) {
        File world = DimensionManager.getCurrentSaveRootDirectory();
        String w = world.getAbsolutePath(), p = f.getAbsolutePath();
        String rel = p.startsWith(w) ? p.substring(w.length() + 1) : p;
        return rel.replace('\\', '/');
    }

    public static File computerDir(int computerId) {
        File dir = new File(root(), String.valueOf(computerId));
        dir.mkdirs();
        return dir;
    }

    /** As writeJson, on one line (no pretty printing). */
    public static void writeCompactJson(File target, Object value) throws IOException {
        target.getParentFile().mkdirs();
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(tmp.toPath()), StandardCharsets.UTF_8)) {
            COMPACT.toJson(value, w);
        }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void writeJson(File target, Object value) throws IOException {
        target.getParentFile().mkdirs();
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(tmp.toPath()), StandardCharsets.UTF_8)) {
            GSON.toJson(value, w);
        }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void writePng(File target, BufferedImage image) throws IOException {
        target.getParentFile().mkdirs();
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        if (!ImageIO.write(image, "png", tmp)) throw new IOException("no PNG writer");
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void writeBytes(File target, byte[] bytes) throws IOException {
        target.getParentFile().mkdirs();
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        Files.write(tmp.toPath(), bytes);
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
