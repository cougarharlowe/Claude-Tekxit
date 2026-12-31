package homebrewfixes.mixin.nyx;

import de.ellpeck.nyx.capability.NyxWorld;
import de.ellpeck.nyx.event.NyxEvents;
import homebrewfixes.HBState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.ChunkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F6. Hyxcate (Nyx) 1.2.4 NyxEvents.onChunkLoad runs on every server chunk load: it filters cachedMeteorPositions
 * for meteors waiting in that chunk, spawns them, removes them from the set, and then ALWAYS calls
 * NyxWorld.sendToClients(), which builds and sends the whole world-data packet (lunar/solar event state,
 * meteor lists, ...) to every player in that dimension. Exploring loads hundreds of chunks a minute, so this is
 * hundreds of full packets per player. When no cached meteor is in the chunk the handler changes nothing, so the
 * packet carries no news: skip the whole handler in that case. Chunks that do have a waiting meteor run unchanged.
 * cachedMeteorPositions itself doesn't grow without bound (entries are removed when their chunk loads; 0 in every
 * dimension of the live world), and it is saved data, so it is not capped.
 */
@Mixin(value = NyxEvents.class, remap = false)
public abstract class NyxEventsMixin {

    @Unique private static long homebrewfixes$skipped;

    @Inject(method = "onChunkLoad", at = @At("HEAD"), cancellable = true, remap = false)
    private static void homebrewfixes$onlyWhenMeteorWaiting(ChunkEvent.Load event, CallbackInfo ci) {
        World world = event.getWorld();
        if (world == null || world.field_72995_K) return;
        NyxWorld data = NyxWorld.get(world);
        if (data == null) return;
        ChunkPos cp = event.getChunk().func_76632_l();
        int x0 = cp.func_180334_c(), z0 = cp.func_180333_d(), x1 = cp.func_180332_e(), z1 = cp.func_180330_f();
        for (BlockPos p : data.cachedMeteorPositions) {
            int x = p.func_177958_n(), z = p.func_177952_p();
            if (x >= x0 && z >= z0 && x <= x1 && z <= z1) return; // a meteor waits here: let Hyxcate handle it
        }
        homebrewfixes$skipped++;
        if (homebrewfixes$skipped == 1 || homebrewfixes$skipped % 10000 == 0) {
            HBState.LOG.info("[F6] Hyxcate: skipped the world-data packet for {} chunk loads with no waiting meteor", homebrewfixes$skipped);
        }
        ci.cancel();
    }
}
