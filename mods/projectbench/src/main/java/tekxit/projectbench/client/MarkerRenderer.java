package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.Tags;
import tekxit.projectbench.plan.Markers;
import tekxit.projectbench.survey.Placement;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the server's marks: waypoints (a beam and their name with the distance, seen from far and
 * through walls), labels (floating text), no-dig zones (red boxes), and the name and % done over
 * every ghost. The markers key or showMarkers in the config turns it off.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class MarkerRenderer {

    public static List<Markers.Mark> marks = new ArrayList<>();

    private static final double WAYPOINT_RANGE = 1024.0D;
    private static final double LABEL_RANGE = 48.0D;
    private static final double ZONE_RANGE = 160.0D;
    private static final double PLAN_RANGE = 128.0D;

    private MarkerRenderer() {
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> marks = new ArrayList<>());
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (!PBConfig.showMarkers || view == null || mc.world == null) {
            return;
        }
        float pt = event.getPartialTicks();
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt + view.getEyeHeight();
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        int dim = mc.world.provider.getDimension();

        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        double eyeY = py - view.getEyeHeight();
        for (Markers.Mark m : marks) {
            if (m.dimension != dim) {
                continue;
            }
            double cx = (m.x0 + m.x1 + 1) / 2.0D;
            double cz = (m.z0 + m.z1 + 1) / 2.0D;
            double dist = Math.sqrt((cx - px) * (cx - px) + (cz - pz) * (cz - pz));
            if (Markers.ZONE.equals(m.kind) && dist < ZONE_RANGE + Math.max(m.x1 - m.x0, m.z1 - m.z0)) {
                GlStateManager.glLineWidth(2.0F);
                box(m.x0 - px, m.y0 - eyeY - view.getEyeHeight(), m.z0 - pz, m.x1 + 1 - px, m.y1 + 1 - eyeY - view.getEyeHeight(), m.z1 + 1 - pz, m.colour, 0.8F);
            } else if (Markers.WAYPOINT.equals(m.kind) && dist < WAYPOINT_RANGE) {
                GlStateManager.glLineWidth(3.0F);
                double bx = m.x0 + 0.5D - px;
                double bz = m.z0 + 0.5D - pz;
                Tessellator t = Tessellator.getInstance();
                BufferBuilder b = t.getBuffer();
                b.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
                float r = (m.colour >> 16 & 255) / 255F;
                float g = (m.colour >> 8 & 255) / 255F;
                float bl = (m.colour & 255) / 255F;
                b.pos(bx, m.y0 - py, bz).color(r, g, bl, 0.9F).endVertex();
                b.pos(bx, 256 - py, bz).color(r, g, bl, 0.0F).endVertex();
                t.draw();
            }
        }
        GlStateManager.enableTexture2D();

        // Text last, on top of everything.
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRenderer;
        GlStateManager.disableDepth();
        for (Markers.Mark m : marks) {
            if (m.dimension != dim) {
                continue;
            }
            double x = (m.x0 + m.x1 + 1) / 2.0D;
            double y = Markers.ZONE.equals(m.kind) ? m.y1 + 1.5D : m.y0 + 1.5D;
            double z = (m.z0 + m.z1 + 1) / 2.0D;
            double d = Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz));
            if (Markers.WAYPOINT.equals(m.kind) && d < WAYPOINT_RANGE) {
                text(rm, fr, m.name + " (" + (int) d + " m)", x - px, y - py, z - pz, d, m.colour);
            } else if (Markers.LABEL.equals(m.kind) && d < LABEL_RANGE) {
                text(rm, fr, m.text.isEmpty() ? m.name : m.text, x - px, y - py, z - pz, d, m.colour);
            } else if (Markers.ZONE.equals(m.kind) && d < ZONE_RANGE) {
                text(rm, fr, "No-dig: " + m.name, x - px, y - py, z - pz, d, m.colour);
            }
        }
        for (GhostRenderer.Ghost gh : GhostRenderer.all()) {
            Placement p = gh.getPlacement();
            if (p.worldSizeX() == 0) {
                continue;
            }
            double x = p.anchor.getX() + p.worldSizeX() / 2.0D;
            double y = p.anchor.getY() + p.sizeY + 1.0D;
            double z = p.anchor.getZ() + p.worldSizeZ() / 2.0D;
            double d = Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz));
            if (d > PLAN_RANGE) {
                continue;
            }
            int total = gh.done + gh.toBuild + gh.wrong + gh.wrongFacing + gh.shouldBeEmpty;
            String pct = total == 0 ? "" : " " + (int) Math.floor(100.0D * gh.done / total) + "%";
            text(rm, fr, gh.getSurvey() + pct, x - px, y - py, z - pz, d, 0xBF7FFF);
        }
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        mc.entityRenderer.enableLightmap();
        GlStateManager.popMatrix();
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb, float a) {
        float r = (rgb >> 16 & 255) / 255F;
        float g = (rgb >> 8 & 255) / 255F;
        float b = (rgb & 255) / 255F;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) {
            buf.pos(c[e[0]][0], c[e[0]][1], c[e[0]][2]).color(r, g, b, a).endVertex();
            buf.pos(c[e[1]][0], c[e[1]][1], c[e[1]][2]).color(r, g, b, a).endVertex();
        }
        t.draw();
    }

    /** Text facing the player; far text is drawn nearer and smaller so it stays readable and inside the view. */
    private static void text(RenderManager rm, FontRenderer fr, String s, double x, double y, double z, double dist, int rgb) {
        double k = dist > 64.0D ? 64.0D / dist : 1.0D;
        float scale = 0.025F * (float) Math.max(1.0D, Math.min(dist, 64.0D) / 8.0D);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x * k, y * k, z * k);
        GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((rm.options != null && rm.options.thirdPersonView == 2 ? -1 : 1) * rm.playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-scale, -scale, scale);
        int w = fr.getStringWidth(s) / 2;
        GlStateManager.disableTexture2D();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        b.pos(-w - 2, -2, 0).color(0F, 0F, 0F, 0.45F).endVertex();
        b.pos(-w - 2, 9, 0).color(0F, 0F, 0F, 0.45F).endVertex();
        b.pos(w + 2, 9, 0).color(0F, 0F, 0F, 0.45F).endVertex();
        b.pos(w + 2, -2, 0).color(0F, 0F, 0F, 0.45F).endVertex();
        t.draw();
        GlStateManager.enableTexture2D();
        fr.drawString(s, -w, 0, 0xFF000000 | rgb);
        GlStateManager.popMatrix();
    }
}
