package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.item.ItemSurveyor;
import tekxit.projectbench.network.PacketSaveSurvey;

import java.io.IOException;

/** Name the marked box and save it as a survey. */
public class GuiSaveSurvey extends GuiScreen {

    private final int[] size;
    private GuiTextField nameField;
    private GuiButton saveButton;

    public GuiSaveSurvey(int[] size) {
        this.size = size;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int cx = width / 2;
        int cy = height / 2;
        nameField = new GuiTextField(0, fontRenderer, cx - 100, cy - 10, 200, 20);
        nameField.setMaxStringLength(48);
        nameField.setFocused(true);
        buttonList.clear();
        saveButton = addButton(new GuiButton(1, cx - 100, cy + 20, 98, 20, "Save"));
        addButton(new GuiButton(2, cx + 2, cy + 20, 98, 20, "Cancel"));
        updateButtons();
    }

    private void updateButtons() {
        saveButton.enabled = !nameField.getText().trim().isEmpty() && ItemSurveyor.checkSize(size) == null;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) {
            save();
        } else if (button.id == 2) {
            mc.displayGuiScreen(null);
        }
    }

    private void save() {
        if (!saveButton.enabled) {
            return;
        }
        ProjectBench.NETWORK.sendToServer(new PacketSaveSurvey(nameField.getText().trim()));
        mc.displayGuiScreen(null);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            save();
            return;
        }
        if (nameField.textboxKeyTyped(typedChar, keyCode)) {
            updateButtons();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        nameField.updateCursorCounter();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int cx = width / 2;
        int cy = height / 2;
        drawCenteredString(fontRenderer, "Save survey", cx, cy - 48, 0x55FFFF);
        long volume = (long) size[0] * size[1] * size[2];
        drawCenteredString(fontRenderer, size[0] + " x " + size[1] + " x " + size[2] + " = " + volume + " blocks", cx, cy - 34, 0xFFFFFF);
        String problem = ItemSurveyor.checkSize(size);
        if (problem != null) {
            drawCenteredString(fontRenderer, problem, cx, cy - 22, 0xFF5555);
        }
        nameField.drawTextBox();
        if (nameField.getText().isEmpty() && !nameField.isFocused()) {
            fontRenderer.drawString("Name", cx - 96, cy - 4, 0x808080);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
