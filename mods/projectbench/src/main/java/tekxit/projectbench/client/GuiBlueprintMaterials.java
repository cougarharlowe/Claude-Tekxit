package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.client.config.GuiUnicodeGlyphButton;
import org.lwjgl.opengl.GL11;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.client.gui.GuiScreenBase;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.survey.Survey;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Formatter;
import java.util.List;

/**
 * The material list, laid out like Schematica's (GuiSchematicMaterials, MIT, Jadran "Lunatrius"
 * Kotnik): Material and Amount columns, placed/total and Available / Missing per line, Sort,
 * Save to file, Done.
 */
public class GuiBlueprintMaterials extends GuiScreenBase {

    private enum Sort {
        NAME_ASC("name", "↑", Comparator.comparing(MaterialList.Line::getItemStackDisplayName)),
        NAME_DESC("name", "↓", Comparator.comparing(MaterialList.Line::getItemStackDisplayName).reversed()),
        SIZE_ASC("amount", "↑", Comparator.comparingInt(l -> l.total)),
        SIZE_DESC("amount", "↓", Comparator.comparingInt((MaterialList.Line l) -> l.total).reversed());

        final String label;
        final String glyph;
        final Comparator<MaterialList.Line> comparator;

        Sort(String label, String glyph, Comparator<MaterialList.Line> comparator) {
            this.label = label;
            this.glyph = glyph;
            this.comparator = comparator;
        }
    }

    private static Sort sortType = savedSort();

    private static Sort savedSort() {
        for (Sort s : Sort.values()) {
            if (s.name().equalsIgnoreCase(tekxit.projectbench.PBConfig.sortType)) {
                return s;
            }
        }
        return Sort.NAME_ASC;
    }

    private Slot slot;
    private GuiUnicodeGlyphButton btnSort;
    private GuiButton btnDump;
    private GuiButton btnDone;

    private final String strMaterialName = I18n.format("projectbench.gui.materialname");
    private final String strMaterialAmount = I18n.format("projectbench.gui.materialamount");
    final String strAvailable = I18n.format("projectbench.gui.materialavailable");
    final String strMissing = I18n.format("projectbench.gui.materialmissing");

    List<MaterialList.Line> blockList = new ArrayList<>();

    public GuiBlueprintMaterials(GuiScreen parent) {
        super(parent);
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack stack = mc.player.getHeldItemMainhand();
        String name = ItemBlueprint.getSurveyName(stack);
        Survey s = name == null ? null : ClientSurveyCache.get(name);
        if (s != null) {
            blockList = MaterialList.compute(s, ItemBlueprint.getPlacement(stack), stack, mc.world, mc.player);
            sort();
        }
    }

    private void sort() {
        try {
            Collections.sort(blockList, sortType.comparator);
        } catch (RuntimeException e) {
            ProjectBench.LOGGER.error("Could not sort the material list", e);
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        int id = 0;
        btnSort = new GuiUnicodeGlyphButton(++id, width / 2 - 154, height - 30, 100, 20,
                " " + I18n.format("projectbench.gui.sortby", I18n.format("projectbench.gui.sort." + sortType.label)), sortType.glyph, 2.0f);
        buttonList.add(btnSort);
        btnDump = new GuiButton(++id, width / 2 - 50, height - 30, 100, 20, I18n.format("projectbench.gui.materialdump"));
        buttonList.add(btnDump);
        btnDone = new GuiButton(++id, width / 2 + 54, height - 30, 100, 20, I18n.format("projectbench.gui.done"));
        buttonList.add(btnDone);
        slot = new Slot(this);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        slot.handleMouseInput();
    }

    @Override
    protected void actionPerformed(GuiButton guiButton) {
        if (!guiButton.enabled) {
            return;
        }
        if (guiButton.id == btnSort.id) {
            Sort[] all = Sort.values();
            sortType = all[(sortType.ordinal() + 1) % all.length];
            tekxit.projectbench.PBConfig.sortType = sortType.name();
            tekxit.projectbench.PBConfig.save();
            sort();
            btnSort.displayString = " " + I18n.format("projectbench.gui.sortby", I18n.format("projectbench.gui.sort." + sortType.label));
            btnSort.glyph = sortType.glyph;
        } else if (guiButton.id == btnDump.id) {
            dump();
        } else if (guiButton.id == btnDone.id) {
            mc.displayGuiScreen(parentScreen);
        }
    }

    @Override
    public void drawScreen(int x, int y, float partialTicks) {
        slot.drawScreen(x, y, partialTicks);
        drawString(fontRenderer, strMaterialName, width / 2 - 108, 4, 0x00FFFFFF);
        drawString(fontRenderer, strMaterialAmount, width / 2 + 108 - fontRenderer.getStringWidth(strMaterialAmount), 4, 0x00FFFFFF);
        super.drawScreen(x, y, partialTicks);
    }

    void tooltip(ItemStack stack, int x, int y) {
        renderToolTip(stack, x, y);
    }

    /** Writes the list to .minecraft/projectbench/dumps/projectbench-materials.txt, like Schematica's dump. */
    private void dump() {
        if (blockList.isEmpty()) {
            return;
        }
        int maxName = 0;
        int maxSize = 0;
        for (MaterialList.Line l : blockList) {
            maxName = Math.max(maxName, l.getItemStackDisplayName().length());
            maxSize = Math.max(maxSize, l.total);
        }
        String formatName = "%-" + maxName + "s";
        String formatSize = "%" + String.valueOf(maxSize).length() + "d";
        StringBuilder sb = new StringBuilder();
        Formatter f = new Formatter(sb);
        for (MaterialList.Line l : blockList) {
            f.format(formatName, l.getItemStackDisplayName());
            sb.append(' ');
            f.format(formatSize, l.total);
            sb.append(System.lineSeparator());
        }
        File dir = new File(new File(mc.gameDir, "projectbench"), "dumps");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            return;
        }
        File out = new File(dir, "projectbench-materials.txt");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8)) {
            w.write(sb.toString());
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("Saved to " + out.getPath()), true);
        } catch (IOException e) {
            ProjectBench.LOGGER.error("Could not save the material list", e);
        }
    }

    /** The scrolling list (Schematica's GuiSchematicMaterialsSlot). */
    private static final class Slot extends GuiSlot {
        private final GuiBlueprintMaterials parent;
        private int selectedIndex = -1;

        Slot(GuiBlueprintMaterials parent) {
            super(Minecraft.getMinecraft(), parent.width, parent.height, 16, parent.height - 34, 24);
            this.parent = parent;
        }

        @Override
        protected int getSize() {
            return parent.blockList.size();
        }

        @Override
        protected void elementClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            selectedIndex = index;
        }

        @Override
        protected boolean isSelected(int index) {
            return index == selectedIndex;
        }

        @Override
        protected void drawBackground() {
        }

        @Override
        protected void drawContainerBackground(Tessellator tessellator) {
        }

        @Override
        protected int getScrollBarX() {
            return width / 2 + getListWidth() / 2 + 2;
        }

        @Override
        protected void drawSlot(int index, int x, int y, int height, int mouseX, int mouseY, float partialTicks) {
            MaterialList.Line line = parent.blockList.get(index);
            ItemStack itemStack = line.itemStack;
            String itemName = line.getItemStackDisplayName();
            String amount = line.getFormattedAmount();
            String amountMissing = line.getFormattedAmountMissing(parent.strAvailable, parent.strMissing);

            drawItemStackWithSlot(itemStack, x, y);
            parent.drawString(mc.fontRenderer, itemName, x + 24, y + 6, 0xFFFFFF);
            parent.drawString(mc.fontRenderer, amount, x + 215 - mc.fontRenderer.getStringWidth(amount), y + 1, 0xFFFFFF);
            parent.drawString(mc.fontRenderer, amountMissing, x + 215 - mc.fontRenderer.getStringWidth(amountMissing), y + 11, 0xFFFFFF);

            if (mouseX > x && mouseY > y && mouseX <= x + 18 && mouseY <= y + 18) {
                parent.tooltip(itemStack, mouseX, mouseY);
                GlStateManager.disableLighting();
            }
        }

        /** LunatriusCore's GuiHelper.drawItemStackWithSlot: the stats-screen slot, then the item. */
        private void drawItemStackWithSlot(ItemStack itemStack, int x, int y) {
            mc.getTextureManager().bindTexture(Gui.STAT_ICONS);
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            double scale = 1.0 / 128.0;
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            double x0 = x + 1;
            double y0 = y + 1;
            double x1 = x + 19;
            double y1 = y + 19;
            buffer.pos(x0, y1, 0).tex(0, 18 * scale).endVertex();
            buffer.pos(x1, y1, 0).tex(18 * scale, 18 * scale).endVertex();
            buffer.pos(x1, y0, 0).tex(18 * scale, 0).endVertex();
            buffer.pos(x0, y0, 0).tex(0, 0).endVertex();
            tessellator.draw();
            if (!itemStack.isEmpty()) {
                GlStateManager.enableRescaleNormal();
                RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemIntoGUI(itemStack, x + 2, y + 2);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableRescaleNormal();
            }
        }
    }
}
