package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.projectbench.block.TileProjectionBench;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Tells ComputerCraft that a Projection Bench is a peripheral ("projection_bench"). */
public class ProjectorProvider implements IPeripheralProvider {
    @Nullable
    @Override
    public IPeripheral getPeripheral(@Nonnull World world, @Nonnull BlockPos pos, @Nonnull EnumFacing side) {
        TileEntity te = world.getTileEntity(pos);
        return te instanceof TileProjectionBench ? new ProjectorPeripheral((TileProjectionBench) te) : null;
    }
}
