package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;

/** Server to client: one piece of a survey's blocks (compressed), for ghost blocks and material lists. */
public class PacketSurveyPart implements IMessage {

    public static final int PART_SIZE = 30000;

    public String name = "";
    public int part;
    public int total;
    public byte[] data = new byte[0];

    public PacketSurveyPart() {
    }

    public PacketSurveyPart(String name, int part, int total, byte[] data) {
        this.name = name;
        this.part = part;
        this.total = total;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        name = ByteBufUtils.readUTF8String(buf);
        part = buf.readInt();
        total = buf.readInt();
        int len = buf.readInt();
        if (len < 0 || len > PART_SIZE) {
            throw new IllegalArgumentException("Bad survey part length " + len);
        }
        data = new byte[len];
        buf.readBytes(data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
        buf.writeInt(part);
        buf.writeInt(total);
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    public static class Handler implements IMessageHandler<PacketSurveyPart, IMessage> {
        @Override
        public IMessage onMessage(PacketSurveyPart msg, MessageContext ctx) {
            ProjectBench.proxy.handleSurveyPart(msg);
            return null;
        }
    }
}
