package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.Tags;
import tekxit.projectbench.item.ItemSurveyor;

/**
 * The selection guide while the Surveyor's Tool is in hand, as Schematica draws it: the red
 * point as a red box, the blue point as a blue box, and the selection between them in green.
 * Colours from Schematica's RenderSchematic (MIT, Jadran "Lunatrius" Kotnik).
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class SelectionRenderer {

    private static final int POINT_A = 0x3FBF0000;
    private static final int POINT_B = 0x3F0000BF;
    private static final int SELECTION = 0x7F00BF00;

    /** The save screen's ON/OFF button. */
    public static boolean enabled = true;

    private SelectionRenderer() {
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (!enabled || player == null || mc.world == null) {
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
        GlStateManager.translate(-px, -py, -pz);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(1.5F);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        if (a != null) {
            filledBox(buf, a, POINT_A);
        }
        if (b != null) {
            filledBox(buf, b, POINT_B);
        }
        tess.draw();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        if (a != null) {
            GhostRenderer.lineBox(buf, a.getX(), a.getY(), a.getZ(), a.getX() + 1, a.getY() + 1, a.getZ() + 1, POINT_A);
        }
        if (b != null) {
            GhostRenderer.lineBox(buf, b.getX(), b.getY(), b.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1, POINT_B);
        }
        if (a != null && b != null) {
            GhostRenderer.lineBox(buf, Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1, SELECTION);
        }
        tess.draw();

        GlStateManager.glLineWidth(1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void filledBox(BufferBuilder buf, BlockPos p, int argb) {
        int a = argb >>> 24;
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int bl = argb & 0xFF;
        double d = PBConfig.blockDelta;
        double x0 = p.getX() - d;
        double y0 = p.getY() - d;
        double z0 = p.getZ() - d;
        double x1 = p.getX() + 1 + d;
        double y1 = p.getY() + 1 + d;
        double z1 = p.getZ() + 1 + d;
        double[][] f = {
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}};
        for (double[] q : f) {
            for (int i = 0; i < 12; i += 3) {
                buf.pos(q[i], q[i + 1], q[i + 2]).color(r, g, bl, a).endVertex();
            }
        }
    }
}
