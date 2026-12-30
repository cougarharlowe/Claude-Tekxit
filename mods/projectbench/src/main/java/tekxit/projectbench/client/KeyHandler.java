package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.item.ItemSurveyor;
import tekxit.projectbench.network.PacketBlueprintAction;
import tekxit.projectbench.network.PacketBlueprintAction.Action;

/**
 * Schematica's keys with Schematica's defaults: Numpad * save screen (with the Surveyor's Tool in
 * hand), Numpad - control screen (with a Blueprint in hand); next/previous layer, layer mode,
 * show/hide and move here are unbound until you set them. Extra: move the blueprint one block
 * at a time (also unbound). All under Options, Controls, "Project Bench".
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class KeyHandler {

    private static final String CATEGORY = "projectbench.key.category";

    private static KeyBinding save;
    private static KeyBinding control;
    private static KeyBinding materials;
    private static KeyBinding guide;
    private static KeyBinding activePlan;
    private static KeyBinding layerInc;
    private static KeyBinding layerDec;
    private static KeyBinding layerToggle;
    private static KeyBinding renderToggle, toggleAll;
    private static KeyBinding moveHere;
    private static KeyBinding forward;
    private static KeyBinding back;
    private static KeyBinding left;
    private static KeyBinding right;
    private static KeyBinding up;
    private static KeyBinding down;
    private static KeyBinding printerToggle;
    private static KeyBinding pickBlock;
    private static KeyBinding load;
    private static KeyBinding easyPlace;
    private static KeyBinding markers;

    private KeyHandler() {
    }

    static void register() {
        save = key("save", Keyboard.KEY_MULTIPLY);
        control = key("control", Keyboard.KEY_SUBTRACT);
        materials = key("materials", Keyboard.KEY_NONE);
        activePlan = key("activePlan", Keyboard.KEY_NONE);
        guide = key("guide", Keyboard.KEY_NONE);
        layerInc = key("layerInc", Keyboard.KEY_NONE);
        layerDec = key("layerDec", Keyboard.KEY_NONE);
        layerToggle = key("layerToggle", Keyboard.KEY_NONE);
        toggleAll = key("toggleAll", Keyboard.KEY_NONE);
        renderToggle = key("renderToggle", Keyboard.KEY_NONE);
        moveHere = key("moveHere", Keyboard.KEY_NONE);
        forward = key("forward", Keyboard.KEY_NONE);
        back = key("back", Keyboard.KEY_NONE);
        left = key("left", Keyboard.KEY_NONE);
        right = key("right", Keyboard.KEY_NONE);
        up = key("up", Keyboard.KEY_NONE);
        down = key("down", Keyboard.KEY_NONE);
        printerToggle = key("printerToggle", Keyboard.KEY_NONE);
        pickBlock = key("pickBlock", Keyboard.KEY_NONE);
        load = key("load", Keyboard.KEY_DIVIDE);
        easyPlace = key("easyPlace", Keyboard.KEY_NONE);
        markers = key("markers", Keyboard.KEY_NONE);
    }

    private static KeyBinding key(String name, int code) {
        KeyBinding k = new KeyBinding("projectbench.key." + name, KeyConflictContext.IN_GAME, code, CATEGORY);
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    @SubscribeEvent
    public static void onKey(InputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (save == null || mc.player == null || mc.currentScreen != null) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        boolean blueprint = held.getItem() instanceof ItemBlueprint && ItemBlueprint.getSurveyName(held) != null;
        boolean placed = blueprint && ItemBlueprint.isPlaced(held);
        // Presses are always taken off the queue, so keys pressed without the item don't fire later.
        while (save.isPressed()) {
            if (held.getItem() instanceof ItemSurveyor) {
                mc.displayGuiScreen(new GuiSurveySave(null));
                return;
            }
        }
        while (control.isPressed()) {
            if (blueprint) {
                mc.displayGuiScreen(new GuiBlueprintControl(null));
                return;
            }
        }
        while (materials.isPressed()) {
            if (blueprint) {
                mc.displayGuiScreen(new GuiBlueprintMaterials(null));
                return;
            }
        }
        if (activePlan.isPressed()) {
            mc.displayGuiScreen(new GuiActivePlan(null));
            return;
        }
        while (guide.isPressed()) {
            BuildGuide.cycle();
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(BuildGuide.label()), true);
        }
        while (layerInc.isPressed()) {
            if (blueprint) {
                send(Action.LAYER_UP, 0);
            }
        }
        while (layerDec.isPressed()) {
            if (blueprint) {
                send(Action.LAYER_DOWN, 0);
            }
        }
        while (layerToggle.isPressed()) {
            if (blueprint) {
                send(Action.LAYER_MODE, 0);
            }
        }
        while (toggleAll.isPressed()) {
            boolean hidden = GhostRenderer.toggleAll();
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                    hidden ? "Project Bench previews hidden" : "Project Bench previews enabled"), true);
        }
        while (renderToggle.isPressed()) {
            if (placed) {
                send(Action.TOGGLE_HIDE, 0);
            }
        }
        while (moveHere.isPressed()) {
            if (blueprint) {
                BlockPos p = GuiBlueprintControl.moveHere(held);
                send(Action.SET_ANCHOR, p.getX(), p.getY(), p.getZ());
            }
        }
        EnumFacing facing = mc.player.getHorizontalFacing();
        while (forward.isPressed()) {
            nudge(placed, facing);
        }
        while (back.isPressed()) {
            nudge(placed, facing.getOpposite());
        }
        while (left.isPressed()) {
            nudge(placed, facing.rotateYCCW());
        }
        while (right.isPressed()) {
            nudge(placed, facing.rotateY());
        }
        while (up.isPressed()) {
            nudge(placed, EnumFacing.UP);
        }
        while (down.isPressed()) {
            nudge(placed, EnumFacing.DOWN);
        }
        while (printerToggle.isPressed()) {
            tekxit.projectbench.client.printer.Printer.toggle();
        }
        while (pickBlock.isPressed()) {
            PickBlock.pick(mc);
        }
        while (load.isPressed()) {
            mc.displayGuiScreen(new GuiSchematicLoad(null));
        }
        while (easyPlace.isPressed()) {
            tekxit.projectbench.PBConfig.easyPlace = !tekxit.projectbench.PBConfig.easyPlace;
            tekxit.projectbench.PBConfig.save();
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(tekxit.projectbench.PBConfig.easyPlace
                    ? "projectbench.message.easyplace.on" : "projectbench.message.easyplace.off"), true);
        }
        while (markers.isPressed()) {
            tekxit.projectbench.PBConfig.showMarkers = !tekxit.projectbench.PBConfig.showMarkers;
            tekxit.projectbench.PBConfig.save();
        }
    }

    private static void nudge(boolean active, EnumFacing dir) {
        if (active) {
            send(Action.NUDGE, dir.getIndex());
        }
    }

    static void send(Action action, int arg) {
        ProjectBench.NETWORK.sendToServer(new PacketBlueprintAction(action, arg));
    }

    static void send(Action action, int a, int b, int c) {
        ProjectBench.NETWORK.sendToServer(new PacketBlueprintAction(action, a, b, c));
    }
}
