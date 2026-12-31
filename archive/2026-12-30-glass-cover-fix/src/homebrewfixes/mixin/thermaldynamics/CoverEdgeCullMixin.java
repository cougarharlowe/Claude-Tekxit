package homebrewfixes.mixin.thermaldynamics;

import java.util.Collections;
import java.util.List;

import codechicken.lib.render.CCRenderState;
import codechicken.lib.vec.Cuboid6;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverBlockAccess;
import cofh.thermaldynamics.duct.attachments.cover.CoverHoleRender;
import cofh.thermaldynamics.duct.attachments.cover.CoverRenderer;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F17 (client): Thermal Dynamics covers never cull their faces.
 *
 * CoverRenderer.renderBlockCover asks the block model for the quads of all six
 * faces and draws them all; it never asks the block whether a face is hidden
 * (vanilla does that with shouldSideBeRendered). Two glass covers side by side
 * therefore both draw their edge strip on the shared plane, and you see a seam
 * line between them from whichever side faces you.
 *
 * Fix: for the four edge faces (faces at right angles to the side the cover
 * sits on), ask the cover block the vanilla question through Thermal's own
 * CoverBlockAccess (which shows a neighbouring duct as its cover on the same
 * side). Glass next to the same glass cover, or any cover next to a solid
 * block or an opaque cover, then drops the hidden edge. The outer face and the
 * inner face are left alone because their neighbours are not flush with them.
 * Only rendering changes; nothing is stored in the world.
 */
@Mixin(value = CoverRenderer.class, remap = false)
public abstract class CoverEdgeCullMixin {

    @Redirect(
        method = "renderBlockCover",
        at = @At(value = "INVOKE",
                 target = "Lnet/minecraft/client/renderer/block/model/IBakedModel;func_188616_a(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/EnumFacing;J)Ljava/util/List;",
                 ordinal = 1),
        remap = false)
    private static List<BakedQuad> homebrewfixes$cullCoverEdges(IBakedModel model, IBlockState renderState, EnumFacing face, long rand,
            CCRenderState ccrs, IBlockAccess world, BlockPos pos, int side, IBlockState argState, Cuboid6 bounds,
            CoverHoleRender.CoverTransformer transformer) {
        List<BakedQuad> quads = model.func_188616_a(renderState, face, rand);
        if (face == null || quads.isEmpty() || side < 0 || side > 5) {
            return quads;
        }
        try {
            EnumFacing coverSide = EnumFacing.field_82609_l[side];
            if (face.func_176740_k() == coverSide.func_176740_k()) {
                return quads; // outer / inner face: not flush with the neighbour
            }
            IBlockState coverState = null;
            TileEntity te = world.func_175625_s(pos);
            if (te instanceof TileGrid) {
                Cover cover = ((TileGrid) te).getCover(side);
                if (cover != null) {
                    coverState = cover.state;
                }
            }
            if (coverState == null) {
                return quads;
            }
            CoverBlockAccess access = new CoverBlockAccess(world, pos, coverSide, coverState);
            if (!coverState.func_185894_c(access, pos, face)) {
                return Collections.emptyList();
            }
        } catch (Throwable t) {
            // Never break chunk rendering over a cosmetic fix: draw as stock.
        }
        return quads;
    }
}
