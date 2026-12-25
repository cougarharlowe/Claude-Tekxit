package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.block.TileSimulationStation;
import tekxit.projectbench.sim.Catalog;
import tekxit.projectbench.sim.Plan;
import tekxit.projectbench.sim.Solver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * The plan in the Simulation Station, projected in 3D above it: machines as glowing boxes, pipes in
 * the colour of what they carry with dots running along them (faster the fuller the pipe), and
 * whatever holds the flow back pulsing red, with the headline floating over the top.
 *
 * Same hologram look as the Projection Bench (additive light, a little flicker, a light cone from
 * the station). The plan's top-down map keeps its compass: up on the map is north here, until the
 * player turns or spins the projection from the plan screen (View menu).
 *
 * Look at a machine in the projection (first person) and it lights up white with a tag giving its
 * name, how hard it runs and what is wrong with it, so you can tell which box is which.
 */
public class SimulationRenderer extends TileEntitySpecialRenderer<TileSimulationStation> {

    /** Widest side of the projection, in blocks. */
    private static final float SPAN = 6.0F;
    /** Largest size of one plan block, so small plans don't look like toys. */
    private static final float MAX_CELL = 0.4F;
    private static final double LIFT = 1.15D;

    private static final int HOLO = 0x40C8FF;
    private static final int PALE = 0xB4F4FF;
    private static final int RED = 0xFF3030;
    private static final int ORANGE = 0xFF9F1C;
    private static final int IDLE = 0x5A6E80;
    private static final Random RANDOM = new Random();

    private static final class Cached {
        int version = Integer.MIN_VALUE;
        Plan plan;
        Solver solved;
        int x0;
        int y0;
        int x1;
        int y1;
        final Map<Integer, float[]> routes = new HashMap<>();
    }

    private final Map<TileSimulationStation, Cached> cache = new WeakHashMap<>();

    /** How each station's projection is turned, on this client only (set from the plan screen). */
    private static final class View {
        int turns;
        boolean spin;
        float spinDeg;
        long last;
    }

    private static final Map<BlockPos, View> VIEWS = new HashMap<>();
    /** Degrees a second while spinning: one slow turn every 40 seconds. */
    private static final float SPIN_SPEED = 9.0F;
    /** How far away (blocks) a player can be and still get the look-at tag. */
    private static final double LOOK_RANGE = 16.0D;

    private static View view(BlockPos pos) {
        if (VIEWS.size() > 64 && !VIEWS.containsKey(pos)) {
            VIEWS.clear();
        }
        return VIEWS.computeIfAbsent(pos.toImmutable(), k -> new View());
    }

    /** Turn the 3D projection of the station at pos a quarter turn clockwise (seen from above). */
    public static void turn(BlockPos pos) {
        View v = view(pos);
        v.turns = (v.turns + 1) & 3;
    }

    /** Start or stop a slow spin of the projection; it stops where it is. */
    public static void toggleSpin(BlockPos pos) {
        View v = view(pos);
        v.spin = !v.spin;
        v.last = System.nanoTime();
    }

    public static boolean spinning(BlockPos pos) {
        View v = VIEWS.get(pos);
        return v != null && v.spin;
    }

    /** Current turn of the projection in degrees, clockwise seen from above. */
    private static float yawOf(BlockPos pos) {
        View v = VIEWS.get(pos);
        if (v == null) {
            return 0.0F;
        }
        if (v.spin) {
            long now = System.nanoTime();
            float dt = Math.min(0.1F, Math.max(0.0F, (now - v.last) / 1.0e9F));
            v.last = now;
            v.spinDeg = (v.spinDeg + dt * SPIN_SPEED) % 360.0F;
        }
        return v.turns * 90.0F + v.spinDeg;
    }

    @Override
    public boolean isGlobalRenderer(TileSimulationStation te) {
        return true;
    }

    private Cached solved(TileSimulationStation te) {
        Cached c = cache.computeIfAbsent(te, k -> new Cached());
        if (c.version != te.getVersion()) {
            c.version = te.getVersion();
            c.plan = te.getPlan();
            c.routes.clear();
            try {
                c.solved = Solver.solve(c.plan);
            } catch (RuntimeException e) {
                c.solved = null;
            }
            int x0 = Integer.MAX_VALUE;
            int y0 = Integer.MAX_VALUE;
            int x1 = Integer.MIN_VALUE;
            int y1 = Integer.MIN_VALUE;
            for (Plan.Node n : c.plan.nodes) {
                int[] r = Plan.rect(n);
                x0 = Math.min(x0, r[0]);
                y0 = Math.min(y0, r[1]);
                x1 = Math.max(x1, r[2]);
                y1 = Math.max(y1, r[3]);
            }
            for (Plan.Link l : c.plan.links) {
                for (int k = 0; k + 1 < l.path.length; k += 2) {
                    x0 = Math.min(x0, l.path[k]);
                    y0 = Math.min(y0, l.path[k + 1]);
                    x1 = Math.max(x1, l.path[k] + 1);
                    y1 = Math.max(y1, l.path[k + 1] + 1);
                }
                c.routes.put(l.id, GuiPlanMap.route(c.plan, l));
            }
            c.x0 = x0;
            c.y0 = y0;
            c.x1 = x1;
            c.y1 = y1;
        }
        return c;
    }

    @Override
    public void render(TileSimulationStation te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (!te.hasDocument() || te.getWorld() == null) {
            return;
        }
        Cached c = solved(te);
        if (c.solved == null || c.plan.nodes.isEmpty()) {
            return;
        }
        int w = c.x1 - c.x0;
        int d = c.y1 - c.y0;
        float cell = Math.min(MAX_CELL, SPAN / Math.max(1, Math.max(w, d)));
        float t = ((te.getWorld().getTotalWorldTime() % 72000L) + partialTicks) / 20.0F;
        float pulse = 0.55F + 0.45F * (float) Math.sin(t * 6.0F);
        float yaw = yawOf(te.getPos());
        double yawRad = Math.toRadians(yaw);
        float cos = (float) Math.cos(yawRad);
        float sin = (float) Math.sin(yawRad);
        Solver.NodeResult looked = lookedAt(c, x, y, z, partialTicks, cell, w, d, cos, sin);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        // Light cone from the station's lens up to the plate.
        float hw = w * cell / 2.0F;
        float hd = d * cell / 2.0F;
        buf.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        float[][] corners = {{-hw, -hd}, {hw, -hd}, {hw, hd}, {-hw, hd}};
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i];
            float[] b = corners[(i + 1) % 4];
            vertex(buf, 0, 0.78F, 0, HOLO, 0.18F);
            vertex(buf, a[0], (float) LIFT, a[1], HOLO, 0.02F);
            vertex(buf, b[0], (float) LIFT, b[1], HOLO, 0.02F);
        }
        tess.draw();

        GlStateManager.translate(0.0D, LIFT, 0.0D);
        if (RANDOM.nextFloat() < 0.03F) {
            GlStateManager.translate(RANDOM.nextGaussian() * 0.01D, RANDOM.nextGaussian() * 0.01D, RANDOM.nextGaussian() * 0.01D);
        }
        // Clockwise seen from above, the same way the plan screen turns its map.
        GlStateManager.rotate(-yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(cell, cell, cell);
        GlStateManager.translate(-c.x0 - w / 2.0D, 0.0D, -c.y0 - d / 2.0D);

        // The plate: a faint grid, one square per block.
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        quadY(buf, c.x0, c.y0, c.x1, c.y1, 0.0F, HOLO, 0.06F);
        tess.draw();
        GlStateManager.glLineWidth(1.0F);
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        if (Math.max(w, d) <= 64) {
            for (int gx = c.x0; gx <= c.x1; gx++) {
                float a = (gx % 8 == 0) ? 0.14F : 0.05F;
                vertex(buf, gx, 0.01F, c.y0, HOLO, a);
                vertex(buf, gx, 0.01F, c.y1, HOLO, a);
            }
            for (int gy = c.y0; gy <= c.y1; gy++) {
                float a = (gy % 8 == 0) ? 0.14F : 0.05F;
                vertex(buf, c.x0, 0.01F, gy, HOLO, a);
                vertex(buf, c.x1, 0.01F, gy, HOLO, a);
            }
        }
        tess.draw();

        Catalog cat = c.solved.catalog;

        // Pipes: square tubes in the colour of what flows, grey when nothing does.
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (Solver.LinkResult l : c.solved.links.values()) {
            float[] p = c.routes.get(l.link.id);
            if (p == null || p.length < 4) {
                continue;
            }
            Catalog.Resource r = cat.resource(l.link.resource);
            boolean power = r != null && !"fluid".equals(r.kind) && !"item".equals(r.kind);
            int col = l.flow <= 1e-9 ? IDLE : r == null ? PALE : r.colour;
            float a = l.flow <= 1e-9 ? 0.25F : 0.45F;
            if (l.bottleneck) {
                col = RED;
                a = 0.35F + 0.4F * pulse;
            }
            float rad = power ? 0.08F : 0.15F;
            float h = power ? 0.55F : 0.3F;
            for (int i = 0; i + 3 < p.length; i += 2) {
                box(buf, Math.min(p[i], p[i + 2]) - rad, h - rad, Math.min(p[i + 1], p[i + 3]) - rad,
                        Math.max(p[i], p[i + 2]) + rad, h + rad, Math.max(p[i + 1], p[i + 3]) + rad, col, a);
            }
        }
        tess.draw();

        // Machines: glowing boxes, taller for distillers and tanks; bottlenecks pulse red.
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        List<float[]> edges = new ArrayList<>();
        for (Solver.NodeResult n : c.solved.nodes.values()) {
            int[] r = Plan.rect(n.node);
            float in = 0.08F;
            if (n.machine != null && n.machine.isJunction()) {
                float mx = (r[0] + r[2]) / 2.0F;
                float mz = (r[1] + r[3]) / 2.0F;
                box(buf, mx - 0.22F, 0.08F, mz - 0.22F, mx + 0.22F, 0.52F, mz + 0.22F, PALE, 0.35F);
                continue;
            }
            float top = heightOf(n);
            int col = colourOf(n, cat);
            float a = n.node.on ? 0.22F : 0.08F;
            if (n.bottleneck) {
                col = RED;
                a = 0.2F + 0.3F * pulse;
            } else if (!n.problem.isEmpty() || n.blocked) {
                col = ORANGE;
            }
            if (n == looked) {
                col = 0xFFFFFF;
                a = 0.3F;
            }
            box(buf, r[0] + in, 0.02F, r[1] + in, r[2] - in, top, r[3] - in, col, a);
            edges.add(new float[]{r[0] + in, 0.02F, r[1] + in, r[2] - in, top, r[3] - in, col,
                    n == looked ? 1.0F : n.bottleneck ? 0.6F + 0.4F * pulse : 0.7F});
        }
        tess.draw();
        GlStateManager.glLineWidth(1.5F);
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (float[] e : edges) {
            frame(buf, e[0], e[1], e[2], e[3], e[4], e[5], (int) e[6], e[7]);
        }
        tess.draw();
        if (looked != null) {
            // A second, wider outline so the machine you look at stands out from its neighbours.
            int[] r = Plan.rect(looked.node);
            GlStateManager.glLineWidth(3.0F);
            buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            frame(buf, r[0] + 0.02F, 0.0F, r[1] + 0.02F, r[2] - 0.02F, heightOf(looked) + 0.06F, r[3] - 0.02F, 0xFFFFFF, 0.9F);
            tess.draw();
            GlStateManager.glLineWidth(1.0F);
        }

        // Flow: dots running along each pipe that carries something.
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (Solver.LinkResult l : c.solved.links.values()) {
            if (l.flow <= 1e-9) {
                continue;
            }
            float[] p = c.routes.get(l.link.id);
            if (p == null || p.length < 4) {
                continue;
            }
            Catalog.Resource r = cat.resource(l.link.resource);
            boolean power = r != null && !"fluid".equals(r.kind) && !"item".equals(r.kind);
            float fill = l.limited() ? (float) Math.min(1.0D, l.flow / l.cap) : 0.5F;
            float speed = 0.6F + 3.0F * fill;
            float phase = (t * speed) % 1.0F;
            float h = power ? 0.55F : 0.3F;
            float s = power ? 0.07F : 0.1F;
            float walked = 0;
            for (int i = 0; i + 3 < p.length; i += 2) {
                float dx = p[i + 2] - p[i];
                float dz = p[i + 3] - p[i + 1];
                float len = (float) Math.sqrt(dx * dx + dz * dz);
                if (len < 1e-3F) {
                    continue;
                }
                float start = ((phase - walked) % 1.0F + 1.0F) % 1.0F;
                for (float k = start; k < len; k += 1.0F) {
                    float px = p[i] + dx * k / len;
                    float pz = p[i + 1] + dz * k / len;
                    box(buf, px - s, h - s, pz - s, px + s, h + s, pz + s, 0xFFFFFF, 0.85F);
                }
                walked += len;
            }
        }
        tess.draw();

        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();

        // Words over the top: the plan's name, then what sets the pace. Bottlenecks get their own tag.
        float topY = (float) (y + LIFT + 2.4F * cell + 0.6F);
        float viewYaw = rendererDispatcher.entityYaw;
        float viewPitch = rendererDispatcher.entityPitch;
        boolean front = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2;
        String head = c.solved.headline.isEmpty() ? "Nothing is holding the flow back" : c.solved.headline;
        EntityRenderer.drawNameplate(getFontRenderer(), clip(head, 60), (float) x + 0.5F, topY, (float) z + 0.5F, 0, viewYaw, viewPitch, front, false);
        if (!c.plan.title.isEmpty()) {
            EntityRenderer.drawNameplate(getFontRenderer(), clip(c.plan.title, 40), (float) x + 0.5F, topY, (float) z + 0.5F, -11, viewYaw, viewPitch, front, false);
        }
        int tags = 0;
        for (Solver.NodeResult n : c.solved.nodes.values()) {
            if (!n.bottleneck || tags >= 4 || n == looked) {
                continue;
            }
            float[] at = above(n, c, cell, w, d, cos, sin);
            float py = (float) (y + LIFT + heightOf(n) * cell + 0.35F);
            EntityRenderer.drawNameplate(getFontRenderer(), "§c" + clip(Solver.label(n), 30) + ": flat out",
                    (float) x + 0.5F + at[0], py, (float) z + 0.5F + at[1], 0, viewYaw, viewPitch, front, false);
            tags++;
        }
        if (looked != null) {
            // The look-at tag: name on top, then how hard it runs, then what's wrong (if anything).
            float[] at = above(looked, c, cell, w, d, cos, sin);
            float px = (float) x + 0.5F + at[0];
            float pz = (float) z + 0.5F + at[1];
            float py = (float) (y + LIFT + heightOf(looked) * cell + 0.45F);
            String rate = c.solved.throughput(looked);
            String status = status(looked);
            int line = 0;
            if (!status.isEmpty()) {
                EntityRenderer.drawNameplate(getFontRenderer(), status, px, py, pz, line, viewYaw, viewPitch, front, false);
                line -= 10;
            }
            if (rate != null && !rate.isEmpty()) {
                EntityRenderer.drawNameplate(getFontRenderer(), "§b" + clip(rate, 40), px, py, pz, line, viewYaw, viewPitch, front, false);
                line -= 10;
            }
            EntityRenderer.drawNameplate(getFontRenderer(), "§f" + clip(Solver.label(looked), 40), px, py, pz, line, viewYaw, viewPitch, front, false);
        }
        GlStateManager.enableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Where above the station (x, z offset in blocks) a machine's tag goes, after the turn. */
    private static float[] above(Solver.NodeResult n, Cached c, float cell, int w, int d, float cos, float sin) {
        int[] r = Plan.rect(n.node);
        float px = ((r[0] + r[2]) / 2.0F - c.x0 - w / 2.0F) * cell;
        float pz = ((r[1] + r[3]) / 2.0F - c.y0 - d / 2.0F) * cell;
        // The inverse of the turn in lookedAt: plan space back to the world.
        return new float[]{px * cos - pz * sin, px * sin + pz * cos};
    }

    private static String status(Solver.NodeResult n) {
        if (n.machine != null && n.machine.isJunction()) {
            return "";
        }
        if (!n.node.on) {
            return "§7switched off";
        }
        if (n.bottleneck) {
            return n.source() ? "§cgives all it has: holds the flow back" : "§cflat out: holds the flow back";
        }
        if (!n.problem.isEmpty()) {
            return "§6" + clip(n.problem, 44);
        }
        if (n.blocked) {
            return "§6an output has nowhere to go";
        }
        return "";
    }

    /**
     * The machine the player is looking at in the projection, or null. A ray from the eye (first
     * person only) taken into the plan's own space, tested against each machine's box.
     */
    private static Solver.NodeResult lookedAt(Cached c, double x, double y, double z, float partialTicks,
                                              float cell, int w, int d, float cos, float sin) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity e = mc.getRenderViewEntity();
        if (e == null || mc.gameSettings.thirdPersonView != 0 || mc.currentScreen != null) {
            return null;
        }
        double ex = -x - 0.5D;
        double ey = e.getEyeHeight() - y - LIFT;
        double ez = -z - 0.5D;
        if (ex * ex + ey * ey + ez * ez > LOOK_RANGE * LOOK_RANGE) {
            return null;
        }
        Vec3d look = e.getLook(partialTicks);
        // Undo the turn (rotate by +yaw), then the scale, then the centring.
        double ox = (ex * cos + ez * sin) / cell + c.x0 + w / 2.0D;
        double oz = (-ex * sin + ez * cos) / cell + c.y0 + d / 2.0D;
        double oy = ey / cell;
        double dx = look.x * cos + look.z * sin;
        double dz = -look.x * sin + look.z * cos;
        double dy = look.y;
        Solver.NodeResult best = null;
        double bestT = Double.MAX_VALUE;
        for (Solver.NodeResult n : c.solved.nodes.values()) {
            if (n.machine != null && n.machine.isJunction()) {
                continue;
            }
            int[] r = Plan.rect(n.node);
            double hit = ray(ox, oy, oz, dx, dy, dz, r[0], 0.0D, r[1], r[2], heightOf(n), r[3]);
            if (hit >= 0 && hit < bestT) {
                bestT = hit;
                best = n;
            }
        }
        return best;
    }

    /** Distance along the ray to the box, or -1 when it misses (slab test). */
    private static double ray(double ox, double oy, double oz, double dx, double dy, double dz,
                              double x0, double y0, double z0, double x1, double y1, double z1) {
        double tmin = 0.0D;
        double tmax = Double.MAX_VALUE;
        double[] o = {ox, oy, oz};
        double[] dv = {dx, dy, dz};
        double[] lo = {x0, y0, z0};
        double[] hi = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dv[i]) < 1e-9) {
                if (o[i] < lo[i] || o[i] > hi[i]) {
                    return -1;
                }
                continue;
            }
            double t1 = (lo[i] - o[i]) / dv[i];
            double t2 = (hi[i] - o[i]) / dv[i];
            if (t1 > t2) {
                double s = t1;
                t1 = t2;
                t2 = s;
            }
            tmin = Math.max(tmin, t1);
            tmax = Math.min(tmax, t2);
            if (tmin > tmax) {
                return -1;
            }
        }
        return tmin;
    }

    private static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** Height of a machine in plan blocks. */
    private static float heightOf(Solver.NodeResult n) {
        if (n.machine == null) {
            return 1.0F;
        }
        String id = n.machine.id;
        if (id.contains("distiller")) {
            return 1.6F;
        }
        if (id.contains("tank")) {
            return 1.4F;
        }
        if (id.contains("heat_exchanger")) {
            return 0.75F;
        }
        if (id.startsWith("engine")) {
            return 0.9F;
        }
        return 1.0F;
    }

    private static int colourOf(Solver.NodeResult n, Catalog cat) {
        if (n.machine != null && (n.machine.id.contains("tank") || "Sources and storage".equals(n.machine.group))) {
            String res = null;
            if (!n.out.isEmpty()) {
                res = n.out.keySet().iterator().next();
            } else if (!n.in.isEmpty()) {
                res = n.in.keySet().iterator().next();
            }
            Catalog.Resource r = res == null ? null : cat.resource(res);
            if (r != null) {
                return r.colour;
            }
        }
        if (n.machine != null && n.machine.id.startsWith("engine")) {
            return PALE;
        }
        return HOLO;
    }

    private static void vertex(BufferBuilder buf, float x, float y, float z, int rgb, float a) {
        buf.pos(x, y, z).color((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, a).endVertex();
    }

    private static void quadY(BufferBuilder buf, float x0, float z0, float x1, float z1, float y, int rgb, float a) {
        vertex(buf, x0, y, z0, rgb, a);
        vertex(buf, x0, y, z1, rgb, a);
        vertex(buf, x1, y, z1, rgb, a);
        vertex(buf, x1, y, z0, rgb, a);
    }

    /** All six faces of a box (cull is off, so winding doesn't matter). */
    private static void box(BufferBuilder buf, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float a) {
        quadY(buf, x0, z0, x1, z1, y0, rgb, a);
        quadY(buf, x0, z0, x1, z1, y1, rgb, a);
        vertex(buf, x0, y0, z0, rgb, a);
        vertex(buf, x1, y0, z0, rgb, a);
        vertex(buf, x1, y1, z0, rgb, a);
        vertex(buf, x0, y1, z0, rgb, a);
        vertex(buf, x0, y0, z1, rgb, a);
        vertex(buf, x1, y0, z1, rgb, a);
        vertex(buf, x1, y1, z1, rgb, a);
        vertex(buf, x0, y1, z1, rgb, a);
        vertex(buf, x0, y0, z0, rgb, a);
        vertex(buf, x0, y0, z1, rgb, a);
        vertex(buf, x0, y1, z1, rgb, a);
        vertex(buf, x0, y1, z0, rgb, a);
        vertex(buf, x1, y0, z0, rgb, a);
        vertex(buf, x1, y0, z1, rgb, a);
        vertex(buf, x1, y1, z1, rgb, a);
        vertex(buf, x1, y1, z0, rgb, a);
    }

    /** The twelve edges of a box, as line pairs. */
    private static void frame(BufferBuilder buf, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float a) {
        float[] ys = {y0, y1};
        for (float yy : ys) {
            vertex(buf, x0, yy, z0, rgb, a);
            vertex(buf, x1, yy, z0, rgb, a);
            vertex(buf, x1, yy, z0, rgb, a);
            vertex(buf, x1, yy, z1, rgb, a);
            vertex(buf, x1, yy, z1, rgb, a);
            vertex(buf, x0, yy, z1, rgb, a);
            vertex(buf, x0, yy, z1, rgb, a);
            vertex(buf, x0, yy, z0, rgb, a);
        }
        vertex(buf, x0, y0, z0, rgb, a);
        vertex(buf, x0, y1, z0, rgb, a);
        vertex(buf, x1, y0, z0, rgb, a);
        vertex(buf, x1, y1, z0, rgb, a);
        vertex(buf, x1, y0, z1, rgb, a);
        vertex(buf, x1, y1, z1, rgb, a);
        vertex(buf, x0, y0, z1, rgb, a);
        vertex(buf, x0, y1, z1, rgb, a);
    }
}
