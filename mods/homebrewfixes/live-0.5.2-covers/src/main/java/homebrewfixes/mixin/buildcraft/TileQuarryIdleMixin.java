package homebrewfixes.mixin.buildcraft;

import buildcraft.builders.tile.TileQuarry;
import buildcraft.lib.chunkload.ChunkLoaderManager;
import buildcraft.lib.chunkload.IChunkLoadingTile;
import buildcraft.lib.tile.TileBC_Neptune;
import homebrewfixes.HBConfig;
import homebrewfixes.HBState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F3a/F3b. A BuildCraft 8.0.0 quarry hard-loads every chunk of its frame (a 63x63 quarry = ~25 chunks, kept loaded
 * with everything in them) forever, even after it has finished. Here: when the quarry has done no work for
 * quarryIdleTicks ticks it releases its ticket; the moment it has work again it chunk-loads its area again.
 * "Work" = the same flag the quarry itself uses to decide to send a render update (it is also set while it
 * waits for power on a started task, so a quarry that is only out of power keeps its chunks, as before).
 * F3b: while released, the quarry's frame re-scan (check) skips positions in unloaded chunks instead of loading
 * them back one by one.
 */
@Mixin(value = TileQuarry.class, remap = false)
public abstract class TileQuarryIdleMixin extends TileBC_Neptune {

    @Unique private int homebrewfixes$idleTicks;
    @Unique private boolean homebrewfixes$released;
    @Unique private boolean homebrewfixes$workedThisTick;

    @Inject(method = "func_73660_a", remap = false,
            at = @At(value = "INVOKE", target = "Lbuildcraft/builders/tile/TileQuarry;sendNetworkUpdate(I)V", remap = false))
    private void homebrewfixes$markWorked(CallbackInfo ci) {
        homebrewfixes$workedThisTick = true;
    }

    @Inject(method = "func_73660_a", at = @At("TAIL"), remap = false)
    private void homebrewfixes$idleRelease(CallbackInfo ci) {
        if (field_145850_b == null || field_145850_b.field_72995_K) return;
        boolean worked = homebrewfixes$workedThisTick;
        homebrewfixes$workedThisTick = false;
        if (worked) {
            homebrewfixes$idleTicks = 0;
            if (homebrewfixes$released) {
                homebrewfixes$released = false;
                ChunkLoaderManager.loadChunksForTile((TileEntity & IChunkLoadingTile) (Object) this);
                HBState.LOG.info("[F3a] Quarry at {} (dim {}) has work again: chunk-loading its area again",
                    field_174879_c, field_145850_b.field_73011_w.getDimension());
            }
            return;
        }
        if (!homebrewfixes$released && ++homebrewfixes$idleTicks >= HBConfig.quarryIdleTicks()) {
            homebrewfixes$released = true;
            ChunkLoaderManager.releaseChunksFor((TileEntity & IChunkLoadingTile) (Object) this);
            HBState.LOG.info("[F3a] Quarry at {} (dim {}) idle for {} ticks: released its chunk-loading ticket",
                field_174879_c, field_145850_b.field_73011_w.getDimension(), homebrewfixes$idleTicks);
        }
    }

    @Inject(method = "check", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$skipUnloaded(BlockPos pos, CallbackInfo ci) {
        if (homebrewfixes$released && !field_145850_b.func_175667_e(pos)) {
            ci.cancel();
        }
    }
}
