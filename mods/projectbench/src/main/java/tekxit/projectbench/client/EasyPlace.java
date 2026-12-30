package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.Tags;
import tekxit.projectbench.client.printer.Printer;

/**
 * Easy place (toggle key, or easyPlace in the config): right-click where a ghost block belongs and
 * the right block goes there, taken from your inventory and turned the right way, whatever you
 * hold. Right-clicking into the air places the first ghost block along your view. While it is on,
 * a block can't be placed where the plan wants something else.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class EasyPlace {

    private static int repeat;

    private EasyPlace() {
    }

    private static boolean needsBlock(BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        IBlockState want = Printer.ghostWants(pos);
        return want != null && want.getBlock() != Blocks.AIR && mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos);
    }

    // Forge 1.12 sends the original use packet even when RightClickBlock is cancelled.
    // Consume the physical use press before vanilla handles it. The printer's single
    // simulated click still goes through Forge's usual interaction events and checks.
    @SubscribeEvent
    public static void onInput(InputEvent event) {
        if (!PBConfig.easyPlace) return;
        Minecraft mc = Minecraft.getMinecraft();
        KeyBinding use = mc.gameSettings.keyBindUseItem;
        int code = event instanceof InputEvent.MouseInputEvent ? Mouse.getEventButton() - 100 : Keyboard.getEventKey();
        if (code != use.getKeyCode()) return;
        repeat = 0;
        if (!use.isKeyDown() || !canUse(mc)) return;
        if (handle(mc, true)) repeat = 4;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || repeat == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        KeyBinding use = mc.gameSettings.keyBindUseItem;
        if (!PBConfig.easyPlace || !canUse(mc) || !GameSettings.isKeyDown(use) || !use.isActiveAndMatches(use.getKeyCode())) {
            repeat = 0;
        } else if (--repeat == 0) {
            handle(mc, false);
            repeat = 4;
        }
    }

    private static boolean canUse(Minecraft mc) {
        return mc.inGameHasFocus && mc.currentScreen == null && mc.world != null && mc.player != null
                && !mc.player.isSpectator() && !mc.player.isHandActive() && !mc.player.isRowingBoat()
                && !mc.playerController.getIsHittingBlock()
                && !(mc.player.isSneaking() && !mc.player.getHeldItemMainhand().isEmpty());
    }

    private static boolean handle(Minecraft mc, boolean initial) {
        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit == RayTraceResult.Type.ENTITY) return false;
        BlockPos side = null;
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK && hit.sideHit != null) {
            BlockPos block = hit.getBlockPos();
            side = mc.world.getBlockState(block).getBlock().isReplaceable(mc.world, block) ? block : block.offset(hit.sideHit);
        }
        BlockPos target = side != null && needsBlock(side) ? side : alongView(mc);
        if (target == null && (side == null || !(mc.player.getHeldItemMainhand().getItem() instanceof ItemBlock)
                || Printer.ghostWants(side) == null)) return false;
        if (initial) {
            KeyBinding use = mc.gameSettings.keyBindUseItem;
            if (!use.isPressed()) return false;
            KeyBinding.setKeyBindState(use.getKeyCode(), false);
        }
        if (target != null && !Printer.placeAt(target) && initial) {
            mc.player.sendStatusMessage(new TextComponentTranslation("projectbench.message.easyplace.missing"), true);
        }
        return true;
    }

    /** The first spot along the view, within reach, where a ghost wants a block and there's room. */
    private static BlockPos alongView(Minecraft mc) {
        Vec3d eye = mc.player.getPositionEyes(1.0F);
        Vec3d look = mc.player.getLook(1.0F);
        double reach = mc.playerController.getBlockReachDistance();
        BlockPos last = null;
        for (double d = 0.5D; d <= reach; d += 0.1D) {
            BlockPos p = new BlockPos(eye.add(look.scale(d)));
            if (p.equals(last)) {
                continue;
            }
            last = p;
            if (needsBlock(p)) {
                return p;
            }
            if (!mc.world.isAirBlock(p) && !mc.world.getBlockState(p).getBlock().isReplaceable(mc.world, p)) {
                return null; // something solid in the way
            }
        }
        return null;
    }
}
