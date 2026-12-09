package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.ModContent;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.block.TileProjectBench;
import tekxit.projectbench.network.PacketBenchPrint;
import tekxit.projectbench.survey.SurveySummary;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Left: the surveys saved in this world. Right: the chosen one's details, and printing it:
 * blank blueprint + basic circuits in, blueprint out.
 */
public class GuiProjectBench extends GuiContainer {

    private static final int LIST_X = 8;
    private static final int LIST_Y = 20;
    private static final int LIST_W = 110;
    private static final int ROW_H = 11;
    private static final int ROWS = 9;

    private final ContainerProjectBench container;
    private int scroll;
    private String selected;
    private GuiButton printButton;

    public GuiProjectBench(ContainerProjectBench container) {
        super(container);
        this.container = container;
        xSize = 248;
        ySize = 222;
        selected = container.getTile().getSelectedSurvey();
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        printButton = addButton(new GuiButton(1, guiLeft + 166, guiTop + ContainerProjectBench.MACHINE_Y - 2, 46, 20, "Print"));
    }

    private List<SurveySummary> surveys() {
        return ClientProxy.surveys;
    }

    private SurveySummary selectedSummary() {
        for (SurveySummary s : surveys()) {
            if (s.name.equals(selected)) {
                return s;
            }
        }
        return null;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        SurveySummary s = selectedSummary();
        ItemStack blank = container.getSlot(TileProjectBench.SLOT_BLANK).getStack();
        ItemStack circuits = container.getSlot(TileProjectBench.SLOT_CIRCUITS).getStack();
        ItemStack out = container.getSlot(TileProjectBench.SLOT_OUTPUT).getStack();
        printButton.enabled = s != null && blank.getItem() == ModContent.BLANK_BLUEPRINT && !blank.isEmpty()
                && circuits.getCount() >= s.circuitCost(PBConfig.blocksPerCircuit) && out.isEmpty();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1 && selected != null) {
            ProjectBench.NETWORK.sendToServer(new PacketBenchPrint(selected));
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int rx = mouseX - guiLeft - LIST_X;
        int ry = mouseY - guiTop - LIST_Y;
        if (rx >= 0 && rx < LIST_W && ry >= 0 && ry < ROWS * ROW_H) {
            int i = scroll + ry / ROW_H;
            if (i < surveys().size()) {
                selected = surveys().get(i).name;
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
            scroll = Math.max(0, Math.min(scroll, Math.max(0, surveys().size() - ROWS)));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int l = guiLeft;
        int t = guiTop;
        // Panel with a light bevel, like vanilla screens.
        drawRect(l, t, l + xSize, t + ySize, 0xFF101418);
        drawRect(l + 1, t + 1, l + xSize - 1, t + ySize - 1, 0xFFC6C6C6);
        drawRect(l + 1, t + 1, l + xSize - 2, t + 2, 0xFFFFFFFF);
        drawRect(l + 1, t + 1, l + 2, t + ySize - 2, 0xFFFFFFFF);
        // Survey list and details, drawn like the bench's glass top.
        drawRect(l + LIST_X - 1, t + LIST_Y - 1, l + LIST_X + LIST_W + 1, t + LIST_Y + ROWS * ROW_H + 1, 0xFF1C7896);
        drawRect(l + LIST_X, t + LIST_Y, l + LIST_X + LIST_W, t + LIST_Y + ROWS * ROW_H, 0xFF142834);
        drawRect(l + 123, t + LIST_Y - 1, l + 241, t + 88, 0xFF1C7896);
        drawRect(l + 124, t + LIST_Y, l + 240, t + 87, 0xFF142834);
        for (Slot slot : container.inventorySlots) {
            drawSlot(l + slot.xPos, t + slot.yPos);
        }
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        drawRect(x, y, x + 17, y + 17, 0xFFFFFFFF);
        drawRect(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString("Project Bench", 8, 7, 0x404040);
        fontRenderer.drawString("Inventory", ContainerProjectBench.PLAYER_X, ContainerProjectBench.PLAYER_Y - 11, 0x404040);

        List<SurveySummary> list = surveys();
        if (list.isEmpty()) {
            fontRenderer.drawSplitString("No surveys yet. Mark a build with the Surveyor's Tool and save it.", LIST_X + 3, LIST_Y + 3, LIST_W - 6, 0x9FE8FF);
        }
        for (int row = 0; row < ROWS && scroll + row < list.size(); row++) {
            SurveySummary s = list.get(scroll + row);
            int y = LIST_Y + row * ROW_H;
            boolean sel = s.name.equals(selected);
            if (sel) {
                drawRect(LIST_X, y, LIST_X + LIST_W, y + ROW_H, 0xFF2C6E86);
            }
            fontRenderer.drawString(fontRenderer.trimStringToWidth(s.name, LIST_W - 6), LIST_X + 3, y + 2, sel ? 0xFFFFFF : 0x9FE8FF);
        }
        if (list.size() > ROWS) {
            // Scroll bar on the list's right edge.
            int h = ROWS * ROW_H;
            int barH = Math.max(6, h * ROWS / list.size());
            int barY = LIST_Y + (h - barH) * scroll / Math.max(1, list.size() - ROWS);
            drawRect(LIST_X + LIST_W - 3, barY, LIST_X + LIST_W - 1, barY + barH, 0xFF9FE8FF);
        }

        SurveySummary s = selectedSummary();
        int x = 127;
        int y = LIST_Y + 3;
        if (s == null) {
            fontRenderer.drawSplitString("Pick a survey on the left.", x, y, 110, 0x9FE8FF);
        } else {
            fontRenderer.drawString(fontRenderer.trimStringToWidth(s.name, 110), x, y, 0xFFFFFF);
            fontRenderer.drawString(s.sizeX + " x " + s.sizeY + " x " + s.sizeZ, x, y + 10, 0x9FE8FF);
            fontRenderer.drawString(s.blocks + " blocks", x, y + 20, 0x9FE8FF);
            fontRenderer.drawString(s.machines + " machines, pipes", x, y + 30, 0x9FE8FF);
            fontRenderer.drawString("by " + fontRenderer.trimStringToWidth(s.author, 90), x, y + 40, 0x9FE8FF);
            if (s.missingMods > 0) {
                fontRenderer.drawString(s.missingMods + " block types missing", x, y + 50, 0xFF6060);
            } else {
                fontRenderer.drawString(new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(s.created)), x, y + 50, 0x6FB8CF);
            }
            int cost = s.circuitCost(PBConfig.blocksPerCircuit);
            fontRenderer.drawString("Costs 1 blank + " + cost + " basic circuit" + (cost == 1 ? "" : "s"), 124, ContainerProjectBench.MACHINE_Y + 20, 0x404040);
        }
        fontRenderer.drawString("Blank", ContainerProjectBench.BLANK_X - 2, ContainerProjectBench.MACHINE_Y - 9, 0x404040);
        fontRenderer.drawString("Circ.", ContainerProjectBench.CIRCUITS_X, ContainerProjectBench.MACHINE_Y - 9, 0x404040);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }
}
