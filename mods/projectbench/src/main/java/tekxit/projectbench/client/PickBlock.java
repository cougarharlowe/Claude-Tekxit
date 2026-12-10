package tekxit.projectbench.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

/**
 * Schematica's "pick block" key: the ghost block you're looking at goes into your hand (creative),
 * or the hotbar switches to it (survival, when you carry it).
 */
public final class PickBlock {

    private PickBlock() {
    }

    public static void pick(Minecraft mc) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        Vec3d eye = mc.player.getPositionEyes(1.0F);
        Vec3d look = mc.player.getLook(1.0F);
        double reach = mc.playerController.getBlockReachDistance();
        BlockPos last = null;
        for (double d = 0.0D; d <= reach; d += 0.05D) {
            BlockPos at = new BlockPos(eye.add(look.scale(d)));
            if (at.equals(last)) {
                continue;
            }
            last = at;
            if (!mc.world.isAirBlock(at) && !mc.world.getBlockState(at).getBlock().isReplaceable(mc.world, at)) {
                return; // a real block is in the way, vanilla pick block handles that
            }
            for (GhostRenderer.Ghost g : GhostRenderer.all()) {
                Survey s = ClientSurveyCache.get(g.getSurvey());
                Placement p = g.getPlacement();
                if (s == null || p.sizeX != s.sizeX || p.sizeY != s.sizeY || p.sizeZ != s.sizeZ) {
                    continue;
                }
                int[] local = p.fromWorld(at);
                if (local == null || !g.showLayer(local[1])) {
                    continue;
                }
                IBlockState want = s.getState(local[0], local[1], local[2]);
                if (Survey.isIgnored(want) || want.getBlock() == Blocks.AIR) {
                    continue;
                }
                int pi = s.blocks[s.index(local[0], local[1], local[2])];
                give(mc, s.paletteItems.containsKey(pi) ? s.itemFor(pi) : MaterialList.itemFor(p.transform(want)));
                return;
            }
        }
    }

    private static void give(Minecraft mc, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        InventoryPlayer inv = mc.player.inventory;
        if (mc.playerController.isInCreativeMode()) {
            inv.setPickedItemStack(stack.copy());
            mc.playerController.sendSlotPacket(mc.player.getHeldItemMainhand(), 36 + inv.currentItem);
            return;
        }
        int slot = inv.getSlotFor(stack);
        if (slot >= 0) {
            if (InventoryPlayer.isHotbar(slot)) {
                inv.currentItem = slot;
            } else {
                mc.playerController.pickItem(slot);
            }
        }
    }
}
