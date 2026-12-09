package tekxit.projectbench.client;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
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
import tekxit.projectbench.Tags;
import tekxit.projectbench.item.ItemBlueprint;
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
 * Schematica-style ghosts for every placed blueprint in the player's inventory:
 * blocks still to build as see-through models, wrong blocks as red boxes, right block but facing
 * the wrong way as orange boxes, blocks that should be empty as pink outlines, finished blocks
 * not drawn at all. Each ghost is compiled into display lists and only rebuilt when a block
 * inside it changes, so drawing it costs almost nothing per frame.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class GhostRenderer {

    private static final int REBUILD_EVERY_TICKS = 10;
    private static final int MAX_MODELS = 30000;
    private static final int MAX_MARKS = 40000;
    private static final double MAX_DISTANCE = 256.0D;
    private static final float GHOST_ALPHA = 0.45F;

    /** One placed blueprint. */
    public static final class Ghost {
        final String survey;
        final Placement placement;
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

        Ghost(String survey, Placement placement, int layer) {
            this.survey = survey;
            this.placement = placement;
            this.layer = layer;
        }
    }

    private static final Map<String, Ghost> GHOSTS = new LinkedHashMap<>();
    private static final WorldListener LISTENER = new WorldListener();
    private static World listenedWorld;
    private static int ticks;

    private GhostRenderer() {
    }

    private static String key(ItemStack stack) {
        Placement p = ItemBlueprint.getPlacement(stack);
        return ItemBlueprint.getSurveyName(stack) + "|" + (p == null ? "-" : p.key()) + "|" + ItemBlueprint.getLayer(stack);
    }

    /** The ghost of this blueprint, if it's placed and drawn. */
    @Nullable
    public static Ghost find(ItemStack stack) {
        return ItemBlueprint.isPlaced(stack) ? GHOSTS.get(key(stack)) : null;
    }

    public static void markAllDirty() {
        for (Ghost g : GHOSTS.values()) {
            g.dirty = true;
        }
    }

    static void markDirty(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (Ghost g : GHOSTS.values()) {
            Placement p = g.placement;
            if (x2 >= p.anchor.getX() && x1 < p.anchor.getX() + p.worldSizeX()
                    && y2 >= p.anchor.getY() && y1 < p.anchor.getY() + p.sizeY
                    && z2 >= p.anchor.getZ() && z1 < p.anchor.getZ() + p.worldSizeZ()) {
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

        int dim = mc.world.provider.getDimension();
        Set<String> seen = new HashSet<>();
        List<ItemStack> stacks = new ArrayList<>(mc.player.inventory.mainInventory);
        stacks.addAll(mc.player.inventory.offHandInventory);
        for (ItemStack stack : stacks) {
            if (stack.getItem() instanceof ItemBlueprint && ItemBlueprint.isPlaced(stack) && ItemBlueprint.getDimension(stack) == dim) {
                String k = key(stack);
                if (seen.add(k) && !GHOSTS.containsKey(k)) {
                    GHOSTS.put(k, new Ghost(ItemBlueprint.getSurveyName(stack), ItemBlueprint.getPlacement(stack), ItemBlueprint.getLayer(stack)));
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
        // Rebuild at most one ghost per tick, each at most every half second.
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

    private static boolean sameMeta(IBlockState a, IBlockState b) {
        return a.getBlock().getMetaFromState(a) == b.getBlock().getMetaFromState(b);
    }

    private static void build(Ghost g, Survey s, World world) {
        Minecraft mc = Minecraft.getMinecraft();
        BlockRendererDispatcher brd = mc.getBlockRendererDispatcher();
        Placement p = g.placement;
        if (p.sizeX != s.sizeX || p.sizeY != s.sizeY || p.sizeZ != s.sizeZ) {
            // Blueprint printed from an older survey of the same name: use the survey's size.
            p = new Placement(p.anchor, p.rotation, p.mirror, s.sizeX, s.sizeY, s.sizeZ);
        }
        int n = s.palette.size();
        IBlockState[] want = new IBlockState[n];
        boolean[] air = new boolean[n];
        boolean[] hasModel = new boolean[n];
        for (int i = 0; i < n; i++) {
            want[i] = p.transform(s.palette.get(i));
            air[i] = want[i].getBlock() == Blocks.AIR;
            hasModel[i] = !air[i] && hasQuads(brd, want[i]);
        }

        List<int[]> models = new ArrayList<>();
        List<int[]> missingBoxes = new ArrayList<>();
        List<int[]> wrong = new ArrayList<>();
        List<int[]> wrongFacing = new ArrayList<>();
        List<int[]> extra = new ArrayList<>();
        int done = 0;
        int toBuild = 0;
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            if (g.layer >= 0 && y != g.layer) {
                continue;
            }
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    BlockPos local = p.toLocal(x, y, z);
                    wp.setPos(p.anchor.getX() + local.getX(), p.anchor.getY() + local.getY(), p.anchor.getZ() + local.getZ());
                    if (!world.isBlockLoaded(wp)) {
                        continue;
                    }
                    IBlockState have = world.getBlockState(wp);
                    Block hb = have.getBlock();
                    int[] at = {local.getX(), local.getY(), local.getZ(), idx};
                    boolean emptyThere = hb.isAir(have, world, wp) || hb.isReplaceable(world, wp);
                    if (air[idx]) {
                        if (!emptyThere) {
                            extra.add(at);
                        }
                    } else if (hb == want[idx].getBlock()) {
                        if (sameMeta(have, want[idx])) {
                            done++;
                        } else {
                            wrongFacing.add(at);
                        }
                    } else if (emptyThere) {
                        toBuild++;
                        if (hasModel[idx] && models.size() < MAX_MODELS) {
                            models.add(at);
                        } else {
                            missingBoxes.add(at);
                        }
                    } else {
                        wrong.add(at);
                    }
                }
            }
        }
        g.toBuild = toBuild;
        g.wrong = wrong.size();
        g.wrongFacing = wrongFacing.size();
        g.shouldBeEmpty = extra.size();
        g.done = done;

        if (g.lists < 0) {
            g.lists = GLAllocation.generateDisplayLists(2);
        }
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        // List 1: the see-through block models still to build.
        List<int[]> failed = new ArrayList<>();
        GlStateManager.glNewList(g.lists, GL11.GL_COMPILE);
        for (int[] at : models) {
            IBlockState state = want[at[3]];
            GlStateManager.pushMatrix();
            GlStateManager.translate(at[0], at[1], at[2]);
            try {
                IBakedModel model = brd.getModelForState(state);
                brd.getBlockModelRenderer().renderModelBrightnessColor(state, model, 1.0F, 1.0F, 1.0F, 1.0F);
            } catch (RuntimeException e) {
                failed.add(at);
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.glEndList();
        missingBoxes.addAll(failed);

        // List 2: boxes and outlines, coloured by what's wrong.
        GlStateManager.glNewList(g.lists + 1, GL11.GL_COMPILE);
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int marks = 0;
        for (int[] at : missingBoxes) {
            if (marks++ > MAX_MARKS) {
                break;
            }
            quadBox(buf, at, 0.25D, 0.35F, 0.75F, 1.0F, 0.30F);
        }
        for (int[] at : wrong) {
            if (marks++ > MAX_MARKS) {
                break;
            }
            quadBox(buf, at, 0.0D, 1.0F, 0.15F, 0.15F, 0.35F);
        }
        for (int[] at : wrongFacing) {
            if (marks++ > MAX_MARKS) {
                break;
            }
            quadBox(buf, at, 0.0D, 1.0F, 0.6F, 0.1F, 0.30F);
        }
        tess.draw();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        marks = 0;
        for (int[] at : extra) {
            if (marks++ > MAX_MARKS) {
                break;
            }
            lineBox(buf, at[0], at[1], at[2], at[0] + 1, at[1] + 1, at[2] + 1, 1.0F, 0.3F, 0.85F, 0.9F);
        }
        for (int[] at : wrong) {
            if (marks++ > MAX_MARKS) {
                break;
            }
            lineBox(buf, at[0], at[1], at[2], at[0] + 1, at[1] + 1, at[2] + 1, 1.0F, 0.15F, 0.15F, 1.0F);
        }
        // Frame around the whole blueprint, and around the shown layer.
        lineBox(buf, 0, 0, 0, p.worldSizeX(), p.sizeY, p.worldSizeZ(), 0.25F, 0.85F, 1.0F, 0.8F);
        if (g.layer >= 0) {
            lineBox(buf, 0, g.layer, 0, p.worldSizeX(), g.layer + 1, p.worldSizeZ(), 1.0F, 1.0F, 1.0F, 0.9F);
        }
        tess.draw();
        GlStateManager.glEndList();
        g.built = true;
    }

    private static boolean hasQuads(BlockRendererDispatcher brd, IBlockState state) {
        try {
            if (state.getRenderType() != EnumBlockRenderType.MODEL) {
                return false;
            }
            IBakedModel model = brd.getModelForState(state);
            if (!model.getQuads(state, null, 0L).isEmpty()) {
                return true;
            }
            for (EnumFacing f : EnumFacing.values()) {
                if (!model.getQuads(state, f, 0L).isEmpty()) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            return false;
        }
        return false;
    }

    private static void quadBox(BufferBuilder b, int[] at, double inset, float r, float g, float bl, float a) {
        double x0 = at[0] + inset;
        double y0 = at[1] + inset;
        double z0 = at[2] + inset;
        double x1 = at[0] + 1 - inset;
        double y1 = at[1] + 1 - inset;
        double z1 = at[2] + 1 - inset;
        double e = 0.002D;
        x0 -= e;
        y0 -= e;
        z0 -= e;
        x1 += e;
        y1 += e;
        z1 += e;
        // bottom, top, north, south, west, east
        v(b, x0, y0, z0, r, g, bl, a); v(b, x1, y0, z0, r, g, bl, a); v(b, x1, y0, z1, r, g, bl, a); v(b, x0, y0, z1, r, g, bl, a);
        v(b, x0, y1, z0, r, g, bl, a); v(b, x0, y1, z1, r, g, bl, a); v(b, x1, y1, z1, r, g, bl, a); v(b, x1, y1, z0, r, g, bl, a);
        v(b, x0, y0, z0, r, g, bl, a); v(b, x0, y1, z0, r, g, bl, a); v(b, x1, y1, z0, r, g, bl, a); v(b, x1, y0, z0, r, g, bl, a);
        v(b, x0, y0, z1, r, g, bl, a); v(b, x1, y0, z1, r, g, bl, a); v(b, x1, y1, z1, r, g, bl, a); v(b, x0, y1, z1, r, g, bl, a);
        v(b, x0, y0, z0, r, g, bl, a); v(b, x0, y0, z1, r, g, bl, a); v(b, x0, y1, z1, r, g, bl, a); v(b, x0, y1, z0, r, g, bl, a);
        v(b, x1, y0, z0, r, g, bl, a); v(b, x1, y1, z0, r, g, bl, a); v(b, x1, y1, z1, r, g, bl, a); v(b, x1, y0, z1, r, g, bl, a);
    }

    private static void lineBox(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
                                float r, float g, float bl, float a) {
        double e = 0.004D;
        x0 -= e;
        y0 -= e;
        z0 -= e;
        x1 += e;
        y1 += e;
        z1 += e;
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : edges) {
            v(b, c[ed[0]][0], c[ed[0]][1], c[ed[0]][2], r, g, bl, a);
            v(b, c[ed[1]][0], c[ed[1]][1], c[ed[1]][2], r, g, bl, a);
        }
    }

    private static void v(BufferBuilder b, double x, double y, double z, float r, float g, float bl, float a) {
        b.pos(x, y, z).color(r, g, bl, a).endVertex();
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

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.depthMask(false);
        for (Ghost g : GHOSTS.values()) {
            if (!g.built || g.lists < 0) {
                continue;
            }
            BlockPos a = g.placement.anchor;
            double cx = a.getX() + g.placement.worldSizeX() / 2.0D - px;
            double cz = a.getZ() + g.placement.worldSizeZ() / 2.0D - pz;
            if (cx * cx + cz * cz > MAX_DISTANCE * MAX_DISTANCE) {
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(a.getX() - px, a.getY() - py, a.getZ() - pz);

            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.enableTexture2D();
            GL14.glBlendColor(1.0F, 1.0F, 1.0F, GHOST_ALPHA);
            // GL_CONSTANT_ALPHA / GL_ONE_MINUS_CONSTANT_ALPHA: LWJGL 2's GL14 class has no fields for these
            GlStateManager.blendFunc(0x8003, 0x8004);
            GlStateManager.callList(g.lists);

            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableTexture2D();
            GlStateManager.glLineWidth(2.0F);
            GlStateManager.callList(g.lists + 1);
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
    }
}
