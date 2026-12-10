package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.Tags;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.survey.Survey;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Draws a survey as a glowing, turning hologram above a Projection Bench.
 *
 * The look follows OpenComputers' hologram projector (code MIT, (c) 2013-2015 Florian "Sangar"
 * Nücke; art CC0): every block becomes a voxel drawn with additive blending and the scan-line
 * "hologram_effect" texture, with a slight random flicker, plus a light cone from the lens.
 * Each block keeps its map colour (or all hologram blue), and only faces next to air are drawn.
 * The voxels are compiled once into a display list per survey / layer / colour mode.
 */
public class HologramRenderer extends TileEntitySpecialRenderer<TileProjectionBench> {

    private static final ResourceLocation EFFECT = new ResourceLocation(Tags.MOD_ID, "textures/models/hologram_effect.png");
    private static final int HOLO_BLUE = 0x40C8FF;
    private static final int HOLO_MACHINE = 0xB4F4FF;
    private static final int MAX_LISTS = 24;
    private static final Random RANDOM = new Random();

    /** Display lists by "survey|layer|colours", least recently used first. */
    private static final LinkedHashMap<String, Integer> LISTS = new LinkedHashMap<String, Integer>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            if (size() > MAX_LISTS) {
                GLAllocation.deleteDisplayLists(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    /** Throw away every compiled hologram (new survey data arrived, or we left the server). */
    public static void clearAll() {
        for (Iterator<Integer> it = LISTS.values().iterator(); it.hasNext(); ) {
            GLAllocation.deleteDisplayLists(it.next());
            it.remove();
        }
    }

    @Override
    public boolean isGlobalRenderer(TileProjectionBench te) {
        return true;
    }

    @Override
    public void render(TileProjectionBench te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (!te.isOn() || te.getSurvey().isEmpty() || te.getWorld() == null) {
            return;
        }
        Survey s = ClientSurveyCache.get(te.getSurvey());
        if (s == null || s.sizeX <= 0 || s.sizeY <= 0 || s.sizeZ <= 0) {
            return;
        }
        int topLayer = te.getLayer() < 0 ? s.sizeY - 1 : Math.min(te.getLayer(), s.sizeY - 1);
        int list = listFor(s, topLayer, te.isBlockColours());

        float maxSide = Math.max(s.sizeX, Math.max(s.sizeY, s.sizeZ));
        float scale = te.getSize() / maxSide;
        double baseY = 1.0D + te.getHeight();
        float time = (te.getWorld().getTotalWorldTime() % 7200L) + partialTicks;
        float spin = te.getSpin() == 1 ? time * 0.5F : te.getSpin() == 2 ? time * 2.0F : 0.0F;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.rotate(-(te.getYaw() + spin), 0.0F, 1.0F, 0.0F);

        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        // Light cone from the lens up to the hologram's base.
        GlStateManager.disableTexture2D();
        drawBeam(baseY, te.getSize() * 0.5F * Math.max(s.sizeX, s.sizeZ) / maxSide);

        // The hologram.
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0D, baseY, 0.0D);
        if (RANDOM.nextFloat() < 0.03F) {
            // A little flicker now and then, as holograms do.
            GlStateManager.translate(RANDOM.nextGaussian() * 0.01D, RANDOM.nextGaussian() * 0.01D, RANDOM.nextGaussian() * 0.01D);
            GlStateManager.scale(1.0D + RANDOM.nextGaussian() * 0.01D, 1.0D + RANDOM.nextGaussian() * 0.002D, 1.0D + RANDOM.nextGaussian() * 0.01D);
        }
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(-s.sizeX / 2.0D, 0.0D, -s.sizeZ / 2.0D);

        GlStateManager.enableTexture2D();
        bindTexture(EFFECT);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.callList(list);

        // Faint frame around the whole survey, so its size reads even when cut away.
        GlStateManager.disableTexture2D();
        GlStateManager.glLineWidth(1.5F);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        GhostRenderer.lineBox(buf, 0, 0, 0, s.sizeX, s.sizeY, s.sizeZ, 0x5040C8FF);
        tess.draw();
        GlStateManager.popMatrix();

        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** A four-sided cone of light from the lens (top centre of the half block) to the hologram. */
    private static void drawBeam(double topY, float half) {
        double lens = 0.12D;
        double bottomY = 0.5D;
        float r = (HOLO_BLUE >> 16 & 255) / 255.0F;
        float g = (HOLO_BLUE >> 8 & 255) / 255.0F;
        float b = (HOLO_BLUE & 255) / 255.0F;
        float a0 = 0.35F;
        float a1 = 0.04F;
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            double[] c0 = corners[i];
            double[] c1 = corners[(i + 1) % 4];
            buf.pos(c0[0] * lens, bottomY, c0[1] * lens).color(r, g, b, a0).endVertex();
            buf.pos(c1[0] * lens, bottomY, c1[1] * lens).color(r, g, b, a0).endVertex();
            buf.pos(c1[0] * half, topY, c1[1] * half).color(r, g, b, a1).endVertex();
            buf.pos(c0[0] * half, topY, c0[1] * half).color(r, g, b, a1).endVertex();
        }
        tess.draw();
    }

    private static int listFor(Survey s, int topLayer, boolean blockColours) {
        String key = s.name + "|" + topLayer + "|" + blockColours;
        Integer list = LISTS.get(key);
        if (list == null) {
            list = compile(s, topLayer, blockColours);
            LISTS.put(key, list);
        }
        return list;
    }

    private static int compile(Survey s, int topLayer, boolean blockColours) {
        int n = s.palette.size();
        boolean[] air = new boolean[n];
        int[] colour = new int[n];
        for (int i = 0; i < n; i++) {
            IBlockState st = s.palette.get(i);
            air[i] = st.getBlock() == Blocks.AIR || Survey.isIgnored(st);
            colour[i] = air[i] ? 0 : colourOf(st, blockColours);
        }

        int list = GLAllocation.generateDisplayLists(1);
        GlStateManager.glNewList(list, GL11.GL_COMPILE);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int y = 0; y <= topLayer; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int id = s.blocks[s.index(x, y, z)];
                    if (air[id]) {
                        continue;
                    }
                    int c = colour[id];
                    if (open(s, air, topLayer, x, y + 1, z)) {
                        face(buf, c, 1.00F, x, y + 1, z, x + 1, y + 1, z, x + 1, y + 1, z + 1, x, y + 1, z + 1);
                    }
                    if (open(s, air, topLayer, x, y - 1, z)) {
                        face(buf, c, 0.50F, x, y, z + 1, x + 1, y, z + 1, x + 1, y, z, x, y, z);
                    }
                    if (open(s, air, topLayer, x, y, z - 1)) {
                        face(buf, c, 0.80F, x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z);
                    }
                    if (open(s, air, topLayer, x, y, z + 1)) {
                        face(buf, c, 0.80F, x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1);
                    }
                    if (open(s, air, topLayer, x - 1, y, z)) {
                        face(buf, c, 0.65F, x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z);
                    }
                    if (open(s, air, topLayer, x + 1, y, z)) {
                        face(buf, c, 0.65F, x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1);
                    }
                }
            }
        }
        tess.draw();
        GlStateManager.glEndList();
        return list;
    }

    /** True when the neighbour is outside the shown part or air, so this face can be seen. */
    private static boolean open(Survey s, boolean[] air, int topLayer, int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= s.sizeX || y > topLayer || z >= s.sizeZ) {
            return true;
        }
        return air[s.blocks[s.index(x, y, z)]];
    }

    /** One quad; the scan-line texture runs top to bottom across each face. */
    private static void face(BufferBuilder buf, int rgb, float shade,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3) {
        int r = (int) ((rgb >> 16 & 255) * shade);
        int g = (int) ((rgb >> 8 & 255) * shade);
        int b = (int) ((rgb & 255) * shade);
        int a = 0xC0;
        buf.pos(x0, y0, z0).tex(0.0D, 0.0D).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z1).tex(1.0D, 0.0D).color(r, g, b, a).endVertex();
        buf.pos(x2, y2, z2).tex(1.0D, 1.0D).color(r, g, b, a).endVertex();
        buf.pos(x3, y3, z3).tex(0.0D, 1.0D).color(r, g, b, a).endVertex();
    }

    /**
     * Blue mode: machines and pipes (blocks with a tile entity) brighter than the rest.
     * Colour mode: the block's map colour, nudged towards hologram blue and lifted so dark blocks
     * still glow under additive blending.
     */
    private static int colourOf(IBlockState st, boolean blockColours) {
        boolean machine = st.getBlock().hasTileEntity(st);
        if (!blockColours) {
            return machine ? HOLO_MACHINE : HOLO_BLUE;
        }
        int rgb;
        try {
            rgb = st.getMapColor(Minecraft.getMinecraft().world, BlockPos.ORIGIN).colorValue;
        } catch (RuntimeException e) {
            rgb = 0;
        }
        if (rgb == 0) {
            rgb = machine ? HOLO_MACHINE : HOLO_BLUE;
        }
        float r = (rgb >> 16 & 255) * 0.75F + (HOLO_BLUE >> 16 & 255) * 0.25F;
        float g = (rgb >> 8 & 255) * 0.75F + (HOLO_BLUE >> 8 & 255) * 0.25F;
        float b = (rgb & 255) * 0.75F + (HOLO_BLUE & 255) * 0.25F;
        float max = Math.max(r, Math.max(g, b));
        if (max < 140.0F) {
            float k = 140.0F / Math.max(1.0F, max);
            r *= k;
            g *= k;
            b *= k;
        }
        return (Math.min(255, (int) r) << 16) | (Math.min(255, (int) g) << 8) | Math.min(255, (int) b);
    }
}
