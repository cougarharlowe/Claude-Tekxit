package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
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

    private EasyPlace() {
    }

    private static boolean needsBlock(BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        IBlockState want = Printer.ghostWants(pos);
        return want != null && want.getBlock() != Blocks.AIR && mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!PBConfig.easyPlace || !event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || event.getEntityPlayer() != mc.player || mc.player.isSneaking() && !mc.player.getHeldItemMainhand().isEmpty()) {
            return;
        }
        BlockPos hit = event.getPos();
        BlockPos target = null;
        if (event.getFace() != null) {
            BlockPos side = hit.offset(event.getFace());
            if (needsBlock(side)) {
                target = side;
            }
        }
        if (target == null && needsBlock(hit)) {
            target = hit;
        }
        if (target == null) {
            target = alongView(mc);
        }
        if (target != null) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (!Printer.placeAt(target)) {
                mc.player.sendStatusMessage(new TextComponentTranslation("projectbench.message.easyplace.missing"), true);
            }
            return;
        }
        // Holding a block and clicking where the plan wants something else (or air): don't place it.
        if (event.getFace() != null && mc.player.getHeldItemMainhand().getItem() instanceof ItemBlock) {
            IBlockState want = Printer.ghostWants(hit.offset(event.getFace()));
            if (want != null) {
                event.setCanceled(true);
                event.setCancellationResult(EnumActionResult.FAIL);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!PBConfig.easyPlace || !event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit != RayTraceResult.Type.MISS) {
            return;
        }
        BlockPos target = alongView(mc);
        if (target != null && Printer.placeAt(target)) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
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
