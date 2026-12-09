package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.survey.SurveySummary;

import java.util.ArrayList;
import java.util.List;

/** Server to client: the surveys saved in this world, sent when a bench screen opens. */
public class PacketSurveyList implements IMessage {

    public List<SurveySummary> surveys = new ArrayList<>();

    public PacketSurveyList() {
    }

    public PacketSurveyList(List<SurveySummary> surveys) {
        this.surveys = surveys;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readInt();
        surveys = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            surveys.add(SurveySummary.read(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(surveys.size());
        for (SurveySummary s : surveys) {
            s.write(buf);
        }
    }

    public static class Handler implements IMessageHandler<PacketSurveyList, IMessage> {
        @Override
        public IMessage onMessage(PacketSurveyList msg, MessageContext ctx) {
            ProjectBench.proxy.handleSurveyList(msg.surveys);
            return null;
        }
    }
}
