package tekxit.turtlelens.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.turtlelens.PhotoService;

/** Game to server: one piece of a PNG picture (pieces stay under the 32 KB packet limit), or a refusal (total -1). */
public class PacketPhotoPart implements IMessage {

    public static final int PIECE = 30000;

    public int id;
    public int index;
    public int total;
    public byte[] data;
    public String message = "";

    public PacketPhotoPart() {
    }

    public static PacketPhotoPart piece(int id, int index, int total, byte[] data) {
        PacketPhotoPart p = new PacketPhotoPart();
        p.id = id;
        p.index = index;
        p.total = total;
        p.data = data;
        return p;
    }

    public static PacketPhotoPart refusal(int id, String why) {
        PacketPhotoPart p = new PacketPhotoPart();
        p.id = id;
        p.total = -1;
        p.data = new byte[0];
        p.message = why;
        return p;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        id = buf.readInt();
        index = buf.readInt();
        total = buf.readInt();
        int n = buf.readInt();
        if (n < 0 || n > PIECE) throw new IllegalArgumentException("bad piece size " + n);
        data = new byte[n];
        buf.readBytes(data);
        message = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(id);
        buf.writeInt(index);
        buf.writeInt(total);
        buf.writeInt(data.length);
        buf.writeBytes(data);
        ByteBufUtils.writeUTF8String(buf, message == null ? "" : message);
    }

    public static class Handler implements IMessageHandler<PacketPhotoPart, IMessage> {
        @Override
        public IMessage onMessage(PacketPhotoPart message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> PhotoService.receive(player, message));
            return null;
        }
    }
}
