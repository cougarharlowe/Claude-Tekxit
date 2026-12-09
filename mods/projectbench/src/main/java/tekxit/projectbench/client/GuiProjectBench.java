package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.ModContent;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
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

    /** Own art in vanilla container style: assets/projectbench/textures/gui/project_bench.png (248 x 222 used). */
    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/gui/project_bench.png");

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
        boolean free = mc.player != null && mc.player.capabilities.isCreativeMode;
        printButton.enabled = s != null && out.isEmpty() && (free || (blank.getItem() == ModContent.BLANK_BLUEPRINT && !blank.isEmpty()
                && circuits.getCount() >= s.circuitCost(PBConfig.blocksPerCircuit)));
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
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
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
            String costText = mc.player != null && mc.player.capabilities.isCreativeMode
                    ? "Creative: free"
                    : "1 blank + " + cost + " circuit" + (cost == 1 ? "" : "s");
            fontRenderer.drawString(costText, 124, ContainerProjectBench.MACHINE_Y + 23, 0x404040);
        }
        fontRenderer.drawString("Blank", ContainerProjectBench.BLANK_X - 2, ContainerProjectBench.MACHINE_Y - 9, 0x404040);
        fontRenderer.drawString("Circ.", ContainerProjectBench.CIRCUITS_X, ContainerProjectBench.MACHINE_Y - 9, 0x404040);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }
}
