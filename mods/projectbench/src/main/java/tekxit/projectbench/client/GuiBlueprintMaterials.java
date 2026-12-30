package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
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
import java.util.Locale;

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
        SIZE_DESC("amount", "↓", Comparator.comparingInt((MaterialList.Line l) -> l.total).reversed()),
        MISSING_DESC("missing", "↓", Comparator.comparingInt(MaterialList.Line::missing).reversed());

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
    private GuiButton btnFilter;
    private GuiButton btnRefresh;
    private GuiTextField search;
    private boolean shortages;
    private int unchecked;
    private int ticks;
    private int scannedAt;
    private Survey survey;
    private ItemStack scannedStack = ItemStack.EMPTY;
    private List<MaterialList.Line> allLines = new ArrayList<>();

    private final String strMaterialName = I18n.format("projectbench.gui.materialname");
    private final String strMaterialAmount = I18n.format("projectbench.gui.materialamount");
    final String strAvailable = I18n.format("projectbench.gui.materialavailable");
    final String strMissing = I18n.format("projectbench.gui.materialmissing");

    private final List<MaterialList.Line> blockList = new ArrayList<>();

    public GuiBlueprintMaterials(GuiScreen parent) {
        super(parent);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        ticks++;
        refresh(false);
    }

    private void refresh(boolean force) {
        ItemStack stack = mc.player.getHeldItemMainhand();
        String name = ItemBlueprint.getSurveyName(stack);
        if (name == null || !(stack.getItem() instanceof ItemBlueprint)) {
            mc.displayGuiScreen(null);
            return;
        }
        Survey current = ClientSurveyCache.get(name);
        GhostRenderer.Ghost ghost = GhostRenderer.find(stack);
        if (force || current != survey || !ItemStack.areItemStackTagsEqual(stack, scannedStack)
                || (ticks % 40 == 0 && ghost != null && ghost.lastBuild != scannedAt)) {
            survey = current;
            scannedStack = stack.copy();
            scannedAt = ghost == null ? -1 : ghost.lastBuild;
            allLines = survey == null ? new ArrayList<>()
                    : MaterialList.compute(survey, ItemBlueprint.getPlacement(stack), stack, mc.world, mc.player);
            unchecked = 0;
            for (MaterialList.Line line : allLines) unchecked += line.unchecked;
            filter();
        } else if (ticks % 10 == 0 && MaterialList.refreshInventory(allLines, mc.player)) {
            filter();
        }
    }

    private void filter() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        blockList.clear();
        for (MaterialList.Line line : allLines) {
            if (shortages && line.missing() == 0) continue;
            if (query.isEmpty() || line.getItemStackDisplayName().toLowerCase(Locale.ROOT).contains(query)
                    || String.valueOf(line.itemStack.getItem().getRegistryName()).contains(query)) {
                blockList.add(line);
            }
        }
        btnDump.enabled = !blockList.isEmpty();
        btnDump.displayString = I18n.format(shortages ? "projectbench.gui.saveShort" : "projectbench.gui.materialdump");
        btnFilter.displayString = I18n.format(shortages ? "projectbench.gui.shortages" : "projectbench.gui.allitems", blockList.size());
        slot.selectedIndex = -1;
        sort();
    }

    @Override
    protected void keyTyped(char character, int code) throws IOException {
        String before = search.getText();
        super.keyTyped(character, code);
        if (!before.equals(search.getText())) {
            slot.scrollBy(-slot.getAmountScrolled());
            filter();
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
        String previous = search == null ? "" : search.getText();
        search = new GuiTextField(++id, fontRenderer, width / 2 - 152, 20, 126, 16);
        search.setText(previous);
        textFields.add(search);
        btnFilter = addButton(new GuiButton(++id, width / 2 - 20, 18, 100, 20, ""));
        btnRefresh = addButton(new GuiButton(++id, width / 2 + 84, 18, 70, 20, I18n.format("projectbench.gui.refresh")));
        btnSort = new GuiUnicodeGlyphButton(++id, width / 2 - 154, height - 30, 100, 20,
                " " + I18n.format("projectbench.gui.sortby", I18n.format("projectbench.gui.sort." + sortType.label)), sortType.glyph, 2.0f);
        buttonList.add(btnSort);
        btnDump = new GuiButton(++id, width / 2 - 50, height - 30, 100, 20, I18n.format("projectbench.gui.materialdump"));
        buttonList.add(btnDump);
        btnDone = new GuiButton(++id, width / 2 + 54, height - 30, 100, 20, I18n.format("projectbench.gui.done"));
        buttonList.add(btnDone);
        slot = new Slot(this);
        refresh(true);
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
        if (guiButton == btnFilter) {
            shortages = !shortages;
            slot.scrollBy(-slot.getAmountScrolled());
            filter();
        } else if (guiButton == btnRefresh) {
            refresh(true);
        } else if (guiButton.id == btnSort.id) {
            Sort[] all = Sort.values();
            sortType = all[(sortType.ordinal() + 1) % all.length];
            tekxit.projectbench.PBConfig.sortType = sortType.name();
            tekxit.projectbench.PBConfig.save();
            slot.scrollBy(-slot.getAmountScrolled());
            filter();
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
        String note = unchecked == 0 ? "" : "  §7" + I18n.format("projectbench.gui.unchecked", unchecked);
        String title = survey == null ? I18n.format("projectbench.gui.loading")
                : fontRenderer.trimStringToWidth(survey.name, 304 - fontRenderer.getStringWidth(note)) + note;
        drawCenteredString(fontRenderer, title, width / 2, 5, 0xFFCC66);
        if (survey != null && blockList.isEmpty()) {
            String key = !search.getText().trim().isEmpty() ? "nomatches" : shortages ? "noshortages" : "noitems";
            drawCenteredString(fontRenderer, I18n.format("projectbench.gui." + key), width / 2, 72, 0xDDDDDD);
        }
        drawString(fontRenderer, strMaterialName, width / 2 - 147, 46, 0xFFFFFF);
        drawString(fontRenderer, strMaterialAmount, width / 2 + 147 - fontRenderer.getStringWidth(strMaterialAmount), 46, 0xFFFFFF);
        super.drawScreen(x, y, partialTicks);
        if (!search.isFocused() && search.getText().isEmpty()) {
            drawString(fontRenderer, I18n.format("projectbench.gui.search"), search.x + 4, search.y + 4, 0xAAAAAA);
        }
    }

    void tooltip(ItemStack stack, int x, int y) {
        renderToolTip(stack, x, y);
    }

    /** Keep the traditional totals file separate from the filtered shopping list. */
    private void dump() {
        if (blockList.isEmpty()) {
            return;
        }
        int maxName = 1;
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
            f.format(formatSize, shortages ? l.missing() : l.total);
            sb.append(System.lineSeparator());
        }
        File dir = new File(new File(mc.gameDir, "projectbench"), "dumps");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            return;
        }
        File out = new File(dir, shortages ? "projectbench-missing.txt" : "projectbench-materials.txt");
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
            super(Minecraft.getMinecraft(), parent.width, parent.height, 58, parent.height - 34, 26);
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
        public int getListWidth() {
            return 298;
        }

        @Override
        protected int getScrollBarX() {
            return width / 2 + getListWidth() / 2 + 2;
        }

        @Override
        protected void drawSlot(int index, int x, int y, int height, int mouseX, int mouseY, float partialTicks) {
            if (y + height < top || y > bottom) return;
            MaterialList.Line line = parent.blockList.get(index);
            ItemStack itemStack = line.itemStack;
            String amount = line.getFormattedAmount();
            String status = line.missing() > 0 ? "§c" + parent.strMissing + " " + line.missing()
                    : line.unchecked > 0 ? "§7?" : "§a" + parent.strAvailable;
            String detail = line.inventory < 0 ? I18n.format("projectbench.gui.creative") : I18n.format("projectbench.gui.carried", line.inventory);
            if (line.adjust > 0) detail += "  §6" + I18n.format("projectbench.gui.adjust", line.adjust);
            if (line.unchecked > 0) detail += "  §7" + I18n.format("projectbench.gui.unchecked", line.unchecked);

            drawItemStackWithSlot(itemStack, x, y);
            int right = x + getListWidth() - 5;
            int a = right - mc.fontRenderer.getStringWidth(amount);
            int b = right - mc.fontRenderer.getStringWidth(status);
            parent.drawString(mc.fontRenderer, mc.fontRenderer.trimStringToWidth(line.getItemStackDisplayName(), a - x - 29), x + 24, y + 1, 0xFFFFFF);
            parent.drawString(mc.fontRenderer, mc.fontRenderer.trimStringToWidth(detail, b - x - 29), x + 24, y + 12, 0xBBBBBB);
            parent.drawString(mc.fontRenderer, amount, a, y + 1, 0xFFFFFF);
            parent.drawString(mc.fontRenderer, status, b, y + 12, 0xFFFFFF);

            if (mouseY >= top && mouseY < bottom && mouseX > x && mouseY > y && mouseX <= x + 18 && mouseY <= y + 18) {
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
