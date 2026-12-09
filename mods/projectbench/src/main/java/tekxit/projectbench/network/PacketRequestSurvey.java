package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.survey.SurveyStore;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client to server: send me this survey's blocks. At most one request per survey per player every 5 seconds. */
public class PacketRequestSurvey implements IMessage {

    private static final Map<String, Long> LAST = new HashMap<>();

    private String name = "";

    public PacketRequestSurvey() {
    }

    public PacketRequestSurvey(String name) {
        this.name = name;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        name = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
    }

    public static class Handler implements IMessageHandler<PacketRequestSurvey, IMessage> {
        @Override
        public IMessage onMessage(PacketRequestSurvey msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> send(player, msg.name));
            return null;
        }

        private static void send(EntityPlayerMP player, String rawName) {
            String name = SurveyStore.cleanName(rawName);
            if (name == null) {
                return;
            }
            UUID id = player.getUniqueID();
            String key = id + "/" + name;
            long now = System.currentTimeMillis();
            Long last = LAST.get(key);
            if (last != null && now - last < 5000L) {
                return;
            }
            LAST.put(key, now);
            if (LAST.size() > 2000) {
                LAST.clear();
            }
            byte[] bytes = SurveyStore.clientBytes(name);
            if (bytes == null) {
                return;
            }
            int total = (bytes.length + PacketSurveyPart.PART_SIZE - 1) / PacketSurveyPart.PART_SIZE;
            for (int i = 0; i < total; i++) {
                int from = i * PacketSurveyPart.PART_SIZE;
                int to = Math.min(bytes.length, from + PacketSurveyPart.PART_SIZE);
                ProjectBench.NETWORK.sendTo(new PacketSurveyPart(name, i, total, Arrays.copyOfRange(bytes, from, to)), player);
            }
        }
    }
}
