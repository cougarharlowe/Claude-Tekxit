package tekxit.projectbench.sim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import tekxit.projectbench.ProjectBench;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ready-made plans shipped in the jar (assets/projectbench/sim/templates/index.json lists them). */
public final class Templates {

    public static final class Entry {
        public final String name;
        public final String description;
        private final String file;

        Entry(String name, String description, String file) {
            this.name = name;
            this.description = description;
            this.file = file;
        }

        /** Short name: the file name without .json ("refinery"). */
        public String id() {
            return file.replaceFirst("\\.json$", "");
        }

        /** A fresh copy of the plan, or an empty plan if the file can't be read. */
        public Plan load() {
            String path = "/assets/projectbench/sim/templates/" + file;
            try (InputStream in = Templates.class.getResourceAsStream(path)) {
                if (in == null) {
                    ProjectBench.LOGGER.error("Missing {}", path);
                    return new Plan();
                }
                return Plan.fromJson(new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (Exception e) {
                ProjectBench.LOGGER.error("Could not read {}", path, e);
                return new Plan();
            }
        }
    }

    private static List<Entry> list;

    private Templates() {
    }

    public static List<Entry> list() {
        if (list == null) {
            List<Entry> out = new ArrayList<>();
            String path = "/assets/projectbench/sim/templates/index.json";
            try (InputStream in = Templates.class.getResourceAsStream(path)) {
                if (in != null) {
                    for (JsonElement e : new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                        JsonObject o = e.getAsJsonObject();
                        out.add(new Entry(o.get("name").getAsString(), o.has("description") ? o.get("description").getAsString() : "",
                                o.get("file").getAsString()));
                    }
                }
            } catch (Exception e) {
                ProjectBench.LOGGER.error("Could not read {}", path, e);
            }
            list = Collections.unmodifiableList(out);
        }
        return list;
    }
}
