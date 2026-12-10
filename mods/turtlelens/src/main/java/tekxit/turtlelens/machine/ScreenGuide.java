package tekxit.turtlelens.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.common.DimensionManager;
import tekxit.turtlelens.TurtleLens;

import javax.annotation.Nullable;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * What each machine screen means: names for its progress bars, a role for each slot (input, output, fuel,
 * upgrade...), and which two bars make its progress. Keyed by the screen's container class (one class
 * usually serves a whole family of machines), or by block id for screens that are shared by unlike machines.
 *
 * Three layers, later ones win:
 * <ol>
 * <li>assets/turtlelens/screens/guide.json in the jar: what the sweep learned for the Tekxit 3.14 Pi pack,
 * checked by hand;</li>
 * <li>world/turtlelens/sweep/learned.json: written by /lens sweep on this server;</li>
 * <li>world/turtlelens/screens-guide.json: hand edits for this world (never overwritten).</li>
 * </ol>
 * Entry format: { "bars": { "0": "burnTime", ... }, "slots": { "0": "input", ... }, "progress": [2, 3],
 * "machine": "Furnace", "note": "..." }. "progress": [current, total] bar ids; [id] alone means 0..100 already.
 */
public final class ScreenGuide {

    public static final class Entry {
        public final Map<Integer, String> bars = new HashMap<>();
        public final Map<Integer, String> slots = new HashMap<>();
        @Nullable public int[] progress;
        @Nullable public String note;
        /** Saved number name -> what it means, in plain words. */
        public final Map<String, String> numbers = new HashMap<>();
        /** [current, total] saved number names that make the progress. */
        @Nullable public String[] progressNumbers;
    }

    private static Map<String, Entry> guide;

    private ScreenGuide() {
    }

    public static synchronized void forget() {
        guide = null;
    }

    private static synchronized Map<String, Entry> all() {
        if (guide == null) {
            Map<String, Entry> g = new HashMap<>();
            try (InputStream in = ScreenGuide.class.getResourceAsStream("/assets/turtlelens/screens/guide.json")) {
                if (in != null) {
                    try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        merge(g, new JsonParser().parse(r));
                    }
                }
            } catch (Exception e) {
                TurtleLens.LOGGER.warn("Built-in screen guide not read: {}", e.toString());
            }
            File world = DimensionManager.getCurrentSaveRootDirectory();
            if (world != null) {
                for (String name : new String[] { "sweep/learned.json", "screens-guide.json" }) {
                    File f = new File(new File(world, "turtlelens"), name);
                    if (!f.isFile()) continue;
                    try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                        merge(g, new JsonParser().parse(r));
                    } catch (Exception e) {
                        TurtleLens.LOGGER.warn("Screen guide {} not read: {}", f, e.toString());
                    }
                }
            }
            guide = g;
        }
        return guide;
    }

    private static void merge(Map<String, Entry> g, JsonElement root) {
        if (!root.isJsonObject()) return;
        JsonObject screens = root.getAsJsonObject().has("screens") ? root.getAsJsonObject().getAsJsonObject("screens") : root.getAsJsonObject();
        for (Map.Entry<String, JsonElement> e : screens.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            JsonObject o = e.getValue().getAsJsonObject();
            Entry en = g.computeIfAbsent(e.getKey(), k -> new Entry());
            if (o.has("bars")) {
                for (Map.Entry<String, JsonElement> b : o.getAsJsonObject("bars").entrySet()) {
                    try {
                        en.bars.put(Integer.parseInt(b.getKey()), b.getValue().getAsString());
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            if (o.has("slots")) {
                for (Map.Entry<String, JsonElement> s : o.getAsJsonObject("slots").entrySet()) {
                    try {
                        en.slots.put(Integer.parseInt(s.getKey()), s.getValue().getAsString());
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            if (o.has("progress") && o.get("progress").isJsonArray()) {
                int n = o.getAsJsonArray("progress").size();
                int[] p = new int[n];
                for (int i = 0; i < n; i++) p[i] = o.getAsJsonArray("progress").get(i).getAsInt();
                if (n == 1 || n == 2) en.progress = p;
            }
            if (o.has("note")) en.note = o.get("note").getAsString();
            if (o.has("numbers") && o.get("numbers").isJsonObject()) {
                for (Map.Entry<String, JsonElement> n : o.getAsJsonObject("numbers").entrySet()) en.numbers.put(n.getKey(), n.getValue().getAsString());
            }
            if (o.has("progressNumbers") && o.get("progressNumbers").isJsonArray() && o.getAsJsonArray("progressNumbers").size() == 2) {
                en.progressNumbers = new String[] { o.getAsJsonArray("progressNumbers").get(0).getAsString(),
                    o.getAsJsonArray("progressNumbers").get(1).getAsString() };
            }
        }
    }

    /** The guide entry for a screen: by block id first (specific), then by container class. */
    @Nullable
    public static Entry find(@Nullable String blockId, String containerClass) {
        Map<String, Entry> g = all();
        if (blockId != null && g.containsKey(blockId)) return g.get(blockId);
        return g.get(containerClass);
    }
}
