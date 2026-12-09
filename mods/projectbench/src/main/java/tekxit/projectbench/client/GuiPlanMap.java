package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.block.TileDocumentHolder;
import tekxit.projectbench.item.ItemPlanningDocument;
import tekxit.projectbench.network.PacketPlanUpdate;
import tekxit.projectbench.sim.Catalog;
import tekxit.projectbench.sim.Catalog.Machine;
import tekxit.projectbench.sim.Catalog.Mode;
import tekxit.projectbench.sim.Catalog.PipeType;
import tekxit.projectbench.sim.Catalog.Resource;
import tekxit.projectbench.sim.FlowLayout;
import tekxit.projectbench.sim.Plan;
import tekxit.projectbench.sim.Solver;
import tekxit.projectbench.sim.Templates;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The refinery map page, in game. A finding on top ("Distiller B sets the pace of your whole plan"),
 * the totals table, and two views: the top-down map (one square per block, north up, pipes in their
 * fluid's colour with their flow on them, bottlenecks circled in red) and the flow chart in order.
 * A side panel shows what you hover or click, the bottlenecks and your plan.
 *
 * Editable on a Planning Bench or with the Planning Document in hand: drag machines in from the list
 * on the left, drag them around, draw pipes block by block from one machine to another (or onto a
 * pipe, which puts in a junction), erase, turn, undo. Read-only in the Simulation Station.
 */
public class GuiPlanMap extends GuiScreen {

    // The refinery page's colours, dark ("graphite at night").
    static final int BG = 0xFF131415;
    static final int CARD = 0xFF1C1D1F;
    static final int GRID = 0xFF202225;
    static final int GRID2 = 0xFF292B2F;
    static final int RULE = 0xFF34363B;
    static final int INK = 0xFFECEBE6;
    static final int SOFT = 0xFFA9A69E;
    static final int RED = 0xFFD62828;
    static final int RED_TEXT = 0xFFFF7B7B;
    static final int ORANGE = 0xFFF2661B;
    static final int GROW = 0xFF7B4FD6;
    static final int EMPTY = 0xFF5A5D63;
    static final int GOOD = 0xFF5CC98A;
    static final int HEAT1 = 0xFFFF9F1C;
    static final int HEAT2 = 0xFFE03131;
    static final int ENGINE = 0xFF7D8894;
    static final int WOOD = 0xFFA8834A;

    private static final int BAR_H = 15;
    private static final int TOOL_H = 15;
    private static final float BASE_CELL = 12.0F;

    /** Pipe tiers the Draw pipe tool cycles through (ids shared by the fluid, item, power and RF families). */
    private static final String[] TIERS = {"cobblestone", "stone", "sandstone", "clay", "iron", "quartz", "gold", "diamond", "wood",
            "diamond_wood", "void", "other"};

    private enum Tool { MOVE, PIPE, ERASE }

    private static final class Chip {
        final float x;
        final float y;
        final float w;
        final float h;
        final Runnable left;
        @Nullable
        final Runnable right;

        Chip(float x, float y, float w, float h, Runnable left, @Nullable Runnable right) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.left = left;
            this.right = right;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    /** A numbered bottleneck: "B1", its machine or pipe, and where its red circle goes. */
    private static final class Bn {
        final String tag;
        final int node;
        final int link;
        final String title;

        Bn(String tag, int node, int link, String title) {
            this.tag = tag;
            this.node = node;
            this.link = link;
            this.title = title;
        }
    }

    private final boolean editable;
    @Nullable
    private final EnumHand hand;
    @Nullable
    private final BlockPos holder;
    private Plan plan;
    private Solver solved;
    private FlowLayout flow;
    private boolean dirty = true;
    private int holderVersion = -1;
    private final Deque<NBTTagCompound> undo = new ArrayDeque<>();
    private List<Bn> bottlenecks = new ArrayList<>();

    private boolean flowTab;
    private boolean showTotals;
    private boolean showLabels = true;
    private boolean showPalette;
    private boolean showNames = true;
    private boolean showLegend;
    /** The map turned a quarter at a time (0-3), so it can match the way you face in the world. */
    private int viewRot;
    /** The open drop-down: view, plan, more, tier, bn, totals; null when none. */
    @Nullable
    private String openMenu;
    private float menuAnchorX;
    private float menuAnchorY;
    private boolean menuFromRight;
    private final List<Chip> menuHits = new ArrayList<>();
    private String paletteGroup = "Factory";
    private long hintUntil;
    private int paletteW = 108;
    private int headH = 13;
    private Tool tool = Tool.MOVE;
    private int tier = 1;

    @Nullable
    private String placing;
    private int placeRot;
    @Nullable
    private String paletteDrag;
    private boolean paletteDragging;
    private int pressX;
    private int pressY;

    private int selNode = -1;
    private int selLink = -1;
    private int hoverNode = -1;
    private int hoverLink = -1;

    // Drawing a pipe.
    private boolean stroking;
    private boolean awaitingEnd;
    private int strokeFrom = -1;
    private int strokeFromLink = -1;
    private int[] strokeStart;
    private final List<int[]> stroke = new ArrayList<>();

    // Moving a machine.
    private int dragNode = -1;
    private int dragDX;
    private int dragDY;
    private boolean dragSnapshot;
    private boolean panning;
    private int lastMX;
    private int lastMY;

    private float zoom = 1.0F;
    private float panX = 20;
    private float panY = 20;
    private float fzoom = 0.6F;
    private float fpanX = 10;
    private float fpanY = 10;
    private boolean fitMap = true;
    private boolean fitFlow = true;

    private int paletteScroll;
    private int paletteMax;
    private int sideScroll;
    private int sideMax;
    private String flash = "";
    private long flashUntil;
    private boolean confirmClear;
    private boolean renaming;

    private GuiTextField titleField;
    private GuiTextField labelField;
    private final List<Chip> chips = new ArrayList<>();

    private int mapLeft;
    private int mapTop;
    private int mapRight;
    private int mapBottom;
    private int sideW;
    private int toolTop;

    // ------------------------------------------------------------------ opening

    /** Planning Document in the player's hand: editable. */
    public static GuiPlanMap forDocument(EnumHand hand, ItemStack stack) {
        return new GuiPlanMap(true, hand, null, ItemPlanningDocument.getPlan(stack));
    }

    /** Planning Bench (editable) or Simulation Station (read-only): follows the document in the block. */
    public static GuiPlanMap forHolder(BlockPos pos, boolean editable) {
        return new GuiPlanMap(editable, null, pos, new Plan());
    }

    private GuiPlanMap(boolean editable, @Nullable EnumHand hand, @Nullable BlockPos holder, Plan plan) {
        this.editable = editable;
        this.hand = hand;
        this.holder = holder;
        this.plan = plan;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        // A window resize runs this again: keep what was being typed.
        String title = titleField == null ? plan.title : titleField.getText();
        String label = labelField == null ? "" : labelField.getText();
        titleFieldW = 150;
        labelX = 0;
        labelY = 0;
        labelW = 100;
        titleField = new GuiTextField(0, fontRenderer, 5, 4, 150, 10);
        titleField.setMaxStringLength(40);
        titleField.setEnableBackgroundDrawing(false);
        titleField.setText(title);
        titleField.setTextColor(INK & 0xFFFFFF);
        labelField = new GuiTextField(1, fontRenderer, 0, 0, 100, 10);
        labelField.setMaxStringLength(24);
        labelField.setText(label);
        labelField.setTextColor(INK & 0xFFFFFF);
        hintUntil = System.currentTimeMillis() + 9000;
        layout();
    }

    private int titleFieldW = 150;
    private int labelX;
    private int labelY;
    private int labelW = 100;

    /** Text fields keep their size from when they were made, so a new size means a new field. */
    private void sizeTitleField(int w) {
        if (w == titleFieldW) {
            return;
        }
        titleFieldW = w;
        titleField = copyField(titleField, new GuiTextField(0, fontRenderer, 5, 4, w, 10), 40);
        titleField.setEnableBackgroundDrawing(false);
    }

    private void placeLabelField(int x, int y, int w) {
        if (x == labelX && y == labelY && w == labelW) {
            return;
        }
        labelX = x;
        labelY = y;
        labelW = w;
        labelField = copyField(labelField, new GuiTextField(1, fontRenderer, x, y, w, 10), 24);
    }

    private static GuiTextField copyField(GuiTextField from, GuiTextField to, int max) {
        to.setMaxStringLength(max);
        to.setText(from.getText());
        to.setTextColor(INK & 0xFFFFFF);
        to.setFocused(from.isFocused());
        to.setCursorPosition(from.getCursorPosition());
        return to;
    }

    /**
     * One slim bar, the headline, one toolbar; everything else folds away. The machine list pushes
     * the map over when open; the details panel and the drop-downs sit on top of the map.
     */
    private void layout() {
        headH = height >= 300 ? 18 : 13;
        sideW = Math.max(130, Math.min(180, width * 2 / 5));
        paletteW = Math.max(96, Math.min(140, width / 4));
        toolTop = BAR_H + headH;
        mapTop = toolTop + TOOL_H;
        mapLeft = editable && showPalette && !flowTab ? paletteW : 0;
        mapRight = width;
        mapBottom = height;
    }

    private boolean sideOpen() {
        return selNode >= 0 || selLink >= 0;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (!editable) {
            return;
        }
        commitLabel();
        plan.title = titleField.getText().trim();
        NBTTagCompound tag = plan.write();
        if (PacketPlanUpdate.pack(tag) == null) {
            mc.player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "This plan is too big to save. Remove some machines or pipes."), false);
            return;
        }
        if (hand != null) {
            ItemStack stack = mc.player.getHeldItem(hand);
            if (stack.getItem() instanceof ItemPlanningDocument) {
                ItemPlanningDocument.setPlan(stack, tag);
            }
            ProjectBench.NETWORK.sendToServer(PacketPlanUpdate.forHand(hand, tag));
        } else if (holder != null) {
            ProjectBench.NETWORK.sendToServer(PacketPlanUpdate.forBench(holder, tag));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (holder != null) {
            TileEntity te = mc.world.getTileEntity(holder);
            if (!(te instanceof TileDocumentHolder) || !((TileDocumentHolder) te).hasDocument()
                    || mc.player.getDistanceSqToCenter(holder) > 64.0D) {
                mc.displayGuiScreen(null);
                return;
            }
            TileDocumentHolder h = (TileDocumentHolder) te;
            if (h.getVersion() != holderVersion) {
                boolean first = holderVersion < 0;
                holderVersion = h.getVersion();
                // The bench's own edits come back from the server too; only take the plan when we opened.
                if (first || !editable) {
                    plan = h.getPlan();
                    titleField.setText(plan.title);
                    dirty = true;
                    if (first) {
                        fitMap = true;
                        fitFlow = true;
                    }
                }
            }
        } else if (hand != null && !(mc.player.getHeldItem(hand).getItem() instanceof ItemPlanningDocument)) {
            mc.displayGuiScreen(null);
            return;
        }
        titleField.updateCursorCounter();
        labelField.updateCursorCounter();
    }

    private void resolve() {
        if (dirty) {
            solved = Solver.solve(plan);
            flow = FlowLayout.of(plan);
            bottlenecks = findBottlenecks();
            dirty = false;
            if (selNode >= 0 && plan.node(selNode) == null) {
                selNode = -1;
            }
            if (selLink >= 0 && plan.link(selLink) == null) {
                selLink = -1;
            }
        }
    }

    private List<Bn> findBottlenecks() {
        List<Object[]> all = new ArrayList<>();
        for (Solver.NodeResult n : solved.nodes.values()) {
            if (n.bottleneck) {
                all.add(new Object[]{n.held, n.node.id, -1, Solver.label(n) + " is running flat out"});
            }
        }
        for (Solver.LinkResult l : solved.links.values()) {
            if (l.bottleneck) {
                all.add(new Object[]{l.held, -1, l.link.id, "The " + l.pipe.name.toLowerCase() + " pipe is full (" + resName(l.link.resource) + ")"});
            }
        }
        all.sort((a, b) -> Double.compare((Double) b[0], (Double) a[0]));
        List<Bn> out = new ArrayList<>();
        for (Object[] o : all) {
            out.add(new Bn("B" + (out.size() + 1), (Integer) o[1], (Integer) o[2], (String) o[3]));
        }
        return out;
    }

    private String resName(String res) {
        Resource r = Catalog.get().resource(res);
        return r == null ? res : r.name;
    }

    // ------------------------------------------------------------------ edit history

    private void snapshot() {
        undo.push(plan.write());
        while (undo.size() > 60) {
            undo.removeLast();
        }
        confirmClear = false;
    }

    private void undo() {
        if (undo.isEmpty()) {
            flash("Nothing to undo.");
            return;
        }
        plan = Plan.read(undo.pop());
        titleField.setText(plan.title);
        selNode = -1;
        selLink = -1;
        renaming = false;
        dirty = true;
    }

    private void changed() {
        dirty = true;
    }

    private void flash(String s) {
        flash = s;
        flashUntil = System.currentTimeMillis() + 4000;
    }

    // ------------------------------------------------------------------ map coordinates

    private float cell() {
        return BASE_CELL * zoom;
    }

    /** Plan cells to the turned view (still in cells): the map can be turned a quarter at a time. */
    private float[] turnView(float x, float y) {
        switch (viewRot & 3) {
            case 1:
                return new float[]{-y, x};
            case 2:
                return new float[]{-x, -y};
            case 3:
                return new float[]{y, -x};
            default:
                return new float[]{x, y};
        }
    }

    private float[] unturnView(float vx, float vy) {
        switch (viewRot & 3) {
            case 1:
                return new float[]{vy, -vx};
            case 2:
                return new float[]{-vx, -vy};
            case 3:
                return new float[]{-vy, vx};
            default:
                return new float[]{vx, vy};
        }
    }

    /** Screen position of a point in plan cells. */
    private float[] scr(float x, float y) {
        float[] v = turnView(x, y);
        return new float[]{mapLeft + panX + v[0] * cell(), mapTop + panY + v[1] * cell()};
    }

    /** Screen rectangle {x0, y0, x1, y1} of a rectangle in plan cells. */
    private float[] scrRect(float x0, float y0, float x1, float y1) {
        float[] a = scr(x0, y0);
        float[] b = scr(x1, y1);
        return new float[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
    }

    private float[] scrRect(int[] r) {
        return scrRect(r[0], r[1], r[2], r[3]);
    }

    /** The point under the mouse, in plan cells. */
    private float[] planAt(int mx, int my) {
        return unturnView((mx - mapLeft - panX) / cell(), (my - mapTop - panY) / cell());
    }

    private int cellX(int mx, int my) {
        return (int) Math.floor(planAt(mx, my)[0]);
    }

    private int cellY(int mx, int my) {
        return (int) Math.floor(planAt(mx, my)[1]);
    }

    private boolean inMap(int mx, int my) {
        return mx >= mapLeft && mx < mapRight && my >= mapTop && my < mapBottom && !inSide(mx, my);
    }

    private void fitMapView() {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Plan.Node n : plan.nodes) {
            int[] r = Plan.rect(n);
            minX = Math.min(minX, r[0]);
            minY = Math.min(minY, r[1]);
            maxX = Math.max(maxX, r[2]);
            maxY = Math.max(maxY, r[3]);
        }
        for (Plan.Link l : plan.links) {
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                minX = Math.min(minX, l.path[k]);
                minY = Math.min(minY, l.path[k + 1]);
                maxX = Math.max(maxX, l.path[k] + 1);
                maxY = Math.max(maxY, l.path[k + 1] + 1);
            }
        }
        if (minX == Integer.MAX_VALUE) {
            zoom = 1.4F;
            panX = 12;
            panY = 12;
            return;
        }
        float[] a = turnView(minX - 1, minY - 1);
        float[] b = turnView(maxX + 1, maxY + 1);
        float vx0 = Math.min(a[0], b[0]);
        float vy0 = Math.min(a[1], b[1]);
        float w = Math.abs(b[0] - a[0]);
        float h = Math.abs(b[1] - a[1]);
        float availW = mapRight - mapLeft;
        // Keep the first fit clear of the tip that shows along the bottom for a few seconds.
        float availH = mapBottom - mapTop - (System.currentTimeMillis() < hintUntil ? 26 : 0);
        zoom = clamp(Math.min(availW / (w * BASE_CELL), availH / (h * BASE_CELL)), 0.25F, 4.0F);
        panX = -vx0 * cell() + (availW - w * cell()) / 2;
        panY = -vy0 * cell() + (availH - h * cell()) / 2;
        fitZoom = zoom;
        fitPanX = panX;
        fitPanY = panY;
    }

    /** The view the last Fit gave, to tell whether the player has zoomed or moved since. */
    private float fitZoom = -1;
    private float fitPanX;
    private float fitPanY;

    /** Fit the chart's height (never smaller than readable); a long chart then scrolls left to right. */
    private void fitFlowView() {
        float availW = mapRight - mapLeft - 16;
        float availH = mapBottom - mapTop - 16;
        fzoom = clamp(availH / Math.max(1, flow.height), FLOW_MIN_ZOOM, 1.2F);
        if (flow.width * fzoom <= availW) {
            fzoom = clamp(Math.min(availW / Math.max(1, flow.width), availH / Math.max(1, flow.height)), FLOW_MIN_ZOOM, 1.2F);
            fpanX = (mapRight - mapLeft - flow.width * fzoom) / 2;
        } else {
            fpanX = 8;
        }
        fpanY = Math.max(8, (mapBottom - mapTop - flow.height * fzoom) / 2);
    }

    private static final float FLOW_MIN_ZOOM = 0.6F;

    private void clampFlowPan() {
        float spare = mapRight - mapLeft - flow.width * fzoom - 8;
        fpanX = clamp(fpanX, Math.min(8, spare), Math.max(8, spare));
        float spareY = mapBottom - mapTop - flow.height * fzoom - 8;
        fpanY = clamp(fpanY, Math.min(8, spareY), Math.max(8, spareY));
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void zoomBy(float f, float atX, float atY) {
        if (flowTab) {
            float gx = (atX - mapLeft - fpanX) / fzoom;
            float gy = (atY - mapTop - fpanY) / fzoom;
            fzoom = clamp(fzoom * f, 0.4F, 2.0F);
            fpanX = atX - mapLeft - gx * fzoom;
            fpanY = atY - mapTop - gy * fzoom;
        } else {
            float gx = (atX - mapLeft - panX) / cell();
            float gy = (atY - mapTop - panY) / cell();
            zoom = clamp(zoom * f, 0.25F, 5.0F);
            panX = atX - mapLeft - gx * cell();
            panY = atY - mapTop - gy * cell();
        }
    }

    // ------------------------------------------------------------------ routes

    /** Centre of the footprint cell nearest to a point (cell units). */
    private static float[] anchor(Plan.Node n, float tx, float ty) {
        int[] r = Plan.rect(n);
        float ax = Math.max(r[0], Math.min(r[2] - 1, (float) Math.floor(tx))) + 0.5F;
        float ay = Math.max(r[1], Math.min(r[3] - 1, (float) Math.floor(ty))) + 0.5F;
        return new float[]{ax, ay};
    }

    private static float[] centre(Plan.Node n) {
        int[] r = Plan.rect(n);
        return new float[]{(r[0] + r[2]) / 2.0F, (r[1] + r[3]) / 2.0F};
    }

    private float[] route(Plan.Link l) {
        return route(plan, l);
    }

    /** A pipe's route in cell units: from its source, through its blocks, into its target, with elbows. */
    static float[] route(Plan plan, Plan.Link l) {
        Plan.Node a = plan.node(l.from);
        Plan.Node b = plan.node(l.to);
        if (a == null || b == null) {
            return new float[0];
        }
        List<float[]> pts = new ArrayList<>();
        int cells = l.cells();
        float[] first = cells > 0 ? new float[]{l.path[0] + 0.5F, l.path[1] + 0.5F} : centre(b);
        float[] last = cells > 0 ? new float[]{l.path[l.path.length - 2] + 0.5F, l.path[l.path.length - 1] + 0.5F} : centre(a);
        pts.add(anchor(a, first[0], first[1]));
        for (int k = 0; k + 1 < l.path.length; k += 2) {
            pts.add(new float[]{l.path[k] + 0.5F, l.path[k + 1] + 0.5F});
        }
        pts.add(anchor(b, last[0], last[1]));
        List<Float> out = new ArrayList<>();
        float[] prev = null;
        for (float[] p : pts) {
            if (prev != null && Math.abs(prev[0] - p[0]) > 1e-3F && Math.abs(prev[1] - p[1]) > 1e-3F) {
                // Elbow: go along the longer way first.
                if (Math.abs(prev[0] - p[0]) >= Math.abs(prev[1] - p[1])) {
                    out.add(p[0]);
                    out.add(prev[1]);
                } else {
                    out.add(prev[0]);
                    out.add(p[1]);
                }
            }
            out.add(p[0]);
            out.add(p[1]);
            prev = p;
        }
        float[] arr = new float[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }

    private float[] toScreen(float[] cellPts) {
        float[] s = new float[cellPts.length];
        for (int i = 0; i + 1 < cellPts.length; i += 2) {
            float[] q = scr(cellPts[i], cellPts[i + 1]);
            s[i] = q[0];
            s[i + 1] = q[1];
        }
        return s;
    }

    private float[] flowRoute(Plan.Link l) {
        float[] r = flow.routes.get(l.id);
        if (r == null) {
            return new float[0];
        }
        float[] s = new float[r.length];
        for (int i = 0; i + 1 < r.length; i += 2) {
            s[i] = mapLeft + fpanX + r[i] * fzoom;
            s[i + 1] = mapTop + fpanY + r[i + 1] * fzoom;
        }
        return s;
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Text and button size of this screen, as a GUI scale; 0 = automatic. On a big GUI scale (3 or
     * more) the screen draws itself one step smaller than the game does, so the map and the flow
     * chart get room. View ▾ changes it; kept until the game closes.
     */
    private static int sizeChoice;
    /** The game's GUI scale and the one this screen draws at. */
    private int gameScale = 1;
    private int screenScale = 1;

    private static int autoScale(int game) {
        return game >= 3 ? game - 1 : game;
    }

    @Override
    public void setWorldAndResolution(Minecraft mcIn, int w, int h) {
        gameScale = Math.max(1, new ScaledResolution(mcIn).getScaleFactor());
        screenScale = Math.max(1, Math.min(gameScale, sizeChoice > 0 ? sizeChoice : autoScale(gameScale)));
        if (screenScale == gameScale) {
            super.setWorldAndResolution(mcIn, w, h);
        } else {
            // Width and height in this screen's own units; GuiScreen turns mouse events into the same units.
            super.setWorldAndResolution(mcIn, Math.max(1, mcIn.displayWidth / screenScale), Math.max(1, mcIn.displayHeight / screenScale));
        }
    }

    private void setScreenScale(int s) {
        sizeChoice = s;
        openMenu = null;
        ScaledResolution sr = new ScaledResolution(mc);
        setWorldAndResolution(mc, sr.getScaledWidth(), sr.getScaledHeight());
        fitMap = true;
        fitFlow = true;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (screenScale == gameScale) {
            drawScaled(mouseX, mouseY, partialTicks);
            return;
        }
        // The game hands us the mouse in its own GUI units; draw (and hit-test) in ours.
        float k = (float) screenScale / gameScale;
        GlStateManager.pushMatrix();
        GlStateManager.scale(k, k, 1.0F);
        drawScaled((int) (mouseX / k), (int) (mouseY / k), partialTicks);
        GlStateManager.popMatrix();
    }

    private void drawScaled(int mouseX, int mouseY, float partialTicks) {
        resolve();
        layout();
        if (fitMap && width > 0) {
            fitMapView();
            fitMap = false;
        }
        if (fitFlow && width > 0) {
            fitFlowView();
            fitFlow = false;
        }
        chips.clear();
        menuHits.clear();
        drawRect(0, 0, width, height, BG);
        findHover(mouseX, mouseY);

        scissor(mapLeft, mapTop, mapRight - mapLeft, mapBottom - mapTop);
        if (flowTab) {
            drawFlowChart(mouseX, mouseY);
        } else {
            drawMap(mouseX, mouseY);
            if (showLegend) {
                drawLegend();
            }
        }
        drawHint();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        drawBar();
        drawHeadline();
        drawToolbar();
        if (mapLeft > 0) {
            drawPalette(mouseX, mouseY);
        }
        drawSide(mouseX, mouseY);
        drawPaletteGhost(mouseX, mouseY);
        if (openMenu == null && inMap(mouseX, mouseY) && (hoverNode >= 0 || hoverLink >= 0) && !stroking && dragNode < 0 && !paletteDragging) {
            drawHoverCard(mouseX, mouseY);
        }
        if (openMenu == null && mapLeft > 0 && !paletteDragging) {
            drawPaletteTip(mouseX, mouseY);
        }
        drawMenu(mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private boolean inSide(int mx, int my) {
        return sideOpen() && mx >= width - sideW && my >= mapTop;
    }

    private void scissor(int x, int y, int w, int h) {
        int f = screenScale;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * f, mc.displayHeight - (y + h) * f, Math.max(0, w * f), Math.max(0, h * f));
    }

    private void findHover(int mx, int my) {
        hoverNode = -1;
        hoverLink = -1;
        if (!inMap(mx, my)) {
            return;
        }
        if (flowTab) {
            for (FlowLayout.Box b : flow.boxes.values()) {
                float x0 = mapLeft + fpanX + b.x * fzoom;
                float y0 = mapTop + fpanY + b.y * fzoom;
                if (mx >= x0 - 2 && mx <= x0 + b.w * fzoom + 2 && my >= y0 - 2 && my <= y0 + b.h * fzoom + 2) {
                    hoverNode = b.node.id;
                    return;
                }
            }
            double best = 4;
            for (Plan.Link l : plan.links) {
                double d = distance(flowRoute(l), mx, my);
                if (d < best) {
                    best = d;
                    hoverLink = l.id;
                }
            }
            return;
        }
        Plan.Node n = plan.nodeAt(cellX(mx, my), cellY(mx, my));
        // Junctions are small: prefer a pipe passing under the cursor unless right on the junction.
        if (n != null) {
            hoverNode = n.id;
            return;
        }
        double best = Math.max(3, cell() * 0.4F);
        for (Plan.Link l : plan.links) {
            double d = distance(toScreen(route(l)), mx, my);
            if (d < best) {
                best = d;
                hoverLink = l.id;
            }
        }
    }

    private static double distance(float[] p, float px, float py) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 3 < p.length; i += 2) {
            float x0 = p[i];
            float y0 = p[i + 1];
            float dx = p[i + 2] - x0;
            float dy = p[i + 3] - y0;
            float len2 = dx * dx + dy * dy;
            float t = len2 < 1e-6F ? 0 : Math.max(0, Math.min(1, ((px - x0) * dx + (py - y0) * dy) / len2));
            best = Math.min(best, Math.hypot(px - (x0 + dx * t), py - (y0 + dy * t)));
        }
        return best;
    }

    // ---- top-down map

    private int linkColour(Solver.LinkResult l) {
        Resource r = solved.catalog.resource(l.link.resource);
        if (l.flow <= 1e-9) {
            return EMPTY;
        }
        return r == null ? SOFT : 0xFF000000 | r.colour;
    }

    private static int heatOf(String res) {
        int at = res.indexOf('@');
        if (at < 0) {
            return 0;
        }
        try {
            return Integer.parseInt(res.substring(at + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void drawMap(int mouseX, int mouseY) {
        float c = cell();
        // Grid, one square per block, a stronger line every 8.
        if (c >= 4) {
            // Grid lines in the turned view (a quarter turn keeps the grid on whole blocks).
            int gx0 = (int) Math.floor(-panX / c);
            int gx1 = (int) Math.ceil((mapRight - mapLeft - panX) / c);
            int gy0 = (int) Math.floor(-panY / c);
            int gy1 = (int) Math.ceil((mapBottom - mapTop - panY) / c);
            for (int gx = gx0; gx <= gx1; gx++) {
                float x = mapLeft + panX + gx * c;
                Draw.rect(x, mapTop, x + 1, mapBottom, Math.floorMod(gx, 8) == 0 ? GRID2 : GRID);
            }
            for (int gy = gy0; gy <= gy1; gy++) {
                float y = mapTop + panY + gy * c;
                Draw.rect(mapLeft, y, mapRight, y + 1, Math.floorMod(gy, 8) == 0 ? GRID2 : GRID);
            }
        }
        float pipeW = Math.max(2, c * 0.26F);
        outsideLabels.clear();
        // Heat glow under hot pipes, then the pipes.
        for (Solver.LinkResult l : solved.links.values()) {
            int heat = heatOf(l.link.resource);
            if (heat > 0 && l.flow > 1e-9) {
                Draw.polyline(toScreen(route(l.link)), Math.max(4, c * 0.52F), Draw.alpha(heat == 1 ? HEAT1 : HEAT2, 0x8C));
            }
        }
        for (Solver.LinkResult l : solved.links.values()) {
            float[] p = toScreen(route(l.link));
            Resource r = solved.catalog.resource(l.link.resource);
            boolean power = r != null && !"fluid".equals(r.kind) && !"item".equals(r.kind);
            int col = linkColour(l);
            if (power || l.pipe.cap <= 0 && l.link.cells() == 0) {
                Draw.dashed(p, Math.max(1.5F, pipeW * 0.6F), Math.max(3, c * 0.3F), col);
                arrowHead(p, col, Math.max(3, c * 0.22F));
            } else {
                // A dark edge keeps pipes that run side by side apart.
                Draw.polyline(p, pipeW + 2, BG);
                Draw.polyline(p, pipeW, col);
            }
            if (l.pipe.voids) {
                Draw.dashed(p, Math.max(1, pipeW * 0.35F), Math.max(3, c * 0.25F), RED);
            }
            if (l.link.id == selLink) {
                Draw.dashed(p, Math.max(1, pipeW * 0.3F), Math.max(3, c * 0.25F), GROW);
            }
        }
        for (Solver.NodeResult n : solved.nodes.values()) {
            drawMachine(n);
        }
        drawDots();
        drawOutsideLabels();
        if (showLabels && c >= 9) {
            drawPipeNumbers(c);
        }
        drawBottleneckMarkers();
        drawMapGhosts(mouseX, mouseY);
        drawCompass();
        if (plan.nodes.isEmpty()) {
            float mx = (mapLeft + mapRight) / 2.0F;
            float my = (mapTop + mapBottom) / 2.0F;
            if (editable) {
                Draw.centred(fontRenderer, "Drag machines in from the list on the left,", mx, my - 16, SOFT, 1);
                Draw.centred(fontRenderer, "then Draw pipe from one to another.", mx, my - 6, SOFT, 1);
                Draw.centred(fontRenderer, "Or load a ready-made plan from the panel on the right.", mx, my + 8, SOFT, 1);
            } else {
                Draw.centred(fontRenderer, "This plan is empty.", mx, my, SOFT, 1);
            }
        }
    }

    private void arrowHead(float[] p, int col, float a) {
        if (p.length < 4) {
            return;
        }
        float ex = p[p.length - 2];
        float ey = p[p.length - 1];
        float dx = ex - p[p.length - 4];
        float dy = ey - p[p.length - 3];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-3F) {
            return;
        }
        dx /= len;
        dy /= len;
        Draw.triangle(ex, ey, ex - dx * a * 1.6F - dy * a, ey - dy * a * 1.6F + dx * a, ex - dx * a * 1.6F + dy * a, ey - dy * a * 1.6F - dx * a, col);
    }

    private int machineFill(Solver.NodeResult n) {
        Machine m = n.machine;
        if (m == null) {
            return CARD;
        }
        switch (m.id) {
            case "engine_combustion":
                return ENGINE;
            case "engine_redstone":
                return WOOD;
            case "engine_stirling":
                return 0xFF6B6E73;
            case "engine_creative":
                return GROW;
            default:
                return CARD;
        }
    }

    /** Tanks, sources and chests are tinted with what they hold, like the page's Railcraft tanks. */
    private int heldColour(Solver.NodeResult n) {
        Machine m = n.machine;
        if (m == null) {
            return 0;
        }
        String g = m.group;
        if (!"Sources and storage".equals(g) && !"tank".equals(m.id)) {
            return 0;
        }
        String res = null;
        if (!n.out.isEmpty()) {
            res = n.out.keySet().iterator().next();
        }
        for (Solver.LinkResult l : solved.linksInto(n.node.id)) {
            res = l.link.resource;
            break;
        }
        if (res == null) {
            for (Solver.LinkResult l : solved.linksOutOf(n.node.id)) {
                res = l.link.resource;
                break;
            }
        }
        Resource r = res == null ? null : solved.catalog.resource(res);
        return r == null ? SOFT : 0xFF000000 | r.colour;
    }

    private void drawMachine(Solver.NodeResult n) {
        int[] r = Plan.rect(n.node);
        float c = cell();
        float in = Math.max(0.5F, c * 0.06F);
        float[] sr = scrRect(r);
        float x0 = sr[0] + in;
        float y0 = sr[1] + in;
        float x1 = sr[2] - in;
        float y1 = sr[3] - in;
        if (x1 < mapLeft || x0 > mapRight || y1 < mapTop || y0 > mapBottom) {
            return;
        }
        Machine m = n.machine;
        if (m != null && m.isJunction()) {
            int col = EMPTY;
            for (Solver.LinkResult l : solved.linksInto(n.node.id)) {
                col = linkColour(l);
                break;
            }
            float h = Math.max(2.5F, c * 0.3F);
            float mx = (x0 + x1) / 2;
            float my = (y0 + y1) / 2;
            Draw.rect(mx - h, my - h, mx + h, my + h, col);
            Draw.frame(mx - h, my - h, mx + h, my + h, 1, BG);
            if (n.node.id == selNode || n.node.id == hoverNode) {
                Draw.frame(mx - h - 2, my - h - 2, mx + h + 2, my + h + 2, 1, n.node.id == selNode ? GROW : SOFT);
            }
            return;
        }
        int held = heldColour(n);
        boolean hx = m != null && "heat_exchanger".equals(m.id);
        int fill = held != 0 ? Draw.alpha(held, 0x30) : hx ? Draw.alpha(HEAT1, 0x30) : machineFill(n);
        int border = held != 0 ? held : hx ? HEAT1 : INK;
        float bw = m != null && "distiller".equals(m.id) ? Math.max(1.5F, c * 0.16F) : Math.max(1, c * 0.08F);
        if (n.bottleneck) {
            border = RED;
            bw = Math.max(bw, 2);
        } else if (!n.problem.isEmpty() || n.blocked) {
            border = ORANGE;
        }
        if (!n.node.on) {
            Draw.rect(x0, y0, x1, y1, Draw.alpha(fill, 0x60));
            Draw.dashedFrame(x0, y0, x1, y1, 1, Math.max(2, c * 0.2F), SOFT);
        } else {
            Draw.rect(x0, y0, x1, y1, fill);
            Draw.frame(x0, y0, x1, y1, bw, border);
        }
        if (hx && c >= 6) {
            // Arrows along the exchanger: the way the fluid goes through it.
            int dir = (n.node.rot + viewRot) & 3;
            boolean along = dir == 0 || dir == 2;
            float a = Math.min(c * 0.22F, Math.min(x1 - x0, y1 - y0) * 0.3F);
            float len = along ? x1 - x0 : y1 - y0;
            int count = Math.max(1, (int) (len / c));
            for (int i = 0; i < count; i++) {
                float t = (i + 0.5F) / count;
                float px = along ? x0 + (x1 - x0) * t : (x0 + x1) / 2;
                float py = along ? (y0 + y1) / 2 : y0 + (y1 - y0) * t;
                float dx = dir == 0 ? 1 : dir == 2 ? -1 : 0;
                float dy = dir == 1 ? 1 : dir == 3 ? -1 : 0;
                Draw.triangle(px + dx * a, py + dy * a, px - dx * a - dy * a, py - dy * a + dx * a, px - dx * a + dy * a, py - dy * a - dx * a,
                        Draw.alpha(HEAT1, 0xD0));
            }
        }
        if (n.node.id == selNode) {
            Draw.frame(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 1.5F, GROW);
        } else if (n.node.id == hoverNode) {
            Draw.frame(x0 - 1.5F, y0 - 1.5F, x1 + 1.5F, y1 + 1.5F, 1, SOFT);
        }
        // Label: the player's name for it, else the machine's short name; bigger boxes add the rate.
        // Too small for its whole name: the short name inside, the whole name beside it.
        String full = !n.node.label.isEmpty() ? n.node.label : m == null ? "?" : m.name;
        String label = full;
        float bwPx = x1 - x0 - 3;
        float bhPx = y1 - y0 - 2;
        int textCol = fill == ENGINE || fill == WOOD ? 0xFF131415 : INK;
        int tw = Math.max(1, fontRenderer.getStringWidth(label));
        float s = Math.min(1.0F, Math.min(bwPx / tw, bhPx / 9));
        if (s < 0.7F) {
            if (showNames) {
                outsideLabels.add(new Object[]{new float[]{x0, y0, x1, y1}, full, n.bottleneck});
            }
            label = m == null ? "?" : m.shortName;
            tw = Math.max(1, fontRenderer.getStringWidth(label));
            s = Math.min(1.0F, Math.min(bwPx / tw, bhPx / 9));
            if (hx || s < 0.5F) {
                s = 0;
            }
        }
        String thr = solved.throughput(n);
        boolean two = s >= 0.7F && thr != null && bhPx >= 20 && bwPx >= fontRenderer.getStringWidth(thr) * 0.7F;
        float cy = (y0 + y1) / 2 - (two ? 5 : 0);
        if (s >= 0.5F) {
            Draw.centred(fontRenderer, label, (x0 + x1) / 2, cy, textCol, s);
        }
        if (two) {
            float s2 = Math.min(0.75F, bwPx / Math.max(1, fontRenderer.getStringWidth(thr)));
            Draw.centred(fontRenderer, thr, (x0 + x1) / 2, cy + 10, n.bottleneck ? RED_TEXT : textCol == INK ? SOFT : textCol, s2);
        }
        // Which way a turned machine faces: a small notch on its "front" (output) side.
        if (m != null && (m.lengthFromParam || m.group.equals("Engines")) && c >= 8) {
            float nx;
            float ny;
            switch ((n.node.rot + viewRot) & 3) {
                case 1:
                    nx = (x0 + x1) / 2;
                    ny = y1 - 2;
                    break;
                case 2:
                    nx = x0 + 2;
                    ny = (y0 + y1) / 2;
                    break;
                case 3:
                    nx = (x0 + x1) / 2;
                    ny = y0 + 2;
                    break;
                default:
                    nx = x1 - 2;
                    ny = (y0 + y1) / 2;
            }
            Draw.rect(nx - 1, ny - 1, nx + 1, ny + 1, textCol);
        }
    }

    private final List<Object[]> outsideLabels = new ArrayList<>();

    /** Names of machines too small to hold them: beside the machine, wherever there is room. */
    /** Screen boxes already covered by a machine, a name, a marker or a number (this frame). */
    private final List<float[]> mapTaken = new ArrayList<>();

    private boolean free(float[] box) {
        if (box[0] < mapLeft || box[2] > mapRight || box[1] < mapTop || box[3] > mapBottom) {
            return false;
        }
        for (float[] t : mapTaken) {
            if (box[0] < t[2] && t[0] < box[2] && box[1] < t[3] && t[1] < box[3]) {
                return false;
            }
        }
        return true;
    }

    private void drawOutsideLabels() {
        float ls = clamp(cell() / 12.0F, 0.7F, 1.0F);
        List<float[]> taken = mapTaken;
        taken.clear();
        for (Plan.Node pn : plan.nodes) {
            Machine pm = Catalog.get().machine(pn.machine);
            if (pm != null && pm.isJunction()) {
                continue;
            }
            float[] r = scrRect(Plan.rect(pn));
            taken.add(new float[]{r[0] + 1, r[1] + 1, r[2] - 1, r[3] - 1});
        }
        // Keep names off the red bottleneck markers and the compass.
        float mrad = Math.max(5F, cell() * 0.34F);
        for (Bn b : bottlenecks) {
            float[] p = bottleneckPoint(b, false);
            if (p != null) {
                float px = b.link >= 0 ? p[0] : p[0] + mrad * 0.6F;
                float py = b.link >= 0 ? p[1] - mrad - 3 : p[1] - mrad * 0.6F;
                taken.add(new float[]{px - mrad - 1, py - mrad - 1, px + mrad + 1, py + mrad + 1});
            }
        }
        taken.add(new float[]{mapLeft, mapTop, mapLeft + 27, mapTop + 27});
        // Bottlenecks name themselves first, then the biggest machines (distillers before engines).
        outsideLabels.sort((a, b) -> {
            boolean ba = (Boolean) a[2];
            boolean bb = (Boolean) b[2];
            if (ba != bb) {
                return ba ? -1 : 1;
            }
            float[] ra = (float[]) a[0];
            float[] rb = (float[]) b[0];
            return Float.compare((rb[2] - rb[0]) * (rb[3] - rb[1]), (ra[2] - ra[0]) * (ra[3] - ra[1]));
        });
        for (Object[] o : outsideLabels) {
            float[] r = (float[]) o[0];
            String text = (String) o[1];
            boolean bn = (Boolean) o[2];
            float tw = fontRenderer.getStringWidth(text) * ls;
            float th = 8 * ls;
            float midY = (r[1] + r[3]) / 2;
            float midX = (r[0] + r[2]) / 2;
            // Right, left, above, below, then the four corners.
            float[][] spots = {
                    {r[2] + 3, midY - th / 2}, {r[0] - 3 - tw, midY - th / 2},
                    {midX - tw / 2, r[1] - 3 - th}, {midX - tw / 2, r[3] + 3},
                    {r[2] + 2, r[1] - 2 - th}, {r[2] + 2, r[3] + 2},
                    {r[0] - 2 - tw, r[1] - 2 - th}, {r[0] - 2 - tw, r[3] + 2}};
            // The first spot that covers no machine and no other name. When there is none (a crowded
            // corner at this zoom) the name is left off: the hover card has it, and zooming in frees room.
            float[] best = null;
            for (float[] sp : spots) {
                float[] box = {sp[0] - 1, sp[1] - 1, sp[0] + tw + 1, sp[1] + th + 1};
                if (free(box)) {
                    best = box;
                    break;
                }
            }
            if (best == null) {
                continue;
            }
            taken.add(best);
            Draw.rect(best[0], best[1], best[2], best[3], Draw.alpha(BG, 0xD0));
            Draw.text(fontRenderer, text, best[0] + 1, best[1] + 1, bn ? RED_TEXT : INK, ls);
        }
    }

    /**
     * How much each pipe carries, printed on the pipe where it doesn't cover a machine, a name or
     * another number: the middle of its longest run first, then other spots along it. Where nothing
     * is free the number is left off (the hover card and the side panel have it).
     */
    private void drawPipeNumbers(float c) {
        float ls = clamp(c / 14, 0.7F, 1.0F);
        List<Solver.LinkResult> order = new ArrayList<>(solved.links.values());
        order.sort((a, b) -> Boolean.compare(b.bottleneck, a.bottleneck));
        for (Solver.LinkResult l : order) {
            if (l.flow <= 1e-9 && !l.bottleneck) {
                continue;
            }
            Resource r = solved.catalog.resource(l.link.resource);
            String s = Solver.fmt(r == null ? l.flow : r.display(l.flow));
            float tw = fontRenderer.getStringWidth(s) * ls + 2;
            float th = 8 * ls + 2;
            float[] p = toScreen(route(l.link));
            List<float[]> spots = new ArrayList<>();
            for (int i = 0; i + 3 < p.length; i += 2) {
                float len = Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
                float[] fs = {0.5F, 0.25F, 0.75F};
                for (int k = 0; k < fs.length; k++) {
                    float f = fs[k];
                    spots.add(new float[]{p[i] + (p[i + 2] - p[i]) * f, p[i + 1] + (p[i + 3] - p[i + 1]) * f, len - k * 0.01F});
                }
            }
            spots.sort((a, b) -> Float.compare(b[2], a[2]));
            for (float[] sp : spots) {
                float[] box = {sp[0] - tw / 2, sp[1] - th / 2, sp[0] + tw / 2, sp[1] + th / 2};
                if (!free(box)) {
                    continue;
                }
                mapTaken.add(box);
                Draw.outlined(fontRenderer, s, sp[0], sp[1], l.bottleneck ? RED_TEXT : INK, BG, ls);
                break;
            }
        }
    }

    /** White dots running along each pipe, faster the fuller it is. */
    private void drawDots() {
        float c = cell();
        if (c < 5) {
            return;
        }
        float t = (System.currentTimeMillis() % 1000000L) / 1000.0F;
        float dot = Math.max(1, c * 0.09F);
        for (Solver.LinkResult l : solved.links.values()) {
            if (l.flow <= 1e-9) {
                continue;
            }
            float fill = l.limited() ? (float) Math.min(1.0D, l.flow / l.cap) : 0.5F;
            float speed = (0.6F + 3.0F * fill) * c;
            float[] p = toScreen(route(l.link));
            float spacing = c;
            float phase = (t * speed) % spacing;
            float walked = 0;
            for (int i = 0; i + 3 < p.length; i += 2) {
                float x0 = p[i];
                float y0 = p[i + 1];
                float dx = p[i + 2] - x0;
                float dy = p[i + 3] - y0;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 1e-3F) {
                    continue;
                }
                float start = ((phase - walked) % spacing + spacing) % spacing;
                for (float d = start; d < len; d += spacing) {
                    float px = x0 + dx * d / len;
                    float py = y0 + dy * d / len;
                    Draw.rect(px - dot, py - dot, px + dot, py + dot, 0xE6FFFFFF);
                }
                walked += len;
            }
        }
    }

    private float[] bottleneckPoint(Bn b, boolean chart) {
        if (b.node >= 0) {
            Plan.Node n = plan.node(b.node);
            if (n == null) {
                return null;
            }
            if (chart) {
                FlowLayout.Box box = flow.boxes.get(n.id);
                return box == null ? null : new float[]{mapLeft + fpanX + (box.x + box.w) * fzoom, mapTop + fpanY + box.y * fzoom};
            }
            float[] sr = scrRect(Plan.rect(n));
            return new float[]{sr[2], sr[1]};
        }
        Plan.Link l = plan.link(b.link);
        if (l == null) {
            return null;
        }
        return FlowLayout.labelPoint(chart ? flowRoute(l) : toScreen(route(l)));
    }

    private void drawBottleneckMarkers() {
        float rad = Math.max(5F, cell() * 0.34F);
        for (Bn b : bottlenecks) {
            float[] p = bottleneckPoint(b, false);
            if (p == null) {
                continue;
            }
            float px = b.link >= 0 ? p[0] : p[0] + rad * 0.6F;
            float py = b.link >= 0 ? p[1] - rad - 3 : p[1] - rad * 0.6F;
            Draw.circle(px, py, rad + 1, BG);
            Draw.circle(px, py, rad, RED);
            p = new float[]{px, py};
            py = p[1];
            Draw.centred(fontRenderer, b.tag, p[0], py + 0.5F, 0xFFFFFFFF, Math.min(1, rad / 7));
        }
    }

    private void drawMapGhosts(int mouseX, int mouseY) {
        float c = cell();
        // Machine being placed (from the list, or dragged from it).
        String ghost = placing != null ? placing : paletteDragging ? paletteDrag : null;
        if (ghost != null && inMap(mouseX, mouseY)) {
            Plan.Node g = ghostNode(ghost, mouseX, mouseY);
            int[] r = Plan.rect(g);
            boolean free = isFree(r, -1);
            int col = free ? GROW : RED;
            float[] sr = scrRect(r);
            Draw.rect(sr[0], sr[1], sr[2], sr[3], Draw.alpha(col, 0x40));
            Draw.dashedFrame(sr[0], sr[1], sr[2], sr[3], 1, Math.max(2, c * 0.2F), col);
            Machine m = Catalog.get().machine(ghost);
            if (m != null) {
                Draw.centred(fontRenderer, m.shortName, (sr[0] + sr[2]) / 2, (sr[1] + sr[3]) / 2, INK,
                        Math.min(1, (sr[2] - sr[0]) / Math.max(1, fontRenderer.getStringWidth(m.shortName) + 2)));
            }
        }
        // Pipe being drawn.
        if (stroking || awaitingEnd) {
            List<Float> pts = new ArrayList<>();
            Plan.Node from = plan.node(strokeFrom);
            float[] start = from != null ? centre(from) : new float[]{strokeStart[0] + 0.5F, strokeStart[1] + 0.5F};
            if (from != null && !stroke.isEmpty()) {
                start = anchor(from, stroke.get(0)[0] + 0.5F, stroke.get(0)[1] + 0.5F);
            }
            pts.add(start[0]);
            pts.add(start[1]);
            for (int[] s : stroke) {
                pts.add(s[0] + 0.5F);
                pts.add(s[1] + 0.5F);
            }
            if (awaitingEnd) {
                float[] at = planAt(mouseX, mouseY);
                pts.add(at[0]);
                pts.add(at[1]);
            }
            float[] arr = new float[pts.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = pts.get(i);
            }
            Draw.polyline(toScreen(arr), Math.max(2, c * 0.3F), Draw.alpha(GROW, 0xCC));
            for (int[] s : stroke) {
                float[] sr = scrRect(s[0], s[1], s[0] + 1, s[1] + 1);
                Draw.frame(sr[0] + 1, sr[1] + 1, sr[2] - 1, sr[3] - 1, 1, Draw.alpha(GROW, 0x80));
            }
        }
        // Erase tool: show what would go.
        if (tool == Tool.ERASE && editable && (hoverNode >= 0 || hoverLink >= 0)) {
            if (hoverNode >= 0) {
                Plan.Node n = plan.node(hoverNode);
                if (n != null) {
                    float[] sr = scrRect(Plan.rect(n));
                    Draw.frame(sr[0] - 1, sr[1] - 1, sr[2] + 1, sr[3] + 1, 2, RED);
                }
            } else {
                Plan.Link l = plan.link(hoverLink);
                if (l != null) {
                    Draw.polyline(toScreen(route(l)), Math.max(1.5F, c * 0.12F), RED);
                }
            }
        }
    }

    private Plan.Node ghostNode(String machine, int mouseX, int mouseY) {
        Machine m = Catalog.get().machine(machine);
        Plan.Node g = new Plan.Node();
        g.machine = machine;
        g.mode = m == null ? "" : m.modes.get(0).id;
        g.rot = placeRot;
        int[] s = Plan.size(g);
        g.x = cellX(mouseX, mouseY) - (s[0] - 1) / 2;
        g.y = cellY(mouseX, mouseY) - (s[1] - 1) / 2;
        return g;
    }

    /** No other machine in this rectangle (junctions don't count: pipes can pass by them). */
    private boolean isFree(int[] r, int ignore) {
        for (Plan.Node n : plan.nodes) {
            if (n.id == ignore) {
                continue;
            }
            int[] o = Plan.rect(n);
            if (r[0] < o[2] && o[0] < r[2] && r[1] < o[3] && o[1] < r[3]) {
                return false;
            }
        }
        return Math.abs(r[0]) < Plan.LIMIT && Math.abs(r[1]) < Plan.LIMIT && Math.abs(r[2]) < Plan.LIMIT && Math.abs(r[3]) < Plan.LIMIT;
    }

    // ---- flow chart

    private void drawFlowChart(int mouseX, int mouseY) {
        float z = fzoom;
        float lineW = Math.max(1.5F, 3.5F * z);
        for (Solver.LinkResult l : solved.links.values()) {
            float[] p = flowRoute(l.link);
            if (p.length < 4) {
                continue;
            }
            Resource r = solved.catalog.resource(l.link.resource);
            boolean power = r != null && !"fluid".equals(r.kind) && !"item".equals(r.kind);
            int col = linkColour(l);
            if (l.flow <= 1e-9 || power) {
                Draw.dashed(p, power ? lineW * 0.6F : lineW, Math.max(3, 6 * z), Draw.alpha(col, power ? 0xB0 : 0x99));
            } else {
                Draw.polyline(p, lineW, col);
            }
            if (l.link.id == selLink || l.link.id == hoverLink) {
                Draw.polyline(p, Math.max(1, lineW * 0.35F), l.link.id == selLink ? GROW : SOFT);
            }
            arrowHead(p, col, Math.max(2.5F, 4 * z));
        }
        // Pills with flow / cap, each where it has room: never on a box or another pill.
        float ps = clamp(z, 0.6F, 1.0F);
        List<float[]> taken = new ArrayList<>();
        for (FlowLayout.Box b : flow.boxes.values()) {
            if (!b.junction) {
                float bx0 = mapLeft + fpanX + b.x * z;
                float by0 = mapTop + fpanY + b.y * z;
                taken.add(new float[]{bx0 - 2, by0 - 2, bx0 + b.w * z + 2, by0 + b.h * z + 2});
            }
        }
        List<Solver.LinkResult> byFlow = new ArrayList<>(solved.links.values());
        byFlow.sort((a, b) -> Boolean.compare(b.bottleneck, a.bottleneck));
        for (Solver.LinkResult l : showLabels ? byFlow : Collections.<Solver.LinkResult>emptyList()) {
            float[] p = flowRoute(l.link);
            if (p.length < 4 || (l.flow <= 1e-9 && !l.bottleneck)) {
                continue;
            }
            Resource r = solved.catalog.resource(l.link.resource);
            String s = Solver.fmt(r == null ? l.flow : r.display(l.flow)) + (l.limited() ? " / " + Solver.fmt(r == null ? l.cap : r.display(l.cap)) : "");
            float tw = fontRenderer.getStringWidth(s) * ps;
            float th = 9 * ps;
            // Try the middle of each piece of the line, longest first.
            List<float[]> spots = new ArrayList<>();
            for (int i = 0; i + 3 < p.length; i += 2) {
                float len = Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
                spots.add(new float[]{len, (p[i] + p[i + 2]) / 2, (p[i + 1] + p[i + 3]) / 2});
            }
            spots.sort((a, b) -> Float.compare(b[0], a[0]));
            for (float[] spot : spots) {
                float[] rect = {spot[1] - tw / 2 - 3, spot[2] - th / 2 - 2, spot[1] + tw / 2 + 3, spot[2] + th / 2 + 1};
                boolean free = true;
                for (float[] t : taken) {
                    if (rect[0] < t[2] && t[0] < rect[2] && rect[1] < t[3] && t[1] < rect[3]) {
                        free = false;
                        break;
                    }
                }
                if (!free) {
                    continue;
                }
                taken.add(rect);
                Draw.rect(rect[0], rect[1], rect[2], rect[3], CARD);
                Draw.frame(rect[0], rect[1], rect[2], rect[3], 1, l.bottleneck ? RED : linkColour(l));
                Draw.centred(fontRenderer, s, spot[1], spot[2], l.bottleneck ? RED_TEXT : INK, ps);
                break;
            }
        }
        float ts = clamp(z, 0.6F, 1.2F);
        for (FlowLayout.Box b : flow.boxes.values()) {
            Solver.NodeResult n = solved.nodes.get(b.node.id);
            if (n == null) {
                continue;
            }
            float x0 = mapLeft + fpanX + b.x * z;
            float y0 = mapTop + fpanY + b.y * z;
            float x1 = x0 + b.w * z;
            float y1 = y0 + b.h * z;
            if (x1 < mapLeft || x0 > mapRight || y1 < mapTop || y0 > mapBottom) {
                continue;
            }
            if (b.junction) {
                int col = EMPTY;
                for (Solver.LinkResult l : solved.linksInto(n.node.id)) {
                    col = linkColour(l);
                    break;
                }
                Draw.circle((x0 + x1) / 2, (y0 + y1) / 2, Math.max(2, b.w * z / 2), col);
                continue;
            }
            boolean idle = n.cycles <= 1e-9 && !n.sink && !n.passthrough;
            Draw.rect(x0, y0, x1, y1, CARD);
            if (!n.node.on || idle) {
                Draw.dashedFrame(x0, y0, x1, y1, 1, Math.max(2, 5 * z), SOFT);
            } else {
                Draw.frame(x0, y0, x1, y1, n.bottleneck ? Math.max(1.5F, 2.5F * z) : Math.max(1, 1.5F * z), n.bottleneck ? RED : INK);
            }
            if (n.node.id == selNode) {
                Draw.frame(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 1.5F, GROW);
            } else if (n.node.id == hoverNode) {
                Draw.frame(x0 - 1.5F, y0 - 1.5F, x1 + 1.5F, y1 + 1.5F, 1, SOFT);
            }
            int maxW = (int) ((x1 - x0 - 6) / ts);
            String l1 = trim(Solver.label(n), maxW);
            String l2 = trim(n.node.label.isEmpty() ? (n.mode == null ? "" : n.mode.name) : (n.machine == null ? "" : n.machine.name), maxW);
            String thr = solved.throughput(n);
            String l3 = !n.node.on ? "off" : !n.problem.isEmpty() ? n.problem : thr == null ? "" : thr;
            int c3 = !n.problem.isEmpty() ? ORANGE : n.bottleneck ? RED_TEXT : INK;
            Draw.text(fontRenderer, l1, x0 + 4, y0 + 3 * ts, INK, ts);
            Draw.text(fontRenderer, l2, x0 + 4, y0 + 14 * ts, SOFT, ts * 0.9F);
            Draw.text(fontRenderer, trim(l3, maxW), x0 + 4, y0 + 25 * ts, c3, ts);
        }
        float rad = Math.max(5, 7 * z);
        for (Bn b : bottlenecks) {
            float[] p = bottleneckPoint(b, true);
            if (p == null) {
                continue;
            }
            float py = b.link >= 0 ? p[1] - rad - 6 * z : p[1] - rad * 0.4F;
            Draw.circle(p[0], py, rad, RED);
            Draw.centred(fontRenderer, b.tag, p[0], py + 0.5F, 0xFFFFFFFF, Math.min(1, rad / 7));
        }
        if (plan.nodes.isEmpty()) {
            Draw.centred(fontRenderer, "Nothing to chart yet.", (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F, SOFT, 1);
        }
    }

    // ---- bar, headline, toolbar

    private void drawBar() {
        Draw.rect(0, 0, width, BAR_H, CARD);
        Draw.rect(0, BAR_H - 1, width, BAR_H, RULE);
        int bx = width - 3;
        bx = barChip(bx, "Done", false, () -> mc.displayGuiScreen(null));
        bx = menuBarChip(bx, "Totals ▾", "totals");
        bx -= 4;
        bx = barChip(bx, "Flow chart", flowTab, () -> {
            flowTab = true;
            cancelActions();
            hintUntil = System.currentTimeMillis() + 6000;
        });
        bx = barChip(bx, "Map", !flowTab, () -> {
            flowTab = false;
            cancelActions();
        });
        int titleW = Math.max(40, bx - 10);
        if (editable) {
            sizeTitleField(titleW);
            if (titleField.getText().isEmpty() && !titleField.isFocused()) {
                fontRenderer.drawString(trim("Untitled plan (click to name it)", titleW), 5, 4, SOFT);
            }
            titleField.drawTextBox();
        } else {
            fontRenderer.drawString(trim("Simulation: " + (plan.title.isEmpty() ? "untitled plan" : plan.title), titleW), 5, 4, INK);
        }
    }

    private int barChip(int right, String label, boolean active, Runnable action) {
        int w = fontRenderer.getStringWidth(label) + 10;
        int x = right - w;
        chip(x, 2, w, 11, label, active, action, null);
        return x - 2;
    }

    private int menuBarChip(int right, String label, String id) {
        int w = fontRenderer.getStringWidth(label) + 10;
        int x = right - w;
        menuChip(x, 2, w, 11, label, id, true);
        return x - 2;
    }

    private void drawHeadline() {
        int y = BAR_H;
        String head;
        int col = INK;
        if (plan.nodes.isEmpty()) {
            head = editable ? "A new plan: Add ▾ to put machines in, or Plan ▾ to load one" : "An empty plan";
            col = SOFT;
        } else if (!solved.headline.isEmpty()) {
            head = solved.headline + " of your whole plan";
        } else {
            Solver.NodeResult stuck = null;
            for (Solver.NodeResult n : solved.nodes.values()) {
                if (n.active() && !n.problem.isEmpty()) {
                    stuck = n;
                    break;
                }
            }
            if (stuck != null) {
                head = Solver.label(stuck) + ": " + stuck.problem;
                col = ORANGE;
            } else {
                head = "Nothing is holding the flow back";
                col = GOOD;
            }
        }
        int right = width - 3;
        if (!bottlenecks.isEmpty()) {
            String bl = bottlenecks.size() == 1 ? "1 bottleneck ▾" : bottlenecks.size() + " bottlenecks ▾";
            int w = fontRenderer.getStringWidth(bl) + 10;
            int cy = y + (headH - 11) / 2;
            boolean open = "bn".equals(openMenu);
            Draw.rect(right - w, cy, right, cy + 11, open ? RED_TEXT : RED);
            Draw.centred(fontRenderer, bl, right - w / 2.0F, cy + 6, 0xFFFFFFFF, 1);
            final float ax = right;
            final float ay = cy + 11;
            chips.add(new Chip(right - w, cy, w, 11, () -> toggleMenu("bn", ax, ay, true), null));
            right -= w + 4;
        }
        float s = headH >= 18 ? 1.3F : 1.0F;
        int avail = right - 5;
        if (fontRenderer.getStringWidth(head) * s > avail) {
            s = Math.max(1.0F, avail / (float) Math.max(1, fontRenderer.getStringWidth(head)));
        }
        Draw.text(fontRenderer, trim(head, (int) (avail / s)), 5, y + (headH - 8 * s) / 2, col, s);
    }

    /** A toolbar entry: a button, or a drop-down when menu is set. */
    private static final class Tb {
        final String label;
        final boolean active;
        @Nullable
        final Runnable left;
        @Nullable
        final Runnable right;
        @Nullable
        final String menu;

        Tb(String label, boolean active, @Nullable Runnable left, @Nullable Runnable right, @Nullable String menu) {
            this.label = label;
            this.active = active;
            this.left = left;
            this.right = right;
            this.menu = menu;
        }
    }

    private void drawToolbar() {
        int y = toolTop;
        Draw.rect(0, y, width, y + TOOL_H, BG);
        Draw.rect(0, y + TOOL_H - 1, width, y + TOOL_H, RULE);
        List<Tb> left = new ArrayList<>();
        List<Tb> right = new ArrayList<>();
        if (!flowTab && editable) {
            left.add(new Tb(showPalette ? "Add ▴" : "Add ▾", showPalette, () -> {
                showPalette = !showPalette;
                paletteScroll = 0;
            }, null, null));
            left.add(new Tb("Move", tool == Tool.MOVE && placing == null, () -> setTool(Tool.MOVE), null, null));
            left.add(new Tb("Pipe", tool == Tool.PIPE, () -> setTool(Tool.PIPE), null, null));
            if (tool == Tool.PIPE) {
                left.add(new Tb(tierLabel() + " ▾", false, null, null, "tier"));
            }
            left.add(new Tb("Erase", tool == Tool.ERASE, () -> setTool(Tool.ERASE), null, null));
            left.add(new Tb("Turn", false, this::turn, null, null));
            left.add(new Tb("Undo", false, this::undo, null, null));
            left.add(new Tb("Plan ▾", false, null, null, "plan"));
        }
        if (flowTab) {
            right.add(new Tb("−", false, () -> zoomBy(0.8F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F), null, null));
            right.add(new Tb("+", false, () -> zoomBy(1.25F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F), null, null));
        } else {
            right.add(new Tb("Turn map ↻", false, this::turnMap, null, null));
        }
        right.add(new Tb("View ▾", false, null, null, "view"));
        right.add(new Tb("Fit", false, () -> {
            if (flowTab) {
                fitFlowView();
            } else {
                fitMapView();
            }
        }, null, null));
        // Right group first (it always shows); what doesn't fit on the left folds into More.
        int rightW = 0;
        for (Tb t : right) {
            rightW += tbWidth(t) + 2;
        }
        if (rightW > width / 2 && !flowTab) {
            right.remove(0); // Turn map is in View too
        }
        int rx = width - 3;
        for (int i = right.size() - 1; i >= 0; i--) {
            Tb t = right.get(i);
            int w = tbWidth(t);
            rx -= w;
            tbChip(t, rx, y, w, true);
            rx -= 2;
        }
        int x = 3;
        int moreW = fontRenderer.getStringWidth("More ▾") + 10;
        List<Tb> more = new ArrayList<>();
        for (int i = 0; i < left.size(); i++) {
            Tb t = left.get(i);
            int w = tbWidth(t);
            boolean last = i == left.size() - 1;
            if (more.isEmpty() && x + w + (last ? 0 : moreW + 2) <= rx - 4) {
                tbChip(t, x, y, w, false);
                x += w + 2;
            } else {
                more.add(t);
            }
        }
        overflow = more;
        if (!more.isEmpty()) {
            menuChip(x, y + 2, moreW, 11, "More ▾", "more", false);
        }
    }

    private List<Tb> overflow = new ArrayList<>();

    private int tbWidth(Tb t) {
        return Math.max(14, fontRenderer.getStringWidth(t.label) + 9);
    }

    private void tbChip(Tb t, int x, int y, int w, boolean fromRight) {
        if (t.menu != null) {
            menuChip(x, y + 2, w, 11, t.label, t.menu, fromRight);
        } else if (t.left != null) {
            chip(x, y + 2, w, 11, t.label, t.active, t.left, t.right);
        }
    }

    private String tierLabel() {
        PipeType pt = Catalog.get().pipe("water", TIERS[tier]);
        String name = pt.id.equals("other") ? "Other mod" : pt.name;
        return name + (pt.cap > 0 ? " " + Solver.fmt(pt.cap) : "");
    }

    private void setTool(Tool t) {
        tool = t;
        placing = null;
        cancelStroke();
        confirmClear = false;
        openMenu = null;
    }

    private void cancelActions() {
        placing = null;
        cancelStroke();
        dragNode = -1;
        paletteDragging = false;
        paletteDrag = null;
        renaming = false;
        openMenu = null;
    }

    /** Turns the view of the map a quarter clockwise, keeping the middle where it is. */
    private void turnMap() {
        if (zoom == fitZoom && panX == fitPanX && panY == fitPanY) {
            // Still the whole-plan view: fit again, since a turned plan has a different shape.
            viewRot = (viewRot + 1) & 3;
            fitMapView();
            flash(viewRot == 0 ? "North is up again." : "Map turned: the N arrow shows which way is north.");
            return;
        }
        float cxs = (mapLeft + mapRight) / 2.0F;
        float cys = (mapTop + mapBottom) / 2.0F;
        float[] mid = unturnView((cxs - mapLeft - panX) / cell(), (cys - mapTop - panY) / cell());
        viewRot = (viewRot + 1) & 3;
        float[] v = turnView(mid[0], mid[1]);
        panX = cxs - mapLeft - v[0] * cell();
        panY = cys - mapTop - v[1] * cell();
        flash(viewRot == 0 ? "North is up again." : "Map turned: the N arrow shows which way is north.");
    }

    // ---- drop-downs

    private static final class MenuItem {
        final String label;
        @Nullable
        final Boolean checked;
        @Nullable
        final Runnable action;
        final int colour;
        final boolean stayOpen;

        MenuItem(String label, @Nullable Boolean checked, @Nullable Runnable action, int colour, boolean stayOpen) {
            this.label = label;
            this.checked = checked;
            this.action = action;
            this.colour = colour;
            this.stayOpen = stayOpen;
        }
    }

    private static MenuItem item(String label, Runnable action) {
        return new MenuItem(label, null, action, INK, false);
    }

    private static MenuItem check(String label, boolean on, Runnable action) {
        return new MenuItem(label, on, action, INK, true);
    }

    private static MenuItem note(String label) {
        return new MenuItem(label, null, null, SOFT, false);
    }

    private void menuChip(float x, float y, float w, float h, String label, String id, boolean fromRight) {
        boolean open = id.equals(openMenu);
        chip(x, y, w, h, label, open, () -> toggleMenu(id, fromRight ? x + w : x, y + h, fromRight), null);
    }

    private void toggleMenu(String id, float ax, float ay, boolean fromRight) {
        if (id.equals(openMenu)) {
            openMenu = null;
            return;
        }
        openMenu = id;
        menuAnchorX = ax;
        menuAnchorY = ay;
        menuFromRight = fromRight;
        confirmClear = false;
    }

    private List<MenuItem> menuItems(String id) {
        List<MenuItem> list = new ArrayList<>();
        switch (id) {
            case "view":
                if (flowTab) {
                    list.add(check("Flow numbers on the lines", showLabels, () -> showLabels = !showLabels));
                    list.add(item("Zoom in", () -> zoomBy(1.25F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F)));
                    list.add(item("Zoom out", () -> zoomBy(0.8F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F)));
                    list.add(item("Back to the start", () -> fpanX = 8));
                    list.add(item("Fit the height", this::fitFlowView));
                } else {
                    list.add(check("Machine names", showNames, () -> showNames = !showNames));
                    list.add(check("Flow numbers on pipes", showLabels, () -> showLabels = !showLabels));
                    list.add(check("What the shapes mean", showLegend, () -> showLegend = !showLegend));
                    list.add(item("Turn the map a quarter (V)", this::turnMap));
                    list.add(item("Zoom in", () -> zoomBy(1.25F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F)));
                    list.add(item("Zoom out", () -> zoomBy(0.8F, (mapLeft + mapRight) / 2.0F, (mapTop + mapBottom) / 2.0F)));
                    list.add(item("Fit everything in view", this::fitMapView));
                }
                if (gameScale >= 2) {
                    list.add(note("Text and button size"));
                    for (int sc = gameScale; sc >= Math.max(1, gameScale - 2); sc--) {
                        final int pick = sc;
                        String name = sc == gameScale ? "Same as the game" : sc == gameScale - 1 ? "Smaller" : "Smallest";
                        if (sizeChoice == 0 && sc == autoScale(gameScale)) {
                            name += " (normal here)";
                        }
                        list.add(check(name, screenScale == pick, () -> setScreenScale(pick)));
                    }
                }
                if (!editable && holder != null) {
                    list.add(note("The 3D view over the station"));
                    list.add(item("Turn the 3D view a quarter", () -> SimulationRenderer.turn(holder)));
                    list.add(check("Spin the 3D view slowly", SimulationRenderer.spinning(holder), () -> SimulationRenderer.toggleSpin(holder)));
                }
                break;
            case "plan": {
                int machines = 0;
                for (Plan.Node pn : plan.nodes) {
                    Machine pm = Catalog.get().machine(pn.machine);
                    if (pm == null || !pm.isJunction()) {
                        machines++;
                    }
                }
                list.add(note(machines + " machines, " + plan.links.size() + " pipes"));
                for (Templates.Entry t : Templates.list()) {
                    final Templates.Entry entry = t;
                    list.add(item("Load: " + t.name, () -> {
                        snapshot();
                        plan = entry.load();
                        titleField.setText(plan.title);
                        selNode = -1;
                        selLink = -1;
                        fitMap = true;
                        fitFlow = true;
                        changed();
                        flash("Loaded. Undo goes back to your own plan.");
                    }));
                }
                list.add(item("Undo (Ctrl+Z)", this::undo));
                list.add(new MenuItem(confirmClear ? "Click again to clear everything" : "Clear the plan", null, () -> {
                    if (!confirmClear) {
                        confirmClear = true;
                        return;
                    }
                    snapshot();
                    plan.nodes.clear();
                    plan.links.clear();
                    selNode = -1;
                    selLink = -1;
                    confirmClear = false;
                    openMenu = null;
                    changed();
                }, confirmClear ? RED_TEXT : INK, true));
                break;
            }
            case "more":
                for (Tb t : overflow) {
                    if (t.menu != null) {
                        final String sub = t.menu;
                        list.add(new MenuItem(t.label.replace(" ▾", "") + " ▸", null, () -> toggleMenu(sub, menuAnchorX, menuAnchorY, menuFromRight), INK, true));
                    } else if (t.left != null) {
                        list.add(new MenuItem(t.label, t.active ? Boolean.TRUE : null, t.left, INK, false));
                    }
                }
                break;
            case "tier":
                list.add(note("Pipe to draw (most it carries, mB/t)"));
                for (int i = 0; i < TIERS.length; i++) {
                    final int ti = i;
                    PipeType pt = Catalog.get().pipe("water", TIERS[i]);
                    String name = pt.name + (pt.cap > 0 ? ": " + Solver.fmt(pt.cap) : "");
                    list.add(new MenuItem(name, tier == i, () -> {
                        tier = ti;
                        setTool(Tool.PIPE);
                    }, INK, false));
                }
                break;
            case "bn":
                for (Bn b : bottlenecks) {
                    final Bn target = b;
                    list.add(item(b.tag + "  " + b.title, () -> focus(target)));
                }
                break;
            default:
                break;
        }
        return list;
    }

    private void drawMenu(int mouseX, int mouseY) {
        if (openMenu == null) {
            return;
        }
        if ("totals".equals(openMenu)) {
            drawTotalsPanel();
            return;
        }
        List<MenuItem> items = menuItems(openMenu);
        if (items.isEmpty()) {
            openMenu = null;
            return;
        }
        int w = 0;
        for (MenuItem it : items) {
            w = Math.max(w, fontRenderer.getStringWidth(it.label));
        }
        w = Math.min(w + 22, width - 8);
        int h = items.size() * 12 + 4;
        float x = menuFromRight ? menuAnchorX - w : menuAnchorX;
        x = clamp(x, 4, width - w - 4);
        float y = Math.min(menuAnchorY + 1, height - h - 2);
        Draw.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        Draw.rect(x, y, x + w, y + h, CARD);
        Draw.frame(x, y, x + w, y + h, 1, SOFT);
        float ry = y + 2;
        // The menu's own background swallows clicks between items. Clicks are checked last-added
        // first, so it goes in before the items.
        menuHits.add(new Chip(x, y, w, h, () -> {
        }, null));
        for (MenuItem it : items) {
            boolean hover = it.action != null && mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 12;
            if (hover) {
                Draw.rect(x + 1, ry, x + w - 1, ry + 12, RULE);
            }
            if (Boolean.TRUE.equals(it.checked)) {
                fontRenderer.drawString("✓", (int) x + 5, (int) ry + 2, GOOD);
            }
            fontRenderer.drawString(trim(it.label, w - 20), (int) x + 15, (int) ry + 2, it.colour);
            if (it.action != null) {
                final MenuItem chosen = it;
                menuHits.add(new Chip(x, ry, w, 12, () -> {
                    if (!chosen.stayOpen) {
                        openMenu = null;
                    }
                    chosen.action.run();
                }, null));
            }
            ry += 12;
        }
    }

    // ---- totals (a drop-down under the bar)

    private List<Solver.Total> shownTotals() {
        List<Solver.Total> list = new ArrayList<>();
        for (Solver.Total t : solved.totals.values()) {
            if (t.made > 1e-6 || t.used > 1e-6) {
                list.add(t);
            }
        }
        return list;
    }

    private void drawTotalsPanel() {
        List<Solver.Total> list = shownTotals();
        String[] head = {"Plan totals", "Made", "Used", "Net", "Per hour"};
        List<String[]> rows = new ArrayList<>();
        List<Integer> netCols = new ArrayList<>();
        for (Solver.Total t : list) {
            Resource r = t.resource;
            double net = t.net();
            boolean zero = Math.abs(net) < 1e-6;
            rows.add(new String[]{r.name, Solver.fmt(r.display(t.made)), Solver.fmt(r.display(t.used)),
                    (net > 1e-6 ? "+" : "") + (zero ? "0" : Solver.fmt(r.display(net))) + " " + r.unit,
                    zero ? "-" : (net > 0 ? "+" : "") + Solver.fmt(r.perHour(net)) + " " + r.hourUnit()});
            netCols.add(zero ? SOFT : net < 0 ? RED_TEXT : GOOD);
        }
        int[] cw = new int[5];
        for (int c = 0; c < 5; c++) {
            cw[c] = fontRenderer.getStringWidth(head[c]);
            for (String[] row : rows) {
                cw[c] = Math.max(cw[c], fontRenderer.getStringWidth(row[c]));
            }
        }
        cw[0] = Math.min(cw[0] + 10, 130);
        // Narrow screens drop Made and Used first.
        boolean[] show = {true, true, true, true, true};
        int total = 16;
        for (int c = 0; c < 5; c++) {
            total += cw[c] + 10;
        }
        if (total > width - 8) {
            show[1] = false;
            show[2] = false;
            total -= cw[1] + cw[2] + 20;
        }
        int w = Math.min(total, width - 8);
        int maxRows = Math.max(1, (height - BAR_H - 30) / 10);
        int shown = Math.min(rows.size(), maxRows);
        int h = 16 + Math.max(1, shown) * 10 + (rows.size() > shown ? 10 : 0);
        float x = width - w - 4;
        float y = BAR_H + 1;
        Draw.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        Draw.rect(x, y, x + w, y + h, CARD);
        Draw.frame(x, y, x + w, y + h, 1, SOFT);
        int cx = (int) x + 6;
        int[] colX = new int[5];
        for (int c = 0; c < 5; c++) {
            colX[c] = cx;
            if (show[c]) {
                fontRenderer.drawString(head[c], cx, (int) y + 4, c == 0 ? INK : SOFT);
                cx += cw[c] + 10;
            }
        }
        if (rows.isEmpty()) {
            fontRenderer.drawString("Nothing flows yet.", colX[0], (int) y + 16, SOFT);
        }
        for (int i = 0; i < shown; i++) {
            String[] row = rows.get(i);
            int ry = (int) y + 16 + i * 10;
            Resource r = list.get(i).resource;
            Draw.rect(colX[0], ry + 1, colX[0] + 6, ry + 7, 0xFF000000 | r.colour);
            fontRenderer.drawString(trim(row[0], cw[0] - 10), colX[0] + 10, ry, INK);
            for (int c = 1; c < 5; c++) {
                if (show[c]) {
                    fontRenderer.drawString(row[c], colX[c], ry, c >= 3 ? netCols.get(i) : INK);
                }
            }
        }
        if (rows.size() > shown) {
            fontRenderer.drawString("+" + (rows.size() - shown) + " more", colX[0], (int) y + 16 + shown * 10, SOFT);
        }
        menuHits.add(new Chip(x, y, w, h, () -> {
        }, null));
    }

    // ---- hint and legend, on the map

    private void drawHint() {
        long now = System.currentTimeMillis();
        String hint = null;
        int hc = SOFT;
        if (now < flashUntil) {
            hint = flash;
            hc = ORANGE;
        } else if (flowTab) {
            if (now < hintUntil) {
                hint = "Left to right in the order things flow. Scroll to move along it, drag to look around, Ctrl+scroll to zoom.";
            }
        } else if (!editable) {
            if (now < hintUntil) {
                hint = "This station runs the plan. Edit it at a Planning Bench or with the document in your hand.";
            }
        } else if (placing != null) {
            Machine m = Catalog.get().machine(placing);
            hint = "Click the map to place " + (m == null ? placing : m.name) + ". R turns it, Shift keeps placing, Esc stops.";
        } else if (awaitingEnd) {
            hint = "Now click the machine or pipe it should join. Esc cancels.";
        } else if (tool == Tool.PIPE) {
            hint = "Press on a machine or pipe and drag to the one it should join. Esc goes back to Move.";
        } else if (tool == Tool.ERASE) {
            hint = "Click a machine or a pipe to remove it. Undo brings it back.";
        } else if (now < hintUntil) {
            hint = plan.nodes.isEmpty() ? "Add ▾ opens the machine list. Plan ▾ loads a ready-made plan."
                    : "Drag a machine to move it, drag the map to look around, scroll to zoom. Click anything for its numbers.";
        }
        if (hint == null) {
            return;
        }
        int x0 = mapLeft + 4;
        int maxW = mapRight - (sideOpen() ? sideW : 0) - x0 - 12;
        List<String> lines = fontRenderer.listFormattedStringToWidth(hint, Math.max(40, maxW));
        if (lines.size() > 3) {
            lines = lines.subList(0, 3);
        }
        int w = 0;
        for (String l : lines) {
            w = Math.max(w, fontRenderer.getStringWidth(l));
        }
        int h = lines.size() * 10 + 4;
        int y0 = mapBottom - h - 3;
        Draw.rect(x0, y0, x0 + w + 8, y0 + h, Draw.alpha(CARD, 0xE6));
        Draw.frame(x0, y0, x0 + w + 8, y0 + h, 1, RULE);
        for (int i = 0; i < lines.size(); i++) {
            fontRenderer.drawString(lines.get(i), x0 + 4, y0 + 3 + i * 10, hc);
        }
    }

    /** What the shapes on the map mean. */
    private void drawLegend() {
        String[] names = {"Machine: name inside or beside it", "Distiller: thick border", "Heat exchanger: orange, arrows show the way through",
                "Engine: grey", "Tank or source: colour of what it holds", "Pipe: colour of what flows, dots move with it",
                "Power (MJ or RF): dashed", "Grey pipe: nothing flows", "Red circle: what sets the pace", "Small square: pipes join"};
        int w = 0;
        for (String n : names) {
            w = Math.max(w, fontRenderer.getStringWidth(n));
        }
        w = Math.min(w + 26, mapRight - mapLeft - 8);
        int h = names.length * 11 + 6;
        int x0 = mapRight - (sideOpen() ? sideW : 0) - w - 4;
        int y0 = mapTop + 4;
        Draw.rect(x0, y0, x0 + w, y0 + h, Draw.alpha(CARD, 0xF0));
        Draw.frame(x0, y0, x0 + w, y0 + h, 1, RULE);
        for (int i = 0; i < names.length; i++) {
            int y = y0 + 4 + i * 11;
            int sx0 = x0 + 4;
            switch (i) {
                case 0:
                    Draw.frame(sx0, y, sx0 + 14, y + 8, 1, INK);
                    break;
                case 1:
                    Draw.frame(sx0, y, sx0 + 14, y + 8, 2, INK);
                    break;
                case 2:
                    Draw.rect(sx0, y, sx0 + 14, y + 8, Draw.alpha(HEAT1, 0x40));
                    Draw.frame(sx0, y, sx0 + 14, y + 8, 1, HEAT1);
                    Draw.triangle(sx0 + 5, y + 2, sx0 + 5, y + 6, sx0 + 9, y + 4, HEAT1);
                    break;
                case 3:
                    Draw.rect(sx0, y, sx0 + 14, y + 8, ENGINE);
                    break;
                case 4:
                    Draw.rect(sx0, y, sx0 + 14, y + 8, Draw.alpha(0xFF3F76E4, 0x40));
                    Draw.frame(sx0, y, sx0 + 14, y + 8, 1, 0xFF3F76E4);
                    break;
                case 5:
                    Draw.rect(sx0, y + 3, sx0 + 14, y + 5, 0xFFE8D44D);
                    Draw.rect(sx0 + 3, y + 3, sx0 + 5, y + 5, 0xFFFFFFFF);
                    break;
                case 6:
                    Draw.rect(sx0, y + 3, sx0 + 4, y + 5, 0xFF9AA0A6);
                    Draw.rect(sx0 + 7, y + 3, sx0 + 11, y + 5, 0xFF9AA0A6);
                    break;
                case 7:
                    Draw.rect(sx0, y + 3, sx0 + 14, y + 5, EMPTY);
                    break;
                case 8:
                    Draw.circle(sx0 + 7, y + 4, 4, RED);
                    break;
                default:
                    Draw.rect(sx0 + 5, y + 2, sx0 + 9, y + 6, SOFT);
                    break;
            }
            fontRenderer.drawString(trim(names[i], w - 26), sx0 + 18, y, INK);
        }
    }

    /** North arrow in the map's corner, turning with the map. */
    private void drawCompass() {
        // A small dial in the map's top-left corner: the arrow and the N always point north.
        float cxs = mapLeft + 14;
        float cys = mapTop + 14;
        float[] d = turnView(0, -1);
        Draw.circle(cxs, cys, 11, Draw.alpha(CARD, 0xE0));
        float bx = cxs - d[0] * 7;
        float by = cys - d[1] * 7;
        Draw.triangle(cxs + d[0], cys + d[1], bx - d[1] * 3.5F, by + d[0] * 3.5F, bx + d[1] * 3.5F, by - d[0] * 3.5F, RED_TEXT);
        Draw.centred(fontRenderer, "N", cxs + d[0] * 6.5F, cys + d[1] * 6.5F, INK, 0.7F);
    }

    // ---- machine list (Add ▾), folded by group

    private void drawPalette(int mouseX, int mouseY) {
        int y0 = mapTop;
        Draw.rect(0, y0, paletteW, height, CARD);
        Draw.rect(paletteW - 1, y0, paletteW, height, RULE);
        scissor(0, y0, paletteW, height - y0);
        Catalog cat = Catalog.get();
        int y = y0 + 3 - paletteScroll;
        for (String group : cat.groups) {
            boolean open = group.equals(paletteGroup);
            boolean hover = mouseX < paletteW && mouseY >= y && mouseY < y + 12 && mouseY >= y0;
            Draw.rect(2, y, paletteW - 3, y + 12, hover ? RULE : open ? 0xFF26282C : CARD);
            fontRenderer.drawString((open ? "▾ " : "▸ ") + trim(group, paletteW - 22), 5, y + 2, open ? INK : SOFT);
            y += 13;
            if (open) {
                for (Machine m : cat.machines.values()) {
                    if (!m.group.equals(group) || m.isJunction()) {
                        continue;
                    }
                    boolean sel = m.id.equals(placing) || m.id.equals(paletteDrag) && paletteDragging;
                    boolean mh = mouseX < paletteW && mouseY >= y - 1 && mouseY < y + 10 && mouseY >= y0;
                    if (sel || mh) {
                        Draw.rect(2, y - 1, paletteW - 3, y + 9, sel ? Draw.alpha(GROW, 0xB0) : RULE);
                    }
                    Draw.rect(7, y + 2, 11, y + 6, groupColour(m));
                    fontRenderer.drawString(trim(m.name, paletteW - 20), 14, y, INK);
                    y += 10;
                }
                y += 3;
            }
        }
        paletteMax = Math.max(0, y + paletteScroll - height + 6);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** The machine id under the mouse in the list, "group:NAME" for a group heading, or null. */
    @Nullable
    private String paletteAt(int mx, int my) {
        if (mapLeft == 0 || mx >= paletteW || my < mapTop) {
            return null;
        }
        Catalog cat = Catalog.get();
        int y = mapTop + 3 - paletteScroll;
        for (String group : cat.groups) {
            if (my >= y && my < y + 12) {
                return "group:" + group;
            }
            y += 13;
            if (group.equals(paletteGroup)) {
                for (Machine m : cat.machines.values()) {
                    if (!m.group.equals(group) || m.isJunction()) {
                        continue;
                    }
                    if (my >= y - 1 && my < y + 9) {
                        return m.id;
                    }
                    y += 10;
                }
                y += 3;
            }
        }
        return null;
    }

    /** Full name and note of the machine under the mouse in the list. */
    private void drawPaletteTip(int mouseX, int mouseY) {
        String id = paletteAt(mouseX, mouseY);
        if (id == null || id.startsWith("group:")) {
            return;
        }
        Machine m = Catalog.get().machine(id);
        if (m == null) {
            return;
        }
        int w = Math.min(170, width - paletteW - 12);
        List<String> lines = new ArrayList<>(fontRenderer.listFormattedStringToWidth(m.name, w));
        int nameLines = lines.size();
        if (!m.note.isEmpty()) {
            lines.addAll(fontRenderer.listFormattedStringToWidth(m.note, w));
        }
        if (lines.size() > 8) {
            lines = lines.subList(0, 8);
        }
        int tw = 0;
        for (String l : lines) {
            tw = Math.max(tw, fontRenderer.getStringWidth(l));
        }
        int h = lines.size() * 10 + 6;
        int x = paletteW + 4;
        int y = Math.min(mouseY - 4, height - h - 2);
        Draw.rect(x, y, x + tw + 10, y + h, CARD);
        Draw.frame(x, y, x + tw + 10, y + h, 1, INK);
        for (int i = 0; i < lines.size(); i++) {
            fontRenderer.drawString(lines.get(i), x + 5, y + 4 + i * 10, i < nameLines ? INK : SOFT);
        }
    }

    private void drawPaletteGhost(int mouseX, int mouseY) {
        if (!paletteDragging || paletteDrag == null || inMap(mouseX, mouseY)) {
            return;
        }
        Machine m = Catalog.get().machine(paletteDrag);
        if (m == null) {
            return;
        }
        int w = fontRenderer.getStringWidth(m.name) + 10;
        Draw.rect(mouseX - w / 2.0F, mouseY - 18, mouseX + w / 2.0F, mouseY - 5, CARD);
        Draw.dashedFrame(mouseX - w / 2.0F, mouseY - 18, mouseX + w / 2.0F, mouseY - 5, 1, 3, GROW);
        Draw.centred(fontRenderer, m.name, mouseX, mouseY - 11, INK, 1);
    }

    private static int groupColour(Machine m) {
        switch (m.group) {
            case "Engines":
                return ENGINE;
            case "Factory":
                return 0xFF24B0C4;
            case "Builders":
                return GROW;
            case "Silicon":
                return 0xFFFF5FA2;
            case "Transport":
                return 0xFFE2B800;
            case "Sources and storage":
                return 0xFF2D63D1;
            default:
                return SOFT;
        }
    }

    // ---- details panel: only while a machine or pipe is picked

    private void drawSide(int mouseX, int mouseY) {
        if (!sideOpen()) {
            return;
        }
        Solver.NodeResult n = selNode >= 0 ? solved.nodes.get(selNode) : null;
        Solver.LinkResult l = selLink >= 0 ? solved.links.get(selLink) : null;
        if (n == null && l == null) {
            return;
        }
        int x0 = width - sideW;
        int y0 = mapTop;
        Draw.rect(x0, y0, width, height, Draw.alpha(BG, 0xF4));
        Draw.rect(x0, y0, x0 + 1, height, RULE);
        int first = chips.size();
        scissor(x0, y0, sideW, height - y0);
        int x = x0 + 6;
        int w = sideW - 12;
        int y = y0 + 4 - sideScroll;
        fontRenderer.drawString(flowTab || !editable ? "Details" : "Details and settings", x, y + 2, SOFT);
        chip(width - 17, y, 13, 11, "×", false, () -> {
            commitLabel();
            selNode = -1;
            selLink = -1;
            renaming = false;
        }, null);
        y += 15;
        if (n != null) {
            y = nodeCard(n, x, y, w, editable && !flowTab);
        } else {
            y = linkCard(l, x, y, w, editable && !flowTab);
        }
        sideMax = Math.max(0, y + sideScroll - height + 8);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        // Buttons scrolled out of the panel must not be clickable.
        for (int i = chips.size() - 1; i >= first; i--) {
            Chip c = chips.get(i);
            if (c.y < y0 || c.y + c.h > height) {
                chips.remove(i);
            }
        }
    }

    private int heading(String s, int x, int y, int w) {
        Draw.text(fontRenderer, trim(s, (int) (w / 1.15F)), x, y, INK, 1.15F);
        return y + 13;
    }

    private void focus(Bn b) {
        selNode = b.node;
        selLink = b.link;
        float[] p = null;
        if (b.node >= 0) {
            Plan.Node node = plan.node(b.node);
            if (node != null) {
                p = centre(node);
            }
        } else {
            Plan.Link link = plan.link(b.link);
            if (link != null) {
                float[] r = route(link);
                p = FlowLayout.labelPoint(r);
            }
        }
        if (p != null && !flowTab) {
            float[] v = turnView(p[0], p[1]);
            panX = (mapRight - mapLeft - (sideOpen() ? sideW : 0)) / 2.0F - v[0] * cell();
            panY = (mapBottom - mapTop) / 2.0F - v[1] * cell();
        }
    }

    private int nodeCard(Solver.NodeResult n, int x, int y, int w, boolean edit) {
        Machine m = n.machine;
        y = heading(Solver.label(n), x, y, w);
        if (m == null) {
            return wrap("This machine isn't known any more.", x, y, w, ORANGE);
        }
        if (!n.node.label.isEmpty()) {
            y = wrap(m.name, x, y, w, SOFT);
        }
        if (renaming && edit) {
            placeLabelField(x, y + 1, w);
            labelField.drawTextBox();
            y += 15;
        }
        Mode md = n.mode;
        if (edit && m.modes.size() > 1) {
            chip(x, y, 14, 12, "◀", false, () -> cycleMode(n.node, -1), null);
            chip(x + w - 14, y, 14, 12, "▶", false, () -> cycleMode(n.node, 1), null);
            int yy = y;
            y = wrap(md == null ? "" : md.name, x + 17, y + 2, w - 34, INK);
            y = Math.max(y, yy + 14) + 1;
        } else if (md != null && !m.isJunction()) {
            y = wrap(md.name, x, y, w, INK) + 1;
        }
        if (md != null && md.param != null) {
            double shown = Double.isNaN(n.node.param) ? md.param.def : n.node.param;
            String v = md.param.label + ": " + Solver.fmt(shown);
            if (edit) {
                chip(x, y, 14, 12, "−", false, () -> setParam(n.node, md.param.step(shown, isShiftKeyDown() ? -10 : -1)), null);
                chip(x + w - 14, y, 14, 12, "+", false, () -> setParam(n.node, md.param.step(shown, isShiftKeyDown() ? 10 : 1)), null);
                Draw.centred(fontRenderer, trim(v, w - 32), x + w / 2.0F, y + 6, INK, 1);
            } else {
                fontRenderer.drawString(trim(v, w), x, y + 2, INK);
            }
            y += 15;
        }
        if (edit && m.resizable) {
            int[] s = Plan.size(n.node);
            chip(x, y, 14, 12, "◀", false, () -> resize(n.node, -1), null);
            chip(x + w - 14, y, 14, 12, "▶", false, () -> resize(n.node, 1), null);
            Draw.centred(fontRenderer, "Size " + s[0] + " × " + s[1], x + w / 2.0F, y + 6, INK, 1);
            y += 15;
        }
        if (edit) {
            int third = (w - 4) / 3;
            chip(x, y, third, 12, n.node.on ? "On" : "Off", n.node.on, () -> {
                snapshot();
                n.node.on = !n.node.on;
                changed();
            }, null);
            chip(x + third + 2, y, third, 12, "Turn", false, this::turn, null);
            chip(x + 2 * third + 4, y, w - 2 * third - 4, 12, "Delete", false, () -> {
                snapshot();
                plan.removeNode(n.node.id);
                selNode = -1;
                changed();
            }, null);
            y += 14;
            if (!m.isJunction()) {
                int half = (w - 2) / 2;
                chip(x, y, half, 12, renaming ? "Save name" : "Name it", renaming, () -> {
                    if (renaming) {
                        commitLabel();
                    } else {
                        renaming = true;
                        labelField.setText(n.node.label);
                        labelField.setFocused(true);
                    }
                }, null);
                chip(x + half + 2, y, w - half - 2, 12, "Pipe from it", false, () -> {
                    tool = Tool.PIPE;
                    placing = null;
                    stroke.clear();
                    strokeFrom = n.node.id;
                    strokeFromLink = -1;
                    strokeStart = new int[]{n.node.x, n.node.y};
                    awaitingEnd = true;
                }, null);
                y += 16;
            }
        }
        String thr = solved.throughput(n);
        if (!n.node.on) {
            y = wrap("Switched off.", x, y, w, SOFT) + 2;
        } else if (thr != null && !thr.isEmpty()) {
            y = wrap("Running " + thr + ".", x, y, w, n.bottleneck ? RED_TEXT : INK) + 2;
        }
        if (n.bottleneck) {
            y = wrap("Flat out while more waits behind it: this sets the pace.", x, y, w, RED_TEXT) + 2;
            y = wrap("Room to grow: a second one beside it, sharing its pipes, takes what waits.", x, y, w, GROW) + 2;
            if (edit) {
                chip(x, y, w, 12, "Add a second one beside it", false, () -> twin(n.node), null);
                y += 15;
            }
        } else if (n.blocked) {
            y = wrap("Could run faster, but an output backs up: give it somewhere to go.", x, y, w, ORANGE) + 2;
        }
        if (!n.problem.isEmpty()) {
            y = wrap("Problem: " + n.problem + ".", x, y, w, ORANGE) + 2;
        }
        y = amounts("Takes in (now / most)", n, n.in, x, y, w);
        y = amounts("Puts out (now / most)", n, n.out, x, y, w);
        if (!m.note.isEmpty()) {
            y = wrap(m.note, x, y + 3, w, SOFT);
        }
        return y;
    }

    private int amounts(String title, Solver.NodeResult n, Map<String, Double> map, int x, int y, int w) {
        if (map.isEmpty()) {
            return y;
        }
        y += 2;
        fontRenderer.drawString(trim(title, w), x, y, SOFT);
        y += 10;
        for (Map.Entry<String, Double> e : map.entrySet()) {
            Resource r = solved.catalog.resource(e.getKey());
            if (r == null) {
                continue;
            }
            double now = n.cycles * e.getValue();
            double most = n.rate * e.getValue();
            Draw.rect(x, y + 1, x + 5, y + 6, 0xFF000000 | r.colour);
            y = wrap(r.name + ": " + Solver.fmt(r.display(now)) + " / " + Solver.fmt(r.display(most)) + " " + r.unit, x + 8, y, w - 8, INK);
        }
        return y;
    }

    private int linkCard(Solver.LinkResult l, int x, int y, int w, boolean edit) {
        Plan.Node a = plan.node(l.link.from);
        Plan.Node b = plan.node(l.link.to);
        Solver.NodeResult ra = a == null ? null : solved.nodes.get(a.id);
        Solver.NodeResult rb = b == null ? null : solved.nodes.get(b.id);
        Resource r = solved.catalog.resource(l.link.resource);
        y = heading(l.pipe.name + (l.pipe.family.equals("fluid") || l.pipe.family.equals("item") ? " pipe" : ""), x, y, w);
        y = wrap((ra == null ? "?" : Solver.label(ra)) + " → " + (rb == null ? "?" : Solver.label(rb))
                + (l.link.cells() > 0 ? ", " + l.link.cells() + " blocks" : ""), x, y, w, SOFT) + 2;
        String rn = r == null ? l.link.resource : r.name;
        if (edit) {
            List<String> options = resourceChoices(a, b);
            if (options.size() > 1) {
                chip(x, y, 14, 12, "◀", false, () -> cycleResource(l.link, options, -1), null);
                chip(x + w - 14, y, 14, 12, "▶", false, () -> cycleResource(l.link, options, 1), null);
                Draw.centred(fontRenderer, trim(rn, w - 32), x + w / 2.0F, y + 6, INK, 1);
            } else {
                fontRenderer.drawString(trim(rn, w), x, y + 2, INK);
            }
            y += 15;
            List<PipeType> pipes = solved.catalog.pipesFor(l.link.resource);
            chip(x, y, 14, 12, "◀", false, () -> cyclePipe(l.link, pipes, -1), null);
            chip(x + w - 14, y, 14, 12, "▶", false, () -> cyclePipe(l.link, pipes, 1), null);
            Draw.centred(fontRenderer, trim(l.pipe.name, w - 32), x + w / 2.0F, y + 6, INK, 1);
            y += 15;
            chip(x, y, w, 12, "Delete pipe", false, () -> {
                snapshot();
                plan.removeLink(l.link.id);
                selLink = -1;
                changed();
            }, null);
            y += 16;
        } else {
            y = wrap(rn, x, y, w, INK) + 2;
        }
        if (r != null) {
            y = wrap("Flow: " + Solver.fmt(r.display(l.flow)) + " " + r.unit + " (" + Solver.fmt(r.perHour(l.flow)) + " " + r.hourUnit() + ")", x, y, w, INK);
            y = wrap("Can carry: " + (l.limited() ? Solver.fmt(r.display(l.cap)) + " " + r.unit : "no limit"), x, y, w, SOFT) + 2;
        }
        if (l.bottleneck && r != null) {
            y = wrap("Full while " + Solver.fmt(r.display(Math.min(l.behind, 1e6) - l.flow)) + " " + r.unit + " more waits behind it.", x, y, w, RED_TEXT) + 2;
            PipeType better = fasterPipe(l);
            if (better != null) {
                y = wrap("Room to grow: a " + better.name + " pipe carries " + Solver.fmt(r.display(better.cap)) + ".", x, y, w, GROW) + 2;
                if (edit) {
                    final PipeType use = better;
                    chip(x, y, w, 12, "Use " + better.name, false, () -> {
                        snapshot();
                        l.link.pipe = use.id;
                        changed();
                    }, null);
                    y += 15;
                }
            }
        }
        if (l.pipe.voids) {
            y = wrap("A void pipe deletes what reaches it.", x, y, w, ORANGE);
        }
        return y;
    }

    /** The slowest pipe of the same family that would carry everything waiting. */
    @Nullable
    private PipeType fasterPipe(Solver.LinkResult l) {
        PipeType best = null;
        for (PipeType p : solved.catalog.pipesFor(l.link.resource)) {
            if (p.cap <= l.cap || p.voids || p.id.equals("other") || p.id.equals("direct")) {
                continue;
            }
            if (best == null || p.cap < best.cap) {
                if (p.cap >= Math.min(l.behind, 1e6) - 1e-6 || best == null) {
                    best = p;
                }
            }
        }
        return best;
    }

    private void drawHoverCard(int mouseX, int mouseY) {
        List<String> lines = new ArrayList<>();
        List<Integer> colours = new ArrayList<>();
        if (hoverNode >= 0) {
            Solver.NodeResult n = solved.nodes.get(hoverNode);
            if (n == null) {
                return;
            }
            lines.add(Solver.label(n));
            colours.add(INK);
            if (n.mode != null && (n.machine == null || !n.machine.isJunction())) {
                lines.add(n.mode.name);
                colours.add(SOFT);
            }
            String thr = solved.throughput(n);
            if (!n.node.on) {
                lines.add("Switched off");
                colours.add(SOFT);
            } else if (thr != null && !thr.isEmpty()) {
                lines.add("Running " + thr);
                colours.add(n.bottleneck ? RED_TEXT : INK);
            }
            if (!n.problem.isEmpty()) {
                lines.add(n.problem);
                colours.add(ORANGE);
            } else if (n.bottleneck) {
                lines.add("Sets the pace");
                colours.add(RED_TEXT);
            }
        } else {
            Solver.LinkResult l = solved.links.get(hoverLink);
            if (l == null) {
                return;
            }
            Resource r = solved.catalog.resource(l.link.resource);
            lines.add(l.pipe.name + ": " + (r == null ? l.link.resource : r.name));
            colours.add(INK);
            if (r != null) {
                lines.add(Solver.fmt(r.display(l.flow)) + (l.limited() ? " of " + Solver.fmt(r.display(l.cap)) : "") + " " + r.unit);
                colours.add(l.bottleneck ? RED_TEXT : INK);
            }
            if (l.bottleneck) {
                lines.add("Full: sets the pace");
                colours.add(RED_TEXT);
            }
        }
        int w = 0;
        for (String s : lines) {
            w = Math.max(w, fontRenderer.getStringWidth(s));
        }
        w = Math.min(w, 180);
        int h = lines.size() * 10 + 6;
        int x = mouseX + 12;
        int y = mouseY + 12;
        if (x + w + 10 > width - (sideOpen() ? sideW : 0) - 2) {
            x = mouseX - w - 18;
        }
        if (x < mapLeft + 2) {
            x = mapLeft + 2;
        }
        if (y + h > height) {
            y = height - h - 2;
        }
        Draw.rect(x, y, x + w + 10, y + h, CARD);
        Draw.frame(x, y, x + w + 10, y + h, 1, INK);
        for (int i = 0; i < lines.size(); i++) {
            fontRenderer.drawString(trim(lines.get(i), w), x + 5, y + 4 + i * 10, colours.get(i));
        }
    }

    // ------------------------------------------------------------------ editing

    private void cycleMode(Plan.Node node, int dir) {
        Machine m = Catalog.get().machine(node.machine);
        if (m == null) {
            return;
        }
        snapshot();
        int i = 0;
        for (int k = 0; k < m.modes.size(); k++) {
            if (m.modes.get(k).id.equals(node.mode)) {
                i = k;
            }
        }
        node.mode = m.modes.get(Math.floorMod(i + dir, m.modes.size())).id;
        node.param = Double.NaN;
        changed();
    }

    private void setParam(Plan.Node node, double value) {
        snapshot();
        double old = node.param;
        node.param = value;
        Machine m = Catalog.get().machine(node.machine);
        // A longer heat exchanger must still fit.
        if (m != null && m.lengthFromParam && !isFree(Plan.rect(node), node.id)) {
            node.param = old;
            flash("No room to make it longer here: move it first.");
            undo.pop();
            return;
        }
        changed();
    }

    private static final int[][] SIZES = {{1, 1}, {2, 2}, {3, 3}, {4, 4}, {5, 5}, {2, 1}, {3, 1}, {3, 2}, {5, 3}};

    private void resize(Plan.Node node, int dir) {
        int[] s = Plan.size(node);
        int at = 0;
        for (int i = 0; i < SIZES.length; i++) {
            if (SIZES[i][0] == s[0] && SIZES[i][1] == s[1]) {
                at = i;
            }
        }
        snapshot();
        int ow = node.w;
        int oh = node.h;
        int[] next = SIZES[Math.floorMod(at + dir, SIZES.length)];
        node.w = next[0];
        node.h = next[1];
        node.rot = 0;
        if (!isFree(Plan.rect(node), node.id)) {
            node.w = ow;
            node.h = oh;
            undo.pop();
            flash("No room for that size here.");
            return;
        }
        changed();
    }

    private void turn() {
        if (placing != null) {
            placeRot = (placeRot + 1) & 3;
            return;
        }
        Plan.Node n = selNode >= 0 ? plan.node(selNode) : null;
        if (n == null || !editable) {
            flash("Click a machine first, then Turn.");
            return;
        }
        snapshot();
        int[] before = Plan.rect(n);
        float cxb = (before[0] + before[2]) / 2.0F;
        float cyb = (before[1] + before[3]) / 2.0F;
        n.rot = (n.rot + 1) & 3;
        int[] s = Plan.size(n);
        n.x = Math.round(cxb - s[0] / 2.0F);
        n.y = Math.round(cyb - s[1] / 2.0F);
        if (!isFree(Plan.rect(n), n.id)) {
            undo.pop();
            plan = Plan.read(plan.write());
            n = plan.node(selNode);
            if (n != null) {
                n.rot = (n.rot + 3) & 3;
                n.x = before[0];
                n.y = before[1];
            }
            flash("No room to turn it here.");
        }
        changed();
    }

    private void commitLabel() {
        if (!renaming) {
            return;
        }
        renaming = false;
        labelField.setFocused(false);
        Plan.Node n = plan.node(selNode);
        if (n != null && !labelField.getText().trim().equals(n.label)) {
            snapshot();
            n.label = labelField.getText().trim();
            changed();
        }
    }

    /** "Room to grow": a copy beside it, with the same pipes in and out. */
    private void twin(Plan.Node n) {
        if (plan.nodes.size() >= Plan.MAX_NODES) {
            flash("This plan is full.");
            return;
        }
        int[] s = Plan.size(n);
        int[][] tries = {{s[0] + 1, 0}, {0, s[1] + 1}, {-(s[0] + 1), 0}, {0, -(s[1] + 1)}, {s[0] + 1, s[1] + 1}};
        for (int[] t : tries) {
            int[] r = {n.x + t[0], n.y + t[1], n.x + t[0] + s[0], n.y + t[1] + s[1]};
            if (isFree(r, -1)) {
                snapshot();
                Plan.Node c = plan.addNode(n.machine, n.mode, r[0], r[1]);
                c.rot = n.rot;
                c.w = n.w;
                c.h = n.h;
                c.param = n.param;
                c.label = n.label.isEmpty() ? "" : n.label.length() > 20 ? n.label : n.label + " 2";
                List<Plan.Link> copy = new ArrayList<>(plan.links);
                for (Plan.Link l : copy) {
                    if (plan.links.size() >= Plan.MAX_LINKS) {
                        break;
                    }
                    if (l.to == n.id) {
                        plan.addLink(l.from, c.id, l.resource, l.pipe);
                    } else if (l.from == n.id) {
                        plan.addLink(c.id, l.to, l.resource, l.pipe);
                    }
                }
                selNode = c.id;
                changed();
                flash("Added beside it with the same pipes. Move it and redraw its pipes where you want them.");
                return;
            }
        }
        flash("No free spot right beside it.");
    }

    /** Resources a pipe from a to b could carry: what a puts out that b takes. */
    private List<String> resourceChoices(@Nullable Plan.Node a, @Nullable Plan.Node b) {
        Set<String> outs = new LinkedHashSet<>();
        Solver.NodeResult ra = a == null ? null : solved.nodes.get(a.id);
        Solver.NodeResult rb = b == null ? null : solved.nodes.get(b.id);
        if (ra != null) {
            if (ra.passthrough || ra.sink && ra.in.isEmpty()) {
                for (Solver.LinkResult in : solved.linksInto(ra.node.id)) {
                    outs.add(in.link.resource);
                }
                if (outs.isEmpty()) {
                    for (Solver.LinkResult o : solved.linksOutOf(ra.node.id)) {
                        outs.add(o.link.resource);
                    }
                }
            } else {
                outs.addAll(ra.out.keySet());
            }
        }
        List<String> both = new ArrayList<>();
        for (String o : outs) {
            boolean takes = rb == null || rb.in.containsKey(o);
            if (rb != null && (rb.passthrough || rb.sink && rb.in.isEmpty())) {
                // A junction or tank: anything, but keep a junction to the one thing it already carries.
                takes = true;
                for (Solver.LinkResult x : solved.linksInto(rb.node.id)) {
                    takes = x.link.resource.equals(o);
                    if (takes) {
                        break;
                    }
                }
                if (solved.linksInto(rb.node.id).isEmpty()) {
                    for (Solver.LinkResult x : solved.linksOutOf(rb.node.id)) {
                        takes = x.link.resource.equals(o);
                        if (takes) {
                            break;
                        }
                    }
                }
                if (solved.linksInto(rb.node.id).isEmpty() && solved.linksOutOf(rb.node.id).isEmpty()) {
                    takes = true;
                }
            }
            if (takes) {
                both.add(o);
            }
        }
        if (both.isEmpty() && ra != null && ra.out.isEmpty() && rb != null) {
            both.addAll(rb.in.keySet());
        }
        return both;
    }

    private void cycleResource(Plan.Link link, List<String> options, int dir) {
        snapshot();
        int i = Math.max(0, options.indexOf(link.resource));
        link.resource = options.get(Math.floorMod(i + dir, options.size()));
        link.pipe = pipeFor(link.resource, TIERS[tier], link.cells() == 0);
        changed();
    }

    private void cyclePipe(Plan.Link link, List<PipeType> pipes, int dir) {
        if (pipes.isEmpty()) {
            return;
        }
        snapshot();
        int i = 0;
        for (int k = 0; k < pipes.size(); k++) {
            if (pipes.get(k).id.equals(link.pipe)) {
                i = k;
            }
        }
        link.pipe = pipes.get(Math.floorMod(i + dir, pipes.size())).id;
        changed();
    }

    /** The chosen tier in this resource's pipe family (power between touching machines needs no pipe). */
    private String pipeFor(String resource, String tierId, boolean touching) {
        Catalog cat = Catalog.get();
        Resource r = cat.resource(resource);
        String kind = r == null ? "fluid" : r.kind;
        if ("laser".equals(kind)) {
            return "beam";
        }
        if (touching && ("power".equals(kind) || "rf".equals(kind))) {
            return "direct";
        }
        for (PipeType p : cat.pipesFor(resource)) {
            if (p.id.equals(tierId)) {
                return p.id;
            }
        }
        return "stone";
    }

    private void cancelStroke() {
        stroking = false;
        awaitingEnd = false;
        stroke.clear();
        strokeFrom = -1;
        strokeFromLink = -1;
    }

    /** Start a pipe on a machine, or on a pipe (where a junction will go). */
    private boolean startStroke(int mx, int my) {
        int gx = cellX(mx, my);
        int gy = cellY(mx, my);
        Plan.Node n = plan.nodeAt(gx, gy);
        cancelStroke();
        if (n != null) {
            strokeFrom = n.id;
        } else {
            Plan.Link l = plan.linkAt(gx, gy);
            if (l == null) {
                flash("Start a pipe on a machine or on another pipe.");
                return false;
            }
            strokeFromLink = l.id;
        }
        strokeStart = new int[]{gx, gy};
        stroking = true;
        return true;
    }

    private void extendStroke(int mx, int my) {
        int gx = cellX(mx, my);
        int gy = cellY(mx, my);
        int[] last = stroke.isEmpty() ? strokeStart : stroke.get(stroke.size() - 1);
        if (last[0] == gx && last[1] == gy) {
            return;
        }
        // Walk there one block at a time (along x, then y) so the pipe stays connected.
        int x = last[0];
        int y = last[1];
        int guard = 0;
        while ((x != gx || y != gy) && guard++ < 64) {
            if (x != gx) {
                x += Integer.signum(gx - x);
            } else {
                y += Integer.signum(gy - y);
            }
            stepStroke(x, y);
        }
    }

    private void stepStroke(int x, int y) {
        Plan.Node from = plan.node(strokeFrom);
        if (from != null && Plan.covers(from, x, y)) {
            stroke.clear();
            return;
        }
        if (strokeFromLink >= 0 && x == strokeStart[0] && y == strokeStart[1]) {
            stroke.clear();
            return;
        }
        // Back over the previous block: take the last one off.
        if (stroke.size() >= 2) {
            int[] prev = stroke.get(stroke.size() - 2);
            if (prev[0] == x && prev[1] == y) {
                stroke.remove(stroke.size() - 1);
                return;
            }
        }
        for (int[] s : stroke) {
            if (s[0] == x && s[1] == y) {
                return;
            }
        }
        if (stroke.size() < Plan.MAX_PATH) {
            stroke.add(new int[]{x, y});
        }
    }

    /** Let go: join the pipe to the machine or pipe under the cursor. */
    private void finishStroke(int mx, int my) {
        int gx = cellX(mx, my);
        int gy = cellY(mx, my);
        Plan.Node target = plan.nodeAt(gx, gy);
        Plan.Link targetLink = target == null ? plan.linkAt(gx, gy) : null;
        if (target != null && target.id == strokeFrom && stroke.isEmpty()) {
            // A click on the machine: wait for a click on the other end.
            stroking = false;
            awaitingEnd = true;
            return;
        }
        if (target == null && targetLink == null) {
            if (stroke.isEmpty()) {
                cancelStroke();
                return;
            }
            flash("Let go on the machine or pipe it should join.");
            cancelStroke();
            return;
        }
        if (targetLink != null && targetLink.id == strokeFromLink) {
            cancelStroke();
            return;
        }
        // Blocks inside either end's footprint are not pipe.
        List<int[]> cells = new ArrayList<>();
        for (int[] s : stroke) {
            Plan.Node on = plan.nodeAt(s[0], s[1]);
            if (on == null || (target == null || on.id != target.id) && on.id != strokeFrom) {
                if (targetLink == null || s[0] != gx || s[1] != gy) {
                    cells.add(s);
                }
            }
        }
        if (awaitingEnd && cells.isEmpty()) {
            cells = autoRoute(target, targetLink, gx, gy);
        }
        connect(target, targetLink, gx, gy, cells);
        cancelStroke();
    }

    /** An L-shaped run of blocks between the start and the clicked end, for click-click pipes. */
    private List<int[]> autoRoute(@Nullable Plan.Node target, @Nullable Plan.Link targetLink, int gx, int gy) {
        Plan.Node from = plan.node(strokeFrom);
        float[] a = from != null ? centre(from) : new float[]{strokeStart[0] + 0.5F, strokeStart[1] + 0.5F};
        float[] b = target != null ? centre(target) : new float[]{gx + 0.5F, gy + 0.5F};
        if (from != null) {
            a = anchor(from, b[0], b[1]);
        }
        if (target != null) {
            b = anchor(target, a[0], a[1]);
        }
        int x = (int) Math.floor(a[0]);
        int y = (int) Math.floor(a[1]);
        int ex = (int) Math.floor(b[0]);
        int ey = (int) Math.floor(b[1]);
        List<int[]> out = new ArrayList<>();
        int guard = 0;
        while ((x != ex || y != ey) && guard++ < Plan.MAX_PATH) {
            if (x != ex) {
                x += Integer.signum(ex - x);
            } else {
                y += Integer.signum(ey - y);
            }
            Plan.Node on = plan.nodeAt(x, y);
            boolean inEnds = on != null && (on.id == strokeFrom || target != null && on.id == target.id);
            boolean onTargetPipe = targetLink != null && x == gx && y == gy;
            if (!inEnds && !onTargetPipe) {
                out.add(new int[]{x, y});
            }
        }
        return out;
    }

    private void connect(@Nullable Plan.Node target, @Nullable Plan.Link targetLink, int gx, int gy, List<int[]> cells) {
        if (plan.links.size() >= Plan.MAX_LINKS - 2 || plan.nodes.size() >= Plan.MAX_NODES - 2) {
            flash("This plan is full.");
            return;
        }
        snapshot();
        Plan.Node from = plan.node(strokeFrom);
        if (from == null && strokeFromLink >= 0) {
            Plan.Link l = plan.link(strokeFromLink);
            if (l == null) {
                undo.pop();
                return;
            }
            from = plan.splitLink(l, strokeStart[0], strokeStart[1]);
        }
        if (target == null && targetLink != null) {
            Plan.Link tl = plan.link(targetLink.id);
            if (tl == null) {
                undo.pop();
                return;
            }
            target = plan.splitLink(tl, gx, gy);
        }
        if (from == null || target == null || from.id == target.id) {
            undo.pop();
            return;
        }
        solved = Solver.solve(plan);
        List<String> options = resourceChoices(from, target);
        if (options.isEmpty()) {
            Solver.NodeResult ra = solved.nodes.get(from.id);
            Solver.NodeResult rb = solved.nodes.get(target.id);
            flash("Nothing " + (ra == null ? "it" : Solver.label(ra)) + " puts out is used by " + (rb == null ? "that" : Solver.label(rb)) + ".");
            plan = Plan.read(undo.pop());
            changed();
            return;
        }
        String pick = options.get(0);
        for (String o : options) {
            boolean used = false;
            for (Plan.Link l : plan.links) {
                if (l.from == from.id && l.to == target.id && l.resource.equals(o)) {
                    used = true;
                }
            }
            if (!used) {
                pick = o;
                break;
            }
        }
        Plan.Link l = plan.addLink(from.id, target.id, pick, pipeFor(pick, TIERS[tier], cells.isEmpty()));
        int[] path = new int[cells.size() * 2];
        for (int i = 0; i < cells.size(); i++) {
            path[i * 2] = cells.get(i)[0];
            path[i * 2 + 1] = cells.get(i)[1];
        }
        l.path = path;
        selLink = l.id;
        selNode = -1;
        changed();
    }

    private void place(String machine, int mx, int my) {
        Machine m = Catalog.get().machine(machine);
        if (m == null) {
            return;
        }
        if (plan.nodes.size() >= Plan.MAX_NODES) {
            flash("This plan is full.");
            return;
        }
        Plan.Node g = ghostNode(machine, mx, my);
        if (!isFree(Plan.rect(g), -1)) {
            flash("That spot is taken.");
            return;
        }
        snapshot();
        Plan.Node n = plan.addNode(m.id, m.modes.get(0).id, g.x, g.y);
        n.rot = placeRot;
        Catalog.Mode md = m.modes.get(0);
        if (md.param != null) {
            n.param = md.param.def;
        }
        selNode = n.id;
        selLink = -1;
        changed();
    }

    private void erase(int mx, int my) {
        if (hoverNode >= 0) {
            snapshot();
            plan.removeNode(hoverNode);
            if (selNode == hoverNode) {
                selNode = -1;
            }
            changed();
        } else if (hoverLink >= 0) {
            snapshot();
            plan.removeLink(hoverLink);
            if (selLink == hoverLink) {
                selLink = -1;
            }
            changed();
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (openMenu != null) {
            for (int i = menuHits.size() - 1; i >= 0; i--) {
                Chip c = menuHits.get(i);
                if (c.contains(mouseX, mouseY)) {
                    if (button == 0) {
                        c.left.run();
                    }
                    return;
                }
            }
            // A click anywhere else just closes the drop-down.
            openMenu = null;
            return;
        }
        if (editable) {
            boolean wasFocused = titleField.isFocused();
            titleField.mouseClicked(mouseX, mouseY, button);
            if (wasFocused && !titleField.isFocused()) {
                plan.title = titleField.getText().trim();
            }
            if (renaming) {
                labelField.mouseClicked(mouseX, mouseY, button);
            }
            if (mouseY < BAR_H && mouseX < titleFieldW + 8) {
                return;
            }
        }
        for (int i = chips.size() - 1; i >= 0; i--) {
            Chip c = chips.get(i);
            if (c.contains(mouseX, mouseY)) {
                if (button == 1 && c.right != null) {
                    c.right.run();
                } else if (button == 0 || button == 1 && c.right == null) {
                    c.left.run();
                }
                return;
            }
        }
        String pal = editable ? paletteAt(mouseX, mouseY) : null;
        if (pal != null && pal.startsWith("group:")) {
            String g = pal.substring(6);
            paletteGroup = g.equals(paletteGroup) ? "" : g;
            return;
        }
        if (mapLeft > 0 && mouseX < paletteW && mouseY >= mapTop && pal == null) {
            return;
        }
        if (inSide(mouseX, mouseY)) {
            return;
        }
        if (pal != null && button == 0) {
            paletteDrag = pal;
            paletteDragging = false;
            pressX = mouseX;
            pressY = mouseY;
            return;
        }
        if (!inMap(mouseX, mouseY)) {
            return;
        }
        lastMX = mouseX;
        lastMY = mouseY;
        if (button == 1) {
            if (placing != null || stroking || awaitingEnd) {
                placing = null;
                cancelStroke();
                return;
            }
            panning = true;
            return;
        }
        if (button != 0) {
            return;
        }
        if (flowTab) {
            selNode = hoverNode;
            selLink = hoverLink;
            if (hoverNode < 0 && hoverLink < 0) {
                panning = true;
            }
            sideScroll = 0;
            return;
        }
        if (!editable) {
            selNode = hoverNode;
            selLink = hoverLink;
            sideScroll = 0;
            if (hoverNode < 0 && hoverLink < 0) {
                panning = true;
            }
            return;
        }
        if (placing != null) {
            place(placing, mouseX, mouseY);
            if (!isShiftKeyDown()) {
                placing = null;
            }
            return;
        }
        if (awaitingEnd) {
            finishStroke(mouseX, mouseY);
            return;
        }
        switch (tool) {
            case PIPE:
                startStroke(mouseX, mouseY);
                return;
            case ERASE:
                erase(mouseX, mouseY);
                return;
            default:
                break;
        }
        commitLabel();
        selNode = hoverNode;
        selLink = hoverLink;
        sideScroll = 0;
        if (hoverNode >= 0) {
            Plan.Node n = plan.node(hoverNode);
            if (n != null) {
                dragNode = n.id;
                dragDX = cellX(mouseX, mouseY) - n.x;
                dragDY = cellY(mouseX, mouseY) - n.y;
                dragSnapshot = false;
            }
        } else if (hoverLink < 0) {
            panning = true;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (paletteDrag != null) {
            if (!paletteDragging && Math.abs(mouseX - pressX) + Math.abs(mouseY - pressY) > 3) {
                paletteDragging = true;
                placing = null;
            }
            return;
        }
        if (stroking) {
            extendStroke(mouseX, mouseY);
            return;
        }
        if (dragNode >= 0) {
            Plan.Node n = plan.node(dragNode);
            if (n != null) {
                int nx = cellX(mouseX, mouseY) - dragDX;
                int ny = cellY(mouseX, mouseY) - dragDY;
                if (nx != n.x || ny != n.y) {
                    int[] s = Plan.size(n);
                    if (isFree(new int[]{nx, ny, nx + s[0], ny + s[1]}, n.id)) {
                        if (!dragSnapshot) {
                            snapshot();
                            dragSnapshot = true;
                        }
                        n.x = nx;
                        n.y = ny;
                    }
                }
            }
        } else if (panning) {
            if (flowTab) {
                fpanX += mouseX - lastMX;
                fpanY += mouseY - lastMY;
            } else {
                panX += mouseX - lastMX;
                panY += mouseY - lastMY;
            }
        }
        lastMX = mouseX;
        lastMY = mouseY;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (paletteDrag != null) {
            if (paletteDragging) {
                if (inMap(mouseX, mouseY) && !flowTab) {
                    place(paletteDrag, mouseX, mouseY);
                }
            } else {
                placing = paletteDrag.equals(placing) ? null : paletteDrag;
                cancelStroke();
            }
            paletteDrag = null;
            paletteDragging = false;
            return;
        }
        if (stroking) {
            finishStroke(mouseX, mouseY);
        }
        if (dragNode >= 0 && dragSnapshot) {
            changed();
        }
        dragNode = -1;
        panning = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mx = Mouse.getEventX() * width / mc.displayWidth;
        int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int dir = wheel > 0 ? 1 : -1;
        if (openMenu != null) {
            return;
        }
        if (mapLeft > 0 && mx < paletteW && my >= mapTop) {
            paletteScroll = Math.max(0, Math.min(paletteMax, paletteScroll - dir * 20));
        } else if (inSide(mx, my)) {
            sideScroll = Math.max(0, Math.min(sideMax, sideScroll - dir * 20));
        } else if (inMap(mx, my)) {
            if (flowTab && !isCtrlKeyDown() && !isShiftKeyDown()) {
                // The chart runs left to right: the wheel moves along it.
                fpanX += dir * 40;
                clampFlowPan();
            } else {
                zoomBy(dir > 0 ? 1.15F : 1 / 1.15F, mx, my);
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (editable && titleField.isFocused()) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_ESCAPE) {
                titleField.setFocused(false);
                plan.title = titleField.getText().trim();
                return;
            }
            titleField.textboxKeyTyped(typedChar, keyCode);
            return;
        }
        if (renaming && labelField.isFocused()) {
            if (keyCode == Keyboard.KEY_RETURN) {
                commitLabel();
                return;
            }
            if (keyCode == Keyboard.KEY_ESCAPE) {
                renaming = false;
                labelField.setFocused(false);
                return;
            }
            labelField.textboxKeyTyped(typedChar, keyCode);
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE && openMenu != null) {
            openMenu = null;
            return;
        }
        if (keyCode == Keyboard.KEY_V && !flowTab) {
            turnMap();
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (placing != null || stroking || awaitingEnd || tool != Tool.MOVE) {
                placing = null;
                cancelStroke();
                tool = Tool.MOVE;
                return;
            }
            mc.displayGuiScreen(null);
            return;
        }
        if (keyCode == Keyboard.KEY_TAB) {
            flowTab = !flowTab;
            cancelActions();
            return;
        }
        if (editable && !flowTab) {
            if (keyCode == Keyboard.KEY_Z && isCtrlKeyDown()) {
                undo();
                return;
            }
            if (keyCode == Keyboard.KEY_R) {
                turn();
                return;
            }
            if (keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK) {
                if (selNode >= 0) {
                    snapshot();
                    plan.removeNode(selNode);
                    selNode = -1;
                    changed();
                } else if (selLink >= 0) {
                    snapshot();
                    plan.removeLink(selLink);
                    selLink = -1;
                    changed();
                }
                return;
            }
        }
        if (keyCode == mc.gameSettings.keyBindInventory.getKeyCode()) {
            mc.displayGuiScreen(null);
        }
    }

    // ------------------------------------------------------------------ small helpers

    private void chip(float x, float y, float w, float h, String label, boolean active, Runnable left, @Nullable Runnable right) {
        Draw.rect(x, y, x + w, y + h, active ? INK : CARD);
        Draw.frame(x, y, x + w, y + h, 1, active ? INK : SOFT);
        Draw.centred(fontRenderer, trim(label, (int) w - 4), x + w / 2, y + h / 2 + 0.5F, active ? BG : INK, 1);
        chips.add(new Chip(x, y, w, h, left, right));
    }

    private int wrap(String s, int x, int y, int w, int colour) {
        for (String line : fontRenderer.listFormattedStringToWidth(s, Math.max(10, w))) {
            fontRenderer.drawString(line, x, y, colour);
            y += 10;
        }
        return y;
    }

    private String trim(String s, int w) {
        if (fontRenderer.getStringWidth(s) <= w) {
            return s;
        }
        return fontRenderer.trimStringToWidth(s, Math.max(0, w - fontRenderer.getStringWidth("…"))) + "…";
    }
}
