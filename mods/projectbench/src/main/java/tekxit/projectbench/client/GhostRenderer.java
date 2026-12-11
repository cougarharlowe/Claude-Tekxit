package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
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
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nullable;
import java.util.ArrayList;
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

    private static final int REBUILD_EVERY_TICKS = 10;
    private static final int MAX_MODELS = 40000;
    private static final double MAX_DISTANCE = 256.0D;

    /** One placed blueprint. */
    public static final class Ghost {
        final String survey;
        Placement placement;
        final int layerMode;
        final int layer;
        int lists = -1;
        boolean built;
        boolean dirty = true;
        int lastBuild = -1000;
        public int toBuild;
        public int wrong;
        public int wrongFacing;
        public int shouldBeEmpty;
        public int done;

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
    private static String settingsKey = "";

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
        return ItemBlueprint.isPlaced(stack) ? GHOSTS.get(key(stack)) : null;
    }

    public static Iterable<Ghost> all() {
        return GHOSTS.values();
    }

    public static void markAllDirty() {
        for (Ghost g : GHOSTS.values()) {
            g.dirty = true;
        }
    }

    static void markDirty(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (Ghost g : GHOSTS.values()) {
            Placement p = g.placement;
            // One block of margin: a neighbour change can change which coloured faces show.
            if (x2 >= p.anchor.getX() - 1 && x1 <= p.anchor.getX() + p.worldSizeX()
                    && y2 >= p.anchor.getY() - 1 && y1 <= p.anchor.getY() + p.sizeY
                    && z2 >= p.anchor.getZ() - 1 && z1 <= p.anchor.getZ() + p.worldSizeZ()) {
                g.dirty = true;
            }
        }
    }

    private static void free(Ghost g) {
        if (g.lists >= 0) {
            GL11.glDeleteLists(g.lists, 2);
            g.lists = -1;
        }
    }

    private static void clearAll() {
        for (Ghost g : GHOSTS.values()) {
            free(g);
        }
        GHOSTS.clear();
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            clearAll();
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

        String settings = PBConfig.highlight + "/" + PBConfig.highlightAir + "/" + PBConfig.blockDelta;
        if (!settings.equals(settingsKey)) {
            settingsKey = settings;
            markAllDirty();
        }

        int dim = mc.world.provider.getDimension();
        Set<String> seen = new HashSet<>();
        List<ItemStack> stacks = new ArrayList<>(mc.player.inventory.mainInventory);
        stacks.addAll(mc.player.inventory.offHandInventory);
        for (ItemStack stack : stacks) {
            if (stack.getItem() instanceof ItemBlueprint && ItemBlueprint.isPlaced(stack) && !ItemBlueprint.isHidden(stack)
                    && ItemBlueprint.getDimension(stack) == dim) {
                String k = key(stack);
                if (seen.add(k) && !GHOSTS.containsKey(k)) {
                    GHOSTS.put(k, new Ghost(ItemBlueprint.getSurveyName(stack), ItemBlueprint.getPlacement(stack),
                            ItemBlueprint.getLayerMode(stack), ItemBlueprint.getLayer(stack)));
                }
            }
        }
        for (PlacedPlan plan : placedPlans) {
            if (plan.dimension == dim && plan.ghost) {
                String k = plan.key();
                if (seen.add(k) && !GHOSTS.containsKey(k)) {
                    // Size 0 until the survey arrives; build() fills in the real size.
                    GHOSTS.put(k, new Ghost(plan.survey, new Placement(plan.anchor, 0, false, 0, 0, 0), plan.layerMode, plan.layer));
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
        for (Ghost g : GHOSTS.values()) {
            if (g.dirty && ticks - g.lastBuild >= REBUILD_EVERY_TICKS) {
                Survey s = ClientSurveyCache.get(g.survey);
                if (s != null) {
                    build(g, s, mc.world);
                    g.lastBuild = ticks;
                    g.dirty = false;
                    break;
                }
            }
        }
    }

    private static void build(Ghost g, Survey s, World world) {
        Minecraft mc = Minecraft.getMinecraft();
        BlockRendererDispatcher brd = mc.getBlockRendererDispatcher();
        Placement p = g.placement;
        if (p.sizeX != s.sizeX || p.sizeY != s.sizeY || p.sizeZ != s.sizeZ) {
            p = new Placement(p.anchor, p.rotation, p.mirror, s.sizeX, s.sizeY, s.sizeZ);
            g.placement = p;
        }
        int n = s.palette.size();
        IBlockState[] want = new IBlockState[n];
        boolean[] air = new boolean[n];
        boolean[] ignored = new boolean[n];
        IBakedModel[] models = new IBakedModel[n];
        for (int i = 0; i < n; i++) {
            want[i] = p.transform(s.palette.get(i));
            ignored[i] = Survey.isIgnored(want[i]);
            air[i] = want[i].getBlock() == Blocks.AIR || ignored[i];
            models[i] = air[i] ? null : modelFor(brd, want[i]);
        }

        // Classify every position, in placed (world-facing) coordinates, with a 1-block border.
        int wx = p.worldSizeX();
        int wy = p.sizeY;
        int wz = p.worldSizeZ();
        int[] types = new int[(wx + 2) * (wy + 2) * (wz + 2)];
        List<int[]> ghosts = new ArrayList<>();
        int done = 0;
        int toBuild = 0;
        int wrong = 0;
        int wrongMeta = 0;
        int extra = 0;
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            if (!g.showLayer(y)) {
                continue;
            }
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    if (ignored[idx]) {
                        continue;
                    }
                    BlockPos local = p.toLocal(x, y, z);
                    wp.setPos(p.anchor.getX() + local.getX(), p.anchor.getY() + local.getY(), p.anchor.getZ() + local.getZ());
                    if (!world.isBlockLoaded(wp)) {
                        continue;
                    }
                    IBlockState have = world.getBlockState(wp);
                    boolean mcAir = world.isAirBlock(wp) || PBConfig.isExtraAirBlock(have.getBlock());
                    int type = 0;
                    if (!mcAir && air[idx]) {
                        extra++;
                        type = PBConfig.highlightAir ? EXTRA_BLOCK : 0;
                    } else if (!mcAir) {
                        if (have.getBlock() != want[idx].getBlock()) {
                            wrong++;
                            type = WRONG_BLOCK;
                        } else if (have.getBlock().getMetaFromState(have) != want[idx].getBlock().getMetaFromState(want[idx])) {
                            wrongMeta++;
                            type = WRONG_META;
                        } else {
                            done++;
                        }
                    } else if (!air[idx]) {
                        toBuild++;
                        type = MISSING_BLOCK;
                        if (ghosts.size() < MAX_MODELS) {
                            ghosts.add(new int[]{local.getX(), local.getY(), local.getZ(), idx});
                        }
                    } else {
                        // the plan wants this cell empty and it is: done (clearing plans are all such cells)
                        done++;
                    }
                    if (!PBConfig.highlight && type != EXTRA_BLOCK) {
                        type = 0;
                    }
                    types[cell(local.getX() + 1, local.getY() + 1, local.getZ() + 1, wx, wy)] = type;
                }
            }
        }
        g.toBuild = toBuild;
        g.wrong = wrong;
        g.wrongFacing = wrongMeta;
        g.shouldBeEmpty = extra;
        g.done = done;

        if (g.lists < 0) {
            g.lists = GLAllocation.generateDisplayLists(2);
        }
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        // List 1: ghost blocks, the real block models with vanilla-style face shading.
        GlStateManager.glNewList(g.lists, GL11.GL_COMPILE);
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

        // List 2: the coloured faces (only where the neighbour has another colour) and the frame.
        double d = PBConfig.blockDelta;
        GlStateManager.glNewList(g.lists + 1, GL11.GL_COMPILE);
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
                    double x0 = x - d;
                    double y0 = y - d;
                    double z0 = z - d;
                    double x1 = x + 1 + d;
                    double y1 = y + 1 + d;
                    double z1 = z + 1 + d;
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
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        lineBox(buf, 0, 0, 0, wx, wy, wz, FRAME);
        tess.draw();
        GlStateManager.glEndList();
        g.built = true;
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
        for (Ghost g : GHOSTS.values()) {
            if (!g.built || g.lists < 0) {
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
            GlStateManager.callList(g.lists);

            // Coloured faces and frame.
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthMask(false);
            GlStateManager.disableTexture2D();
            GlStateManager.disableCull();
            GlStateManager.glLineWidth(1.5F);
            GlStateManager.callList(g.lists + 1);
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();

            GlStateManager.popMatrix();
        }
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
