package homebrewfixes.mixin.thermaldynamics;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.List;

import codechicken.lib.render.CCRenderState;
import codechicken.lib.vec.Cuboid6;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverBlockAccess;
import cofh.thermaldynamics.duct.attachments.cover.CoverHoleRender;
import cofh.thermaldynamics.duct.attachments.cover.CoverRenderer;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import homebrewfixes.HBState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F18 (client): Thermal Dynamics covers never cull hidden faces. CoverRenderer.renderBlockCover adds
 * model.getQuads(state, face, rand) for all six faces, so two glass covers side by side both draw their edge strip
 * on the shared plane (the seam you still see). For the 4 edge faces (perpendicular to the cover's side) ask the
 * cover block the vanilla shouldSideBeRendered question through TD's own CoverBlockAccess, which shows a neighbouring
 * duct as its cover on the same side. Outer and inner faces are untouched. Rendering only.
 *
 * Target: the getQuads call inside the six-face loop (ordinal 1; ordinal 0 is the null-face call), checked with javap.
 * shouldSideBeRendered (IBlockProperties.func_185894_c) is client-only and missing from the server class dump we
 * compile against, so it is called through a MethodHandle looked up once.
 */
@Mixin(value = CoverRenderer.class, remap = false)
public abstract class CoverEdgeCullMixin {
    @Unique private static MethodHandle homebrewfixes$shouldSide;
    @Unique private static boolean homebrewfixes$broken;

    @Redirect(method = "renderBlockCover",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/model/IBakedModel;func_188616_a(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/EnumFacing;J)Ljava/util/List;",
            ordinal = 1),
        remap = false)
    private static List<BakedQuad> homebrewfixes$cullCoverEdges(IBakedModel model, IBlockState renderState, EnumFacing face, long rand,
            CCRenderState ccrs, IBlockAccess world, BlockPos pos, int side, IBlockState argState, Cuboid6 bounds,
            CoverHoleRender.CoverTransformer transformer) {
        List<BakedQuad> quads = model.func_188616_a(renderState, face, rand);
        if (homebrewfixes$broken || face == null || quads.isEmpty() || side < 0 || side > 5 || world == null) return quads;
        try {
            EnumFacing coverSide = EnumFacing.field_82609_l[side];
            if (face.func_176740_k() == coverSide.func_176740_k()) return quads;   // outer / inner face
            TileEntity te = world.func_175625_s(pos);
            if (!(te instanceof TileGrid)) return quads;
            Cover cover = ((TileGrid) te).getCover(side);
            if (cover == null || cover.state == null) return quads;
            IBlockState coverState = cover.state;
            MethodHandle mh = homebrewfixes$shouldSide;
            if (mh == null) {
                mh = MethodHandles.publicLookup().findVirtual(Class.forName("net.minecraft.block.state.IBlockProperties"),
                    "func_185894_c", MethodType.methodType(boolean.class, IBlockAccess.class, BlockPos.class, EnumFacing.class));
                homebrewfixes$shouldSide = mh;
            }
            CoverBlockAccess access = new CoverBlockAccess(world, pos, coverSide, coverState);
            boolean show = (boolean) mh.invoke(coverState, (IBlockAccess) access, pos, face);
            if (!show) return Collections.emptyList();
        } catch (Throwable t) {
            // cosmetic fix: on any error draw as stock, and stop trying after a lookup failure
            if (homebrewfixes$shouldSide == null) {
                homebrewfixes$broken = true;
                HBState.LOG.warn("[F18] cover edge culling off: {}", t.toString());
            }
        }
        return quads;
    }
}
