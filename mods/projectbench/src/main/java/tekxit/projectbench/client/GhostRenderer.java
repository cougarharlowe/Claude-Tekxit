package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.culling.Frustum;
import tekxit.projectbench.client.GhostSections.Section;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.Tags;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.plan.PlacedPlan;
import tekxit.projectbench.survey.BuildCheck;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ghost blocks for every placed blueprint in the player's inventory, drawn the way Schematica
 * draws a loaded schematic: the blocks still to place as solid ghost blocks (see-through if
 * enableAlpha is on), and coloured boxes at a quarter opacity: light blue = missing, red = wrong
 * block, orange = right block with the wrong state (facing), purple = should be air. The whole
 * blueprint gets a purple frame. Colours and rules follow Schematica's RenderOverlay (MIT,
 * Jadran "Lunatrius" Kotnik). Each ghost is compiled into display lists and only rebuilt when a
 * block inside it changes.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class GhostRenderer {

    // Schematica's BlockType colours.
    private static final int EXTRA_BLOCK = 0xBF00BF;
    private static final int WRONG_BLOCK = 0xFF0000;
    private static final int WRONG_META = 0xBF5F00;
    private static final int MISSING_BLOCK = 0x00BFFF;
    private static final int OVERLAY_ALPHA = 0x3F;
    private static final int FRAME = 0x7FBF00BF;

    private static final int SECTIONS_PER_TICK = 4;
    private static int nextGhost;
    private static final int MAX_MODELS = 40000;
    private static final double MAX_DISTANCE = 256.0D;

    /** One placed blueprint. */
    public static final class Ghost {
        final String survey;
        String source;
        boolean shared;
        Placement placement;
        final int layerMode;
        final int layer;
        GhostSections sections;
        Survey cachedSurvey;
        IBlockState[] want;
        String[] faces;
        IBakedModel[] modelsById;
        int models;
        boolean built;
        boolean dirty = true;
        int lastBuild = -1000; // Materials uses this to refresh after changes.
        public int toBuild;
        public int wrong;
        public int wrongFacing;
        public int shouldBeEmpty;
        public int done;
        public int unchecked;
        final BitSet repairs = new BitSet();
        final BitSet missing = new BitSet();

        String progressLabel() {
            int total = done + toBuild + wrong + wrongFacing + shouldBeEmpty + unchecked;
            if (sections != null && sections.remaining > 0) return " §7(scanning)";
            if (!built || total == 0) return "";
            return " " + (int) (100L * done / total) + "%" + (unchecked == 0 ? "" : " §7(" + unchecked + " unchecked)");
        }

        Ghost(String survey, Placement placement, int layerMode, int layer) {
            this.survey = survey;
            this.placement = placement;
            this.layerMode = layerMode;
            this.layer = layer;
        }

        public boolean showLayer(int y) {
            switch (layerMode) {
                case ItemBlueprint.LAYERS_SINGLE:
                    return y == layer;
                case ItemBlueprint.LAYERS_BELOW:
                    return y <= layer;
                default:
                    return true;
            }
        }

        public Placement getPlacement() {
            return placement;
        }

        public String getSurvey() {
            return survey;
        }
    }

    private static final Map<String, Ghost> GHOSTS = new LinkedHashMap<>();
    /** Plans shown in the world for everyone (sent by the server; set on the client thread). */
    public static List<PlacedPlan> placedPlans = new ArrayList<>();
    private static final WorldListener LISTENER = new WorldListener();
    private static World listenedWorld;
    private static int ticks;
    private static boolean muted;
    private static String settingsKey = "";

    static boolean isMuted() {
        return muted;
    }

    static boolean toggleAll() {
        muted = !muted;
        if (muted) clearAll();
        return muted;
    }

    private GhostRenderer() {
    }

    private static String key(ItemStack stack) {
        Placement p = ItemBlueprint.getPlacement(stack);
        return ItemBlueprint.getSurveyName(stack) + "|" + (p == null ? "-" : p.key()) + "|"
                + ItemBlueprint.getLayerMode(stack) + "|" + ItemBlueprint.getLayer(stack);
    }

    /** The ghost of this blueprint, if it's placed and drawn. */
    @Nullable
    public static Ghost find(ItemStack stack) {
        Minecraft mc = Minecraft.getMinecraft();
        return ItemBlueprint.isPlaced(stack) && !ItemBlueprint.isHidden(stack) && mc.world != null
                && ItemBlueprint.getDimension(stack) == mc.world.provider.getDimension() ? GHOSTS.get(key(stack)) : null;
    }

    public static Iterable<Ghost> all() {
        return ActivePlans.active();
    }

    public static void markAllDirty() {
        for (Ghost g : GHOSTS.values()) {
            g.dirty = true;
        }
    }

    static void markSurveyDirty(String name) {
        for (Ghost g : GHOSTS.values()) if (g.survey.equals(name)) g.dirty = true;
    }

    static void markDirty(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (Ghost g : GHOSTS.values()) {
            if (g.sections != null) g.sections.dirty(x1, y1, z1, x2, y2, z2);
        }
    }

    private static void free(Ghost g) {
        BuildGuide.clearTarget();
        if (g.sections != null) for (Section section : g.sections.all) {
            if (section.lists >= 0) GL11.glDeleteLists(section.lists, 2);
        }
        g.sections = null;
        g.cachedSurvey = null;
        g.built = false;
        g.done = g.toBuild = g.wrong = g.wrongFacing = g.shouldBeEmpty = g.unchecked = g.models = 0;
        g.repairs.clear();
        g.missing.clear();
    }

    private static void clearAll() {
        BuildGuide.clearTarget();
        for (Ghost g : GHOSTS.values()) {
            free(g);
        }
        GHOSTS.clear();
        ActivePlans.update(GHOSTS.values());
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            clearAll();
            muted = false;
            BuildGuide.reset();
            ActivePlans.reset();
            placedPlans = new ArrayList<>();
            ClientSurveyCache.clear();
        });
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            if (!GHOSTS.isEmpty()) {
                clearAll();
            }
            listenedWorld = null;
            return;
        }
        if (listenedWorld != mc.world) {
            clearAll();
            mc.world.addEventListener(LISTENER);
            listenedWorld = mc.world;
        }
        ticks++;

        String settings = PBConfig.highlight + "/" + PBConfig.highlightAir + "/" + PBConfig.blockDelta
                + "/" + java.util.Arrays.hashCode(PBConfig.extraAirBlocks);
        if (!settings.equals(settingsKey)) {
            settingsKey = settings;
            markAllDirty();
        }

        int dim = mc.world.provider.getDimension();
        if (muted) return;
        Set<String> seen = new HashSet<>();
        List<ItemStack> stacks = new ArrayList<>(mc.player.inventory.mainInventory);
        stacks.addAll(mc.player.inventory.offHandInventory);
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (stack.getItem() instanceof ItemBlueprint && ItemBlueprint.isPlaced(stack) && !ItemBlueprint.isHidden(stack)
                    && ItemBlueprint.getDimension(stack) == dim) {
                String k = key(stack);
                if (seen.add(k)) {
                    Ghost g = GHOSTS.computeIfAbsent(k, ignored -> new Ghost(ItemBlueprint.getSurveyName(stack), ItemBlueprint.getPlacement(stack),
                            ItemBlueprint.getLayerMode(stack), ItemBlueprint.getLayer(stack)));
                    g.source = "item|" + dim + "|" + slot + "|" + g.survey;
                }
            }
        }
        for (PlacedPlan plan : placedPlans) {
            if (plan.dimension == dim && plan.ghost) {
                String k = plan.key();
                if (seen.add(k) && !GHOSTS.containsKey(k)) {
                    // Size 0 until the survey arrives; build() fills in the real size.
                    Ghost g = new Ghost(plan.survey, new Placement(plan.anchor, 0, false, 0, 0, 0), plan.layerMode, plan.layer);
                    g.source = "shared|" + dim + "|" + plan.survey;
                    g.shared = true;
                    GHOSTS.put(k, g);
                }
            }
        }
        Iterator<Map.Entry<String, Ghost>> it = GHOSTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Ghost> e = it.next();
            if (!seen.contains(e.getKey())) {
                free(e.getValue());
                it.remove();
            }
        }
        ActivePlans.update(GHOSTS.values());
        List<Ghost> active = ActivePlans.active();
        // Fair round-robin, with both a count cap and a soft six millisecond budget.
        long deadline = System.nanoTime() + 6000000L;
        int idle = 0;
        for (int count = 0; count < SECTIONS_PER_TICK && idle < active.size();) {
            if (nextGhost >= active.size()) nextGhost = 0;
            Ghost g = active.get(nextGhost++);
            Survey s = ClientSurveyCache.get(g.survey);
            if (s == null) {
                if (g.built) free(g);
                idle++;
                continue;
            }
            if (g.dirty || g.cachedSurvey != s) prepare(g, s);
            if (g.sections.pending.isEmpty()) {
                idle++;
                continue;
            }
            idle = 0;
            build(g, s, mc.world, g.sections.take());
            g.lastBuild = ticks;
            count++;
            if (System.nanoTime() >= deadline) break;
        }
        BuildGuide.update(mc, ticks);
    }

    private static void prepare(Ghost g, Survey s) {
        free(g);
        g.dirty = false;
        g.cachedSurvey = s;
        BlockRendererDispatcher brd = Minecraft.getMinecraft().getBlockRendererDispatcher();
        Placement old = g.placement;
        Placement p = new Placement(old.anchor, old.rotation, old.mirror, s.sizeX, s.sizeY, s.sizeZ);
        g.placement = p;
        g.sections = new GhostSections(p);
        int n = s.palette.size();
        g.want = new IBlockState[n];
        g.faces = new String[n];
        g.modelsById = new IBakedModel[n];
        for (int i = 0; i < n; i++) {
            g.want[i] = p.transform(s.palette.get(i));
            g.faces[i] = p.transformFace(s.paletteFaces.get(i));
            if (g.want[i].getBlock() != Blocks.AIR && !Survey.isIgnored(g.want[i])) {
                g.modelsById[i] = modelFor(brd, g.want[i]);
            }
        }
    }

    private static void build(Ghost g, Survey s, World world, Section sec) {
        Minecraft mc = Minecraft.getMinecraft();
        Placement p = g.placement;
        IBlockState[] want = g.want;
        IBakedModel[] models = g.modelsById;
        int wx = sec.x1 - sec.x0, wy = sec.y1 - sec.y0, wz = sec.z1 - sec.z0;
        int[] types = new int[(wx + 2) * (wy + 2) * (wz + 2)];
        List<int[]> ghosts = new ArrayList<>();
        sec.apply(g, -1);
        sec.done = sec.missing = sec.wrong = sec.turn = sec.extra = sec.unchecked = 0;
        boolean colored = false;
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        // Sample a halo, but count cells and emit models only inside the section.
        for (int y = Math.max(0, sec.y0 - 1); y <= Math.min(p.sizeY - 1, sec.y1); y++) {
            if (!g.showLayer(y)) continue;
            for (int z = Math.max(0, sec.z0 - 1); z <= Math.min(p.worldSizeZ() - 1, sec.z1); z++) {
                for (int x = Math.max(0, sec.x0 - 1); x <= Math.min(p.worldSizeX() - 1, sec.x1); x++) {
                    boolean inside = x >= sec.x0 && x < sec.x1 && y >= sec.y0 && y < sec.y1 && z >= sec.z0 && z < sec.z1;
                    int idx = s.blocks[p.surveyIndex(x, y, z)];
                    if (Survey.isIgnored(want[idx])) continue;
                    wp.setPos(p.anchor.getX() + x, p.anchor.getY() + y, p.anchor.getZ() + z);
                    int index = (y * p.worldSizeZ() + z) * p.worldSizeX() + x;
                    if (inside) {
                        g.repairs.clear(index);
                        g.missing.clear(index);
                    }
                    if (!BuildCheck.canInspect(world, wp)) {
                        if (inside) sec.unchecked++;
                        continue;
                    }
                    BuildCheck check = BuildCheck.at(world, wp, want[idx], g.faces[idx], s, idx);
                    int type = 0;
                    switch (check) {
                        case UNKNOWN:
                            if (inside) sec.unchecked++;
                            break;
                        case DIG:
                            if (inside) sec.extra++;
                            type = PBConfig.highlightAir ? EXTRA_BLOCK : 0;
                            break;
                        case REPLACE:
                            if (inside) sec.wrong++;
                            type = WRONG_BLOCK;
                            break;
                        case TURN:
                            if (inside) sec.turn++;
                            type = WRONG_META;
                            break;
                        case PLACE:
                            type = MISSING_BLOCK;
                            if (inside) {
                                sec.missing++;
                                g.missing.set(index);
                                if (models[idx] != null) {
                                    if (g.models + ghosts.size() < MAX_MODELS) ghosts.add(new int[]{x, y, z, idx});
                                    else g.sections.limited.add(sec);
                                }
                            }
                            break;
                        case DONE:
                            if (inside) sec.done++;
                            break;
                    }
                    if (inside && check.job != null && check != BuildCheck.PLACE) g.repairs.set(index);
                    if (!PBConfig.highlight && type != EXTRA_BLOCK) type = 0;
                    if (inside && type != 0) colored = true;
                    types[cell(x - sec.x0 + 1, y - sec.y0 + 1, z - sec.z0 + 1, wx, wy)] = type;
                }
            }
        }
        sec.models = ghosts.size();
        sec.apply(g, 1);
        g.built = true;
        if (g.models < MAX_MODELS && !g.sections.limited.isEmpty()) {
            g.sections.pending.add(g.sections.limited.iterator().next());
        }
        if (!colored && ghosts.isEmpty()) {
            if (sec.lists >= 0) GL11.glDeleteLists(sec.lists, 2);
            sec.lists = -1;
            return;
        }
        if (sec.lists < 0) sec.lists = GLAllocation.generateDisplayLists(2);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        // List 1: ghost blocks, the real block models with vanilla-style face shading.
        GlStateManager.glNewList(sec.lists, GL11.GL_COMPILE);
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        for (int[] at : ghosts) {
            IBakedModel model = models[at[3]];
            IBlockState state = want[at[3]];
            if (model == null) {
                continue;
            }
            wp.setPos(p.anchor.getX() + at[0], p.anchor.getY() + at[1], p.anchor.getZ() + at[2]);
            try {
                addModel(buf, mc, state, model, wp, world, at[0], at[1], at[2]);
            } catch (RuntimeException e) {
                models[at[3]] = null;
            }
        }
        tess.draw();
        GlStateManager.glEndList();

        // List 2: the coloured faces (only where the neighbour has another colour) in this section.
        double d = PBConfig.blockDelta;
        GlStateManager.glNewList(sec.lists + 1, GL11.GL_COMPILE);
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int y = 0; y < wy; y++) {
            for (int z = 0; z < wz; z++) {
                for (int x = 0; x < wx; x++) {
                    int type = types[cell(x + 1, y + 1, z + 1, wx, wy)];
                    if (type == 0) {
                        continue;
                    }
                    int r = type >> 16 & 0xFF;
                    int gr = type >> 8 & 0xFF;
                    int b = type & 0xFF;
                    double x0 = sec.x0 + x - d;
                    double y0 = sec.y0 + y - d;
                    double z0 = sec.z0 + z - d;
                    double x1 = sec.x0 + x + 1 + d;
                    double y1 = sec.y0 + y + 1 + d;
                    double z1 = sec.z0 + z + 1 + d;
                    if (types[cell(x + 1, y, z + 1, wx, wy)] != type) {
                        quad(buf, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, gr, b);
                    }
                    if (types[cell(x + 1, y + 2, z + 1, wx, wy)] != type) {
                        quad(buf, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, gr, b);
                    }
                    if (types[cell(x + 1, y + 1, z, wx, wy)] != type) {
                        quad(buf, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, gr, b);
                    }
                    if (types[cell(x + 1, y + 1, z + 2, wx, wy)] != type) {
                        quad(buf, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, gr, b);
                    }
                    if (types[cell(x, y + 1, z + 1, wx, wy)] != type) {
                        quad(buf, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, gr, b);
                    }
                    if (types[cell(x + 2, y + 1, z + 1, wx, wy)] != type) {
                        quad(buf, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, gr, b);
                    }
                }
            }
        }
        tess.draw();
        GlStateManager.glEndList();
    }

    private static int cell(int x, int y, int z, int wx, int wy) {
        return (z * (wy + 2) + y) * (wx + 2) + x;
    }

    @Nullable
    private static IBakedModel modelFor(BlockRendererDispatcher brd, IBlockState state) {
        try {
            if (state.getRenderType() != EnumBlockRenderType.MODEL) {
                return null;
            }
            return brd.getModelForState(state);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static final EnumFacing[] SIDES_AND_NULL = {EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, null};

    private static void addModel(BufferBuilder buf, Minecraft mc, IBlockState state, IBakedModel model, BlockPos pos, World world,
                                 int x, int y, int z) {
        for (EnumFacing side : SIDES_AND_NULL) {
            for (BakedQuad quad : model.getQuads(state, side, 0L)) {
                int[] data = quad.getVertexData();
                if (data.length != 28) {
                    continue; // Not the standard 4 x 7 layout; skip rather than draw garbage.
                }
                float shade = shade(quad.getFace());
                float r = shade;
                float gr = shade;
                float b = shade;
                if (quad.hasTintIndex()) {
                    int c = mc.getBlockColors().colorMultiplier(state, world, pos, quad.getTintIndex());
                    r *= (c >> 16 & 0xFF) / 255.0F;
                    gr *= (c >> 8 & 0xFF) / 255.0F;
                    b *= (c & 0xFF) / 255.0F;
                }
                buf.addVertexData(data);
                buf.putColorRGB_F4(r, gr, b);
                EnumFacing f = quad.getFace();
                buf.putNormal(f.getXOffset(), f.getYOffset(), f.getZOffset());
                buf.putPosition(x, y, z);
            }
        }
    }

    /** Vanilla's flat face shading: top full, bottom half, north/south 0.8, east/west 0.6. */
    private static float shade(EnumFacing f) {
        switch (f) {
            case DOWN:
                return 0.5F;
            case NORTH:
            case SOUTH:
                return 0.8F;
            case WEST:
            case EAST:
                return 0.6F;
            default:
                return 1.0F;
        }
    }

    private static void quad(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3, int r, int g, int bl) {
        b.pos(x0, y0, z0).color(r, g, bl, OVERLAY_ALPHA).endVertex();
        b.pos(x1, y1, z1).color(r, g, bl, OVERLAY_ALPHA).endVertex();
        b.pos(x2, y2, z2).color(r, g, bl, OVERLAY_ALPHA).endVertex();
        b.pos(x3, y3, z3).color(r, g, bl, OVERLAY_ALPHA).endVertex();
    }

    static void lineBox(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
        int a = argb >>> 24;
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int bl = argb & 0xFF;
        double e = PBConfig.blockDelta;
        x0 -= e;
        y0 -= e;
        z0 -= e;
        x1 += e;
        y1 += e;
        z1 += e;
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : edges) {
            b.pos(c[ed[0]][0], c[ed[0]][1], c[ed[0]][2]).color(r, g, bl, a).endVertex();
            b.pos(c[ed[1]][0], c[ed[1]][1], c[ed[1]][2]).color(r, g, bl, a).endVertex();
        }
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (GHOSTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return;
        }
        float pt = event.getPartialTicks();
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        boolean seeThrough = PBConfig.enableAlpha && PBConfig.alpha < 1.0D;

        mc.entityRenderer.disableLightmap();
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        Frustum frustum = new Frustum();
        frustum.setPosition(px, py, pz);
        List<Section> visible = new ArrayList<>();
        for (Ghost g : all()) {
            if (!g.built) {
                continue;
            }
            BlockPos a = g.placement.anchor;
            // Distance from the player to the nearest edge of the box, so big plans show while you're inside them.
            double cx = Math.max(0.0D, Math.max(a.getX() - px, px - (a.getX() + g.placement.worldSizeX())));
            double cz = Math.max(0.0D, Math.max(a.getZ() - pz, pz - (a.getZ() + g.placement.worldSizeZ())));
            double maxDistance = Math.min(MAX_DISTANCE, PBConfig.renderDistance * 16.0D);
            if (cx * cx + cz * cz > maxDistance * maxDistance) {
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(a.getX() - px, a.getY() - py, a.getZ() - pz);

            // Ghost blocks.
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.enableTexture2D();
            if (seeThrough) {
                GlStateManager.enableBlend();
                GL14.glBlendColor(1.0F, 1.0F, 1.0F, (float) PBConfig.alpha);
                GlStateManager.blendFunc(0x8003, 0x8004); // GL_CONSTANT_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA
                GlStateManager.depthMask(false);
            } else {
                GlStateManager.disableBlend();
                GlStateManager.depthMask(true);
            }
            visible.clear();
            for (Section sec : g.sections.all) {
                if (sec.lists >= 0 && frustum.isBoundingBoxInFrustum(sec.box)) {
                    visible.add(sec);
                    if (sec.models > 0) GlStateManager.callList(sec.lists);
                }
            }

            // Coloured faces and frame.
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthMask(false);
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.glLineWidth(1.5F);
            for (Section sec : visible) GlStateManager.callList(sec.lists + 1);
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder frame = tess.getBuffer();
            frame.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            lineBox(frame, 0, 0, 0, g.placement.worldSizeX(), g.placement.sizeY, g.placement.worldSizeZ(), FRAME);
            tess.draw();
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();

            GlStateManager.popMatrix();
        }
        BuildGuide.draw(px, py, pz);
        GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.glLineWidth(1.0F);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        mc.entityRenderer.enableLightmap();
    }
}
