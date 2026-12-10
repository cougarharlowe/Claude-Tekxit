package tekxit.turtlelens.machine;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import net.minecraft.server.MinecraftServer;

/**
 * A connection that goes nowhere. Some mods send packets straight to the player who opened their screen;
 * with no connection at all that would crash, so the lens player gets this one, which drops every packet.
 */
final class LensNetHandler extends NetHandlerPlayServer {

    LensNetHandler(MinecraftServer server, EntityPlayerMP player) {
        super(server, new NetworkManager(EnumPacketDirection.SERVERBOUND), player);
    }

    @Override
    public void sendPacket(Packet<?> packet) {
    }
}
