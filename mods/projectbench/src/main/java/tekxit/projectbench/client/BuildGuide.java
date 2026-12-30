package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.survey.BuildCheck;
import tekxit.projectbench.survey.PartIdentity;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.util.BlockStateHelper;

import java.util.BitSet;

/** Local, read-only guide. Search compact results from the renderer, never rescan the world. */
final class BuildGuide {
    private enum Mode { OFF, REPAIR, PLACE }
    private static Mode mode = Mode.OFF;
    private static GhostRenderer.Ghost owner;
    private static BlockPos target;
    private static String instruction;

    private BuildGuide() {}

    static void clearTarget() {
        owner = null;
        target = null;
        instruction = null;
    }

    static void reset() {
        mode = Mode.OFF;
        clearTarget();
    }

    static String label() {
        return I18n.format("projectbench.gui.guide." + mode.name().toLowerCase(java.util.Locale.ROOT));
    }

    static void cycle() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        clearTarget();
    }

    static void update(Minecraft mc, int tick) {
        if (mode == Mode.OFF || tick % 10 != 0) return;
        clearTarget();
        BlockPos eye = new BlockPos(mc.player.getPositionEyes(1.0F));
        double best = Math.pow(Math.min(128, PBConfig.renderDistance * 16), 2);
        for (GhostRenderer.Ghost ghost : GhostRenderer.all()) {
            if (!ghost.built) continue;
            BitSet cells = mode == Mode.REPAIR ? ghost.repairs : ghost.missing;
            BlockPos at = nearest(cells, ghost.getPlacement(), eye, best);
            if (at != null) {
                target = at;
                owner = ghost;
                best = eye.distanceSq(at);
            }
        }
        if (owner == null) return;
        Survey s = ClientSurveyCache.get(owner.survey);
        Placement p = owner.placement;
        if (s == null || s.sizeX != p.sizeX || s.sizeY != p.sizeY || s.sizeZ != p.sizeZ
                || !BuildCheck.canInspect(mc.world, target)) {
            clearTarget();
            return;
        }
        int[] xyz = p.fromWorld(target);
        int i = s.blocks[s.index(xyz[0], xyz[1], xyz[2])];
        IBlockState want = p.transform(s.palette.get(i));
        String face = p.transformFace(s.paletteFaces.get(i));
        BuildCheck check = BuildCheck.at(mc.world, target, want, face, s, i);
        if (Survey.isIgnored(want) || check.job == null || (mode == Mode.PLACE) != (check == BuildCheck.PLACE)) {
            clearTarget();
            return;
        }
        String parts = s.paletteParts.get(i);
        if (check == BuildCheck.REPLACE && parts != null && parts.contains(",")
                && mc.world.getBlockState(target).getBlock() == want.getBlock()) {
            String actual = PartIdentity.read(mc.world, target, want);
            if (actual == null) { clearTarget(); return; }
            String key = PartIdentity.missingPart(parts, actual);
            instruction = key == null ? I18n.format("projectbench.guide.extrapart")
                    : I18n.format("projectbench.guide.part", Survey.itemByKey(key).getDisplayName());
            return;
        }
        ItemStack item = s.itemFor(i);
        String name = item.isEmpty() ? want.getBlock().getLocalizedName() : item.getDisplayName();
        net.minecraft.block.properties.IProperty<?> facing = BlockStateHelper.getProperty(want, "facing");
        if (face == null && facing != null) face = want.getValue(facing).toString();
        if (face != null) name += " (" + face + ")";
        else if (check == BuildCheck.TURN) name += " (meta " + want.getBlock().getMetaFromState(want) + ")";
        instruction = I18n.format("projectbench.guide." + check.job, name);
    }

    /** Index order is world-facing X, then Z, then Y, even for mirrored placements. */
    static BlockPos nearest(BitSet cells, Placement p, BlockPos eye, double best) {
        int selected = -1;
        int w = p.worldSizeX(), depth = p.worldSizeZ();
        int px = eye.getX() - p.anchor.getX(), py = eye.getY() - p.anchor.getY(), pz = eye.getZ() - p.anchor.getZ();
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) {
            double dx = i % w - px, dz = i / w % depth - pz, dy = i / w / depth - py;
            double dist = dx * dx + dy * dy + dz * dz;
            if (dist < best) {
                selected = i;
                best = dist;
            }
        }
        return selected < 0 ? null : p.anchor.add(selected % w, selected / w / depth, selected / w % depth);
    }

    static void addHud(java.util.List<String> lines) {
        if (mode == Mode.OFF || GhostRenderer.isMuted()) return;
        if (target == null) {
            lines.add(label() + " §7" + I18n.format("projectbench.guide.none"));
        } else {
            lines.add("§b" + owner.survey + " §f" + target.getX() + " " + target.getY() + " " + target.getZ());
            lines.add(instruction);
        }
    }

    static void draw(double px, double py, double pz) {
        if (target == null) return;
        double x = target.getX() - px, y = target.getY() - py, z = target.getZ() - pz;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableDepth();
        GlStateManager.disableTexture2D();
        GlStateManager.glLineWidth(3.0F);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        GhostRenderer.lineBox(buf, x, y, z, x + 1, y + 1, z + 1, mode == Mode.REPAIR ? 0xFFFFD34E : 0xFF4FFFFF);
        tess.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.enableDepth();
    }
}
