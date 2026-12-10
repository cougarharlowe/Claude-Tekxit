package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.ComputerCraftAPI;
import net.minecraft.tileentity.TileEntity;
import tekxit.projectbench.block.TileProjectionBench;

/** Loaded only when ComputerCraft (CC: Tweaked) is installed. */
public final class CCCompat {

    private CCCompat() {
    }

    public static void register() {
        ComputerCraftAPI.registerPeripheralProvider((world, pos, side) -> {
            TileEntity te = world.getTileEntity(pos);
            return te instanceof TileProjectionBench ? new ProjectionPeripheral((TileProjectionBench) te) : null;
        });
    }
}
