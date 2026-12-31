package homebrewfixes.mixin.buildcraft;

import buildcraft.builders.BCBuildersEventDist;
import buildcraft.builders.tile.TileQuarry;
import buildcraft.lib.tile.TileBC_Neptune;
import homebrewfixes.HBState;
import net.minecraft.world.IWorldEventListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * F3c. BuildCraft 8.0.0 TileQuarry registers a world event listener in validate() and removes it only in
 * invalidate(). When the quarry's chunk unloads, Minecraft calls onChunkUnload() (not invalidate), which
 * TileQuarry doesn't override, so the listener stays in the world's listener list for as long as the dimension is
 * loaded. It holds the old quarry (and all its position sets) in memory, and every block change in that dimension
 * still calls into it. Each reload of the chunk adds one more. Here the quarry cleans up on chunk unload too.
 */
@Mixin(value = TileQuarry.class, remap = false)
public abstract class TileQuarryUnloadMixin extends TileBC_Neptune {

    @Shadow @Final private IWorldEventListener worldEventListener;

    @Unique private static int homebrewfixes$cleaned;

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (field_145850_b != null && !field_145850_b.field_72995_K) {
            field_145850_b.func_72848_b(worldEventListener);
            homebrewfixes$cleaned++;
            if (homebrewfixes$cleaned <= 20 || homebrewfixes$cleaned % 100 == 0) {
                HBState.LOG.info("[F3c] Quarry at {} (dim {}) chunk unloaded: removed its world listener ({} so far)",
                    field_174879_c, field_145850_b.field_73011_w.getDimension(), homebrewfixes$cleaned);
            }
        }
        BCBuildersEventDist.INSTANCE.invalidateQuarry((TileQuarry) (Object) this);
    }
}
