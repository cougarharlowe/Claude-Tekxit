package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import tekxit.projectbench.Tags;
import tekxit.projectbench.item.ItemSurveyor;

/**
 * While the Surveyor's Tool is in hand: corner 1 in green, corner 2 in red, and the whole box in
 * cyan (white when it's too big). With only corner 1 set, a faint box follows the block you look at.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class SelectionRenderer {

    private SelectionRenderer() {
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null) {
            return;
        }
        ItemStack stack = player.getHeldItemMainhand();
        if (!(stack.getItem() instanceof ItemSurveyor)) {
            stack = player.getHeldItemOffhand();
            if (!(stack.getItem() instanceof ItemSurveyor)) {
                return;
            }
        }
        if (ItemSurveyor.getDimension(stack) != mc.world.provider.getDimension()) {
            return;
        }
        BlockPos a = ItemSurveyor.getCorner(stack, 1);
        BlockPos b = ItemSurveyor.getCorner(stack, 2);
        boolean preview = false;
        if (a != null && b == null && mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK) {
            b = mc.objectMouseOver.getBlockPos();
            preview = true;
        }
        if (a == null && b == null) {
            return;
        }

        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            view = player;
        }
        float pt = event.getPartialTicks();
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.depthMask(false);

        // Two passes: faint through walls, then solid where visible.
        for (int pass = 0; pass < 2; pass++) {
            float alpha = pass == 0 ? 0.25F : 1.0F;
            if (pass == 0) {
                GlStateManager.disableDepth();
            } else {
                GlStateManager.enableDepth();
            }
            GlStateManager.glLineWidth(pass == 0 ? 1.5F : 2.5F);
            if (a != null) {
                RenderGlobal.drawSelectionBoundingBox(blockBox(a, a, 0.004).offset(-px, -py, -pz), 0.2F, 1.0F, 0.2F, alpha);
            }
            if (b != null && !preview) {
                RenderGlobal.drawSelectionBoundingBox(blockBox(b, b, 0.006).offset(-px, -py, -pz), 1.0F, 0.25F, 0.25F, alpha);
            }
            if (a != null && b != null) {
                int[] size = {Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1, Math.abs(a.getZ() - b.getZ()) + 1};
                boolean tooBig = ItemSurveyor.checkSize(size) != null;
                float r = tooBig ? 1.0F : 0.2F;
                float g = tooBig ? 1.0F : 0.85F;
                float bl = 1.0F;
                RenderGlobal.drawSelectionBoundingBox(blockBox(a, b, 0.01).offset(-px, -py, -pz), r, g, bl, preview ? alpha * 0.5F : alpha);
            }
        }

        GlStateManager.glLineWidth(1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static AxisAlignedBB blockBox(BlockPos a, BlockPos b, double grow) {
        return new AxisAlignedBB(
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1).grow(grow);
    }
}
