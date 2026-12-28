package tekxit.turtlelens;

import dan200.computercraft.api.AbstractTurtleUpgrade;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.shared.peripheral.modem.ModemState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;

/**
 * The Lens Modem upgrade. It is an ender (advanced) modem, so rednet and the fleet protocol keep working,
 * and the same peripheral adds the lens methods. That matters because a mining turtle has only two upgrade
 * slots: a pickaxe on one side and this on the other. On the turtle it looks like CC's own ender modem.
 */
public class LensUpgrade extends AbstractTurtleUpgrade {

    public LensUpgrade() {
        super(new ResourceLocation(Tags.MOD_ID, "lens_modem"), -1, TurtleUpgradeType.Peripheral,
            "upgrade.turtlelens.lens_modem.adjective", new ItemStack(ModItems.LENS));
    }

    @Override
    public IPeripheral createPeripheral(@Nonnull ITurtleAccess turtle, @Nonnull TurtleSide side) {
        return new LensPeripheral(turtle);
    }

    @Override
    public void update(@Nonnull ITurtleAccess turtle, @Nonnull TurtleSide side) {
        if (turtle.getWorld().isRemote) return;
        IPeripheral peripheral = turtle.getPeripheral(side);
        if (peripheral instanceof LensPeripheral) {
            ModemState state = ((LensPeripheral) peripheral).getModemState();
            if (state.pollChanged()) {
                turtle.getUpgradeNBTData(side).setBoolean("active", state.isOpen());
                turtle.updateUpgradeNBTData(side);
            }
        }
    }

    @Nonnull
    @Override
    @SideOnly(Side.CLIENT)
    public Pair<IBakedModel, Matrix4f> getModel(@Nullable ITurtleAccess turtle, @Nonnull TurtleSide side) {
        boolean active = false;
        if (turtle != null) {
            NBTTagCompound nbt = turtle.getUpgradeNBTData(side);
            active = nbt.hasKey("active") && nbt.getBoolean("active");
        }
        String name = "computercraft:advanced_turtle_modem_" + (active ? "on" : "off") + "_" + (side == TurtleSide.Left ? "left" : "right");
        ModelManager models = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getModelManager();
        return Pair.of(models.getModel(new ModelResourceLocation(name, "inventory")), null);
    }
}
