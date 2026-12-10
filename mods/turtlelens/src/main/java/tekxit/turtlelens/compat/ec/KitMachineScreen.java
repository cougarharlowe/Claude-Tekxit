package tekxit.turtlelens.compat.ec;

import com.zuxelus.energycontrol.api.IItemKit;
import com.zuxelus.energycontrol.api.ItemStackHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Right-click a machine with the kit to turn it into a Machine Screen Card for that machine. */
public class KitMachineScreen implements IItemKit {

    public static final int ID = 70;

    @Override
    public int getDamage() {
        return ID;
    }

    @Override
    public String getName() {
        return "turtlelens:lens_kit_screen";
    }

    @Override
    public String getUnlocalizedName() {
        return "item.turtlelens.lens_kit_screen";
    }

    @Override
    public ItemStack getSensorCard(ItemStack kit, Item cardItem, EntityPlayer player, World world, BlockPos pos, EnumFacing side) {
        if (world.getTileEntity(pos) == null) return ItemStack.EMPTY;
        ItemStack card = new ItemStack(cardItem, 1, CardMachineScreen.ID);
        ItemStackHelper.setCoordinates(card, pos);
        return card;
    }

    @Override
    public Object[] getRecipe() {
        return null;
    }
}
