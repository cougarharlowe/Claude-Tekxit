package tekxit.projectbench.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import tekxit.projectbench.ProjectBench;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the Planning Document knows: fluids and other resources, pipe types with their capacities,
 * and machines with their modes (recipes). Loaded once from assets/projectbench/sim/buildcraft.json,
 * which tools/buildcraft_catalog.py writes from BuildCraft 8's source.
 */
public final class Catalog {

    public static final class Resource {
        public final String id;
        public final String name;
        /** fluid, item, power, rf or laser. */
        public final String kind;
        public final int colour;
        public final String unit;

        Resource(String id, String name, String kind, int colour, String unit) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.colour = colour;
            this.unit = unit;
        }

        /** Per-tick amounts shown in this resource's unit (items per second, everything else per tick). */
        public double display(double perTick) {
            return "item".equals(kind) ? perTick * 20.0D : perTick;
        }

        /** Per hour: buckets for fluids, items for items, MJ/RF for power. */
        public double perHour(double perTick) {
            double h = perTick * 72000.0D;
            return "fluid".equals(kind) ? h / 1000.0D : h;
        }

        public String hourUnit() {
            switch (kind) {
                case "fluid":
                    return "B/h";
                case "item":
                    return "items/h";
                case "rf":
                    return "RF/h";
                default:
                    return "MJ/h";
            }
        }
    }

    public static final class PipeType {
        public final String family;
        public final String id;
        public final String name;
        /** Per tick in the family's unit (items per tick for items); 0 = no limit. */
        public final double cap;
        public final boolean voids;

        PipeType(String family, String id, String name, double cap, boolean voids) {
            this.family = family;
            this.id = id;
            this.name = name;
            this.cap = cap;
            this.voids = voids;
        }
    }

    public static final class Param {
        public final String label;
        public final double def;
        public final double min;
        public final double max;
        /** "rate" or "in:RESOURCE". */
        public final String target;
        /** Multiplies the shown value before use (items/s to items/t). */
        public final double scale;
        /** Fixed choices: shown value, used value (heat exchanger length to mB/t). */
        public final double[][] choices;

        Param(String label, double def, double min, double max, String target, double scale, double[][] choices) {
            this.label = label;
            this.def = def;
            this.min = min;
            this.max = max;
            this.target = target;
            this.scale = scale;
            this.choices = choices;
        }

        public double used(double shown) {
            if (choices != null) {
                for (double[] c : choices) {
                    if (c[0] == shown) {
                        return c[1];
                    }
                }
                return choices[0][1];
            }
            return shown * scale;
        }

        public double step(double shown, int dir) {
            if (choices != null) {
                int i = 0;
                for (int k = 0; k < choices.length; k++) {
                    if (choices[k][0] == shown) {
                        i = k;
                    }
                }
                i = Math.max(0, Math.min(choices.length - 1, i + dir));
                return choices[i][0];
            }
            double s = shown < 1 ? 0.05 : shown < 10 ? 1 : shown < 100 ? 5 : shown < 1000 ? 50 : 500;
            double v = Math.round((shown + dir * s) * 100.0D) / 100.0D;
            return Math.max(min, Math.min(max, v));
        }
    }

    public static final class Mode {
        public final String id;
        public final String name;
        public final Map<String, Double> in;
        public final Map<String, Double> out;
        /** Most cycles per tick. */
        public final double rate;
        public final boolean passthrough;
        public final boolean sink;
        public final boolean layout;
        public final Map<String, Double> free;
        @Nullable
        public final Param param;

        Mode(String id, String name, Map<String, Double> in, Map<String, Double> out, double rate, boolean passthrough,
             boolean sink, boolean layout, Map<String, Double> free, @Nullable Param param) {
            this.id = id;
            this.name = name;
            this.in = in;
            this.out = out;
            this.rate = rate;
            this.passthrough = passthrough;
            this.sink = sink;
            this.layout = layout;
            this.free = free;
            this.param = param;
        }
    }

    public static final class Machine {
        public final String id;
        public final String name;
        public final String group;
        public final String note;
        /** Few letters shown inside the machine's box on the map. */
        public final String shortName;
        /** Footprint on the map in blocks: width (east) and height (south) before turning. */
        public final int width;
        public final int height;
        /** Other mods' tanks, sources and chests: the player can change the footprint. */
        public final boolean resizable;
        /** Heat exchanger: its length is its Length setting (3, 4 or 5). */
        public final boolean lengthFromParam;
        public final List<Mode> modes;

        Machine(String id, String name, String group, String note, String shortName, int width, int height,
                boolean resizable, boolean lengthFromParam, List<Mode> modes) {
            this.id = id;
            this.name = name;
            this.group = group;
            this.note = note;
            this.shortName = shortName;
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
            this.resizable = resizable;
            this.lengthFromParam = lengthFromParam;
            this.modes = modes;
        }

        public boolean isJunction() {
            return "pipe_junction".equals(id);
        }

        public Mode mode(String modeId) {
            for (Mode m : modes) {
                if (m.id.equals(modeId)) {
                    return m;
                }
            }
            return modes.get(0);
        }
    }

    private static Catalog instance;

    public final Map<String, Resource> resources = new LinkedHashMap<>();
    /** By family (fluid, item, power, rf, laser), in order of capacity. */
    public final Map<String, List<PipeType>> pipes = new LinkedHashMap<>();
    public final Map<String, Machine> machines = new LinkedHashMap<>();
    public final List<String> groups = new ArrayList<>();

    private Catalog() {
    }

    public static Catalog get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    @Nullable
    public Resource resource(String id) {
        return resources.get(id);
    }

    @Nullable
    public Machine machine(String id) {
        return machines.get(id);
    }

    /** Pipe family for a resource kind (power and rf have their own pipes). */
    public List<PipeType> pipesFor(String resourceId) {
        Resource r = resources.get(resourceId);
        String family = r == null ? "fluid" : r.kind;
        List<PipeType> list = pipes.get(family);
        return list == null ? Collections.<PipeType>emptyList() : list;
    }

    public PipeType pipe(String resourceId, String pipeId) {
        List<PipeType> list = pipesFor(resourceId);
        for (PipeType p : list) {
            if (p.id.equals(pipeId)) {
                return p;
            }
        }
        return list.isEmpty() ? new PipeType("fluid", "direct", "Touching", 0, false) : list.get(0);
    }

    private static Catalog load() {
        Catalog c = new Catalog();
        String path = "/assets/projectbench/sim/buildcraft.json";
        try (InputStream in = Catalog.class.getResourceAsStream(path)) {
            if (in == null) {
                ProjectBench.LOGGER.error("Missing {}", path);
                return c;
            }
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("resources").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                c.resources.put(e.getKey(), new Resource(e.getKey(), str(o, "name", e.getKey()), str(o, "kind", "fluid"),
                        colour(str(o, "colour", "#a9a69e")), str(o, "unit", "")));
            }
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("pipes").entrySet()) {
                List<PipeType> list = new ArrayList<>();
                double perTick = "item".equals(e.getKey()) ? 0.05D : 1.0D;
                for (JsonElement pe : e.getValue().getAsJsonArray()) {
                    JsonObject o = pe.getAsJsonObject();
                    list.add(new PipeType(e.getKey(), str(o, "id", "direct"), str(o, "name", "?"), num(o, "cap", 0) * perTick,
                            o.has("void") && o.get("void").getAsBoolean()));
                }
                c.pipes.put(e.getKey(), list);
            }
            for (JsonElement me : root.getAsJsonArray("machines")) {
                JsonObject o = me.getAsJsonObject();
                List<Mode> modes = new ArrayList<>();
                for (JsonElement mo : o.getAsJsonArray("modes")) {
                    modes.add(mode(mo.getAsJsonObject()));
                }
                if (modes.isEmpty()) {
                    continue;
                }
                int w = 1;
                int h = 1;
                if (o.has("size")) {
                    JsonArray size = o.getAsJsonArray("size");
                    w = size.get(0).getAsInt();
                    h = size.get(1).getAsInt();
                }
                String name = str(o, "name", "?");
                Machine m = new Machine(str(o, "id", "?"), name, str(o, "group", "Other"), str(o, "note", ""),
                        str(o, "short", name.length() > 5 ? name.substring(0, 5) : name), w, h, bool(o, "resizable"),
                        bool(o, "length_from_param"), modes);
                c.machines.put(m.id, m);
                if (!c.groups.contains(m.group)) {
                    c.groups.add(m.group);
                }
            }
        } catch (Exception e) {
            ProjectBench.LOGGER.error("Could not read {}", path, e);
        }
        return c;
    }

    private static Mode mode(JsonObject o) {
        Param param = null;
        if (o.has("param")) {
            JsonObject p = o.getAsJsonObject("param");
            double[][] choices = null;
            if (p.has("choices")) {
                JsonArray arr = p.getAsJsonArray("choices");
                choices = new double[arr.size()][2];
                for (int i = 0; i < arr.size(); i++) {
                    JsonArray pair = arr.get(i).getAsJsonArray();
                    choices[i][0] = pair.get(0).getAsDouble();
                    choices[i][1] = pair.get(1).getAsDouble();
                }
            }
            param = new Param(str(p, "label", "Setting"), num(p, "default", 1), num(p, "min", 0), num(p, "max", 1e9),
                    str(p, "target", "rate"), num(p, "scale", 1), choices);
        }
        return new Mode(str(o, "id", "?"), str(o, "name", "?"), amounts(o, "in"), amounts(o, "out"), num(o, "rate", 1),
                bool(o, "passthrough"), bool(o, "sink"), bool(o, "layout"), amounts(o, "free"), param);
    }

    private static Map<String, Double> amounts(JsonObject o, String key) {
        Map<String, Double> map = new LinkedHashMap<>();
        if (o.has(key)) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(key).entrySet()) {
                map.put(e.getKey(), e.getValue().getAsDouble());
            }
        }
        return map;
    }

    private static String str(JsonObject o, String key, String def) {
        return o.has(key) ? o.get(key).getAsString() : def;
    }

    private static double num(JsonObject o, String key, double def) {
        return o.has(key) ? o.get(key).getAsDouble() : def;
    }

    private static boolean bool(JsonObject o, String key) {
        return o.has(key) && o.get(key).getAsBoolean();
    }

    private static int colour(String hex) {
        try {
            return Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0xA9A69E;
        }
    }
}
