package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.plan.Markers;

import java.util.ArrayList;
import java.util.List;

/** Server to client: every no-dig zone, waypoint and label, for drawing them. */
public class PacketMarkers implements IMessage {

    public List<Markers.Mark> marks = new ArrayList<>();

    public PacketMarkers() {
    }

    public PacketMarkers(List<Markers.Mark> marks) {
        this.marks = marks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readShort();
        marks = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            marks.add(Markers.Mark.read(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeShort(marks.size());
        for (Markers.Mark m : marks) {
            m.write(buf);
        }
    }

    public static class Handler implements IMessageHandler<PacketMarkers, IMessage> {
        @Override
        public IMessage onMessage(PacketMarkers message, MessageContext ctx) {
            ProjectBench.proxy.handleMarkers(message.marks);
            return null;
        }
    }
}
