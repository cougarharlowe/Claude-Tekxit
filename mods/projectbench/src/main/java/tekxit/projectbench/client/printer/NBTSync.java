// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.INetHandler;
import net.minecraft.network.Packet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Copies a block's saved data (sign text, a command block's command) onto the block the printer placed. */
public abstract class NBTSync {
    protected final Minecraft minecraft = Minecraft.getMinecraft();

    /** @param want the tile entity data the plan holds for this block */
    public abstract boolean execute(EntityPlayer player, NBTTagCompound want, World mcWorld, BlockPos mcPos);

    public final <T extends INetHandler> boolean sendPacket(final Packet<T> packet) {
        final NetHandlerPlayClient connection = this.minecraft.getConnection();
        if (connection == null) {
            return false;
        }

        connection.sendPacket(packet);
        return true;
    }
}
