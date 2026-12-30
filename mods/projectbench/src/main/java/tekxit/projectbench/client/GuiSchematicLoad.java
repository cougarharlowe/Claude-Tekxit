// Layout follows Schematica's GuiSchematicLoad (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik);
// see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.Util;
import org.lwjgl.Sys;
import tekxit.projectbench.ProjectBench;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Load: pick a .schematic (Schematica, MCEdit, WorldEdit), a structure block .nbt or a .pbs from
 * your schematics folder; it goes to the server and shows where you stand (or at its own corner).
 */
public class GuiSchematicLoad extends GuiScreen {

    private final GuiScreen parent;
    private File dir;
    private final List<File> entries = new ArrayList<>();
    private int selected = -1;
    private Slot slot;
    private GuiTextField search;
    private GuiButton btnOpenDir;
    private GuiButton btnLoad;
    private GuiButton btnDone;

    public GuiSchematicLoad(@Nullable GuiScreen parent) {
        this.parent = parent;
        this.dir = SchematicFiles.folder();
    }

    private void reload() {
        entries.clear();
        selected = -1;
        if (btnLoad != null) btnLoad.enabled = false;
        if (!dir.equals(SchematicFiles.folder())) {
            entries.add(new File(dir, ".."));
        }
        File[] all = dir.listFiles();
        if (all != null) {
            Arrays.sort(all, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            for (File f : all) {
                if (f.isDirectory()) {
                    entries.add(f);
                }
            }
            for (File f : all) {
                if (SchematicFiles.isSchematic(f) && f.getName().toLowerCase(java.util.Locale.ROOT).contains(search.getText().trim().toLowerCase(java.util.Locale.ROOT))) {
                    entries.add(f);
                }
            }
        }
    }

    @Override
    public void initGui() {
        String query = search == null ? "" : search.getText();
        search = new GuiTextField(10, fontRenderer, width / 2 - 106, 17, 212, 16);
        search.setMaxStringLength(96);
        search.setText(query);
        reload();
        slot = new Slot(mc);
        int id = 0;
        btnOpenDir = addButton(new GuiButton(id++, width / 2 - 154, height - 36, 100, 20, I18n.format("projectbench.gui.openFolder")));
        btnLoad = addButton(new GuiButton(id++, width / 2 - 50, height - 36, 100, 20, I18n.format("projectbench.preview.3d")));
        btnDone = addButton(new GuiButton(id++, width / 2 + 54, height - 36, 100, 20, I18n.format("gui.done")));
        btnLoad.enabled = false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        search.updateCursorCounter();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        search.mouseClicked(x, y, button);
        super.mouseClicked(x, y, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (search.textboxKeyTyped(c, key)) {
            reload();
            slot.scrollBy(-slot.getAmountScrolled());
        } else super.keyTyped(c, key);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        slot.handleMouseInput();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == btnOpenDir) {
            try {
                Util.getOSType();
                Sys.openURL("file://" + dir.getAbsolutePath());
            } catch (RuntimeException e) {
                ProjectBench.LOGGER.error("Could not open {}", dir, e);
            }
        } else if (button == btnLoad) {
            loadSelected();
        } else if (button == btnDone) {
            mc.displayGuiScreen(parent);
        }
    }

    private void loadSelected() {
        if (selected < 0 || selected >= entries.size()) {
            return;
        }
        File f = entries.get(selected);
        if (f.getName().equals("..")) {
            dir = dir.getParentFile();
            reload();
        } else if (f.isDirectory()) {
            dir = f;
            reload();
        } else {
            mc.displayGuiScreen(new GuiLocalPreview(this, f));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        slot.drawScreen(mouseX, mouseY, partialTicks);
        search.drawTextBox();
        if (!search.isFocused() && search.getText().isEmpty()) {
            fontRenderer.drawString(I18n.format("projectbench.preview.files"), width / 2 - 102, 21, 0xAAAAAA);
        }
        drawCenteredString(fontRenderer, I18n.format("projectbench.gui.load.title"), width / 2, 4, 0xFFFFFF);
        drawCenteredString(fontRenderer, I18n.format("projectbench.gui.load.folder", dir.getName()), width / 2, height - 48, 0x808080);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private class Slot extends GuiSlot {
        Slot(Minecraft mc) {
            super(mc, GuiSchematicLoad.this.width, GuiSchematicLoad.this.height, 38, GuiSchematicLoad.this.height - 50, 18);
        }

        @Override
        protected int getSize() {
            return entries.size();
        }

        @Override
        protected void elementClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            if (index < 0 || index >= entries.size()) return;
            selected = index;
            btnLoad.enabled = true;
            if (doubleClick) {
                loadSelected();
            }
        }

        @Override
        protected boolean isSelected(int index) {
            return index == selected;
        }

        @Override
        protected void drawBackground() {
        }

        @Override
        protected void drawSlot(int index, int x, int y, int h, int mouseX, int mouseY, float partialTicks) {
            File f = entries.get(index);
            String label = f.getName().equals("..") ? "[..]" : f.isDirectory() ? "[" + f.getName() + "]" : f.getName();
            String size = f.isFile() ? (f.length() / 1024 + 1) + " KB" : "";
            fontRenderer.drawString(fontRenderer.trimStringToWidth(label, 165), x + 2, y + 3, f.isDirectory() ? 0x80C0FF : 0xFFFFFF);
            fontRenderer.drawString(size, x + 215 - fontRenderer.getStringWidth(size), y + 3, 0x808080);
        }
    }
}
