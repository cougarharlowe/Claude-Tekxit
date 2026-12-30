package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.client.config.GuiUnicodeGlyphButton;
import tekxit.projectbench.client.gui.GuiNumericField;
import tekxit.projectbench.client.gui.GuiScreenBase;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.network.PacketBlueprintAction.Action;
import tekxit.projectbench.survey.Placement;

/**
 * The blueprint control screen, laid out like Schematica's "Manipulate schematic" screen
 * (GuiSchematicControl, MIT, Jadran "Lunatrius" Kotnik): move it with X/Y/Z fields in the middle,
 * Unload / layers / Hide / Move here / Flip / Rotate on the right, Materials and Printer on the
 * left. Changes go to the server, which keeps the blueprint's placement on the item.
 */
public class GuiBlueprintControl extends GuiScreenBase {

    private static final String[] LAYER_MODES = {"projectbench.gui.all", "projectbench.gui.layers", "projectbench.gui.below"};
    private static final String[] FLIP_AXES = {"projectbench.gui.west", "projectbench.gui.north", "projectbench.gui.up"};
    private static final String[] ROTATE_AXES = {"projectbench.gui.up", "projectbench.gui.down", "projectbench.gui.north",
            "projectbench.gui.south", "projectbench.gui.west", "projectbench.gui.east"};
    private static final net.minecraft.util.EnumFacing[] ROTATE_FACING = {null, null, net.minecraft.util.EnumFacing.NORTH,
            net.minecraft.util.EnumFacing.SOUTH, net.minecraft.util.EnumFacing.WEST, net.minecraft.util.EnumFacing.EAST};

    private static int flipAxis;
    private static int rotateAxis;

    private int centerX;
    private int centerY;

    private GuiNumericField numericX;
    private GuiNumericField numericY;
    private GuiNumericField numericZ;
    private GuiButton btnUnload;
    private GuiButton btnLayerMode;
    private GuiNumericField nfLayer;
    private GuiButton btnHide;
    private GuiButton btnMove;
    private GuiButton btnFlipDirection;
    private GuiButton btnFlip;
    private GuiButton btnRotateDirection;
    private GuiButton btnRotate;
    private GuiButton btnMaterials;
    private GuiButton btnGuide;
    private GuiButton btnActive;
    private GuiButton btnPrint;

    private final String strMoveSchematic = I18n.format("projectbench.gui.moveschematic");
    private final String strOperations = I18n.format("projectbench.gui.operations");
    private final String strMaterials = I18n.format("projectbench.gui.materials");
    private final String strPrinter = I18n.format("projectbench.gui.printer");
    private final String strX = I18n.format("projectbench.gui.x");
    private final String strY = I18n.format("projectbench.gui.y");
    private final String strZ = I18n.format("projectbench.gui.z");

    private String lastKey = "";

    public GuiBlueprintControl(GuiScreen parent) {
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
        int id = 0;

        numericX = add(new GuiNumericField(fontRenderer, id++, centerX - 50, centerY - 30, 100, 20));
        numericY = add(new GuiNumericField(fontRenderer, id++, centerX - 50, centerY - 5, 100, 20));
        numericZ = add(new GuiNumericField(fontRenderer, id++, centerX - 50, centerY + 20, 100, 20));

        btnUnload = add(new GuiButton(id++, width - 90, height - 200, 80, 20, I18n.format("projectbench.gui.unload")));
        btnLayerMode = add(new GuiButton(id++, width - 90, height - 150 - 25, 80, 20, ""));
        nfLayer = add(new GuiNumericField(fontRenderer, id++, width - 90, height - 150, 80, 20));
        btnHide = add(new GuiButton(id++, width - 90, height - 105, 80, 20, ""));
        btnMove = add(new GuiButton(id++, width - 90, height - 80, 80, 20, I18n.format("projectbench.gui.movehere")));
        btnFlipDirection = add(new GuiButton(id++, width - 180, height - 55, 80, 20, I18n.format(FLIP_AXES[flipAxis])));
        btnFlip = add(new GuiUnicodeGlyphButton(id++, width - 90, height - 55, 80, 20, " " + I18n.format("projectbench.gui.flip"), "↔", 2.0f));
        btnRotateDirection = add(new GuiButton(id++, width - 180, height - 30, 80, 20, I18n.format(ROTATE_AXES[rotateAxis])));
        btnRotate = add(new GuiUnicodeGlyphButton(id++, width - 90, height - 30, 80, 20, " " + I18n.format("projectbench.gui.rotate"), "↻", 2.0f));
        btnActive = add(new GuiButton(id++, 10, height - 120, 80, 20, I18n.format("projectbench.active.button")));
        btnGuide = add(new GuiButton(id++, 10, height - 95, 80, 20, BuildGuide.label()));
        btnMaterials = add(new GuiButton(id++, 10, height - 70, 80, 20, strMaterials));
        btnPrint = add(new GuiButton(id++, 10, height - 30, 80, 20, I18n.format(
                tekxit.projectbench.client.printer.Printer.isPrinting() ? "projectbench.gui.on" : "projectbench.gui.off")));
        btnPrint.enabled = tekxit.projectbench.client.printer.Printer.allowedByServer;

        for (GuiNumericField f : new GuiNumericField[]{numericX, numericY, numericZ}) {
            f.setMinimum(-30000000);
            f.setMaximum(30000000);
        }
        nfLayer.setMinimum(0);
        lastKey = "";
        refresh();
    }

    private <T extends GuiButton> T add(T button) {
        buttonList.add(button);
        return button;
    }

    /** Pull the latest placement from the item (the server updates it after each change). */
    private void refresh() {
        ItemStack stack = held();
        Placement p = ItemBlueprint.getPlacement(stack);
        boolean placed = p != null;
        int mode = ItemBlueprint.getLayerMode(stack);
        String key = ItemBlueprint.getSurveyName(stack) + "|" + (p == null ? "-" : p.key()) + "|" + mode
                + "|" + ItemBlueprint.getLayer(stack) + "|" + ItemBlueprint.isHidden(stack);
        if (key.equals(lastKey)) {
            return;
        }
        lastKey = key;
        if (placed && !numericX.isFocused() && !numericY.isFocused() && !numericZ.isFocused()) {
            numericX.setValue(p.anchor.getX());
            numericY.setValue(p.anchor.getY());
            numericZ.setValue(p.anchor.getZ());
        }
        numericX.setEnabled(true);
        numericY.setEnabled(true);
        numericZ.setEnabled(true);
        btnUnload.enabled = placed;
        btnLayerMode.displayString = I18n.format(LAYER_MODES[Math.max(0, Math.min(2, mode))]);
        nfLayer.setMaximum(Math.max(0, stack.hasTagCompound() ? stack.getTagCompound().getInteger("SizeY") - 1 : 0));
        if (!nfLayer.isFocused()) {
            nfLayer.setValue(ItemBlueprint.getLayer(stack));
        }
        nfLayer.setEnabled(mode != ItemBlueprint.LAYERS_ALL);
        btnHide.displayString = I18n.format(ItemBlueprint.isHidden(stack) ? "projectbench.gui.show" : "projectbench.gui.hide");
        btnHide.enabled = placed;
        btnFlipDirection.enabled = placed;
        btnFlip.enabled = placed;
        btnRotateDirection.enabled = placed;
        btnRotate.enabled = placed;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!(held().getItem() instanceof ItemBlueprint)) {
            mc.displayGuiScreen(parentScreen);
            return;
        }
        refresh();
    }

    private void sendAnchor() {
        KeyHandler.send(Action.SET_ANCHOR, numericX.getValue(), numericY.getValue(), numericZ.getValue());
    }

    @Override
    protected void actionPerformed(GuiButton guiButton) {
        if (!guiButton.enabled) {
            return;
        }
        if (guiButton.id == numericX.id || guiButton.id == numericY.id || guiButton.id == numericZ.id) {
            sendAnchor();
        } else if (guiButton.id == btnPrint.id) {
            boolean on = tekxit.projectbench.client.printer.Printer.toggle();
            btnPrint.displayString = I18n.format(on ? "projectbench.gui.on" : "projectbench.gui.off");
        } else if (guiButton.id == btnUnload.id) {
            KeyHandler.send(Action.REMOVE, 0);
            mc.displayGuiScreen(parentScreen);
        } else if (guiButton.id == btnLayerMode.id) {
            KeyHandler.send(Action.LAYER_MODE, 0);
        } else if (guiButton.id == nfLayer.id) {
            KeyHandler.send(Action.SET_LAYER, nfLayer.getValue());
        } else if (guiButton.id == btnHide.id) {
            KeyHandler.send(Action.TOGGLE_HIDE, 0);
        } else if (guiButton.id == btnMove.id) {
            BlockPos here = moveHere(held());
            numericX.setValue(here.getX());
            numericY.setValue(here.getY());
            numericZ.setValue(here.getZ());
            sendAnchor();
        } else if (guiButton.id == btnFlipDirection.id) {
            flipAxis = (flipAxis + 1) % FLIP_AXES.length;
            guiButton.displayString = I18n.format(FLIP_AXES[flipAxis]);
        } else if (guiButton.id == btnFlip.id) {
            if (flipAxis == 2) {
                KeyHandler.send(Action.TRANSFORM, 1, net.minecraft.util.EnumFacing.UP.getIndex(), 0);
            } else {
                KeyHandler.send(Action.FLIP, flipAxis);
            }
        } else if (guiButton.id == btnRotateDirection.id) {
            rotateAxis = (rotateAxis + 1) % ROTATE_AXES.length;
            guiButton.displayString = I18n.format(ROTATE_AXES[rotateAxis]);
        } else if (guiButton.id == btnRotate.id) {
            // Holding Shift turns the other way, as in Schematica.
            boolean reverse = isShiftKeyDown() ^ rotateAxis == 1;
            if (ROTATE_FACING[rotateAxis] != null) {
                net.minecraft.util.EnumFacing f = ROTATE_FACING[rotateAxis];
                KeyHandler.send(Action.TRANSFORM, 0, (isShiftKeyDown() ? f.getOpposite() : f).getIndex(), 0);
            } else {
                KeyHandler.send(Action.ROTATE, reverse ? -1 : 1);
            }
        } else if (guiButton == btnActive) {
            mc.displayGuiScreen(new GuiActivePlan(this));
        } else if (guiButton == btnGuide) {
            BuildGuide.cycle();
            btnGuide.displayString = BuildGuide.label();
        } else if (guiButton.id == btnMaterials.id) {
            mc.displayGuiScreen(new GuiBlueprintMaterials(this));
        }
    }

    /**
     * Schematica's "Move here": the box goes next to you, on the side you're facing away from,
     * so it ends up in front of you.
     */
    static BlockPos moveHere(ItemStack stack) {
        int sx = stack.hasTagCompound() ? stack.getTagCompound().getInteger("SizeX") : 1;
        int sz = stack.hasTagCompound() ? stack.getTagCompound().getInteger("SizeZ") : 1;
        Placement p = ItemBlueprint.getPlacement(stack);
        int width = p != null ? p.worldSizeX() : sx;
        int length = p != null ? p.worldSizeZ() : sz;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        int x = MathHelper.floor(mc.player.posX);
        int y = MathHelper.floor(mc.player.posY);
        int z = MathHelper.floor(mc.player.posZ);
        switch (MathHelper.floor(mc.player.rotationYaw / 90) & 3) {
            case 0:
                x -= width;
                z += 1;
                break;
            case 1:
                x -= width;
                z -= length;
                break;
            case 2:
                x += 1;
                z -= length;
                break;
            default:
                x += 1;
                z += 1;
                break;
        }
        return new BlockPos(x, y, z);
    }

    @Override
    public void handleKeyboardInput() throws java.io.IOException {
        super.handleKeyboardInput();
        if (btnRotate != null && btnRotate.enabled) {
            btnRotate.packedFGColour = isShiftKeyDown() ? 0xFF0000 : 0x000000;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // No dark background: the world stays visible, as in Schematica.
        drawCenteredString(fontRenderer, strMoveSchematic, centerX, centerY - 45, 0xFFFFFF);
        drawCenteredString(fontRenderer, strPrinter, 50, height - 45, 0xFFFFFF);
        drawCenteredString(fontRenderer, strOperations, width - 50, height - 120, 0xFFFFFF);
        drawString(fontRenderer, strX, centerX - 65, centerY - 24, 0xFFFFFF);
        drawString(fontRenderer, strY, centerX - 65, centerY + 1, 0xFFFFFF);
        drawString(fontRenderer, strZ, centerX - 65, centerY + 26, 0xFFFFFF);

        ItemStack stack = held();
        String name = ItemBlueprint.getSurveyName(stack);
        drawString(fontRenderer, "§6" + (name == null ? "" : fontRenderer.trimStringToWidth(name, width - 110)), 10, 10, 0xFFFFFF);
        GhostRenderer.Ghost g = GhostRenderer.find(stack);
        if (g != null && !ActivePlans.active().contains(g)) {
            drawString(fontRenderer, I18n.format("projectbench.active.other"), 10, 22, 0xFFCC66);
        } else if (g != null && g.built) {
            drawString(fontRenderer, "§b" + g.toBuild + " to place  §c" + g.wrong + " wrong  §6" + g.wrongFacing
                    + " wrong state", 10, 22, 0xFFFFFF);
            drawString(fontRenderer, "§5" + g.shouldBeEmpty + " should be air  §a" + g.done + " done"
                    + (g.unchecked == 0 ? "" : "  §7" + g.unchecked + " unchecked"), 10, 33, 0xFFFFFF);
        } else if (!ItemBlueprint.isPlaced(stack)) {
            drawString(fontRenderer, "Not placed yet: right-click a block, or set X, Y, Z / Move here", 10, 22, 0xAAAAAA);
        } else if (ItemBlueprint.getDimension(stack) != mc.world.provider.getDimension()) {
            drawString(fontRenderer, I18n.format("projectbench.gui.otherdim", ItemBlueprint.getDimension(stack)), 10, 22, 0xFFCC66);
        } else if (ItemBlueprint.isHidden(stack) || GhostRenderer.isMuted()) {
            drawString(fontRenderer, I18n.format(ItemBlueprint.isHidden(stack) ? "projectbench.gui.heldhidden" : "projectbench.gui.muted"), 10, 22, 0xAAAAAA);
        } else {
            drawString(fontRenderer, I18n.format("projectbench.gui.loading"), 10, 22, 0xAAAAAA);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
