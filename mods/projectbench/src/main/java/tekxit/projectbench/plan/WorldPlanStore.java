package tekxit.projectbench.plan;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.DimensionManager;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.network.PacketWorldPlans;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;
import tekxit.projectbench.survey.SurveySummary;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * World plans on the server. The folder world/projectbench/plans/ is looked at every few seconds,
 * so a plan can be dropped in while the server runs (by Claude through the PC, or by hand):
 *
 *   NAME.json        where it goes and how it shows (written back when someone shows or hides it)
 *   NAME.pbs         the blocks, a Project Bench survey, or
 *   NAME.schematic   the blocks, an MCEdit / Schematica schematic
 *
 * The blocks are copied into world/projectbench/surveys/NAME.pbs (so benches, holograms and
 * blueprints can use them too) whenever the file in plans/ is newer. NAME.json:
 *
 *   {"x": 100, "y": 60, "z": 200, "dimension": 0, "rotation": 0, "mirror": false,
 *    "shown": true, "layers": "all" | "single" | "below", "layerY": 64,
 *    "note": "what it is", "by": "claude"}
 *
 * x, y, z is the low corner (north-west, bottom) of the plan's box in the world. Without x, y, z the
 * survey's own origin is used. layerY is a world height, used when layers is single or below.
 */
public final class WorldPlanStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final Map<String, WorldPlan> PLANS = new LinkedHashMap<>();
    private static String fingerprint = "";

    private WorldPlanStore() {
    }

    public static File folder() {
        File root = DimensionManager.getCurrentSaveRootDirectory();
        if (root == null) {
            throw new IllegalStateException("No world is loaded");
        }
        File dir = new File(new File(root, "projectbench"), "plans");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IllegalStateException("Can't create " + dir);
        }
        return dir;
    }

    public static synchronized List<WorldPlan> all() {
        List<WorldPlan> out = new ArrayList<>();
        for (WorldPlan p : PLANS.values()) {
            out.add(p.copy());
        }
        return out;
    }

    @Nullable
    public static synchronized WorldPlan get(String name) {
        WorldPlan p = PLANS.get(name);
        if (p == null) {
            for (WorldPlan q : PLANS.values()) {
                if (q.name.equalsIgnoreCase(name)) {
                    return q.copy();
                }
            }
            return null;
        }
        return p.copy();
    }

    public static synchronized void clear() {
        PLANS.clear();
        fingerprint = "";
    }

    /** Names, sizes and times of every file that matters, so a scan can tell when nothing changed. */
    private static String fingerprint(File dir) {
        StringBuilder sb = new StringBuilder();
        File[] files = dir.listFiles();
        if (files == null) {
            return "";
        }
        Arrays.sort(files);
        File surveys = SurveyStore.folder();
        for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".json") || n.endsWith(SurveyStore.EXTENSION) || n.endsWith(".schematic")) {
                sb.append(n).append(':').append(f.length()).append(':').append(f.lastModified()).append(';');
                if (n.endsWith(".json")) {
                    File s = new File(surveys, base(n) + SurveyStore.EXTENSION);
                    sb.append(s.lastModified()).append(';');
                }
            }
        }
        return sb.toString();
    }

    private static String base(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }

    /** Look at the folder and reload if anything changed. True when the plans changed. */
    public static synchronized boolean scan() {
        File dir;
        try {
            dir = folder();
        } catch (IllegalStateException e) {
            return false;
        }
        String fp = fingerprint(dir);
        if (fp.equals(fingerprint)) {
            return false;
        }
        Map<String, WorldPlan> fresh = new LinkedHashMap<>();
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                if (n.endsWith(".json") || n.endsWith(SurveyStore.EXTENSION) || n.endsWith(".schematic")) {
                    String name = base(n);
                    if (name.equals(SurveyStore.cleanName(name))) {
                        names.add(name);
                    } else {
                        ProjectBench.LOGGER.warn("World plan file {} skipped: use letters, digits, space, dash, dot and underscore", n);
                    }
                }
            }
        }
        for (String name : names) {
            try {
                WorldPlan p = load(dir, name);
                if (p != null) {
                    fresh.put(p.name, p);
                }
            } catch (RuntimeException | IOException e) {
                ProjectBench.LOGGER.error("Could not load world plan {}", name, e);
            }
        }
        boolean changed = !samePlans(fresh);
        PLANS.clear();
        PLANS.putAll(fresh);
        fingerprint = fingerprint(dir);
        if (changed) {
            ProjectBench.LOGGER.info("World plans: {}", PLANS.keySet());
        }
        return changed;
    }

    private static boolean samePlans(Map<String, WorldPlan> fresh) {
        if (fresh.size() != PLANS.size()) {
            return false;
        }
        for (WorldPlan p : fresh.values()) {
            WorldPlan q = PLANS.get(p.name);
            if (q == null || q.version != p.version || q.shown != p.shown || q.layerMode != p.layerMode || q.layer != p.layer
                    || !q.origin.equals(p.origin) || q.rotation != p.rotation || q.mirror != p.mirror || q.dimension != p.dimension
                    || !q.note.equals(p.note)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static WorldPlan load(File dir, String name) throws IOException {
        File json = new File(dir, name + ".json");
        File schematic = new File(dir, name + ".schematic");
        File pbs = new File(dir, name + SurveyStore.EXTENSION);
        File target = new File(SurveyStore.folder(), name + SurveyStore.EXTENSION);
        JsonObject o = json.isFile() ? readJson(json) : new JsonObject();

        // Newest source file in plans/ wins; copy it into the surveys folder when it's newer there.
        File source = null;
        if (schematic.isFile()) {
            source = schematic;
        }
        if (pbs.isFile() && (source == null || pbs.lastModified() > source.lastModified())) {
            source = pbs;
        }
        if (source != null && (!target.isFile() || source.lastModified() > target.lastModified())) {
            Survey s = source == schematic ? SchematicReader.read(schematic, name) : readPbs(pbs);
            s.name = name;
            if (o.has("x") && o.has("y") && o.has("z")) {
                s.origin = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
            }
            if (o.has("dimension")) {
                s.dimension = o.get("dimension").getAsInt();
            }
            if (s.author == null || s.author.isEmpty() || "schematic".equals(s.author)) {
                s.author = str(o, "by", "plan");
            }
            SurveyStore.save(s);
            ProjectBench.LOGGER.info("World plan {}: blocks imported from {}", name, source.getName());
        }
        if (!target.isFile()) {
            if (json.isFile()) {
                ProjectBench.LOGGER.warn("World plan {} has no blocks yet (no {}.pbs or {}.schematic)", name, name, name);
            }
            return null;
        }
        SurveySummary sum = SurveyStore.summary(name);
        if (sum == null) {
            return null;
        }

        WorldPlan p = new WorldPlan();
        p.name = name;
        p.sizeX = sum.sizeX;
        p.sizeY = sum.sizeY;
        p.sizeZ = sum.sizeZ;
        p.version = target.lastModified();
        if (o.has("x") && o.has("y") && o.has("z")) {
            p.origin = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
            p.dimension = o.has("dimension") ? o.get("dimension").getAsInt() : 0;
        } else {
            Survey s = SurveyStore.load(name);
            if (s == null) {
                return null;
            }
            p.origin = s.origin;
            p.dimension = o.has("dimension") ? o.get("dimension").getAsInt() : s.dimension;
        }
        p.rotation = o.has("rotation") ? Math.floorMod(o.get("rotation").getAsInt(), 4) : 0;
        p.mirror = o.has("mirror") && o.get("mirror").getAsBoolean();
        p.shown = o.has("shown") && o.get("shown").getAsBoolean();
        p.layerMode = WorldPlan.layerModeOf(str(o, "layers", "all"));
        int layerY = o.has("layerY") ? o.get("layerY").getAsInt() : p.origin.getY();
        p.layer = clampLayer(p, layerY - p.origin.getY());
        p.note = str(o, "note", "");
        p.by = str(o, "by", "");
        if (!json.isFile()) {
            writeJson(p); // A plan dropped in with only its blocks gets a record, hidden at first.
        }
        return p;
    }

    private static String str(JsonObject o, String key, String fallback) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? fallback : e.getAsString();
    }

    private static int clampLayer(WorldPlan p, int layer) {
        return Math.max(0, Math.min(layer, Math.max(0, p.sizeY - 1)));
    }

    private static Survey readPbs(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            return Survey.readFromNBT(CompressedStreamTools.readCompressed(in));
        }
    }

    private static JsonObject readJson(File f) throws IOException {
        try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            JsonElement e = new JsonParser().parse(r);
            if (!e.isJsonObject()) {
                throw new IOException(f + " is not a JSON object");
            }
            return e.getAsJsonObject();
        }
    }

    /** Write the record, keeping any extra fields someone else put in the file. */
    private static void writeJson(WorldPlan p) throws IOException {
        File dir = folder();
        File f = new File(dir, p.name + ".json");
        JsonObject o = f.isFile() ? readJson(f) : new JsonObject();
        o.addProperty("x", p.origin.getX());
        o.addProperty("y", p.origin.getY());
        o.addProperty("z", p.origin.getZ());
        o.addProperty("dimension", p.dimension);
        o.addProperty("rotation", p.rotation);
        o.addProperty("mirror", p.mirror);
        o.addProperty("shown", p.shown);
        o.addProperty("layers", WorldPlan.layerModeName(p.layerMode));
        o.addProperty("layerY", p.origin.getY() + p.layer);
        o.addProperty("note", p.note);
        o.addProperty("by", p.by);
        File tmp = new File(dir, p.name + ".json.tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            GSON.toJson(o, w);
        }
        if (f.exists() && !f.delete()) {
            throw new IOException("Can't replace " + f);
        }
        if (!tmp.renameTo(f)) {
            throw new IOException("Can't rename " + tmp + " to " + f);
        }
    }

    private static void changed(WorldPlan p) {
        PLANS.put(p.name, p);
        try {
            writeJson(p);
        } catch (IOException e) {
            ProjectBench.LOGGER.error("Could not save world plan {}", p.name, e);
        }
        File dir = folder();
        fingerprint = fingerprint(dir);
        broadcast();
    }

    /** Show or hide a plan for everyone. Null if there's no such plan. */
    @Nullable
    public static synchronized WorldPlan setShown(String name, boolean shown, String who) {
        WorldPlan p = find(name);
        if (p == null) {
            return null;
        }
        p.shown = shown;
        changed(p);
        ProjectBench.LOGGER.info("World plan {} {} by {}", p.name, shown ? "shown" : "hidden", who);
        return p.copy();
    }

    /** All layers, one layer, or everything up to a layer; y is a world height. */
    @Nullable
    public static synchronized WorldPlan setLayers(String name, int mode, int worldY, String who) {
        WorldPlan p = find(name);
        if (p == null) {
            return null;
        }
        p.layerMode = mode;
        p.layer = clampLayer(p, worldY - p.origin.getY());
        changed(p);
        ProjectBench.LOGGER.info("World plan {} layers {} at y {} by {}", p.name, WorldPlan.layerModeName(mode), worldY, who);
        return p.copy();
    }

    @Nullable
    private static WorldPlan find(String name) {
        WorldPlan p = PLANS.get(name);
        if (p != null) {
            return p;
        }
        for (WorldPlan q : PLANS.values()) {
            if (q.name.equalsIgnoreCase(name)) {
                return q;
            }
        }
        return null;
    }

    public static void broadcast() {
        ProjectBench.NETWORK.sendToAll(new PacketWorldPlans(all()));
    }

    public static boolean isLayerShown(WorldPlan p, int layer) {
        switch (p.layerMode) {
            case ItemBlueprint.LAYERS_SINGLE:
                return layer == p.layer;
            case ItemBlueprint.LAYERS_BELOW:
                return layer <= p.layer;
            default:
                return true;
        }
    }
}
