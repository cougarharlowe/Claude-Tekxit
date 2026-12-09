package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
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
import tekxit.projectbench.network.PacketBlueprintAction;
import tekxit.projectbench.network.PacketBlueprintAction.Action;

/**
 * Moving a placed blueprint while holding it: arrow keys move it away from / towards / left /
 * right of you, Page Up and Page Down raise and lower it, [ and ] step through its layers.
 * All can be changed under Options, Controls, "Project Bench".
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class KeyHandler {

    private static final String CATEGORY = "key.categories.projectbench";

    private static KeyBinding forward;
    private static KeyBinding back;
    private static KeyBinding left;
    private static KeyBinding right;
    private static KeyBinding up;
    private static KeyBinding down;
    private static KeyBinding layerUp;
    private static KeyBinding layerDown;

    private KeyHandler() {
    }

    static void register() {
        forward = key("forward", Keyboard.KEY_UP);
        back = key("back", Keyboard.KEY_DOWN);
        left = key("left", Keyboard.KEY_LEFT);
        right = key("right", Keyboard.KEY_RIGHT);
        up = key("up", Keyboard.KEY_PRIOR);
        down = key("down", Keyboard.KEY_NEXT);
        layerUp = key("layer_up", Keyboard.KEY_RBRACKET);
        layerDown = key("layer_down", Keyboard.KEY_LBRACKET);
    }

    private static KeyBinding key(String name, int code) {
        KeyBinding k = new KeyBinding("key.projectbench." + name, KeyConflictContext.IN_GAME, code, CATEGORY);
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (forward == null || mc.player == null || mc.currentScreen != null) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        // Presses are always taken off the queue, so keys pressed without a blueprint don't fire later.
        boolean active = held.getItem() instanceof ItemBlueprint && ItemBlueprint.isPlaced(held);
        EnumFacing facing = mc.player.getHorizontalFacing();
        while (forward.isPressed()) {
            nudge(active, facing);
        }
        while (back.isPressed()) {
            nudge(active, facing.getOpposite());
        }
        while (left.isPressed()) {
            nudge(active, facing.rotateYCCW());
        }
        while (right.isPressed()) {
            nudge(active, facing.rotateY());
        }
        while (up.isPressed()) {
            nudge(active, EnumFacing.UP);
        }
        while (down.isPressed()) {
            nudge(active, EnumFacing.DOWN);
        }
        while (layerUp.isPressed()) {
            if (active) {
                send(Action.LAYER_UP, 0);
            }
        }
        while (layerDown.isPressed()) {
            if (active) {
                send(Action.LAYER_DOWN, 0);
            }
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
}
