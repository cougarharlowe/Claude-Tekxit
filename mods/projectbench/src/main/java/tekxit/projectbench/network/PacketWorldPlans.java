package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.plan.WorldPlan;

import java.util.ArrayList;
import java.util.List;

/** Server to client: every world plan (where it goes, shown or not, which layers). Sent at login and on every change. */
public class PacketWorldPlans implements IMessage {

    private static final int MAX_PLANS = 512;

    public List<WorldPlan> plans = new ArrayList<>();

    public PacketWorldPlans() {
    }

    public PacketWorldPlans(List<WorldPlan> plans) {
        this.plans = plans;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readInt();
        if (n < 0 || n > MAX_PLANS) {
            throw new IllegalArgumentException("Bad world plan count " + n);
        }
        plans = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            plans.add(WorldPlan.read(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int n = Math.min(plans.size(), MAX_PLANS);
        buf.writeInt(n);
        for (int i = 0; i < n; i++) {
            plans.get(i).write(buf);
        }
    }

    public static class Handler implements IMessageHandler<PacketWorldPlans, IMessage> {
        @Override
        public IMessage onMessage(PacketWorldPlans msg, MessageContext ctx) {
            ProjectBench.proxy.handleWorldPlans(msg.plans);
            return null;
        }
    }
}
