package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.client.gui.GuiNumericField;
import tekxit.projectbench.client.gui.GuiScreenBase;
import tekxit.projectbench.item.ItemSurveyor;
import tekxit.projectbench.network.PacketSaveSurvey;
import tekxit.projectbench.network.PacketSurveyorCorners;

import java.io.IOException;

/**
 * The Surveyor's save screen, laid out like Schematica's (GuiSchematicSave, MIT, Jadran
 * "Lunatrius" Kotnik): Red point and Blue point with X/Y/Z fields (the buttons move a point to
 * where you stand), the guide ON/OFF, and a name with Save. The survey is saved on the server.
 */
public class GuiSurveySave extends GuiScreenBase {

    private int centerX;
    private int centerY;

    private GuiButton btnPointA;
    private GuiNumericField numericAX;
    private GuiNumericField numericAY;
    private GuiNumericField numericAZ;
    private GuiButton btnPointB;
    private GuiNumericField numericBX;
    private GuiNumericField numericBY;
    private GuiNumericField numericBZ;
    private GuiButton btnEnable;
    private GuiButton btnFormat;
    private GuiButton btnSave;
    private GuiTextField tfFilename;

    private static String filename = "";

    private BlockPos pointA;
    private BlockPos pointB;

    private final String strSaveSelection = I18n.format("projectbench.gui.saveselection");
    private final String strX = I18n.format("projectbench.gui.x");
    private final String strY = I18n.format("projectbench.gui.y");
    private final String strZ = I18n.format("projectbench.gui.z");
    private final String strOn = I18n.format("projectbench.gui.on");
    private final String strOff = I18n.format("projectbench.gui.off");

    public GuiSurveySave(GuiScreen parent) {
        super(parent);
    }

    private ItemStack held() {
        return mc.player.getHeldItemMainhand();
    }

    @Override
    public void initGui() {
        super.initGui();
        centerX = width / 2;
        centerY = height / 2;
        ItemStack stack = held();
        BlockPos here = new BlockPos(MathHelper.floor(mc.player.posX), MathHelper.floor(mc.player.posY), MathHelper.floor(mc.player.posZ));
        pointA = ItemSurveyor.getCorner(stack, 1);
        pointB = ItemSurveyor.getCorner(stack, 2);
        if (pointA == null) {
            pointA = here;
        }
        if (pointB == null) {
            pointB = here;
        }
        int id = 0;
        btnPointA = add(new GuiButton(id++, centerX - 130, centerY - 55, 100, 20, I18n.format("projectbench.gui.point.red")));
        numericAX = add(new GuiNumericField(fontRenderer, id++, centerX - 130, centerY - 30));
        numericAY = add(new GuiNumericField(fontRenderer, id++, centerX - 130, centerY - 5));
        numericAZ = add(new GuiNumericField(fontRenderer, id++, centerX - 130, centerY + 20));
        btnPointB = add(new GuiButton(id++, centerX + 30, centerY - 55, 100, 20, I18n.format("projectbench.gui.point.blue")));
        numericBX = add(new GuiNumericField(fontRenderer, id++, centerX + 30, centerY - 30));
        numericBY = add(new GuiNumericField(fontRenderer, id++, centerX + 30, centerY - 5));
        numericBZ = add(new GuiNumericField(fontRenderer, id++, centerX + 30, centerY + 20));
        btnEnable = add(new GuiButton(id++, width - 210, height - 55, 50, 20, SelectionRenderer.enabled ? strOn : strOff));
        tfFilename = new GuiTextField(id++, fontRenderer, width - 209, height - 29, 153, 18);
        textFields.add(tfFilename);
        btnSave = add(new GuiButton(id++, width - 50, height - 30, 40, 20, I18n.format("projectbench.gui.save")));
        btnFormat = add(new GuiButton(id++, width - 155, height - 55, 145, 20, I18n.format("projectbench.gui.format", I18n.format("projectbench.gui.format.survey"))));
        btnFormat.enabled = false;
        tfFilename.setMaxStringLength(48);
        tfFilename.setText(filename);
        for (GuiNumericField f : new GuiNumericField[]{numericAX, numericAY, numericAZ, numericBX, numericBY, numericBZ}) {
            f.setMinimum(-30000000);
            f.setMaximum(30000000);
        }
        setPoint(numericAX, numericAY, numericAZ, pointA);
        setPoint(numericBX, numericBY, numericBZ, pointB);
        updateSave();
    }

    private <T extends GuiButton> T add(T button) {
        buttonList.add(button);
        return button;
    }

    private static void setPoint(GuiNumericField x, GuiNumericField y, GuiNumericField z, BlockPos p) {
        x.setValue(p.getX());
        y.setValue(p.getY());
        z.setValue(p.getZ());
    }

    private void sendPoints() {
        pointA = new BlockPos(numericAX.getValue(), numericAY.getValue(), numericAZ.getValue());
        pointB = new BlockPos(numericBX.getValue(), numericBY.getValue(), numericBZ.getValue());
        ProjectBench.NETWORK.sendToServer(new PacketSurveyorCorners(pointA, pointB));
        updateSave();
    }

    private int[] size() {
        return new int[]{Math.abs(pointA.getX() - pointB.getX()) + 1, Math.abs(pointA.getY() - pointB.getY()) + 1,
                Math.abs(pointA.getZ() - pointB.getZ()) + 1};
    }

    private void updateSave() {
        btnSave.enabled = !tfFilename.getText().trim().isEmpty() && ItemSurveyor.checkSize(size()) == null;
    }

    @Override
    protected void actionPerformed(GuiButton guiButton) {
        if (!guiButton.enabled) {
            return;
        }
        BlockPos here = new BlockPos(MathHelper.floor(mc.player.posX), MathHelper.floor(mc.player.posY), MathHelper.floor(mc.player.posZ));
        if (guiButton.id == btnPointA.id) {
            setPoint(numericAX, numericAY, numericAZ, here);
            sendPoints();
        } else if (guiButton.id == btnPointB.id) {
            setPoint(numericBX, numericBY, numericBZ, here);
            sendPoints();
        } else if (guiButton instanceof GuiNumericField) {
            sendPoints();
        } else if (guiButton.id == btnEnable.id) {
            SelectionRenderer.enabled = !SelectionRenderer.enabled;
            btnEnable.displayString = SelectionRenderer.enabled ? strOn : strOff;
        } else if (guiButton.id == btnSave.id) {
            sendPoints();
            ProjectBench.NETWORK.sendToServer(new PacketSaveSurvey(tfFilename.getText().trim()));
            filename = "";
            tfFilename.setText("");
            updateSave();
        }
    }

    @Override
    protected void keyTyped(char character, int code) throws IOException {
        super.keyTyped(character, code);
        if (tfFilename != null) {
            filename = tfFilename.getText();
            updateSave();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // No dark background: the world and the selection stay visible, as in Schematica.
        drawString(fontRenderer, strSaveSelection, width - 205, height - 70, 0xFFFFFF);
        drawString(fontRenderer, strX, centerX - 145, centerY - 24, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointA.getX()), centerX - 25, centerY - 24, 0xFFFFFF);
        drawString(fontRenderer, strY, centerX - 145, centerY + 1, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointA.getY()), centerX - 25, centerY + 1, 0xFFFFFF);
        drawString(fontRenderer, strZ, centerX - 145, centerY + 26, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointA.getZ()), centerX - 25, centerY + 26, 0xFFFFFF);
        drawString(fontRenderer, strX, centerX + 15, centerY - 24, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointB.getX()), centerX + 135, centerY - 24, 0xFFFFFF);
        drawString(fontRenderer, strY, centerX + 15, centerY + 1, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointB.getY()), centerX + 135, centerY + 1, 0xFFFFFF);
        drawString(fontRenderer, strZ, centerX + 15, centerY + 26, 0xFFFFFF);
        drawString(fontRenderer, Integer.toString(pointB.getZ()), centerX + 135, centerY + 26, 0xFFFFFF);

        int[] s = size();
        String problem = ItemSurveyor.checkSize(s);
        drawCenteredString(fontRenderer, s[0] + " x " + s[1] + " x " + s[2], centerX, centerY + 50, 0xFFFFFF);
        if (problem != null) {
            drawCenteredString(fontRenderer, problem, centerX, centerY + 62, 0xFF5555);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
