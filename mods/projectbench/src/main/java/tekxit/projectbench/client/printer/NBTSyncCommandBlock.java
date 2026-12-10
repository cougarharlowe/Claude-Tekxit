// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.CPacketCustomPayload;
import net.minecraft.tileentity.CommandBlockBaseLogic;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class NBTSyncCommandBlock extends NBTSync {
    @Override
    public boolean execute(final EntityPlayer player, final NBTTagCompound want, final World mcWorld, final BlockPos mcPos) {
        final TileEntity mcTileEntity = mcWorld.getTileEntity(mcPos);

        if (mcTileEntity instanceof TileEntityCommandBlock && want.hasKey("Command")) {
            final String command = want.getString("Command");
            final CommandBlockBaseLogic mcCommandBlockLogic = ((TileEntityCommandBlock) mcTileEntity).getCommandBlockLogic();

            if (!command.equals(mcCommandBlockLogic.getCommand())) {
                final PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer());

                packetBuffer.writeByte(mcCommandBlockLogic.getCommandBlockType());
                mcCommandBlockLogic.fillInInfo(packetBuffer);
                packetBuffer.writeString(command);
                packetBuffer.writeBoolean(mcCommandBlockLogic.shouldTrackOutput());

                return sendPacket(new CPacketCustomPayload("MC|AdvCdm", packetBuffer));
            }
        }

        return false;
    }
}
