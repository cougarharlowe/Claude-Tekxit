package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.block.TileProjectionBench.Setting;
import tekxit.projectbench.network.PacketProjectorSettings;
import tekxit.projectbench.network.PacketWorldPlanAction;
import tekxit.projectbench.plan.WorldPlan;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveySummary;

import java.io.IOException;
import java.util.List;

/**
 * Projection Bench screen. Left: the surveys saved in this world (click one to project it).
 * Right: projector on/off, colours, size, turn, spin, layers and height. Changes go to the
 * server and every nearby player sees the same hologram. World plans are listed in gold; the
 * button under the list shows or hides the selected one in the world, at its own coordinates.
 */
public class GuiProjectionBench extends GuiScreen {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/gui/projection_bench.png");
    private static final int W = 248;
    private static final int H = 180;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 20;
    private static final int LIST_W = 110;
    private static final int ROW_H = 11;
    private static final int ROWS = 11;
    private static final int CTRL_X = 126;
    private static final int CTRL_W = 114;

    private final BlockPos pos;
    private int left;
    private int top;
    private int scroll;

    private GuiButton btnOn;
    private GuiButton btnColours;
    private GuiButton btnSpin;
    private GuiButton btnInWorld;

    public GuiProjectionBench(BlockPos pos) {
        this.pos = pos;
    }

    private TileProjectionBench tile() {
        if (mc == null || mc.world == null) {
            return null;
        }
        TileEntity te = mc.world.getTileEntity(pos);
        return te instanceof TileProjectionBench ? (TileProjectionBench) te : null;
    }

    @Override
    public void initGui() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        buttonList.clear();
        int x = left + CTRL_X;
        int y = top + 18;
        btnOn = addButton(new GuiButton(0, x, y, CTRL_W, 20, ""));
        btnColours = addButton(new GuiButton(1, x, y + 22, CTRL_W, 20, ""));
        addButton(new GuiButton(2, x, y + 44, 20, 20, "-"));
        addButton(new GuiButton(3, x + CTRL_W - 20, y + 44, 20, 20, "+"));
        addButton(new GuiButton(4, x, y + 66, 20, 20, "↺"));
        addButton(new GuiButton(5, x + CTRL_W - 20, y + 66, 20, 20, "↻"));
        btnSpin = addButton(new GuiButton(6, x, y + 88, CTRL_W, 20, ""));
        addButton(new GuiButton(7, x, y + 110, 20, 20, "-"));
        addButton(new GuiButton(8, x + CTRL_W - 20, y + 110, 20, 20, "+"));
        addButton(new GuiButton(9, x, y + 132, 20, 20, "-"));
        addButton(new GuiButton(10, x + CTRL_W - 20, y + 132, 20, 20, "+"));
        btnInWorld = addButton(new GuiButton(11, left + LIST_X, top + LIST_Y + ROWS * ROW_H + 4, LIST_W, 20, ""));
        updateLabels();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        TileProjectionBench te = tile();
        if (te == null || mc.player.getDistanceSqToCenter(pos) > 64.0D) {
            mc.displayGuiScreen(null);
            return;
        }
        updateLabels();
    }

    private void updateLabels() {
        TileProjectionBench te = tile();
        if (te == null) {
            return;
        }
        btnOn.displayString = I18n.format("projectbench.gui.projector", I18n.format(te.isOn() ? "projectbench.gui.on" : "projectbench.gui.off"));
        btnColours.displayString = I18n.format("projectbench.gui.colours", I18n.format(te.isBlockColours() ? "projectbench.gui.colours.blocks" : "projectbench.gui.colours.blue"));
        btnSpin.displayString = I18n.format("projectbench.gui.spin", I18n.format("projectbench.gui.spin." + te.getSpin()));
        WorldPlan plan = te.getSurvey().isEmpty() ? null : ClientWorldPlans.get(te.getSurvey());
        btnInWorld.enabled = plan != null;
        btnInWorld.displayString = plan == null ? I18n.format("projectbench.gui.notplan")
                : I18n.format("projectbench.gui.inworld", I18n.format(plan.shown ? "projectbench.gui.shown" : "projectbench.gui.hidden"));
    }

    private void send(Setting setting, int value) {
        ProjectBench.NETWORK.sendToServer(new PacketProjectorSettings(pos, setting, value));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        TileProjectionBench te = tile();
        if (te == null) {
            return;
        }
        boolean shift = isShiftKeyDown();
        switch (button.id) {
            case 0:
                send(Setting.ON, te.isOn() ? 0 : 1);
                break;
            case 1:
                send(Setting.COLOURS, te.isBlockColours() ? 0 : 1);
                break;
            case 2:
                send(Setting.SIZE, te.getSize() - 1);
                break;
            case 3:
                send(Setting.SIZE, te.getSize() + 1);
                break;
            case 4:
                send(Setting.YAW, te.getYaw() - (shift ? 90 : 15));
                break;
            case 5:
                send(Setting.YAW, te.getYaw() + (shift ? 90 : 15));
                break;
            case 6:
                send(Setting.SPIN, (te.getSpin() + 1) % 3);
                break;
            case 7:
            case 8:
                changeLayer(te, button.id == 8 ? 1 : -1);
                break;
            case 9:
                send(Setting.HEIGHT, te.getHeight() - 1);
                break;
            case 10:
                send(Setting.HEIGHT, te.getHeight() + 1);
                break;
            case 11: {
                WorldPlan plan = te.getSurvey().isEmpty() ? null : ClientWorldPlans.get(te.getSurvey());
                if (plan != null) {
                    ProjectBench.NETWORK.sendToServer(new PacketWorldPlanAction(pos, plan.name,
                            plan.shown ? PacketWorldPlanAction.HIDE : PacketWorldPlanAction.SHOW));
                }
                break;
            }
            default:
                break;
        }
    }

    /** Layers go All, then 1, 2, ... up to the top; past either end goes back to All. */
    private void changeLayer(TileProjectionBench te, int dir) {
        int layers = layerCount(te);
        if (layers <= 0) {
            return;
        }
        int layer = te.getLayer();
        int next;
        if (layer < 0) {
            next = dir > 0 ? 0 : layers - 1;
        } else {
            next = layer + dir;
            if (next < 0 || next >= layers) {
                next = -1;
            }
        }
        send(Setting.LAYER, next);
    }

    private int layerCount(TileProjectionBench te) {
        Survey s = te.getSurvey().isEmpty() ? null : ClientSurveyCache.get(te.getSurvey());
        if (s != null) {
            return s.sizeY;
        }
        SurveySummary sum = summary(te.getSurvey());
        return sum == null ? 0 : sum.sizeY;
    }

    private SurveySummary summary(String name) {
        for (SurveySummary s : ClientProxy.surveys) {
            if (s.name.equals(name)) {
                return s;
            }
        }
        return null;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int rx = mouseX - left - LIST_X;
        int ry = mouseY - top - LIST_Y;
        List<SurveySummary> list = ClientProxy.surveys;
        if (mouseButton == 0 && rx >= 0 && rx < LIST_W && ry >= 0 && ry < ROWS * ROW_H) {
            int i = scroll + ry / ROW_H;
            if (i < list.size()) {
                ProjectBench.NETWORK.sendToServer(new PacketProjectorSettings(pos, Setting.SURVEY, 0, list.get(i).name));
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll += wheel > 0 ? -1 : 1;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, ClientProxy.surveys.size() - ROWS)));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(left, top, 0, 0, W, H);

        TileProjectionBench te = tile();
        String current = te == null ? "" : te.getSurvey();
        fontRenderer.drawString(I18n.format("tile.projectbench.projection_bench.name"), left + 8, top + 7, 0x404040);

        List<SurveySummary> list = ClientProxy.surveys;
        if (list.isEmpty()) {
            fontRenderer.drawSplitString(I18n.format("projectbench.gui.nosurveys"), left + LIST_X + 3, top + LIST_Y + 3, LIST_W - 6, 0x9FE8FF);
        }
        for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
            SurveySummary s = list.get(scroll + row);
            int y = top + LIST_Y + row * ROW_H;
            boolean sel = s.name.equals(current);
            if (sel) {
                drawRect(left + LIST_X, y, left + LIST_X + LIST_W, y + ROW_H, 0xFF2C6E86);
            }
            int colour = sel ? 0xFFFFFF : ClientWorldPlans.get(s.name) != null ? 0xFFD27F : 0x9FE8FF;
            fontRenderer.drawString(fontRenderer.trimStringToWidth(s.name, LIST_W - 6), left + LIST_X + 3, y + 2, colour);
        }
        if (list.size() > ROWS) {
            int h = ROWS * ROW_H;
            int barH = Math.max(6, h * ROWS / list.size());
            int barY = top + LIST_Y + (h - barH) * scroll / Math.max(1, list.size() - ROWS);
            drawRect(left + LIST_X + LIST_W - 3, barY, left + LIST_X + LIST_W - 1, barY + barH, 0xFF9FE8FF);
        }

        if (te != null) {
            int cx = left + CTRL_X + CTRL_W / 2;
            int y = top + 18;
            centre(I18n.format("projectbench.gui.size", te.getSize()), cx, y + 50);
            centre(I18n.format("projectbench.gui.turn", te.getYaw()), cx, y + 72);
            int layers = layerCount(te);
            String layer = te.getLayer() < 0 ? I18n.format("projectbench.gui.all")
                    : I18n.format("projectbench.gui.layerof", te.getLayer() + 1, Math.max(layers, te.getLayer() + 1));
            centre(I18n.format("projectbench.gui.layer", layer), cx, y + 116);
            centre(I18n.format("projectbench.gui.height", te.getHeight()), cx, y + 138);
            WorldPlan plan = current.isEmpty() ? null : ClientWorldPlans.get(current);
            if (!current.isEmpty() && ClientSurveyCache.get(current) == null) {
                fontRenderer.drawString(I18n.format("projectbench.gui.loading"), left + CTRL_X, top + 7, 0x404040);
            } else if (plan != null) {
                String at = I18n.format("projectbench.gui.planat", plan.origin.getX(), plan.origin.getY(), plan.origin.getZ());
                fontRenderer.drawString(at, left + W - 8 - fontRenderer.getStringWidth(at), top + 7, 0x404040);
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void centre(String text, int cx, int y) {
        fontRenderer.drawString(text, cx - fontRenderer.getStringWidth(text) / 2, y, 0x404040);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
