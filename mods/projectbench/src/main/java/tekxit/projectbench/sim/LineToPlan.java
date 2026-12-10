package tekxit.projectbench.sim;

import com.google.common.base.Optional;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import tekxit.projectbench.survey.Survey;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A Planning Bench layout (machines and pipes on the top-down map) as a placeable plan: one layer,
 * map x = east, map y = south, every machine and pipe on its own block, everything else left alone.
 * Which block each machine becomes is in assets/projectbench/sim/blocks.json.
 */
public final class LineToPlan {

    public static final class Result {
        public Survey survey;
        public int machines;
        public int pipes;
        /** Machines and pipes with no block in this pack (or none on purpose), by name, with counts. */
        public final Map<String, Integer> skipped = new HashMap<>();
        public final Set<String> unknownBlocks = new LinkedHashSet<>();
    }

    private static final String[] FACING = {"east", "south", "west", "north"};
    private static JsonObject table;

    private LineToPlan() {
    }

    /**
     * The block table: config/projectbench/blocks.json if there is one (read again every time, so it
     * can be changed while the server runs), else the one in the mod.
     */
    private static JsonObject table() {
        java.io.File own = new java.io.File(new java.io.File(net.minecraftforge.fml.common.Loader.instance().getConfigDir(), "projectbench"), "blocks.json");
        if (own.isFile()) {
            try (java.io.Reader r = new InputStreamReader(new java.io.FileInputStream(own), StandardCharsets.UTF_8)) {
                return new JsonParser().parse(r).getAsJsonObject();
            } catch (Exception e) {
                tekxit.projectbench.ProjectBench.LOGGER.error("Could not read {}; using the built-in table", own, e);
            }
        }
        if (table == null) {
            try (InputStream in = LineToPlan.class.getResourceAsStream("/assets/projectbench/sim/blocks.json")) {
                table = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) {
                table = new JsonObject();
            }
        }
        return table;
    }

    /** "mod:block[prop=value,...]" or "mod:block:meta"; null if the block isn't in this pack. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static IBlockState parse(String text) {
        String id = text;
        String props = "";
        int b = text.indexOf('[');
        if (b >= 0) {
            id = text.substring(0, b);
            props = text.substring(b + 1, text.endsWith("]") ? text.length() - 1 : text.length());
        }
        int meta = -1;
        String[] parts = id.split(":");
        if (parts.length == 3) {
            id = parts[0] + ":" + parts[1];
            meta = Integer.parseInt(parts[2]);
        }
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (block == null || (block == Blocks.AIR && !id.equals("minecraft:air"))) {
            return null;
        }
        IBlockState st = meta >= 0 ? block.getStateFromMeta(meta) : block.getDefaultState();
        if (!props.isEmpty()) {
            for (String kv : props.split(",")) {
                String[] p = kv.split("=");
                if (p.length != 2) {
                    continue;
                }
                IProperty prop = block.getBlockState().getProperty(p[0].trim());
                if (prop == null) {
                    continue;
                }
                Optional v = prop.parseValue(p[1].trim());
                if (v.isPresent()) {
                    st = st.withProperty(prop, (Comparable) v.get());
                }
            }
        }
        return st;
    }

    public static Result convert(Plan plan, String name, String author, BlockPos origin) {
        JsonObject t = table();
        JsonObject machines = t.has("machines") ? t.getAsJsonObject("machines") : new JsonObject();
        JsonObject pipeItems = t.has("pipe_items") ? t.getAsJsonObject("pipe_items") : new JsonObject();
        Set<String> noBlocks = new LinkedHashSet<>();
        if (t.has("no_blocks")) {
            for (JsonElement e : t.getAsJsonArray("no_blocks")) {
                noBlocks.add(e.getAsString());
            }
        }
        String pipeBlockName = t.has("pipe_block") ? t.get("pipe_block").getAsString() : "buildcrafttransport:pipe_holder";
        IBlockState pipeBlock = parse(pipeBlockName);

        Result r = new Result();
        // cells: map x, y -> (state, item override)
        Map<Long, IBlockState> cellState = new HashMap<>();
        Map<Long, String> cellItem = new HashMap<>();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        // a junction is a pipe block of the kind running into it
        Map<Integer, Plan.Link> linkInto = new HashMap<>();
        for (Plan.Link l : plan.links) {
            linkInto.putIfAbsent(l.to, l);
            linkInto.putIfAbsent(l.from, l);
        }
        for (Plan.Node n : plan.nodes) {
            int[] rect = Plan.rect(n);
            minX = Math.min(minX, rect[0]);
            minY = Math.min(minY, rect[1]);
            maxX = Math.max(maxX, rect[2] - 1);
            maxY = Math.max(maxY, rect[3] - 1);
            if ("pipe_junction".equals(n.machine)) {
                Plan.Link l = linkInto.get(n.id);
                String item = l == null ? null : pipeItem(pipeItems, noBlocks, l);
                if (item != null && pipeBlock != null) {
                    cellState.put(key(n.x, n.y), pipeBlock);
                    cellItem.put(key(n.x, n.y), item);
                    r.pipes++;
                }
                continue;
            }
            String text = machines.has(n.machine) ? machines.get(n.machine).getAsString() : null;
            if (text == null || text.isEmpty()) {
                r.skipped.merge(n.machine + (text == null ? " (no block set)" : " (left alone)"), 1, Integer::sum);
                continue;
            }
            IBlockState st = parse(text.replace("{facing}", FACING[Math.floorMod(n.rot, 4)]));
            if (st == null) {
                r.unknownBlocks.add(text);
                r.skipped.merge(n.machine + " (not in this pack)", 1, Integer::sum);
                continue;
            }
            for (int x = rect[0]; x < rect[2]; x++) {
                for (int y = rect[1]; y < rect[3]; y++) {
                    cellState.put(key(x, y), st);
                }
            }
            r.machines++;
        }
        for (Plan.Link l : plan.links) {
            String item = pipeItem(pipeItems, noBlocks, l);
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                int x = l.path[k];
                int y = l.path[k + 1];
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
                if (item == null || pipeBlock == null) {
                    if (!noBlocks.contains(l.pipe)) {
                        r.skipped.merge("pipe " + l.pipe + " (" + l.resource + ")", 1, Integer::sum);
                    }
                    continue;
                }
                if (!cellState.containsKey(key(x, y))) {
                    cellState.put(key(x, y), pipeBlock);
                    cellItem.put(key(x, y), item);
                    r.pipes++;
                }
            }
        }
        if (pipeBlock == null) {
            r.unknownBlocks.add(pipeBlockName);
        }
        if (minX > maxX) {
            minX = maxX = minY = maxY = 0;
        }
        Survey s = new Survey();
        s.name = name;
        s.author = author;
        s.created = System.currentTimeMillis();
        s.sizeX = maxX - minX + 1;
        s.sizeY = 1;
        s.sizeZ = maxY - minY + 1;
        s.origin = origin;
        s.blocks = new int[s.sizeX * s.sizeZ];
        s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
        Map<String, Integer> index = new HashMap<>();
        for (int z = 0; z < s.sizeZ; z++) {
            for (int x = 0; x < s.sizeX; x++) {
                long k = key(minX + x, minY + z);
                IBlockState st = cellState.get(k);
                if (st == null) {
                    continue;
                }
                String item = cellItem.get(k);
                String ik = st.toString() + "|" + item;
                Integer i = index.get(ik);
                if (i == null) {
                    i = s.palette.size();
                    s.palette.add(st);
                    if (item != null) {
                        s.paletteItems.put(i, item);
                    }
                    index.put(ik, i);
                }
                s.blocks[s.index(x, 0, z)] = i;
            }
        }
        r.survey = s;
        return r;
    }

    /** The item that places this link's pipe, or null when it has no blocks (touching, laser beam) or no such pipe. */
    private static String pipeItem(JsonObject pipeItems, Set<String> noBlocks, Plan.Link l) {
        if (noBlocks.contains(l.pipe)) {
            return null;
        }
        Catalog.Resource res = Catalog.get().resource(l.resource);
        String family = res == null ? "fluid" : res.kind;
        if (!pipeItems.has(family)) {
            return null;
        }
        String item = pipeItems.get(family).getAsString().replace("{pipe}", l.pipe);
        return Item.getByNameOrId(item.split("@")[0]) == null ? null : item;
    }

    private static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xFFFFFFFFL);
    }

    /** Names of the built-in layouts (refinery ...), for the command. */
    public static List<String> templates() {
        List<String> out = new ArrayList<>();
        for (Templates.Entry e : Templates.list()) {
            out.add(e.id());
        }
        return out;
    }
}
