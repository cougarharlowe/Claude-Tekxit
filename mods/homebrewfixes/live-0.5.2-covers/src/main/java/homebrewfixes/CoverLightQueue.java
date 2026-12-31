package homebrewfixes;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * F19 helper: light from Thermal Dynamics covers. A tile that loads with a glowing cover cannot re-check its light
 * inside onLoad (its chunk is still loading), so it is queued and re-checked at the end of the next world tick
 * (server) or client tick. Only registered on the event bus when Thermal Dynamics is loaded and the fix is on.
 */
public final class CoverLightQueue {
    private static final ConcurrentLinkedQueue<WeakReference<TileGrid>> QUEUE = new ConcurrentLinkedQueue<>();

    /** brightest light value of the tile's covers (0 when none) */
    public static int coverLight(TileGrid grid) {
        if (grid.attachmentData == null) return 0;
        Cover[] covers = grid.attachmentData.covers;
        if (covers == null) return 0;
        int light = 0;
        for (Cover c : covers) {
            if (c != null && c.state != null) {
                int l = c.state.func_185906_d();
                if (l > light) light = l;
            }
        }
        return Math.min(15, light);
    }

    /** re-check the block light at the tile now (cover added/removed, update packet) */
    public static void relight(TileGrid grid) {
        try {
            World w = grid.func_145831_w();
            if (w == null || grid.func_145837_r() || !w.func_175667_e(grid.func_174877_v())) return;
            grid.updateLighting();
        } catch (Throwable t) { /* cosmetic: leave the light as it was */ }
    }

    public static void queueIfGlowing(TileGrid grid) {
        try {
            if (coverLight(grid) > 0) QUEUE.add(new WeakReference<>(grid));
        } catch (Throwable t) { /* ignore */ }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.field_72995_K) drain(event.world, false);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) drain(null, true);
    }

    /** relight queued tiles of this server world (or any client world); others stay queued */
    private static void drain(World world, boolean client) {
        if (QUEUE.isEmpty()) return;
        List<WeakReference<TileGrid>> keep = new ArrayList<>();
        WeakReference<TileGrid> ref;
        int n = QUEUE.size();
        while (n-- > 0 && (ref = QUEUE.poll()) != null) {
            TileGrid grid = ref.get();
            if (grid == null || grid.func_145837_r()) continue;
            World w = grid.func_145831_w();
            if (w == null) continue;
            boolean mine = client ? w.field_72995_K : w == world;
            if (mine) relight(grid);
            else keep.add(ref);
        }
        QUEUE.addAll(keep);
    }
}
