package tekxit.projectbench.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Flat shapes in screen space for the plan screens: float rectangles, thick lines, circles, scaled text. */
final class Draw {

    private Draw() {
    }

    private static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }

    private static void end() {
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    static void rect(float x0, float y0, float x1, float y1, int argb) {
        if (x1 <= x0 || y1 <= y0 || (argb >>> 24) == 0) {
            return;
        }
        begin();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int a = argb >>> 24;
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int bl = argb & 255;
        b.pos(x0, y1, 0).color(r, g, bl, a).endVertex();
        b.pos(x1, y1, 0).color(r, g, bl, a).endVertex();
        b.pos(x1, y0, 0).color(r, g, bl, a).endVertex();
        b.pos(x0, y0, 0).color(r, g, bl, a).endVertex();
        t.draw();
        end();
    }

    /** Outline of thickness w inside the rectangle. */
    static void frame(float x0, float y0, float x1, float y1, float w, int argb) {
        rect(x0, y0, x1, y0 + w, argb);
        rect(x0, y1 - w, x1, y1, argb);
        rect(x0, y0 + w, x0 + w, y1 - w, argb);
        rect(x1 - w, y0 + w, x1, y1 - w, argb);
    }

    /** Dashed outline, for machines that are switched off and for planned (ghost) shapes. */
    static void dashedFrame(float x0, float y0, float x1, float y1, float w, float dash, int argb) {
        for (float x = x0; x < x1; x += dash * 2) {
            rect(x, y0, Math.min(x1, x + dash), y0 + w, argb);
            rect(x, y1 - w, Math.min(x1, x + dash), y1, argb);
        }
        for (float y = y0; y < y1; y += dash * 2) {
            rect(x0, y, x0 + w, Math.min(y1, y + dash), argb);
            rect(x1 - w, y, x1, Math.min(y1, y + dash), argb);
        }
    }

    /** A thick polyline (x, y pairs) with square joints. */
    static void polyline(float[] p, float width, int argb) {
        if (p.length < 4 || (argb >>> 24) == 0) {
            return;
        }
        begin();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int a = argb >>> 24;
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int bl = argb & 255;
        float h = width / 2;
        for (int i = 0; i + 3 < p.length; i += 2) {
            float x0 = p[i];
            float y0 = p[i + 1];
            float x1 = p[i + 2];
            float y1 = p[i + 3];
            float dx = x1 - x0;
            float dy = y1 - y0;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 1e-4F) {
                continue;
            }
            float ux = dx / len * h;
            float uy = dy / len * h;
            // Extend by half the width at both ends so corners close.
            float sx = x0 - ux;
            float sy = y0 - uy;
            float ex = x1 + ux;
            float ey = y1 + uy;
            b.pos(sx - uy, sy + ux, 0).color(r, g, bl, a).endVertex();
            b.pos(ex - uy, ey + ux, 0).color(r, g, bl, a).endVertex();
            b.pos(ex + uy, ey - ux, 0).color(r, g, bl, a).endVertex();
            b.pos(sx + uy, sy - ux, 0).color(r, g, bl, a).endVertex();
        }
        t.draw();
        end();
    }

    /** A dashed thick polyline. */
    static void dashed(float[] p, float width, float dash, int argb) {
        float carry = 0;
        boolean on = true;
        for (int i = 0; i + 3 < p.length; i += 2) {
            float x0 = p[i];
            float y0 = p[i + 1];
            float dx = p[i + 2] - x0;
            float dy = p[i + 3] - y0;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float d = 0;
            while (d < len) {
                float step = Math.min(len - d, dash - carry);
                if (on) {
                    polyline(new float[]{x0 + dx * d / len, y0 + dy * d / len, x0 + dx * (d + step) / len, y0 + dy * (d + step) / len}, width, argb);
                }
                d += step;
                carry += step;
                if (carry >= dash - 1e-4F) {
                    carry = 0;
                    on = !on;
                }
            }
        }
    }

    static void circle(float cx, float cy, float radius, int argb) {
        begin();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        int a = argb >>> 24;
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int bl = argb & 255;
        b.pos(cx, cy, 0).color(r, g, bl, a).endVertex();
        int n = 20;
        for (int i = n; i >= 0; i--) {
            double ang = Math.PI * 2 * i / n;
            b.pos(cx + Math.cos(ang) * radius, cy + Math.sin(ang) * radius, 0).color(r, g, bl, a).endVertex();
        }
        t.draw();
        end();
    }

    static void triangle(float x0, float y0, float x1, float y1, float x2, float y2, int argb) {
        begin();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        int a = argb >>> 24;
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int bl = argb & 255;
        b.pos(x0, y0, 0).color(r, g, bl, a).endVertex();
        b.pos(x1, y1, 0).color(r, g, bl, a).endVertex();
        b.pos(x2, y2, 0).color(r, g, bl, a).endVertex();
        t.draw();
        end();
    }

    static void text(FontRenderer fr, String s, float x, float y, int colour, float scale) {
        if (scale <= 0.01F || s.isEmpty()) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        fr.drawString(s, 0, 0, colour);
        GlStateManager.popMatrix();
    }

    static void centred(FontRenderer fr, String s, float cx, float cy, int colour, float scale) {
        text(fr, s, cx - fr.getStringWidth(s) * scale / 2, cy - 4 * scale, colour, scale);
    }

    /** Text with a dark halo, for numbers printed over pipes (like the page's outlined labels). */
    static void outlined(FontRenderer fr, String s, float cx, float cy, int colour, int halo, float scale) {
        float x = cx - fr.getStringWidth(s) * scale / 2;
        float y = cy - 4 * scale;
        float o = Math.max(0.5F, scale * 0.75F);
        text(fr, s, x - o, y, halo, scale);
        text(fr, s, x + o, y, halo, scale);
        text(fr, s, x, y - o, halo, scale);
        text(fr, s, x, y + o, halo, scale);
        text(fr, s, x, y, colour, scale);
    }

    static int alpha(int rgb, int a) {
        return (a & 255) << 24 | (rgb & 0xFFFFFF);
    }
}
