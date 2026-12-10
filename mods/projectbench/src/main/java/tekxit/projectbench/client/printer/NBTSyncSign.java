// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.client.CPacketUpdateSign;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import java.util.Arrays;

public class NBTSyncSign extends NBTSync {
    @Override
    public boolean execute(final EntityPlayer player, final NBTTagCompound want, final World mcWorld, final BlockPos mcPos) {
        final TileEntity mcTileEntity = mcWorld.getTileEntity(mcPos);

        if (mcTileEntity instanceof TileEntitySign) {
            final ITextComponent[] signText = new ITextComponent[4];
            for (int i = 0; i < 4; i++) {
                ITextComponent line = null;
                try {
                    line = ITextComponent.Serializer.jsonToComponent(want.getString("Text" + (i + 1)));
                } catch (RuntimeException e) {
                    // not JSON: plain text
                }
                signText[i] = line != null ? line : new TextComponentString(want.getString("Text" + (i + 1)));
            }
            final ITextComponent[] mcSignText = ((TileEntitySign) mcTileEntity).signText;

            if (!Arrays.equals(signText, mcSignText)) {
                return sendPacket(new CPacketUpdateSign(mcPos, signText));
            }
        }

        return false;
    }
}
