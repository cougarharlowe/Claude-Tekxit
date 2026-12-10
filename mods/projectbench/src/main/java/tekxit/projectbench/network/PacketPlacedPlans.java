package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.plan.PlacedPlan;

import java.util.ArrayList;
import java.util.List;

/** Server to client: every plan shown in the world (the whole list, each time it changes). */
public class PacketPlacedPlans implements IMessage {

    public List<PlacedPlan> plans = new ArrayList<>();

    public PacketPlacedPlans() {
    }

    public PacketPlacedPlans(List<PlacedPlan> plans) {
        this.plans = plans;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readShort();
        if (n < 0 || n > 1024) {
            throw new IllegalArgumentException("Bad plan count " + n);
        }
        plans = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            plans.add(PlacedPlan.read(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeShort(plans.size());
        for (PlacedPlan p : plans) {
            p.write(buf);
        }
    }

    public static class Handler implements IMessageHandler<PacketPlacedPlans, IMessage> {
        @Override
        public IMessage onMessage(PacketPlacedPlans msg, MessageContext ctx) {
            ProjectBench.proxy.handlePlacedPlans(msg.plans);
            return null;
        }
    }
}
