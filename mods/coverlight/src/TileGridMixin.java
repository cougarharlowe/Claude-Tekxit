package tekxit.coverlight.mixin;

import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverBlockAccess;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TileGrid.class, remap = false)
public abstract class TileGridMixin {
    // Cache only the cover contribution. The duct can change brightness independently.
    @Unique private int coverlight$level;

    @Inject(method = "getLightValue", at = @At("RETURN"), cancellable = true)
    private void coverlight$emit(CallbackInfoReturnable<Integer> result) {
        if (coverlight$level > result.getReturnValueI()) result.setReturnValue(coverlight$level);
    }

    @Inject(method = {"addCover", "removeCover"}, at = @At("RETURN"))
    private void coverlight$changed(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()) coverlight$refresh();
    }

    @Inject(method = {"onLoad", "handleTilePacket"}, at = @At("RETURN"))
    private void coverlight$loaded(CallbackInfo ci) {
        coverlight$refresh();
    }

    @Unique
    private void coverlight$refresh() {
        TileGrid grid = (TileGrid) (Object) this;
        World world = grid.func_145831_w();
        if (world == null) return;
        BlockPos pos = grid.func_174877_v();
        int level = 0;
        for (int i = 0; i < 6 && level < 15; i++) {
            Cover cover = grid.getCover(i);
            if (cover == null || cover.state == null) continue;
            // Present the imitated state, hiding the duct tile from block light callbacks.
            CoverBlockAccess view = new CoverBlockAccess(world, pos, EnumFacing.func_82600_a(i), cover.state);
            level = Math.max(level, cover.state.getLightValue(view, pos));
        }
        level = Math.min(15, level);
        if (level != coverlight$level) {
            coverlight$level = level;
            world.func_180500_c(EnumSkyBlock.BLOCK, pos);
        }
    }
}
