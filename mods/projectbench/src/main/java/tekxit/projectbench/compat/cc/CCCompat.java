package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.ComputerCraftAPI;
import net.minecraft.tileentity.TileEntity;
import tekxit.projectbench.block.TileProjectionBench;

/** Loaded only when ComputerCraft (CC: Tweaked) is installed. */
public final class CCCompat {

    private CCCompat() {
    }

    /** Computers attached to a Projection Bench, for alert events. */
    static final java.util.Set<dan200.computercraft.api.peripheral.IComputerAccess> ATTACHED =
            java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    public static void register() {
        tekxit.projectbench.plan.Alerts.computers = args -> {
            for (dan200.computercraft.api.peripheral.IComputerAccess c : ATTACHED) {
                try {
                    c.queueEvent("projectbench_alert", args);
                } catch (RuntimeException e) {
                    ATTACHED.remove(c); // detached in the meantime
                }
            }
        };
        ComputerCraftAPI.registerPeripheralProvider((world, pos, side) -> {
            TileEntity te = world.getTileEntity(pos);
            return te instanceof TileProjectionBench ? new ProjectionPeripheral((TileProjectionBench) te) : null;
        });
    }
}
