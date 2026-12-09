package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.network.PacketBlueprintAction.Action;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The blueprint in your hand: where it is, its controls, and what you still need to build it. */
public class GuiBlueprint extends GuiScreen {

    private static final int W = 260;
    private static final int H = 220;
    private static final int ROW_H = 18;
    private static final int ROWS = 5;

    private List<MaterialList.Line> lines = new ArrayList<>();
    private int scroll;
    private int refresh;
    private int left;
    private int top;

    private ItemStack held() {
        return mc.player.getHeldItemMainhand();
    }

    @Override
    public void initGui() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        buttonList.clear();
        int y = top + 62;
        int bw = 40;
        addButton(new GuiButton(1, left + 8, y, bw, 20, "Turn"));
        addButton(new GuiButton(2, left + 50, y, bw, 20, "Mirror"));
        addButton(new GuiButton(3, left + 92, y, bw, 20, "Layer-"));
        addButton(new GuiButton(4, left + 134, y, bw, 20, "Layer+"));
        addButton(new GuiButton(5, left + 176, y, bw - 6, 20, "All"));
        addButton(new GuiButton(6, left + 212, y, bw, 20, "Pick up"));
        recompute();
    }

    private void recompute() {
        ItemStack stack = held();
        String name = ItemBlueprint.getSurveyName(stack);
        Survey s = name == null ? null : ClientSurveyCache.get(name);
        lines = s == null ? new ArrayList<>() : MaterialList.compute(s, ItemBlueprint.getPlacement(stack), mc.world, mc.player);
        scroll = Math.min(scroll, Math.max(0, lines.size() - ROWS));
    }

    @Override
    public void updateScreen() {
        if (!(held().getItem() instanceof ItemBlueprint)) {
            mc.displayGuiScreen(null);
            return;
        }
        boolean placed = ItemBlueprint.isPlaced(held());
        for (GuiButton b : buttonList) {
            b.enabled = placed || b.id == 3 || b.id == 4 || b.id == 5;
        }
        if (++refresh % 20 == 0 || lines.isEmpty()) {
            recompute();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 1:
                KeyHandler.send(Action.ROTATE, 0);
                break;
            case 2:
                KeyHandler.send(Action.MIRROR, 0);
                break;
            case 3:
                KeyHandler.send(Action.LAYER_DOWN, 0);
                break;
            case 4:
                KeyHandler.send(Action.LAYER_UP, 0);
                break;
            case 5:
                KeyHandler.send(Action.LAYER_ALL, 0);
                break;
            case 6:
                KeyHandler.send(Action.REMOVE, 0);
                break;
            default:
                break;
        }
        refresh = 15;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.max(0, Math.min(scroll + (wheel > 0 ? -1 : 1), Math.max(0, lines.size() - ROWS)));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF1C7896);
        drawRect(left, top, left + W, top + H, 0xF0142834);

        ItemStack stack = held();
        String name = ItemBlueprint.getSurveyName(stack);
        fontRenderer.drawString("Blueprint: " + (name == null ? "empty" : name), left + 8, top + 8, 0xFFFFFF);
        Placement p = ItemBlueprint.getPlacement(stack);
        int layer = ItemBlueprint.getLayer(stack);
        if (p == null) {
            fontRenderer.drawString("Not placed. Right-click a block to place it.", left + 8, top + 20, 0x9FE8FF);
        } else {
            fontRenderer.drawString("At " + p.anchor.getX() + ", " + p.anchor.getY() + ", " + p.anchor.getZ()
                    + ", turned " + p.rotation * 90 + (p.mirror ? ", mirrored" : ""), left + 8, top + 20, 0x9FE8FF);
            GhostRenderer.Ghost g = GhostRenderer.find(stack);
            if (g != null) {
                fontRenderer.drawString(g.toBuild + " to build", left + 8, top + 32, 0x7FB8FF);
                fontRenderer.drawString(g.wrong + " wrong", left + 78, top + 32, 0xFF6060);
                fontRenderer.drawString(g.wrongFacing + " facing wrong", left + 128, top + 32, 0xFFA040);
                fontRenderer.drawString(g.shouldBeEmpty + " in the way", left + 8, top + 43, 0xFF70D8);
                fontRenderer.drawString(g.done + " done", left + 128, top + 43, 0x70E070);
            } else {
                fontRenderer.drawString("Loading the blueprint...", left + 8, top + 32, 0x9FE8FF);
            }
        }
        fontRenderer.drawString(layer < 0 ? "All layers" : "Layer " + (layer + 1), left + 200, top + 8, 0xFFFFFF);

        int listTop = top + 90;
        fontRenderer.drawString(p == null ? "Materials for the whole build" : "Still needed", left + 8, listTop - 4, 0xFFFFFF);
        if (lines.isEmpty()) {
            fontRenderer.drawString(name != null && ClientSurveyCache.get(name) == null ? "Loading..." : "Nothing left to place.",
                    left + 8, listTop + 10, 0x9FE8FF);
        }
        RenderHelper.enableGUIStandardItemLighting();
        for (int row = 0; row < ROWS && scroll + row < lines.size(); row++) {
            MaterialList.Line line = lines.get(scroll + row);
            int y = listTop + 8 + row * ROW_H;
            if (!line.stack.isEmpty()) {
                itemRender.renderItemAndEffectIntoGUI(line.stack, left + 8, y);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        for (int row = 0; row < ROWS && scroll + row < lines.size(); row++) {
            MaterialList.Line line = lines.get(scroll + row);
            int y = listTop + 8 + row * ROW_H;
            fontRenderer.drawString(fontRenderer.trimStringToWidth(line.name, 150), left + 28, y + 4, 0xFFFFFF);
            boolean shortOf = !line.stack.isEmpty() && line.have < line.need;
            String count = line.need + (line.stack.isEmpty() ? "" : "  (have " + line.have + ")");
            fontRenderer.drawString(count, left + W - 8 - fontRenderer.getStringWidth(count), y + 4, shortOf ? 0xFF7070 : 0x70E070);
        }
        if (lines.size() > ROWS) {
            String more = (scroll + 1) + "-" + Math.min(lines.size(), scroll + ROWS) + " of " + lines.size() + " (scroll)";
            fontRenderer.drawString(more, left + 8, top + H - 22, 0x6FB8CF);
        }
        fontRenderer.drawString("Arrows move it, Page Up/Down raise it, [ ] change layer", left + 8, top + H - 11, 0x6FB8CF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
