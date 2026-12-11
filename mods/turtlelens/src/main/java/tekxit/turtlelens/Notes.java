package tekxit.turtlelens;

import com.google.gson.reflect.TypeToken;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Notes for Claude, left in the world: mark one or two corners (/lens pos1, /lens pos2: the block you look
 * at, or where you stand) and write /lens note &lt;text&gt;. Saved in world/turtlelens/notes.json with the
 * box and a count of the blocks in it at that moment. Idea from ClaudeCraft's quill and notes.
 */
public final class Notes {

    public static final class Note {
        public int id;
        public String player;
        public String text;
        public int dim;
        public int[] min;
        public int[] max;
        public long time;
        public boolean taken;
        public Map<String, Integer> blocks;
    }

    private static final Map<UUID, BlockPos[]> SELECTIONS = new HashMap<>();

    private Notes() {
    }

    private static File file() {
        return new File(LensFiles.root(), "notes.json");
    }

    public static List<Note> load() {
        File f = file();
        if (!f.exists()) return new ArrayList<>();
        try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
            List<Note> list = LensFiles.GSON.fromJson(r, new TypeToken<List<Note>>() { }.getType());
            return list == null ? new ArrayList<>() : list;
        } catch (IOException | RuntimeException e) {
            TurtleLens.LOGGER.warn("notes.json unreadable: {}", e.toString());
            return new ArrayList<>();
        }
    }

    public static void save(List<Note> notes) throws IOException {
        LensFiles.writeJson(file(), notes);
    }

    public static void select(EntityPlayerMP player, int corner, BlockPos pos) {
        BlockPos[] sel = SELECTIONS.computeIfAbsent(player.getUniqueID(), k -> new BlockPos[2]);
        sel[corner] = pos;
    }

    public static BlockPos[] selection(EntityPlayerMP player) {
        return SELECTIONS.get(player.getUniqueID());
    }

    public static void clearSelections() {
        SELECTIONS.clear();
    }

    public static Note add(EntityPlayerMP player, String text, BlockPos fallback) throws IOException {
        BlockPos[] sel = SELECTIONS.remove(player.getUniqueID());
        BlockPos a = sel != null && sel[0] != null ? sel[0] : fallback;
        BlockPos b = sel != null && sel[1] != null ? sel[1] : a;
        List<Note> notes = load();
        Note n = new Note();
        n.id = notes.isEmpty() ? 1 : notes.get(notes.size() - 1).id + 1;
        n.player = player.getName();
        n.text = text;
        n.dim = player.world.provider.getDimension();
        n.min = new int[] { Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()) };
        n.max = new int[] { Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()) };
        n.time = System.currentTimeMillis();
        n.blocks = count(player.world, n.min, n.max);
        notes.add(n);
        save(notes);
        return n;
    }

    /** What is in the box right now (boxes up to 32x32x32; bigger ones are left uncounted). */
    static Map<String, Integer> count(World world, int[] min, int[] max) {
        long volume = (long) (max[0] - min[0] + 1) * (max[1] - min[1] + 1) * (max[2] - min[2] + 1);
        Map<String, Integer> out = new LinkedHashMap<>();
        if (volume > 32768) return out;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = min[1]; y <= max[1]; y++)
            for (int z = min[2]; z <= max[2]; z++)
                for (int x = min[0]; x <= max[0]; x++) {
                    p.setPos(x, y, z);
                    if (!world.isBlockLoaded(p)) continue;
                    ResourceLocation id = world.getBlockState(p).getBlock().getRegistryName();
                    out.merge(id == null ? "unknown" : id.toString(), 1, Integer::sum);
                }
        return out;
    }
}
