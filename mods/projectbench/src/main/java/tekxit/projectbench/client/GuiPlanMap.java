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
import tekxit.projectbench.sim.PartsList;
import tekxit.projectbench.sim.PipeRouter;
import tekxit.projectbench.sim.Plan;
import tekxit.projectbench.sim.PlanEdit;
import tekxit.projectbench.sim.Solver;
import tekxit.projectbench.sim.Templates;
import tekxit.projectbench.sim.WhatIf;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The refinery map page, in game. A finding on top ("Distiller B sets the pace of your whole plan"),
 * the totals table, and two views: the top-down map (one square per block, north up, pipes in their
 * fluid's colour with their flow on them, bottlenecks circled in red) and the flow chart in order.
 * A side panel shows what you hover or click, the bottlenecks and your plan.
 *
 * Editable on a Planning Bench or with the Planning Document in hand: drag machines in from the list
 * on the left, copy them, drag them around with their pipes, draw pipes from one machine to another
 * (or onto a pipe, which puts in a junction), erase, turn, undo, redo. Edits save themselves.
 * Read-only in the Simulation Station.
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
    /** Worked out when the chart is first needed after a change; see flow(). */
    @Nullable
    private FlowLayout flow;
    private boolean dirty = true;
    private int holderVersion = -1;
    private final Deque<NBTTagCompound> undo = new ArrayDeque<>();
    private final Deque<NBTTagCompound> redo = new ArrayDeque<>();
    /** What could be redone before the last snapshot, for when that edit doesn't work out. */
    private final Deque<NBTTagCompound> redoBefore = new ArrayDeque<>();
    /** Edits save themselves a moment after the last one, so a crash or a full server doesn't lose them. */
    private static final long SAVE_AFTER = 1500;
    private boolean unsaved;
    /** When to save next; 0 = not until something changes. */
    private long saveAt;
    private long savedUntil;
    /** What was sent to the bench lately, to know our own edits when they come back from the server. */
    private final Deque<NBTTagCompound> sent = new ArrayDeque<>();
    private List<Bn> bottlenecks = new ArrayList<>();
    /** The last answer to "what would a second one give", and what it was asked for. */
    private Solver gainOf;
    private int gainNode = -1;
    private int gainLink = -1;
    private String gain = "";

    private boolean flowTab;
    private boolean showTotals;
    private boolean showLabels = true;
    private boolean showPalette;
    private boolean showNames = true;
    private boolean showLegend;
    private boolean showKeys;
    /** The map turned a quarter at a time (0-3), so it can match the way you face in the world. */
    private int viewRot;
    /** The open drop-down: view, plan, more, tier, bn, totals, parts; null when none. */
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
    /** The machine whose settings the one being placed gets (a copy); null for a new one. */
    @Nullable
    private Plan.Node placeLike;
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
    /** Whether the details panel was open when the machine was picked up. */
    private boolean dragPanel;
    private int dragX;
    private int dragY;
    /** Pipes as they lay before the move, so they follow from there and not from every step of it. */
    @Nullable
    private PlanEdit.Pipes dragPipes;
    private int dragStuck;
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
    private int flashColour = ORANGE;
    private long flashUntil;
    private boolean confirmClear;
    private boolean renaming;

    private GuiTextField titleField;
    private GuiTextField labelField;
    /** Finds a machine in the list, by its name or by what it can do ("lava"). */
    private GuiTextField searchField;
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
        labelField.setMaxStringLength(Plan.MAX_LABEL);
        labelField.setText(label);
        labelField.setTextColor(INK & 0xFFFFFF);
        String search = searchField == null ? "" : searchField.getText();
        searchField = new GuiTextField(2, fontRenderer, 5, BAR_H + (height >= 300 ? 18 : 13) + TOOL_H + 3, Math.max(96, Math.min(140, width / 4)) - 12, 9);
        searchField.setMaxStringLength(24);
        searchField.setEnableBackgroundDrawing(false);
        searchField.setText(search);
        searchField.setTextColor(INK & 0xFFFFFF);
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
        labelField = copyField(labelField, new GuiTextField(1, fontRenderer, x, y, w, 10), Plan.MAX_LABEL);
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

    /** The details panel shows for what's picked, but stays out of the way while a machine is being moved. */
    private boolean sideOpen() {
        return (selNode >= 0 || selLink >= 0) && !(dragNode >= 0 && (dragSnapshot || !dragPanel));
    }

    /** Where the map ends for the eye: the details panel lies over the rest. */
    private int seenRight() {
        return mapRight - (sideOpen() ? sideW : 0);
    }

    private float midX() {
        return (mapLeft + seenRight()) / 2.0F;
    }

    private float midY() {
        return (mapTop + mapBottom) / 2.0F;
    }

    /** Moves the map (or chart) over when the details panel has just covered what was picked. */
    private void reveal() {
        if (!sideOpen()) {
            return;
        }
        float right = -1;
        if (flowTab) {
            FlowLayout.Box b = flow().boxes.get(selNode);
            if (b != null) {
                right = mapLeft + fpanX + (b.x + b.w) * fzoom;
            }
        } else if (plan.node(selNode) != null) {
            right = scrRect(Plan.rect(plan.node(selNode)))[2];
        }
        float over = right - seenRight() + 10;
        if (right >= 0 && over > 0) {
            if (flowTab) {
                fpanX -= over;
            } else {
                panX -= over;
            }
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (!editable || mc.player == null) {
            return; // read-only, or the connection to the server is gone
        }
        commitLabel();
        commitTitle();
        if (unsaved && !save()) {
            mc.player.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Your last changes weren't saved: the plan is too big. Remove some machines or pipes."), false);
        }
    }

    /** Puts the plan into its document, here and on the server. False when it is too big to send. */
    private boolean save() {
        NBTTagCompound tag = plan.write();
        if (PacketPlanUpdate.pack(tag) == null) {
            return false;
        }
        unsaved = false;
        savedUntil = System.currentTimeMillis() + 2500;
        if (hand != null) {
            ItemStack stack = mc.player.getHeldItem(hand);
            if (stack.getItem() instanceof ItemPlanningDocument) {
                ItemPlanningDocument.setPlan(stack, tag);
            }
            ProjectBench.NETWORK.sendToServer(PacketPlanUpdate.forHand(hand, tag));
        } else if (holder != null) {
            sent.addLast(tag);
            while (sent.size() > 12) {
                sent.removeFirst();
            }
            ProjectBench.NETWORK.sendToServer(PacketPlanUpdate.forBench(holder, tag));
        }
        return true;
    }

    private void commitTitle() {
        String title = titleField.getText().trim();
        if (!title.equals(plan.title)) {
            snapshot();
            plan.title = title;
            changed();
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
                if (first || !editable) {
                    plan = h.getPlan();
                    titleField.setText(plan.title);
                    dirty = true;
                    if (first) {
                        fitMap = true;
                        fitFlow = true;
                    }
                } else if (!sent.contains(h.getPlan().write())) {
                    // Not one of our own edits coming back: someone else is at this bench too.
                    if (unsaved || dragNode >= 0 || stroking || awaitingEnd || renaming || titleField.isFocused()) {
                        flash("Someone else is changing this plan too: whoever changes it last wins.");
                    } else {
                        snapshot();
                        plan = h.getPlan();
                        titleField.setText(plan.title);
                        dirty = true;
                        aimSet = false;
                        tell("Someone else changed this plan. Undo brings back how it was.");
                    }
                }
            }
        } else if (hand != null && !(mc.player.getHeldItem(hand).getItem() instanceof ItemPlanningDocument)) {
            mc.displayGuiScreen(null);
            return;
        }
        titleField.updateCursorCounter();
        labelField.updateCursorCounter();
        searchField.updateCursorCounter();
        if (saveAt > 0 && System.currentTimeMillis() >= saveAt && dragNode < 0 && !stroking) {
            saveAt = 0;
            if (!save()) {
                flash("This plan is too big to save now. Remove some machines or pipes, or Undo.");
            }
        }
    }

    private void resolve() {
        if (dirty) {
            solved = Solver.solve(plan);
            flow = null;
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

    private FlowLayout flow() {
        if (flow == null) {
            flow = FlowLayout.of(plan);
        }
        return flow;
    }

    private List<Bn> findBottlenecks() {
        List<Object[]> all = new ArrayList<>();
        for (Solver.NodeResult n : solved.nodes.values()) {
            if (n.bottleneck) {
                all.add(new Object[]{n.held, n.node.id, -1, Solver.label(n) + (n.source() ? " gives all it has" : " is running flat out")});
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
        redoBefore.clear();
        redoBefore.addAll(redo);
        redo.clear();
        confirmClear = false;
    }

    /** Takes the last snapshot back, for an edit that didn't work out. */
    private NBTTagCompound dropSnapshot() {
        redo.clear();
        redo.addAll(redoBefore);
        return undo.pop();
    }

    private void undo() {
        commitTitle();
        step(undo, redo, "Nothing to undo.");
    }

    private void redo() {
        step(redo, undo, "Nothing to redo.");
    }

    private void step(Deque<NBTTagCompound> from, Deque<NBTTagCompound> to, String none) {
        if (from.isEmpty()) {
            flash(none);
            return;
        }
        cancelStroke();
        dragNode = -1;
        renaming = false;
        to.push(plan.write());
        plan = Plan.read(from.pop());
        titleField.setText(plan.title);
        changed();
        fitMap |= outOfSight();
        fitFlow = true;
    }

    /** True when no machine shows on the map any more (a whole other plan came back). */
    private boolean outOfSight() {
        for (Plan.Node n : plan.nodes) {
            float[] r = scrRect(Plan.rect(n));
            if (r[2] > mapLeft && r[0] < seenRight() && r[3] > mapTop && r[1] < mapBottom) {
                return false;
            }
        }
        return !plan.nodes.isEmpty();
    }

    private void changed() {
        dirty = true;
        aimSet = false;
        unsaved = true;
        saveAt = System.currentTimeMillis() + SAVE_AFTER;
        // The machine or pipe that a new pipe is being drawn from may have moved or gone.
        Plan.Node from = plan.node(strokeFrom);
        if (strokeFrom >= 0 && from == null || strokeFromLink >= 0 && plan.link(strokeFromLink) == null) {
            cancelStroke();
        } else if (from != null && !stroke.isEmpty()) {
            int[] s = stroke.get(0);
            if (!PipeRouter.touching(Plan.rect(from), new int[]{s[0], s[1], s[0] + 1, s[1] + 1})) {
                stroke.clear();
            }
        }
    }

    /** Something didn't work. */
    private void flash(String s) {
        flash = s;
        flashColour = ORANGE;
        flashUntil = System.currentTimeMillis() + 4000;
    }

    /** Something did. */
    private void tell(String s) {
        flash(s);
        flashColour = INK;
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
        float availW = seenRight() - mapLeft;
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

    /** Fits the chart's height at a size that reads well, from the start; a long chart then scrolls left to right. */
    private void fitFlowView() {
        float availW = seenRight() - mapLeft - 16;
        float availH = mapBottom - mapTop - 16;
        fzoom = clamp(availH / Math.max(1, flow().height), FLOW_READ_ZOOM, 1.2F);
        if (flow().width * fzoom <= availW) {
            fpanX = (seenRight() - mapLeft - flow().width * fzoom) / 2;
        } else {
            fpanX = 8;
        }
        fpanY = Math.max(8, (mapBottom - mapTop - flow().height * fzoom) / 2);
    }

    /** The whole chart at once, however small that makes it. */
    private void fitWholeFlow() {
        float availW = seenRight() - mapLeft - 16;
        float availH = mapBottom - mapTop - 16;
        fzoom = clamp(Math.min(availW / Math.max(1, flow().width), availH / Math.max(1, flow().height)), FLOW_MIN_ZOOM, 1.2F);
        fpanX = Math.max(8, (seenRight() - mapLeft - flow().width * fzoom) / 2);
        fpanY = Math.max(8, (mapBottom - mapTop - flow().height * fzoom) / 2);
    }

    /** Fit: the whole plan. On the chart a second press goes back to a size that reads well. */
    private void fit() {
        if (!flowTab) {
            fitMapView();
            return;
        }
        float was = fzoom;
        float at = fpanX;
        fitWholeFlow();
        if (Math.abs(was - fzoom) < 0.001F && Math.abs(at - fpanX) < 1) {
            fitFlowView();
        }
    }

    /** Text in the chart reads well from here up; smaller is for seeing the whole of it. */
    private static final float FLOW_READ_ZOOM = 0.6F;
    private static final float FLOW_MIN_ZOOM = 0.2F;

    private void clampFlowPan() {
        float spare = seenRight() - mapLeft - flow().width * fzoom - 8;
        fpanX = clamp(fpanX, Math.min(8, spare), Math.max(8, spare));
        float spareY = mapBottom - mapTop - flow().height * fzoom - 8;
        fpanY = clamp(fpanY, Math.min(8, spareY), Math.max(8, spareY));
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void zoomBy(float f, float atX, float atY) {
        if (flowTab) {
            float gx = (atX - mapLeft - fpanX) / fzoom;
            float gy = (atY - mapTop - fpanY) / fzoom;
            fzoom = clamp(fzoom * f, FLOW_MIN_ZOOM, 2.0F);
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
        float[] r = flow().routes.get(l.id);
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
        if (fitFlow && flowTab && width > 0) {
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
        if (showKeys) {
            drawKeys();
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
        boolean known = sideOpen() && (hoverNode >= 0 ? hoverNode == selNode : hoverLink == selLink);
        if (openMenu == null && inMap(mouseX, mouseY) && (hoverNode >= 0 || hoverLink >= 0) && !known && !stroking && !awaitingEnd
                && dragNode < 0 && !paletteDragging) {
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
            for (FlowLayout.Box b : flow().boxes.values()) {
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
            float mx = midX();
            float my = midY();
            if (editable) {
                Draw.centred(fontRenderer, "Add ▾ opens the list of machines: drag one onto the map.", mx, my - 16, SOFT, 1);
                Draw.centred(fontRenderer, "Pipe joins one machine to another.", mx, my - 6, SOFT, 1);
                Draw.centred(fontRenderer, "Plan ▾ loads a ready-made plan.", mx, my + 8, SOFT, 1);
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

    /** Names of machines too small to hold them: they go beside the machine, wherever there is room. */
    private final List<Object[]> outsideLabels = new ArrayList<>();
    /** Screen boxes already covered by a machine, a name, a marker or a number (this frame). */
    private final List<float[]> mapTaken = new ArrayList<>();

    private boolean free(float[] box) {
        if (box[0] < mapLeft || box[2] > seenRight() || box[1] < mapTop || box[3] > mapBottom) {
            return false;
        }
        return clear(box, mapTaken);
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
                FlowLayout.Box box = flow().boxes.get(n.id);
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
            List<int[]> cells = new ArrayList<>(stroke);
            boolean blocked = false;
            if (awaitingEnd && inMap(mouseX, mouseY)) {
                int[] way = aimAt(cellX(mouseX, mouseY), cellY(mouseX, mouseY));
                blocked = way == null;
                for (int k = 0; way != null && k + 1 < way.length; k += 2) {
                    cells.add(new int[]{way[k], way[k + 1]});
                }
            }
            if (from != null && !cells.isEmpty()) {
                start = anchor(from, cells.get(0)[0] + 0.5F, cells.get(0)[1] + 0.5F);
            }
            pts.add(start[0]);
            pts.add(start[1]);
            for (int[] s : cells) {
                pts.add(s[0] + 0.5F);
                pts.add(s[1] + 0.5F);
            }
            Plan.Node to = plan.nodeAt(cellX(mouseX, mouseY), cellY(mouseX, mouseY));
            if (to != null && to != from && !blocked && !cells.isEmpty()) {
                int[] last = cells.get(cells.size() - 1);
                float[] end = anchor(to, last[0] + 0.5F, last[1] + 0.5F);
                pts.add(end[0]);
                pts.add(end[1]);
            }
            float[] arr = new float[pts.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = pts.get(i);
            }
            Draw.polyline(toScreen(arr), Math.max(2, c * 0.3F), Draw.alpha(GROW, 0xCC));
            for (int[] s : cells) {
                float[] sr = scrRect(s[0], s[1], s[0] + 1, s[1] + 1);
                Draw.frame(sr[0] + 1, sr[1] + 1, sr[2] - 1, sr[3] - 1, 1, Draw.alpha(GROW, 0x80));
            }
            if (inMap(mouseX, mouseY) && (blocked || !cells.isEmpty())) {
                boolean tooLong = cells.size() > Plan.MAX_PATH;
                String count = blocked ? "no way through" : cells.size() == 1 ? "1 block"
                        : cells.size() + (tooLong ? " blocks: " + Plan.MAX_PATH + " at most" : " blocks");
                blocked |= tooLong;
                float hw = fontRenderer.getStringWidth(count) / 2.0F + 4;
                float at = clamp(mouseX, mapLeft + hw + 2, Math.max(mapLeft + hw + 2, seenRight() - hw - 2));
                float above = mouseY - 13 < mapTop + 7 ? mouseY + 16 : mouseY - 13;
                Draw.rect(at - hw, above - 7, at + hw, above + 6, CARD);
                Draw.frame(at - hw, above - 7, at + hw, above + 6, 1, blocked ? RED : GROW);
                Draw.centred(fontRenderer, count, at, above, blocked ? RED_TEXT : INK, 1);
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
        if (m != null && m.modes.get(0).param != null) {
            g.param = m.modes.get(0).param.def;
        }
        if (placeLike != null && placeLike.machine.equals(machine)) {
            g.mode = placeLike.mode;
            g.param = placeLike.param;
            g.w = placeLike.w;
            g.h = placeLike.h;
            g.on = placeLike.on;
            g.label = placeLike.label;
        }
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

    /** A flow number on the chart: its text, line and place (in chart units from the middle). */
    private static final class Pill {
        final Solver.LinkResult link;
        final String text;
        final float x;
        final float y;

        Pill(Solver.LinkResult link, String text, float x, float y) {
            this.link = link;
            this.text = text;
            this.x = x;
            this.y = y;
        }
    }

    private List<Pill> pills = new ArrayList<>();
    /** The layout and zoom the pills were placed for. */
    @Nullable
    private FlowLayout pillsFor;
    private float pillsZoom;

    private void drawFlowChart(int mouseX, int mouseY) {
        float z = fzoom;
        float lineW = Math.max(1, 3.5F * z);
        // Pointing at a machine (or picking it) lights up its own lines and dims the rest.
        Set<Integer> lit = litLinks(hoverNode >= 0 ? hoverNode : hoverLink >= 0 ? -1 : selNode);
        // Lines that are joined go together: first a dark edge, so where two cross you see which goes over.
        Map<Integer, List<Solver.LinkResult>> nets = new LinkedHashMap<>();
        for (int turn = 0; turn < 2; turn++) {
            for (Solver.LinkResult l : solved.links.values()) {
                Integer net = flow().nets.get(l.link.id);
                boolean first = l.flow <= 1e-9 || lit != null && !lit.contains(l.link.id);
                if (net != null && first == (turn == 0)) {
                    nets.computeIfAbsent(first ? -1 - net : net, k -> new ArrayList<>()).add(l);
                }
            }
        }
        for (List<Solver.LinkResult> net : nets.values()) {
            for (Solver.LinkResult l : net) {
                Draw.polyline(flowRoute(l.link), lineW + Math.max(2, 4 * z), BG);
            }
            for (Solver.LinkResult l : net) {
                float[] p = flowRoute(l.link);
                Resource r = solved.catalog.resource(l.link.resource);
                boolean power = r != null && !"fluid".equals(r.kind) && !"item".equals(r.kind);
                int col = linkColour(l);
                if (lit != null && !lit.contains(l.link.id)) {
                    col = Draw.alpha(col, 0x40);
                }
                if (l.flow <= 1e-9 || power) {
                    Draw.dashed(p, power ? lineW * 0.6F : lineW, Math.max(3, 6 * z), col);
                } else {
                    Draw.polyline(p, lineW, col);
                }
                if (l.link.id == selLink || l.link.id == hoverLink) {
                    Draw.polyline(p, Math.max(1, lineW * 0.35F), l.link.id == selLink ? GROW : INK);
                }
                FlowLayout.Box to = flow().boxes.get(l.link.to);
                if (to != null && !to.junction) {
                    arrowHead(p, col, Math.max(2.5F, 4 * z));
                }
            }
        }
        for (float[] d : flow().dots) {
            Solver.LinkResult l = solved.links.get((int) d[2]);
            if (l != null) {
                int col = linkColour(l);
                Draw.circle(mapLeft + fpanX + d[0] * z, mapTop + fpanY + d[1] * z, Math.max(1.5F, FlowLayout.JW * z / 2),
                        lit != null && !lit.contains(l.link.id) ? Draw.alpha(col, 0x40) : col);
            }
        }
        for (FlowLayout.Box b : flow().boxes.values()) {
            Solver.NodeResult n = solved.nodes.get(b.node.id);
            if (n != null) {
                drawFlowBox(b, n, lit);
            }
        }
        if (showLabels) {
            if (pillsFor != flow() || pillsZoom != z) {
                pills = placePills();
                pillsFor = flow();
                pillsZoom = z;
            }
            float ps = pillScale();
            for (Pill q : pills) {
                if (lit != null && !lit.contains(q.link.link.id)) {
                    continue;
                }
                float cx = mapLeft + fpanX + q.x * z;
                float cy = mapTop + fpanY + q.y * z;
                float hw = fontRenderer.getStringWidth(q.text) * ps / 2 + 3;
                float hh = 4.5F * ps + 1.5F;
                Draw.rect(cx - hw, cy - hh, cx + hw, cy + hh, CARD);
                Draw.frame(cx - hw, cy - hh, cx + hw, cy + hh, 1, q.link.bottleneck ? RED : linkColour(q.link));
                Draw.centred(fontRenderer, q.text, cx, cy, q.link.bottleneck ? RED_TEXT : INK, ps);
            }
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
            Draw.centred(fontRenderer, "Nothing to chart yet.", midX(), midY(), SOFT, 1);
        }
    }

    private void drawFlowBox(FlowLayout.Box b, Solver.NodeResult n, @Nullable Set<Integer> lit) {
        float z = fzoom;
        float x0 = mapLeft + fpanX + b.x * z;
        float y0 = mapTop + fpanY + b.y * z;
        float x1 = x0 + b.w * z;
        float y1 = y0 + b.h * z;
        if (x1 < mapLeft || x0 > mapRight || y1 < mapTop || y0 > mapBottom) {
            return;
        }
        if (b.junction) {
            Solver.LinkResult of = null;
            for (Solver.LinkResult l : solved.linksInto(n.node.id)) {
                of = l;
                break;
            }
            int col = of == null ? EMPTY : linkColour(of);
            Draw.circle((x0 + x1) / 2, (y0 + y1) / 2, Math.max(1.5F, b.w * z / 2),
                    of != null && lit != null && !lit.contains(of.link.id) ? Draw.alpha(col, 0x40) : col);
            return;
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
        String thr = solved.throughput(n);
        String now = !n.node.on ? "off" : !n.problem.isEmpty() ? n.problem : thr == null ? "" : thr;
        int nowCol = !n.problem.isEmpty() ? ORANGE : n.bottleneck ? RED_TEXT : INK;
        if (z < 0.5F) {
            // The whole chart at once: just the name, as big as the box lets it be.
            String name = Solver.label(n);
            float ts = clamp((x1 - x0 - 3) / Math.max(1, fontRenderer.getStringWidth(name)), 0.34F, Math.max(0.4F, 1.7F * z));
            Draw.centred(fontRenderer, trim(name, (int) ((x1 - x0 - 2) / ts)), (x0 + x1) / 2, (y0 + y1) / 2, nowCol, ts);
            return;
        }
        float ts = Math.min(z, 1.2F);
        int maxW = (int) ((x1 - x0 - 7 * ts) / ts);
        String kind = n.node.label.isEmpty() ? n.mode == null ? "" : n.mode.name : n.machine == null ? "" : n.machine.name;
        Draw.text(fontRenderer, trim(Solver.label(n), maxW), x0 + 4 * ts, y0 + 4 * ts, INK, ts);
        Draw.text(fontRenderer, trim(kind, (int) (maxW / 0.9F)), x0 + 4 * ts, y0 + 15 * ts, SOFT, ts * 0.9F);
        Draw.text(fontRenderer, trim(now, maxW), x0 + 4 * ts, y0 + 26 * ts, nowCol, ts);
    }

    /** The lines that bring a machine what it takes and carry off what it makes, through pipe joints; null for all. */
    @Nullable
    private Set<Integer> litLinks(int node) {
        if (node < 0) {
            return null;
        }
        Set<Integer> lit = new HashSet<>();
        for (int way = 0; way < 2; way++) {
            Deque<Integer> todo = new ArrayDeque<>();
            Set<Integer> seen = new HashSet<>();
            todo.add(node);
            while (!todo.isEmpty()) {
                int at = todo.poll();
                if (!seen.add(at)) {
                    continue;
                }
                for (Solver.LinkResult l : way == 0 ? solved.linksInto(at) : solved.linksOutOf(at)) {
                    lit.add(l.link.id);
                    int next = way == 0 ? l.link.from : l.link.to;
                    FlowLayout.Box b = flow().boxes.get(next);
                    if (b != null && b.junction) {
                        todo.add(next);
                    }
                }
            }
        }
        return lit;
    }

    private float pillScale() {
        return fzoom < 0.6F ? clamp(1.5F * fzoom, 0.45F, 0.6F) : Math.min(1, fzoom);
    }

    /** Flow / most it carries, where there's room for it: never on a machine, a line of another pipe or another number. */
    private List<Pill> placePills() {
        float z = fzoom;
        float ps = pillScale() / z;
        List<Pill> out = new ArrayList<>();
        List<float[]> taken = new ArrayList<>();
        for (FlowLayout.Box b : flow().boxes.values()) {
            taken.add(new float[]{b.x - 2, b.y - 2, b.x + b.w + 2, b.y + b.h + 2});
        }
        List<Solver.LinkResult> order = new ArrayList<>(solved.links.values());
        order.sort((a, b) -> Boolean.compare(b.bottleneck, a.bottleneck));
        for (Solver.LinkResult l : order) {
            float[] p = flow().routes.get(l.link.id);
            if (p == null || p.length < 4 || l.flow <= 1e-9 && !l.bottleneck) {
                continue;
            }
            Resource r = solved.catalog.resource(l.link.resource);
            String s = Solver.fmt(r == null ? l.flow : r.display(l.flow)) + (l.limited() ? " / " + Solver.fmt(r == null ? l.cap : r.display(l.cap)) : "");
            float hw = fontRenderer.getStringWidth(s) * ps / 2 + 3 / z;
            float hh = 4.5F * ps + 1.5F / z;
            // The last piece belongs to this pipe alone, then the first, then the long ones.
            List<float[]> spots = new ArrayList<>();
            for (int i = 0; i + 3 < p.length; i += 2) {
                float len = Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
                boolean level = Math.abs(p[i + 3] - p[i + 1]) < 0.01F;
                float rank = (i + 5 > p.length ? 2000 : i == 0 ? 1000 : 0) * (level && len > hw * 2 + 8 ? 1 : 0) + len;
                for (float at = 0.5F; at > 0.1F; at -= 0.25F) {
                    spots.add(new float[]{rank - (0.5F - at), p[i] + (p[i + 2] - p[i]) * at, p[i + 1] + (p[i + 3] - p[i + 1]) * at});
                    if (at < 0.5F) {
                        spots.add(new float[]{rank - (0.5F - at) - 0.1F, p[i] + (p[i + 2] - p[i]) * (1 - at), p[i + 1] + (p[i + 3] - p[i + 1]) * (1 - at)});
                    }
                }
            }
            spots.sort((a, b) -> Float.compare(b[0], a[0]));
            for (float[] spot : spots) {
                float[] box = {spot[1] - hw, spot[2] - hh, spot[1] + hw, spot[2] + hh};
                if (clear(box, taken) && clearOfLines(box, l.link)) {
                    taken.add(box);
                    out.add(new Pill(l, s, spot[1], spot[2]));
                    break;
                }
            }
        }
        return out;
    }

    private static boolean clear(float[] box, List<float[]> taken) {
        for (float[] t : taken) {
            if (box[0] < t[2] && t[0] < box[2] && box[1] < t[3] && t[1] < box[3]) {
                return false;
            }
        }
        return true;
    }

    private boolean clearOfLines(float[] box, Plan.Link own) {
        Integer net = flow().nets.get(own.id);
        for (Map.Entry<Integer, float[]> e : flow().routes.entrySet()) {
            if (e.getKey() == own.id || Objects.equals(flow().nets.get(e.getKey()), net)) {
                continue;
            }
            float[] p = e.getValue();
            for (int i = 0; i + 3 < p.length; i += 2) {
                if (Math.min(p[i], p[i + 2]) < box[2] && Math.max(p[i], p[i + 2]) > box[0]
                        && Math.min(p[i + 1], p[i + 3]) < box[3] && Math.max(p[i + 1], p[i + 3]) > box[1]) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---- bar, headline, toolbar

    private void drawBar() {
        Draw.rect(0, 0, width, BAR_H, CARD);
        Draw.rect(0, BAR_H - 1, width, BAR_H, RULE);
        int bx = width - 3;
        bx = barChip(bx, "Done", false, () -> mc.displayGuiScreen(null));
        bx = menuBarChip(bx, "Totals ▾", "totals");
        bx -= 4;
        bx = barChip(bx, "Flow chart", flowTab, () -> showTab(true));
        bx = barChip(bx, "Map", !flowTab, () -> showTab(false));
        int titleW = Math.max(40, bx - 10);
        if (editable && titleW > 140) {
            titleW -= 40;
            if (unsaved || System.currentTimeMillis() < savedUntil) {
                fontRenderer.drawString(unsaved ? "Saving" : "Saved", titleW + 12, 4, unsaved ? SOFT : GOOD);
            }
        }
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
            right.add(new Tb("−", false, () -> zoomBy(0.8F, midX(), midY()), null, null));
            right.add(new Tb("+", false, () -> zoomBy(1.25F, midX(), midY()), null, null));
        } else {
            right.add(new Tb("Turn map ↻", false, this::turnMap, null, null));
        }
        right.add(new Tb("View ▾", false, null, null, "view"));
        right.add(new Tb("Fit", false, this::fit, null, null));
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
        commitLabel();
        tool = t;
        stopPlacing();
        cancelStroke();
        confirmClear = false;
        openMenu = null;
    }

    private void cancelActions() {
        commitLabel();
        stopPlacing();
        cancelStroke();
        cancelDrag();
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
            tell(viewRot == 0 ? "North is up again." : "Map turned: the N arrow shows which way is north.");
            return;
        }
        float cxs = midX();
        float cys = midY();
        float[] mid = unturnView((cxs - mapLeft - panX) / cell(), (cys - mapTop - panY) / cell());
        viewRot = (viewRot + 1) & 3;
        float[] v = turnView(mid[0], mid[1]);
        panX = cxs - mapLeft - v[0] * cell();
        panY = cys - mapTop - v[1] * cell();
        tell(viewRot == 0 ? "North is up again." : "Map turned: the N arrow shows which way is north.");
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

    /** Shows or hides something on the map that the open menu would cover, so the menu closes. */
    private static MenuItem show(String label, boolean on, Runnable action) {
        return new MenuItem(label, on, action, INK, false);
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
                    list.add(item("Zoom in", () -> zoomBy(1.25F, midX(), midY())));
                    list.add(item("Zoom out", () -> zoomBy(0.8F, midX(), midY())));
                    list.add(item("Whole chart", this::fitWholeFlow));
                    list.add(item("Readable size, from the start", this::fitFlowView));
                } else {
                    list.add(check("Machine names", showNames, () -> showNames = !showNames));
                    list.add(check("Flow numbers on pipes", showLabels, () -> showLabels = !showLabels));
                    list.add(show("What the shapes mean", showLegend, () -> {
                        showLegend = !showLegend;
                        showKeys = false;
                    }));
                    list.add(item("Turn the map a quarter (V)", this::turnMap));
                    list.add(item("Zoom in", () -> zoomBy(1.25F, midX(), midY())));
                    list.add(item("Zoom out", () -> zoomBy(0.8F, midX(), midY())));
                    list.add(item("Fit everything in view", this::fitMapView));
                }
                list.add(show("Keys and mouse", showKeys, () -> {
                    showKeys = !showKeys;
                    showLegend = false;
                }));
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
                list.add(new MenuItem("Parts to build it", null, () -> openMenu = "parts", INK, true));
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
                        tell("Loaded. Undo goes back to your own plan.");
                    }));
                }
                list.add(new MenuItem("Undo (Ctrl+Z)", null, this::undo, undo.isEmpty() ? SOFT : INK, true));
                list.add(new MenuItem("Redo (Ctrl+Y)", null, this::redo, redo.isEmpty() ? SOFT : INK, true));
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
                        if (tool != Tool.PIPE) {
                            setTool(Tool.PIPE);
                        }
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
            drawTotalsPanel(mouseX, mouseY);
            return;
        }
        if ("parts".equals(openMenu)) {
            drawPartsPanel(mouseX, mouseY);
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

    private void drawTotalsPanel(int mouseX, int mouseY) {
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
        int maxRows = Math.max(1, (height - BAR_H - 44) / 10);
        int shown = Math.min(rows.size(), maxRows);
        int h = 30 + Math.max(1, shown) * 10 + (rows.size() > shown ? 10 : 0);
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
        panelLink("Parts to build it ▸", x, y + h - 13, w, mouseX, mouseY, "parts");
    }

    /** The last line of a panel, which opens another one in its place. */
    private void panelLink(String label, float x, float y, float w, int mouseX, int mouseY, String menu) {
        if (mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 12) {
            Draw.rect(x + 1, y, x + w - 1, y + 12, RULE);
        }
        fontRenderer.drawString(trim(label, (int) w - 10), (int) x + 6, (int) y + 2, SOFT);
        menuHits.add(new Chip(x, y, w, 12, () -> openMenu = menu, null));
    }

    /** What the plan takes to build, in blocks. */
    private void drawPartsPanel(int mouseX, int mouseY) {
        List<PartsList.Part> parts = PartsList.of(plan);
        int cw = fontRenderer.getStringWidth("Blocks");
        int nw = fontRenderer.getStringWidth("Parts to build this plan");
        for (PartsList.Part p : parts) {
            cw = Math.max(cw, fontRenderer.getStringWidth(String.valueOf(p.count)));
            nw = Math.max(nw, fontRenderer.getStringWidth(p.name + (p.note.isEmpty() ? "" : " (" + p.note + ")")));
        }
        String tip = "Pipes that go up or down take a few more.";
        int w = Math.min(Math.max(nw + cw + 34, fontRenderer.getStringWidth(tip) + 12), width - 8);
        int shown = Math.min(parts.size(), Math.max(1, (height - BAR_H - 56) / 10));
        int h = 42 + Math.max(1, shown) * 10 + (parts.size() > shown ? 10 : 0);
        float x = width - w - 4;
        float y = BAR_H + 1;
        Draw.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        Draw.rect(x, y, x + w, y + h, CARD);
        Draw.frame(x, y, x + w, y + h, 1, SOFT);
        int right = (int) x + w - 6;
        fontRenderer.drawString(trim("Parts to build this plan", w - cw - 24), (int) x + 6, (int) y + 4, INK);
        fontRenderer.drawString("Blocks", right - fontRenderer.getStringWidth("Blocks"), (int) y + 4, SOFT);
        int ry = (int) y + 16;
        if (parts.isEmpty()) {
            fontRenderer.drawString("Nothing in it yet.", (int) x + 6, ry, SOFT);
        }
        for (int i = 0; i < shown; i++) {
            PartsList.Part p = parts.get(i);
            String count = String.valueOf(p.count);
            if (p.pipe) {
                Draw.rect(x + 6, ry + 3, x + 12, ry + 5, SOFT);
            } else {
                Draw.frame(x + 6, ry + 1, x + 12, ry + 7, 1, INK);
            }
            String name = trim(p.name, w - cw - 34);
            fontRenderer.drawString(name, (int) x + 16, ry, INK);
            if (!p.note.isEmpty() && name.equals(p.name)) {
                int at = (int) x + 16 + fontRenderer.getStringWidth(name + " ");
                fontRenderer.drawString(trim("(" + p.note + ")", right - cw - 6 - at), at, ry, SOFT);
            }
            fontRenderer.drawString(count, right - fontRenderer.getStringWidth(count), ry, INK);
            ry += 10;
        }
        if (parts.size() > shown) {
            fontRenderer.drawString("+" + (parts.size() - shown) + " more", (int) x + 16, ry, SOFT);
        }
        fontRenderer.drawString(trim(tip, w - 10), (int) x + 6, (int) (y + h - 24), SOFT);
        menuHits.add(new Chip(x, y, w, h, () -> {
        }, null));
        panelLink("◂ Totals", x, y + h - 13, w, mouseX, mouseY, "totals");
    }

    // ---- hint and legend, on the map

    private void drawHint() {
        long now = System.currentTimeMillis();
        String hint = null;
        int hc = SOFT;
        if (now < flashUntil) {
            hint = flash;
            hc = flashColour;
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
            hint = "Click the map to place " + (placeLike != null && !placeLike.label.isEmpty() ? "a copy of " + placeLike.label : m == null ? placing : m.name)
                    + ". R turns it, Shift keeps placing, Esc stops.";
        } else if (awaitingEnd) {
            hint = "Now click the machine or pipe it should join. A click on a free block puts a corner there. Esc cancels.";
        } else if (tool == Tool.PIPE) {
            hint = "Click a machine or pipe, then the one it should join: it finds its way around things. Or drag to draw it block by block.";
        } else if (tool == Tool.ERASE) {
            hint = "Click a machine or a pipe to remove it. Undo brings it back.";
        } else if (now < hintUntil) {
            hint = plan.nodes.isEmpty() ? "Add ▾ opens the machine list. Plan ▾ loads a ready-made plan."
                    : "Click a machine for its numbers, drag it to move it. Scroll to zoom. View ▾ lists the keys.";
        }
        if (hint == null) {
            return;
        }
        int x0 = mapLeft + 4;
        int maxW = seenRight() - x0 - 12;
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
        Draw.rect(x0, y0, x0 + w + 8, y0 + h, CARD);
        Draw.frame(x0, y0, x0 + w + 8, y0 + h, 1, RULE);
        for (int i = 0; i < lines.size(); i++) {
            fontRenderer.drawString(lines.get(i), x0 + 4, y0 + 3 + i * 10, hc);
        }
    }

    private void drawKeys() {
        String[][] edit = {{"Drag a machine", "move it, with its pipes"}, {"Shift + arrows", "move it one block"}, {"R", "turn it"},
                {"Q or middle click", "copy it, or a pipe's type"}, {"Shift while placing", "place several"}, {"P / X", "pipe / erase tool"},
                {"Click a free block", "put a corner in a pipe"}, {"A / Ctrl+F", "machine list / search it"}, {"Delete", "remove what's picked"},
                {"Ctrl+Z / Ctrl+Y", "undo / redo"}};
        String[][] look = {{"Drag, or arrows", "look around"}, {flowTab ? "Ctrl + wheel, + −" : "Wheel, + −", "zoom"}, {"F", "fit it all in view"},
                {flowTab ? "Wheel" : "V", flowTab ? "move along the chart" : "turn the map"}, {"Tab", "map or flow chart"}, {"Esc", "one step back"}};
        List<String[]> rows = new ArrayList<>();
        if (editable && !flowTab) {
            rows.addAll(Arrays.asList(edit));
        }
        rows.addAll(Arrays.asList(look));
        int left = 0;
        int right = 0;
        for (String[] r : rows) {
            left = Math.max(left, fontRenderer.getStringWidth(r[0]));
            right = Math.max(right, fontRenderer.getStringWidth(r[1]));
        }
        int w = Math.min(left + right + 20, seenRight() - mapLeft - 8);
        int h = rows.size() * 11 + 6;
        int x0 = seenRight() - w - 4;
        int y0 = mapTop + 4;
        Draw.rect(x0, y0, x0 + w, y0 + h, Draw.alpha(CARD, 0xF0));
        Draw.frame(x0, y0, x0 + w, y0 + h, 1, RULE);
        for (int i = 0; i < rows.size(); i++) {
            fontRenderer.drawString(rows.get(i)[0], x0 + 6, y0 + 4 + i * 11, INK);
            fontRenderer.drawString(trim(rows.get(i)[1], w - left - 18), x0 + left + 14, y0 + 4 + i * 11, SOFT);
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
        int x0 = seenRight() - w - 4;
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

    /** Room for the search field on top of the list. */
    private static final int SEARCH_H = 14;

    /** A line of the list: a group's heading, or a machine (and the mode a search found it by). */
    private static final class Row {
        final String group;
        @Nullable
        final Machine machine;
        @Nullable
        final Mode mode;
        final int y;
        final int h;

        Row(String group, @Nullable Machine machine, @Nullable Mode mode, int y, int h) {
            this.group = group;
            this.machine = machine;
            this.mode = mode;
            this.y = y;
            this.h = h;
        }

        /** Found by what it can do: it's placed already set to that. */
        @Nullable
        Plan.Node like() {
            if (machine == null || mode == null) {
                return null;
            }
            Plan.Node n = new Plan.Node();
            n.machine = machine.id;
            n.mode = mode.id;
            return n;
        }
    }

    /** The list as it shows now: groups with the open one's machines, or what the search finds. */
    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        Catalog cat = Catalog.get();
        int y = mapTop + SEARCH_H + 3 - paletteScroll;
        String find = searchField.getText().trim().toLowerCase(Locale.ROOT);
        if (find.isEmpty()) {
            for (String group : cat.groups) {
                out.add(new Row(group, null, null, y, 12));
                y += 13;
                if (group.equals(paletteGroup)) {
                    for (Machine m : cat.machines.values()) {
                        if (m.group.equals(group) && !m.isJunction()) {
                            out.add(new Row(group, m, null, y - 1, 10));
                            y += 10;
                        }
                    }
                    y += 3;
                }
            }
            return out;
        }
        // Names first, then machines with a setting by that name.
        for (int pass = 0; pass < 2; pass++) {
            for (Machine m : cat.machines.values()) {
                boolean named = m.name.toLowerCase(Locale.ROOT).contains(find);
                if (m.isJunction() || named != (pass == 0)) {
                    continue;
                }
                Mode by = null;
                for (Mode md : m.modes) {
                    if (by == null && md.name.toLowerCase(Locale.ROOT).contains(find)) {
                        by = md;
                    }
                }
                if (named || by != null) {
                    out.add(new Row(m.group, m, named ? null : by, y - 1, 10));
                    y += 10;
                }
            }
        }
        return out;
    }

    private void drawPalette(int mouseX, int mouseY) {
        int y0 = mapTop;
        Draw.rect(0, y0, paletteW, height, CARD);
        Draw.rect(paletteW - 1, y0, paletteW, height, RULE);
        Draw.rect(2, y0 + 1, paletteW - 3, y0 + SEARCH_H, BG);
        if (searchField.getText().isEmpty() && !searchField.isFocused()) {
            fontRenderer.drawString(trim("Search", paletteW - 12), 5, y0 + 4, SOFT);
        }
        searchField.drawTextBox();
        int top = y0 + SEARCH_H + 1;
        scissor(0, top, paletteW, height - top);
        List<Row> rows = rows();
        int end = top;
        for (Row row : rows) {
            boolean hover = mouseX < paletteW && mouseY >= row.y && mouseY < row.y + row.h && mouseY >= top;
            if (row.machine == null) {
                boolean open = row.group.equals(paletteGroup);
                Draw.rect(2, row.y, paletteW - 3, row.y + 12, hover ? RULE : open ? 0xFF26282C : CARD);
                fontRenderer.drawString((open ? "▾ " : "▸ ") + trim(row.group, paletteW - 22), 5, row.y + 2, open ? INK : SOFT);
            } else {
                Machine m = row.machine;
                boolean sel = m.id.equals(placing) || m.id.equals(paletteDrag) && paletteDragging;
                if (sel || hover) {
                    Draw.rect(2, row.y, paletteW - 3, row.y + 10, sel ? Draw.alpha(GROW, 0xB0) : RULE);
                }
                Draw.rect(7, row.y + 3, 11, row.y + 7, groupColour(m));
                fontRenderer.drawString(trim(row.mode == null ? m.name : m.shortName + ": " + row.mode.name, paletteW - 20), 14, row.y + 1, INK);
            }
            end = row.y + row.h;
        }
        if (rows.isEmpty()) {
            fontRenderer.drawString(trim("Nothing found", paletteW - 12), 5, top + 4, SOFT);
        }
        paletteMax = Math.max(0, end + paletteScroll - height + 8);
        paletteScroll = Math.min(paletteScroll, paletteMax);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** The line of the list under the mouse, or null. */
    @Nullable
    private Row rowAt(int mx, int my) {
        if (mapLeft == 0 || mx >= paletteW || my <= mapTop + SEARCH_H) {
            return null;
        }
        for (Row row : rows()) {
            if (my >= row.y && my < row.y + row.h) {
                return row;
            }
        }
        return null;
    }

    /** Full name and note of the machine under the mouse in the list. */
    private void drawPaletteTip(int mouseX, int mouseY) {
        Row row = rowAt(mouseX, mouseY);
        if (row == null || row.machine == null) {
            return;
        }
        Machine m = row.machine;
        int w = Math.min(170, width - paletteW - 12);
        List<String> lines = new ArrayList<>(fontRenderer.listFormattedStringToWidth(m.name + (row.mode == null ? "" : ": " + row.mode.name), w));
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

    /** The map or the flow chart, with what's picked in view there too. */
    private void showTab(boolean chart) {
        if (flowTab == chart) {
            return;
        }
        cancelActions();
        flowTab = chart;
        if (chart) {
            hintUntil = Math.max(hintUntil, System.currentTimeMillis() + 6000);
        }
        if (selNode < 0 && selLink < 0) {
            return;
        }
        resolve();
        layout();
        if (chart && fitFlow) {
            fitFlowView();
            fitFlow = false;
        }
        Bn picked = new Bn("", selNode, selLink, "");
        float[] p = bottleneckPoint(picked, chart);
        if (p != null && (p[0] < mapLeft + 12 || p[0] > seenRight() - 12 || p[1] < mapTop + 4 || p[1] > mapBottom - 24)) {
            focus(picked);
        }
    }

    private void focus(Bn b) {
        selNode = b.node;
        selLink = b.link;
        sideScroll = 0;
        if (flowTab) {
            float[] p = bottleneckPoint(b, true);
            if (p != null) {
                fpanX += midX() - p[0];
                fpanY += midY() - p[1];
                clampFlowPan();
            }
            return;
        }
        float[] p = null;
        Plan.Node node = plan.node(b.node);
        Plan.Link link = plan.link(b.link);
        if (node != null) {
            p = centre(node);
        } else if (link != null) {
            p = FlowLayout.labelPoint(route(link));
        }
        if (p != null) {
            float[] v = turnView(p[0], p[1]);
            panX = midX() - mapLeft - v[0] * cell();
            panY = midY() - mapTop - v[1] * cell();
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
            chip(x + 2 * third + 4, y, w - 2 * third - 4, 12, "Delete", false, () -> removeNode(n.node.id), null);
            y += 14;
            if (!m.isJunction()) {
                chip(x, y, third, 12, renaming ? "Save" : "Name", renaming, () -> {
                    if (renaming) {
                        commitLabel();
                    } else {
                        renaming = true;
                        labelField.setText(n.node.label);
                        labelField.setFocused(true);
                    }
                }, null);
                chip(x + third + 2, y, third, 12, "Copy", placeLike == n.node, () -> copy(n.node.id), null);
                chip(x + 2 * third + 4, y, w - 2 * third - 4, 12, "Pipe", false, () -> {
                    setTool(Tool.PIPE);
                    strokeFrom = n.node.id;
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
            y = wrap(n.source() ? "It gives all it has: this sets the pace." : "Flat out: this sets the pace.", x, y, w, RED_TEXT) + 2;
            y = wrap(gainOfSecond(n.node.id), x, y, w, GROW) + 2;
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
            int half = (w - 2) / 2;
            chip(x, y, half, 12, "Lay again", false, () -> layAgain(l.link), null);
            chip(x + half + 2, y, w - half - 2, 12, "Delete", false, () -> removeLink(l.link.id), null);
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
                y = wrap(gainOfPipe(l.link.id, better), x, y, w, GROW) + 2;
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

    /** What a second machine would really give, worked out once for each change of the plan. */
    private String gainOfSecond(int node) {
        if (gainOf != solved || gainNode != node || gainLink >= 0) {
            WhatIf w = WhatIf.second(solved, node);
            gain = w == null ? "" : w.text("A second one beside it");
            gainOf = solved;
            gainNode = node;
            gainLink = -1;
        }
        return gain;
    }

    private String gainOfPipe(int link, PipeType better) {
        if (gainOf != solved || gainLink != link || gainNode >= 0) {
            WhatIf w = WhatIf.pipe(solved, link, better);
            gain = w == null ? "" : w.text((better.name.matches("[AEIOU].*") ? "An " : "A ") + better.name + " pipe");
            gainOf = solved;
            gainNode = -1;
            gainLink = link;
        }
        return gain;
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
        if (x + w + 10 > seenRight() - 2) {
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
        if (m != null && m.lengthFromParam) {
            if (!isFree(Plan.rect(node), node.id)) {
                node.param = old;
                flash("No room to make it longer here: move it first.");
                dropSnapshot();
                return;
            }
            stuckPipes(PlanEdit.settle(plan, node, TIERS[tier]));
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
        int or = node.rot;
        // The next size that fits: one that doesn't is no reason to stop there.
        for (int i = 1; i < SIZES.length; i++) {
            int[] next = SIZES[Math.floorMod(at + dir * i, SIZES.length)];
            node.w = next[0];
            node.h = next[1];
            node.rot = 0;
            if (isFree(Plan.rect(node), node.id)) {
                stuckPipes(PlanEdit.settle(plan, node, TIERS[tier]));
                changed();
                return;
            }
        }
        node.w = ow;
        node.h = oh;
        node.rot = or;
        dropSnapshot();
        flash("No room for another size here.");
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
        int was = n.rot;
        // Around its middle; where that doesn't fit, around one of its corners, or else half a turn.
        for (int by = 1; by < 3; by++) {
            n.rot = (was + by) & 3;
            int[] s = Plan.size(n);
            int[][] spots = {{Math.round(cxb - s[0] / 2.0F), Math.round(cyb - s[1] / 2.0F)}, {before[0], before[1]},
                    {before[2] - s[0], before[1]}, {before[0], before[3] - s[1]}, {before[2] - s[0], before[3] - s[1]}};
            for (int[] spot : spots) {
                n.x = spot[0];
                n.y = spot[1];
                if (isFree(Plan.rect(n), n.id)) {
                    stuckPipes(PlanEdit.settle(plan, n, TIERS[tier]));
                    changed();
                    return;
                }
            }
        }
        n.rot = was;
        n.x = before[0];
        n.y = before[1];
        dropSnapshot();
        flash("No room to turn it here.");
    }

    /** Moves a machine to a free spot, its pipes along with it. False when the spot is taken. */
    private boolean moveTo(Plan.Node n, int x, int y) {
        int[] s = Plan.size(n);
        if (!isFree(new int[]{x, y, x + s[0], y + s[1]}, n.id)) {
            return false;
        }
        n.x = x;
        n.y = y;
        return true;
    }

    /** Moves the picked machine one block, the way the arrow points on the screen. */
    private void nudge(int sx, int sy) {
        Plan.Node n = plan.node(selNode);
        if (n == null) {
            return;
        }
        float[] d = unturnView(sx, sy);
        // Several steps in a row are one move: one Undo, and the pipes follow from where they lay before it.
        long now = System.currentTimeMillis();
        boolean more = nudged == n && now - nudgedAt < 1000;
        if (!more) {
            snapshot();
            nudgePipes = PlanEdit.pipes(plan);
        }
        if (moveTo(n, n.x + Math.round(d[0]), n.y + Math.round(d[1]))) {
            nudged = n;
            nudgedAt = now;
            nudgePipes.putBack(plan);
            stuckPipes(PlanEdit.settle(plan, n, TIERS[tier]));
            changed();
        } else {
            if (!more) {
                dropSnapshot();
            }
            flash("Something is in the way there.");
        }
    }

    @Nullable
    private Plan.Node nudged;
    private long nudgedAt;
    private PlanEdit.Pipes nudgePipes;

    /** Puts the machine being dragged back where it was. */
    private void cancelDrag() {
        Plan.Node n = plan.node(dragNode);
        if (n != null && dragSnapshot) {
            n.x = dragX;
            n.y = dragY;
            if (dragPipes != null) {
                dragPipes.putBack(plan);
            }
            dropSnapshot();
        }
        dragNode = -1;
        dragPipes = null;
    }

    /** A new way for a pipe from end to end, around everything. */
    private void layAgain(Plan.Link l) {
        Plan.Node a = plan.node(l.from);
        Plan.Node b = plan.node(l.to);
        if (a == null || b == null) {
            return;
        }
        int[] way = PipeRouter.route(plan, Plan.rect(a), Plan.rect(b), l.id);
        if (way == null) {
            flash("There's no way through for this pipe.");
        } else if (Arrays.equals(way, l.path)) {
            flash("It already takes the shortest tidy way.");
        } else {
            snapshot();
            l.path = way;
            if ("direct".equals(l.pipe) && way.length > 0) {
                l.pipe = pipeFor(l.resource, TIERS[tier], false);
            }
            changed();
        }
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
        int[][] ways = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (int gap = 1; gap <= 8; gap++) {
            for (int[] way : ways) {
                int x = n.x + way[0] * (s[0] + gap);
                int y = n.y + way[1] * (s[1] + gap);
                if (!isFree(new int[]{x, y, x + s[0], y + s[1]}, -1)) {
                    continue;
                }
                snapshot();
                Plan.Node c = PlanEdit.second(plan, n, x, y);
                int stuck = PlanEdit.settle(plan, c, TIERS[tier]);
                selNode = c.id;
                changed();
                tell("Added beside it, with the same pipes laid to it. Drag it where you want it: the pipes follow.");
                stuckPipes(stuck);
                return;
            }
        }
        flash("No free spot near it: make some room first.");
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
                if (!holds(rb.machine, o)) {
                    continue;
                }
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
        if (outs.isEmpty() && ra != null && rb != null && (ra.passthrough || ra.sink && ra.in.isEmpty())) {
            // A tank or chest nothing goes into yet holds whatever the machine needs.
            for (String o : rb.in.keySet()) {
                if (holds(ra.machine, o)) {
                    both.add(o);
                }
            }
        }
        return both;
    }

    /** What a tank, chest or pipe joint can hold at all: no fluids in a chest, no power in either. */
    private static boolean holds(@Nullable Machine m, String res) {
        Resource r = Catalog.get().resource(res);
        if (m == null || r == null) {
            return true;
        }
        boolean fluid = "fluid".equals(r.kind);
        boolean item = "item".equals(r.kind);
        switch (m.id) {
            case "tank":
            case "storage_tank":
            case "flood_gate":
                return fluid;
            case "chest":
            case "chute":
            case "filtered_buffer":
                return item;
            case "void":
                return fluid || item;
            case "pipe_junction":
                return !"laser".equals(r.kind);
            default:
                return true;
        }
    }

    private void cycleResource(Plan.Link link, List<String> options, int dir) {
        snapshot();
        int i = Math.max(0, options.indexOf(link.resource));
        link.resource = options.get(Math.floorMod(i + dir, options.size()));
        // The same kind of pipe, unless this one can't carry it.
        boolean fits = false;
        for (PipeType p : Catalog.get().pipesFor(link.resource)) {
            fits |= p.id.equals(link.pipe);
        }
        if (!fits) {
            link.pipe = pipeFor(link.resource, TIERS[tier], link.cells() == 0);
        }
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
        aimSet = false;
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
        while ((x != gx || y != gy) && guard++ < 2 * Plan.LIMIT) {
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
        // Back on a block it already runs over: what came after that goes again.
        for (int i = 0; i < stroke.size(); i++) {
            if (stroke.get(i)[0] == x && stroke.get(i)[1] == y) {
                stroke.subList(i + 1, stroke.size()).clear();
                return;
            }
        }
        if (stroke.size() < Plan.MAX_PATH) {
            stroke.add(new int[]{x, y});
        }
    }

    /** Let go, or click the other end: join the pipe to the machine or pipe under the cursor. */
    private void finishStroke(int mx, int my) {
        int gx = cellX(mx, my);
        int gy = cellY(mx, my);
        Plan.Node target = plan.nodeAt(gx, gy);
        Plan.Link targetLink = target == null ? plan.linkAt(gx, gy) : null;
        boolean onStart = target != null ? target.id == strokeFrom : gx == strokeStart[0] && gy == strokeStart[1];
        if (onStart) {
            // A click where it starts, not a drag: wait for a click on the other end. A second one calls it off.
            if (awaitingEnd || !stroke.isEmpty()) {
                cancelStroke();
            } else {
                stroking = false;
                awaitingEnd = true;
            }
            return;
        }
        int laid = stroke.size();
        boolean clicked = awaitingEnd;
        if (awaitingEnd) {
            int[] way = aimAt(gx, gy);
            if (way == null) {
                flash("There's no way through to there.");
                return;
            }
            if (laid + way.length / 2 > Plan.MAX_PATH) {
                flash("A pipe can be " + Plan.MAX_PATH + " blocks long at most.");
                return;
            }
            for (int k = 0; k + 1 < way.length; k += 2) {
                stroke.add(new int[]{way[k], way[k + 1]});
            }
            aimSet = false;
        } else if (laid >= Plan.MAX_PATH) {
            // Drawn past the longest a pipe can be: it stopped growing on the way here.
            flash("A pipe can be " + Plan.MAX_PATH + " blocks long at most.");
            cancelStroke();
            return;
        }
        if (target == null && targetLink == null) {
            // On a free block: it stays laid up to here, and the next click goes on from there.
            stroking = false;
            awaitingEnd = true;
            return;
        }
        // The pipe starts where it leaves the first machine and ends where it reaches the other one.
        List<int[]> cells = new ArrayList<>();
        for (int[] s : stroke) {
            Plan.Node on = plan.nodeAt(s[0], s[1]);
            if (on != null && on.id == strokeFrom) {
                cells.clear();
            } else if (target != null ? Plan.covers(target, s[0], s[1]) : s[0] == gx && s[1] == gy) {
                break;
            } else {
                cells.add(s);
            }
        }
        if (connect(target, targetLink, gx, gy, cells) || !clicked) {
            cancelStroke();
            return;
        }
        // Not to that one: the pipe waits for a click on something else.
        stroke.subList(laid, stroke.size()).clear();
        aimSet = false;
    }

    /** What a machine takes, gives or has pipes for. */
    private Set<String> handles(Plan.Node n) {
        Set<String> all = new HashSet<>();
        Solver.NodeResult r = solved.nodes.get(n.id);
        if (r != null) {
            all.addAll(r.in.keySet());
            all.addAll(r.out.keySet());
        }
        for (Plan.Link l : plan.links) {
            if (l.from == n.id || l.to == n.id) {
                all.add(l.resource);
            }
        }
        return all;
    }

    /** The pipes on a block, the last drawn first. Several can lie over each other: they run at different heights. */
    private List<Plan.Link> pipesAt(int gx, int gy) {
        List<Plan.Link> here = new ArrayList<>();
        for (int i = plan.links.size() - 1; i >= 0; i--) {
            Plan.Link l = plan.links.get(i);
            for (int k = 0; k + 1 < l.path.length; k += 2) {
                if (l.path[k] == gx && l.path[k + 1] == gy) {
                    here.add(l);
                    break;
                }
            }
        }
        return here;
    }

    /** Of the pipes on a block, one that carries any of these; else the last drawn. */
    @Nullable
    private Plan.Link pipeFor(int gx, int gy, Set<String> any) {
        List<Plan.Link> here = pipesAt(gx, gy);
        for (Plan.Link l : here) {
            if (any.contains(l.resource)) {
                return l;
            }
        }
        return here.isEmpty() ? null : here.get(0);
    }

    /** What a pipe joint carries, by name; null for a machine or a joint with nothing on it. */
    @Nullable
    private String carries(Plan.Node n) {
        Machine m = Catalog.get().machine(n.machine);
        if (m != null && m.isJunction()) {
            for (Plan.Link l : plan.links) {
                if (l.from == n.id || l.to == n.id) {
                    return resName(l.resource);
                }
            }
        }
        return null;
    }

    private String named(Plan.Node n) {
        Machine m = Catalog.get().machine(n.machine);
        return !n.label.isEmpty() ? n.label : m == null ? "That" : m.name;
    }

    /** The way a pipe would take to the block under the mouse, worked out once per block. */
    @Nullable
    private int[] aim;
    private boolean aimSet;
    private int aimX;
    private int aimY;

    /** The blocks from the pipe's end so far to a block or the machine on it; null when there's no way. */
    @Nullable
    private int[] aimAt(int gx, int gy) {
        if (aimSet && aimX == gx && aimY == gy) {
            return aim;
        }
        aimSet = true;
        aimX = gx;
        aimY = gy;
        Plan.Node from = plan.node(strokeFrom);
        int[] last = stroke.isEmpty() ? strokeStart : stroke.get(stroke.size() - 1);
        int[] a = stroke.isEmpty() && from != null ? Plan.rect(from) : new int[]{last[0], last[1], last[0] + 1, last[1] + 1};
        Plan.Node target = plan.nodeAt(gx, gy);
        int[] b = target != null ? Plan.rect(target) : new int[]{gx, gy, gx + 1, gy + 1};
        if (gx >= a[0] && gx < a[2] && gy >= a[1] && gy < a[3]) {
            aim = new int[0];
            return aim;
        }
        aim = PipeRouter.route(plan, a, b, -1);
        if (aim != null && target == null && plan.linkAt(gx, gy) == null) {
            aim = Arrays.copyOf(aim, aim.length + 2);
            aim[aim.length - 2] = gx;
            aim[aim.length - 1] = gy;
        }
        return aim;
    }

    /** Joins the two ends with a pipe over these blocks. False when they have nothing to give each other. */
    private boolean connect(@Nullable Plan.Node target, @Nullable Plan.Link targetLink, int gx, int gy, List<int[]> cells) {
        if (plan.links.size() >= Plan.MAX_LINKS - 2 || plan.nodes.size() >= Plan.MAX_NODES - 2) {
            flash("This plan is full.");
            return true;
        }
        snapshot();
        Plan.Node from = plan.node(strokeFrom);
        Set<String> wanted = from != null ? handles(from) : target != null ? handles(target) : new HashSet<>();
        if (from == null && target == null) {
            // From one pipe to another: whatever both of them carry.
            for (Plan.Link l : pipesAt(gx, gy)) {
                wanted.add(l.resource);
            }
        }
        if (from == null && strokeFromLink >= 0) {
            Plan.Link l = pipeFor(strokeStart[0], strokeStart[1], wanted);
            if (l == null) {
                dropSnapshot();
                return true;
            }
            if (target == null) {
                wanted.clear();
                wanted.add(l.resource);
            }
            from = plan.splitLink(l, strokeStart[0], strokeStart[1]);
        }
        if (target == null && targetLink != null) {
            // The first half of a pipe that was just split may be the one it goes back to.
            Plan.Link tl = pipeFor(gx, gy, wanted);
            if (tl != null) {
                target = plan.splitLink(tl, gx, gy);
            }
        }
        if (from == null || target == null || from.id == target.id) {
            plan = Plan.read(dropSnapshot());
            dirty = true;
            return true;
        }
        solved = Solver.solve(plan);
        List<String> options = resourceChoices(from, target);
        boolean turned = false;
        if (options.isEmpty()) {
            // Drawn from the machine that takes to the one that gives: the flow goes the other way.
            options = resourceChoices(target, from);
            if (!options.isEmpty()) {
                turned = true;
                Plan.Node t = from;
                from = target;
                target = t;
                Collections.reverse(cells);
            }
        }
        if (options.isEmpty()) {
            String a = carries(from);
            String b = carries(target);
            if (a != null && b != null) {
                flash("Those pipes don't go together: one carries " + a + ", the other " + b + ".");
            } else if (a != null || b != null) {
                flash("That pipe carries " + (a != null ? a : b) + ": " + named(a != null ? target : from) + " doesn't give or take that.");
            } else {
                flash("Nothing " + named(from) + " puts out is used by " + named(target) + ", or the other way round.");
            }
            plan = Plan.read(dropSnapshot());
            dirty = true;
            return false;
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
        l.path = PlanEdit.withoutLoops(path);
        boolean clear = PlanEdit.goAround(plan, l, null);
        String said = resName(pick) + ": " + (l.cells() == 0 ? "joined directly" : l.cells() == 1 ? "1 block of pipe" : l.cells() + " blocks of pipe")
                + (turned ? ", flowing to where you started." : ".");
        Machine m = Catalog.get().machine(from.machine);
        if (m != null && m.mode(from.mode).sink && m.mode(from.mode).in.isEmpty()) {
            // A tank that only fills up gives nothing off: with a pipe out of it, it passes things on.
            for (Mode md : m.modes) {
                if (md.passthrough) {
                    from.mode = md.id;
                    said = resName(pick) + " now passes through " + (from.label.isEmpty() ? m.name : from.label) + ".";
                    break;
                }
            }
        }
        if (clear) {
            tell(said);
        } else {
            flash("It runs under a machine: there's no way around it.");
        }
        // With more than one thing it could carry, open its details so you can switch.
        selLink = options.size() > 1 ? l.id : -1;
        selNode = -1;
        changed();
        return true;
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
        Plan.Node n = plan.addNode(m.id, g.mode, g.x, g.y);
        n.label = PlanEdit.nextLabel(plan, g.label);
        n.rot = g.rot;
        n.param = g.param;
        n.w = g.w;
        n.h = g.h;
        n.on = g.on;
        // Several in a row: the details panel would lie over the map in between.
        selNode = isShiftKeyDown() ? -1 : n.id;
        selLink = -1;
        // A pipe can run where the machine now stands: it goes around.
        stuckPipes(PlanEdit.settle(plan, n, TIERS[tier]));
        changed();
    }

    /** Picks a machine up as a pattern: the next click places another one with the same settings. */
    private void copy(int id) {
        Plan.Node n = plan.node(id);
        Machine m = n == null ? null : Catalog.get().machine(n.machine);
        if (m == null || m.isJunction()) {
            return;
        }
        commitLabel();
        cancelStroke();
        tool = Tool.MOVE;
        placing = n.machine;
        placeLike = n;
        placeRot = n.rot;
    }

    private void stopPlacing() {
        placing = null;
        placeLike = null;
    }

    private void stuckPipes(int stuck) {
        if (stuck > 0) {
            flash(stuck == 1 ? "One pipe finds no way around: draw it again or move something." : stuck + " pipes find no way around: draw them again or move something.");
        }
    }

    private void removeNode(int id) {
        snapshot();
        plan.removeNode(id);
        PlanEdit.healJunctions(plan);
        selNode = -1;
        renaming = false;
        changed();
    }

    private void removeLink(int id) {
        snapshot();
        plan.removeLink(id);
        PlanEdit.healJunctions(plan);
        selLink = -1;
        changed();
    }

    private void erase(int mx, int my) {
        if (hoverNode >= 0) {
            removeNode(hoverNode);
        } else if (hoverLink >= 0) {
            removeLink(hoverLink);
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
                commitTitle();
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
        if (mapLeft > 0) {
            searchField.mouseClicked(mouseX, mouseY, button);
            if (button == 1 && searchField.isFocused()) {
                searchField.setText("");
            }
        }
        if (mapLeft > 0 && mouseX < paletteW && mouseY >= mapTop) {
            Row row = rowAt(mouseX, mouseY);
            if (row != null && row.machine == null) {
                paletteGroup = row.group.equals(paletteGroup) ? "" : row.group;
            } else if (row != null && button == 0) {
                paletteDrag = row.machine.id;
                placeLike = row.like();
                paletteDragging = false;
                pressX = mouseX;
                pressY = mouseY;
            }
            return;
        }
        if (inSide(mouseX, mouseY)) {
            return;
        }
        if (!inMap(mouseX, mouseY)) {
            return;
        }
        lastMX = mouseX;
        lastMY = mouseY;
        pressX = mouseX;
        pressY = mouseY;
        if (button == 1) {
            if (dragNode >= 0) {
                cancelDrag();
                return;
            }
            if (placing != null || stroking || awaitingEnd) {
                stopPlacing();
                cancelStroke();
                return;
            }
            panning = true;
            return;
        }
        if (button == 2) {
            // Middle button: drag to look around, click to pick a copy.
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
                stopPlacing();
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
        boolean wasOpen = sideOpen();
        selNode = hoverNode;
        selLink = hoverLink;
        sideScroll = 0;
        if (hoverNode >= 0) {
            Plan.Node n = plan.node(hoverNode);
            if (n != null) {
                dragNode = n.id;
                dragDX = cellX(mouseX, mouseY) - n.x;
                dragDY = cellY(mouseX, mouseY) - n.y;
                dragX = n.x;
                dragY = n.y;
                dragSnapshot = false;
                dragPanel = wasOpen;
                dragPipes = null;
                dragStuck = 0;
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
                    if (!dragSnapshot) {
                        snapshot();
                        dragPipes = PlanEdit.pipes(plan);
                    }
                    if (moveTo(n, nx, ny)) {
                        dragSnapshot = true;
                        // From how the pipes lay at the start, so they don't pick up every detour on the way.
                        dragPipes.putBack(plan);
                        dragStuck = PlanEdit.settle(plan, n, TIERS[tier]);
                    } else if (!dragSnapshot) {
                        dropSnapshot();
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
                stopPlacing();
            } else if (paletteDrag.equals(placing)) {
                stopPlacing();
            } else {
                setTool(Tool.MOVE);
                placing = paletteDrag;
                placeRot = 0;
            }
            paletteDrag = null;
            paletteDragging = false;
            return;
        }
        if (stroking) {
            finishStroke(mouseX, mouseY);
        }
        boolean moved = dragNode >= 0 && dragSnapshot;
        boolean picked = dragNode >= 0 && !dragPanel;
        dragNode = -1;
        dragPipes = null;
        if (moved) {
            stuckPipes(dragStuck);
            changed();
        }
        if (picked || flowTab && !panning) {
            reveal();
        }
        if (state == 2 && panning && editable && !flowTab && Math.abs(mouseX - pressX) + Math.abs(mouseY - pressY) < 4) {
            pick();
        }
        panning = false;
    }

    /** Copies what's under the mouse: a machine with its settings, or a pipe's type for the Pipe tool. */
    private void pick() {
        Plan.Link l = plan.link(hoverLink);
        if (hoverNode >= 0) {
            copy(hoverNode);
        } else if (l != null) {
            for (int i = 0; i < TIERS.length; i++) {
                if (TIERS[i].equals(l.pipe)) {
                    setTool(Tool.PIPE);
                    tier = i;
                }
            }
        }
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
                commitTitle();
                return;
            }
            titleField.textboxKeyTyped(typedChar, keyCode);
            return;
        }
        if (searchField.isFocused() && mapLeft > 0) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                searchField.setText("");
                searchField.setFocused(false);
            } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                for (Row row : rows()) {
                    if (row.machine != null) {
                        setTool(Tool.MOVE);
                        placing = row.machine.id;
                        placeLike = row.like();
                        placeRot = 0;
                        break;
                    }
                }
                searchField.setFocused(false);
            } else {
                searchField.textboxKeyTyped(typedChar, keyCode);
                paletteScroll = 0;
            }
            return;
        }
        if (renaming) {
            labelField.setFocused(true);
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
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
        if (keyCode == Keyboard.KEY_ESCAPE) {
            // One step back at a time; the last one closes the screen.
            if (dragNode >= 0) {
                cancelDrag();
            } else if (stroking || awaitingEnd) {
                cancelStroke();
            } else if (placing != null || tool != Tool.MOVE) {
                stopPlacing();
                tool = Tool.MOVE;
            } else if (showKeys) {
                showKeys = false;
            } else if (sideOpen()) {
                selNode = -1;
                selLink = -1;
            } else {
                mc.displayGuiScreen(null);
            }
            return;
        }
        if (keyCode == Keyboard.KEY_TAB) {
            showTab(!flowTab);
            return;
        }
        int ax = keyCode == Keyboard.KEY_RIGHT ? 1 : keyCode == Keyboard.KEY_LEFT ? -1 : 0;
        int ay = keyCode == Keyboard.KEY_DOWN ? 1 : keyCode == Keyboard.KEY_UP ? -1 : 0;
        if (ax != 0 || ay != 0) {
            if (editable && !flowTab && isShiftKeyDown() && selNode >= 0) {
                nudge(ax, ay);
            } else if (flowTab) {
                fpanX -= ax * 40;
                fpanY -= ay * 40;
                clampFlowPan();
            } else {
                panX -= ax * 40;
                panY -= ay * 40;
            }
            return;
        }
        switch (keyCode) {
            case Keyboard.KEY_EQUALS:
            case Keyboard.KEY_ADD:
                zoomBy(1.25F, midX(), midY());
                return;
            case Keyboard.KEY_MINUS:
            case Keyboard.KEY_SUBTRACT:
                zoomBy(0.8F, midX(), midY());
                return;
            case Keyboard.KEY_F:
                if (!isCtrlKeyDown()) {
                    fit();
                    return;
                }
                break;
            case Keyboard.KEY_V:
                if (!flowTab) {
                    turnMap();
                    return;
                }
                break;
            default:
                break;
        }
        if (editable && isCtrlKeyDown() && (keyCode == Keyboard.KEY_Z || keyCode == Keyboard.KEY_Y)) {
            if (keyCode == Keyboard.KEY_Y || isShiftKeyDown()) {
                redo();
            } else {
                undo();
            }
            return;
        }
        if (editable && !flowTab) {
            if (keyCode == Keyboard.KEY_R) {
                turn();
                return;
            }
            if (keyCode == Keyboard.KEY_Q || keyCode == Keyboard.KEY_D && isCtrlKeyDown()) {
                if (hoverNode >= 0 || hoverLink >= 0 && keyCode == Keyboard.KEY_Q) {
                    pick();
                } else if (selNode >= 0) {
                    copy(selNode);
                } else {
                    flash("Point at a machine to copy it.");
                }
                return;
            }
            if (keyCode == Keyboard.KEY_P) {
                setTool(tool == Tool.PIPE ? Tool.MOVE : Tool.PIPE);
                return;
            }
            if (keyCode == Keyboard.KEY_X) {
                setTool(tool == Tool.ERASE ? Tool.MOVE : Tool.ERASE);
                return;
            }
            if (keyCode == Keyboard.KEY_A || keyCode == Keyboard.KEY_F && isCtrlKeyDown()) {
                showPalette = keyCode == Keyboard.KEY_F || !showPalette;
                searchField.setFocused(keyCode == Keyboard.KEY_F);
                paletteScroll = 0;
                return;
            }
            if (keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK) {
                if (selNode >= 0) {
                    removeNode(selNode);
                } else if (selLink >= 0) {
                    removeLink(selLink);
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
