package tekxit.projectbench.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A Planning Document's contents, laid out like the refinery map page: a top-down grid, one square
 * per block, north up. Machines sit on the grid with their real footprint; pipes are drawn block by
 * block between them. Kept in the item's NBT ("Plan") so it travels with the item, onto the Planning
 * Bench and into the Simulation Station.
 */
public class Plan {

    public static final int MAX_NODES = 200;
    public static final int MAX_LINKS = 400;
    public static final int MAX_PATH = 256;
    /** Letters in a machine's name. */
    public static final int MAX_LABEL = 32;
    /** The map is this many blocks each way from 0, 0. */
    public static final int LIMIT = 512;

    public static final class Node {
        public int id;
        public String machine;
        public String mode;
        /** Grid cell of the footprint's north-west corner. */
        public int x;
        public int y;
        /** Quarter turns clockwise; an odd turn swaps the footprint's width and height. */
        public int rot;
        /** Footprint the player set for a resizable machine (0 = the machine's own). */
        public int w;
        public int h;
        public boolean on = true;
        /** Shown value of the mode's setting (NaN = the mode's default). */
        public double param = Double.NaN;
        /** Optional label the player typed. */
        public String label = "";
    }

    public static final class Link {
        public int id;
        public int from;
        public int to;
        public String resource;
        public String pipe;
        /** The pipe's blocks between the two machines, as x, y pairs in order from "from" to "to". */
        public int[] path = new int[0];

        public int cells() {
            return path.length / 2;
        }
    }

    public String title = "";
    public final List<Node> nodes = new ArrayList<>();
    public final List<Link> links = new ArrayList<>();
    public int nextId = 1;

    @Nullable
    public Node node(int id) {
        for (Node n : nodes) {
            if (n.id == id) {
                return n;
            }
        }
        return null;
    }

    @Nullable
    public Link link(int id) {
        for (Link l : links) {
            if (l.id == id) {
                return l;
            }
        }
        return null;
    }

    public Node addNode(String machine, String mode, int x, int y) {
        Node n = new Node();
        n.id = nextId++;
        n.machine = machine;
        n.mode = mode;
        n.x = x;
        n.y = y;
        nodes.add(n);
        return n;
    }

    public Link addLink(int from, int to, String resource, String pipe) {
        Link l = new Link();
        l.id = nextId++;
        l.from = from;
        l.to = to;
        l.resource = resource;
        l.pipe = pipe;
        links.add(l);
        return l;
    }

    /** The same plan again, to try something out on. */
    public Plan copy() {
        Plan p = new Plan();
        p.title = title;
        p.nextId = nextId;
        for (Node n : nodes) {
            Node c = new Node();
            c.id = n.id;
            c.machine = n.machine;
            c.mode = n.mode;
            c.x = n.x;
            c.y = n.y;
            c.rot = n.rot;
            c.w = n.w;
            c.h = n.h;
            c.on = n.on;
            c.param = n.param;
            c.label = n.label;
            p.nodes.add(c);
        }
        for (Link l : links) {
            Link c = new Link();
            c.id = l.id;
            c.from = l.from;
            c.to = l.to;
            c.resource = l.resource;
            c.pipe = l.pipe;
            c.path = l.path.clone();
            p.links.add(c);
        }
        return p;
    }

    public void removeNode(int id) {
        nodes.removeIf(n -> n.id == id);
        links.removeIf(l -> l.from == id || l.to == id);
    }

    public void removeLink(int id) {
        links.removeIf(l -> l.id == id);
    }

    // ------------------------------------------------------------------ footprints

    /** Footprint width and height in blocks, after turning. */
    public static int[] size(Node n) {
        Catalog.Machine m = Catalog.get().machine(n.machine);
        int w = m == null ? 1 : m.width;
        int h = m == null ? 1 : m.height;
        if (m != null && m.resizable && n.w > 0 && n.h > 0) {
            w = n.w;
            h = n.h;
        }
        if (m != null && m.lengthFromParam) {
            Catalog.Mode md = m.mode(n.mode);
            double len = Double.isNaN(n.param) ? (md.param == null ? 3 : md.param.def) : n.param;
            w = Math.max(1, (int) Math.round(len));
            h = 1;
        }
        if ((n.rot & 1) == 1) {
            return new int[]{h, w};
        }
        return new int[]{w, h};
    }

    /** x0, y0, x1, y1 with the far corner exclusive. */
    public static int[] rect(Node n) {
        int[] s = size(n);
        return new int[]{n.x, n.y, n.x + s[0], n.y + s[1]};
    }

    public static boolean covers(Node n, int cx, int cy) {
        int[] r = rect(n);
        return cx >= r[0] && cx < r[2] && cy >= r[1] && cy < r[3];
    }

    @Nullable
    public Node nodeAt(int cx, int cy) {
        for (int i = nodes.size() - 1; i >= 0; i--) {
            if (covers(nodes.get(i), cx, cy)) {
                return nodes.get(i);
            }
        }
        return null;
    }

    /** The pipe with a block at this cell (the most recently drawn first), or null. */
    @Nullable
    public Link linkAt(int cx, int cy) {
        for (int i = links.size() - 1; i >= 0; i--) {
            Link l = links.get(i);
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                if (l.path[k] == cx && l.path[k + 1] == cy) {
                    return l;
                }
            }
        }
        return null;
    }

    /**
     * Joins a pipe at one of its blocks: a junction goes on that block and the pipe becomes two, one
     * into the junction and one out of it. Returns the junction.
     */
    public Node splitLink(Link l, int cx, int cy) {
        int at = -1;
        for (int k = 0; k + 1 < l.path.length; k += 2) {
            if (l.path[k] == cx && l.path[k + 1] == cy) {
                at = k;
            }
        }
        Node j = addNode("pipe_junction", "pass", cx, cy);
        Link second = addLink(j.id, l.to, l.resource, l.pipe);
        if (at >= 0) {
            second.path = Arrays.copyOfRange(l.path, at + 2, l.path.length);
            l.path = Arrays.copyOfRange(l.path, 0, at);
        }
        l.to = j.id;
        return j;
    }

    // ------------------------------------------------------------------ saving

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Version", 2);
        tag.setString("Title", title);
        tag.setInteger("Next", nextId);
        NBTTagList ns = new NBTTagList();
        for (Node n : nodes) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("Id", n.id);
            t.setString("Machine", n.machine);
            t.setString("Mode", n.mode);
            t.setInteger("X", n.x);
            t.setInteger("Y", n.y);
            if (n.rot != 0) {
                t.setInteger("Rot", n.rot);
            }
            if (n.w > 0 && n.h > 0) {
                t.setInteger("W", n.w);
                t.setInteger("H", n.h);
            }
            t.setBoolean("On", n.on);
            if (!Double.isNaN(n.param)) {
                t.setDouble("Param", n.param);
            }
            if (!n.label.isEmpty()) {
                t.setString("Label", n.label);
            }
            ns.appendTag(t);
        }
        tag.setTag("Nodes", ns);
        NBTTagList ls = new NBTTagList();
        for (Link l : links) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("Id", l.id);
            t.setInteger("From", l.from);
            t.setInteger("To", l.to);
            t.setString("Res", l.resource);
            t.setString("Pipe", l.pipe);
            if (l.path.length > 0) {
                t.setIntArray("Path", l.path);
            }
            ls.appendTag(t);
        }
        tag.setTag("Links", ls);
        return tag;
    }

    public static Plan read(@Nullable NBTTagCompound tag) {
        Plan p = new Plan();
        if (tag == null) {
            return p;
        }
        p.title = tag.getString("Title");
        p.nextId = Math.max(1, tag.getInteger("Next"));
        boolean v1 = tag.getInteger("Version") < 2;
        NBTTagList ns = tag.getTagList("Nodes", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < ns.tagCount() && p.nodes.size() < MAX_NODES; i++) {
            NBTTagCompound t = ns.getCompoundTagAt(i);
            Node n = new Node();
            n.id = t.getInteger("Id");
            n.machine = t.getString("Machine");
            n.mode = t.getString("Mode");
            n.x = clamp(t.getInteger("X"));
            n.y = clamp(t.getInteger("Y"));
            if (v1) {
                // Version 1 drew 6 x 3 cards; spread the machines out so they don't sit on each other.
                n.x = clamp(n.x / 2);
                n.y = clamp(n.y);
            }
            n.rot = t.getInteger("Rot") & 3;
            n.w = Math.max(0, Math.min(16, t.getInteger("W")));
            n.h = Math.max(0, Math.min(16, t.getInteger("H")));
            n.on = !t.hasKey("On") || t.getBoolean("On");
            n.param = t.hasKey("Param") ? t.getDouble("Param") : Double.NaN;
            n.label = t.getString("Label");
            if (n.label.length() > MAX_LABEL) {
                n.label = n.label.substring(0, MAX_LABEL);
            }
            p.nodes.add(n);
            p.nextId = Math.max(p.nextId, n.id + 1);
        }
        NBTTagList ls = tag.getTagList("Links", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < ls.tagCount() && p.links.size() < MAX_LINKS; i++) {
            NBTTagCompound t = ls.getCompoundTagAt(i);
            Link l = new Link();
            l.id = t.getInteger("Id");
            l.from = t.getInteger("From");
            l.to = t.getInteger("To");
            l.resource = t.getString("Res");
            l.pipe = t.getString("Pipe");
            l.path = cleanPath(t.getIntArray("Path"));
            if (p.node(l.from) != null && p.node(l.to) != null && l.from != l.to) {
                p.links.add(l);
                p.nextId = Math.max(p.nextId, l.id + 1);
            }
        }
        return p;
    }

    private static int clamp(int v) {
        return Math.max(-LIMIT, Math.min(LIMIT, v));
    }

    private static int[] cleanPath(int[] path) {
        int len = Math.min(path.length & ~1, MAX_PATH * 2);
        int[] out = Arrays.copyOf(path, len);
        for (int i = 0; i < out.length; i++) {
            out[i] = clamp(out[i]);
        }
        return out;
    }

    /** A ready-made plan written as JSON (assets/projectbench/sim/templates), same fields as the NBT. */
    public static Plan fromJson(JsonObject o) {
        Plan p = new Plan();
        p.title = o.has("title") ? o.get("title").getAsString() : "";
        for (JsonElement e : o.getAsJsonArray("nodes")) {
            JsonObject t = e.getAsJsonObject();
            if (p.nodes.size() >= MAX_NODES) {
                break;
            }
            Node n = new Node();
            n.id = t.get("id").getAsInt();
            n.machine = t.get("machine").getAsString();
            n.mode = t.get("mode").getAsString();
            n.x = clamp(t.get("x").getAsInt());
            n.y = clamp(t.get("y").getAsInt());
            n.rot = t.has("rot") ? t.get("rot").getAsInt() & 3 : 0;
            n.w = t.has("w") ? t.get("w").getAsInt() : 0;
            n.h = t.has("h") ? t.get("h").getAsInt() : 0;
            n.on = !t.has("on") || t.get("on").getAsBoolean();
            n.param = t.has("param") ? t.get("param").getAsDouble() : Double.NaN;
            n.label = t.has("label") ? t.get("label").getAsString() : "";
            p.nodes.add(n);
            p.nextId = Math.max(p.nextId, n.id + 1);
        }
        for (JsonElement e : o.getAsJsonArray("links")) {
            JsonObject t = e.getAsJsonObject();
            if (p.links.size() >= MAX_LINKS) {
                break;
            }
            Link l = new Link();
            l.id = t.get("id").getAsInt();
            l.from = t.get("from").getAsInt();
            l.to = t.get("to").getAsInt();
            l.resource = t.get("res").getAsString();
            l.pipe = t.get("pipe").getAsString();
            if (t.has("path")) {
                JsonArray arr = t.getAsJsonArray("path");
                int[] path = new int[arr.size()];
                for (int i = 0; i < path.length; i++) {
                    path[i] = arr.get(i).getAsInt();
                }
                l.path = cleanPath(path);
            }
            if (p.node(l.from) != null && p.node(l.to) != null && l.from != l.to) {
                p.links.add(l);
                p.nextId = Math.max(p.nextId, l.id + 1);
            }
        }
        return p;
    }
}
