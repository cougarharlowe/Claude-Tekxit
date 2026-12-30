package tekxit.projectbench.client;

import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Blocks;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveySummary;

import java.util.Locale;

/** A rotating, depth-tested miniature. Bin occupied cells so thin pipes survive downsampling. */
final class SurveyPreview {
    private Survey source;
    private Survey model;
    private int list = -1;

    static boolean matches(SurveySummary summary, String text) {
        String query = text.trim().toLowerCase(Locale.ROOT);
        return summary.name.toLowerCase(Locale.ROOT).contains(query)
                || summary.author.toLowerCase(Locale.ROOT).contains(query);
    }

    static Survey miniature(Survey s) {
        int longest = Math.max(Math.max(s.sizeX, s.sizeY), s.sizeZ);
        if (longest <= 32) return s;
        Survey out = new Survey();
        out.sizeX = Math.max(1, Math.round(32f * s.sizeX / longest));
        out.sizeY = Math.max(1, Math.round(32f * s.sizeY / longest));
        out.sizeZ = Math.max(1, Math.round(32f * s.sizeZ / longest));
        out.palette.add(Blocks.AIR.getDefaultState());
        out.palette.addAll(s.palette);
        out.blocks = new int[out.volume()];
        boolean[] solid = new boolean[s.palette.size()];
        for (int i = 0; i < solid.length; i++) {
            solid[i] = s.palette.get(i).getBlock() != Blocks.AIR && !Survey.isIgnored(s.palette.get(i));
        }
        for (int y = 0; y < s.sizeY; y++) for (int z = 0; z < s.sizeZ; z++) for (int x = 0; x < s.sizeX; x++) {
            int i = s.blocks[s.index(x, y, z)];
            if (solid[i]) out.blocks[out.index(x * out.sizeX / s.sizeX, y * out.sizeY / s.sizeY, z * out.sizeZ / s.sizeZ)] = i + 1;
        }
        return out;
    }

    void draw(Survey s, int x, int y, int w, int h) {
        if (source != s) {
            close();
            model = miniature(s);
            list = HologramRenderer.compile(model, model.sizeY - 1, true);
            source = s;
        }
        double span = Math.sqrt(model.sizeX * model.sizeX + model.sizeZ * model.sizeZ);
        double scale = Math.min(w / span, h / (0.84 * model.sizeY + 0.55 * span)) * 0.92;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + w / 2.0, y + h / 2.0, 125);
        GlStateManager.scale(scale, -scale, scale);
        GlStateManager.rotate(32f, 1, 0, 0);
        GlStateManager.rotate((System.currentTimeMillis() % 18000L) / 50f, 0, 1, 0);
        GlStateManager.translate(-model.sizeX * 0.5, -model.sizeY * 0.5, -model.sizeZ * 0.5);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.callList(list);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    void close() {
        if (list >= 0) GLAllocation.deleteDisplayLists(list);
        list = -1;
        source = model = null;
    }
}
