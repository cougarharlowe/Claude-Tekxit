/*
 * Ported from LunatriusCore by Jadran "Lunatrius" Kotnik, MIT licence
 * (https://github.com/Lunatrius/LunatriusCore). Copyright (c) 2014-2016 Jadran "Lunatrius" Kotnik.
 * See LICENSE-SCHEMATICA-MIT in the mod folder. Changes: package, small fixes.
 */
package tekxit.projectbench.client.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Base for Schematica-style screens: number fields and text fields, Escape goes back. */
public class GuiScreenBase extends GuiScreen {
    protected final GuiScreen parentScreen;

    protected List<GuiTextField> textFields = new ArrayList<>();

    public GuiScreenBase() {
        this(null);
    }

    public GuiScreenBase(final GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        this.textFields.clear();
    }

    @Override
    protected void mouseClicked(final int mouseX, final int mouseY, final int mouseEvent) throws IOException {
        for (final GuiButton button : this.buttonList) {
            if (button instanceof GuiNumericField) {
                ((GuiNumericField) button).mouseClicked(mouseX, mouseY, mouseEvent);
            }
        }
        for (final GuiTextField textField : this.textFields) {
            textField.mouseClicked(mouseX, mouseY, mouseEvent);
        }
        super.mouseClicked(mouseX, mouseY, mouseEvent);
    }

    @Override
    protected void keyTyped(final char character, final int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        for (final GuiButton button : this.buttonList) {
            if (button instanceof GuiNumericField) {
                final GuiNumericField numericField = (GuiNumericField) button;
                numericField.keyTyped(character, code);
                if (numericField.isFocused()) {
                    actionPerformed(numericField);
                }
            }
        }
        for (final GuiTextField textField : this.textFields) {
            textField.textboxKeyTyped(character, code);
        }
        super.keyTyped(character, code);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        for (final GuiButton button : this.buttonList) {
            if (button instanceof GuiNumericField) {
                ((GuiNumericField) button).updateCursorCounter();
            }
        }
        for (final GuiTextField textField : this.textFields) {
            textField.updateCursorCounter();
        }
    }

    @Override
    public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (final GuiTextField textField : this.textFields) {
            textField.drawTextBox();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
