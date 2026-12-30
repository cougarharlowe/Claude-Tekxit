package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import tekxit.projectbench.client.gui.GuiScreenBase;
import tekxit.projectbench.network.PacketUpload;
import tekxit.projectbench.survey.SchematicFormats;
import tekxit.projectbench.survey.Survey;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** No network operation until the player presses Share. */
final class GuiLocalPreview extends GuiScreenBase {
    private final File file;
    private final SurveyPreview preview = new SurveyPreview();
    private Survey survey;
    private byte[] contents;
    private String status;
    private int count;

    GuiLocalPreview(GuiScreen parent, File file) {
        super(parent);
        this.file = file;
    }

    @Override public void initGui() {
        super.initGui();
        if (survey == null) {
            try {
                if (file.length() > (long) PacketUpload.MAX_PARTS * PacketUpload.PART_SIZE) throw new IOException("File too large");
                contents = Files.readAllBytes(file.toPath());
                survey = SchematicFormats.readFile(contents, file.getName());
                count = survey.countNonAir();
                status = survey.missingBlocks.isEmpty() ? I18n.format("projectbench.preview.shareHint")
                        : "§6" + survey.missingBlocks.size() + " unavailable block types. Share with everyone?";
            } catch (IOException | RuntimeException ex) {
                survey = null;
                status = "§cCould not read this file. " + ex.getMessage();
            }
        }
        addButton(new GuiButton(0, width / 2 - 104, height - 31, 100, 20, I18n.format("projectbench.preview.back")));
        addButton(new GuiButton(1, width / 2 + 4, height - 31, 100, 20, I18n.format("projectbench.preview.share"))).enabled =
                survey != null && ClientProxy.canLoad;
    }

    @Override protected void actionPerformed(GuiButton b) {
        if (b.id == 0) mc.displayGuiScreen(parentScreen);
        else if (survey != null && ClientProxy.canLoad) {
            SchematicFiles.upload(file, contents);
            mc.displayGuiScreen(null);
        }
    }

    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, fontRenderer.trimStringToWidth(file.getName(), width - 16), width / 2, 9, 0xFFCC66);
        if (survey != null) {
            drawCenteredString(fontRenderer, survey.sizeX + " x " + survey.sizeY + " x " + survey.sizeZ
                    + "   ·   " + count + " blocks", width / 2, 23, 0xB5E6FF);
            preview.draw(survey, width / 2 - 130, 38, 260, Math.min(180, height - 97));
        }
        drawCenteredString(fontRenderer, fontRenderer.trimStringToWidth(status, width - 16), width / 2, height - 48, 0xEEEEEE);
        super.drawScreen(x, y, pt);
    }

    @Override public void onGuiClosed() { preview.close(); }
}
