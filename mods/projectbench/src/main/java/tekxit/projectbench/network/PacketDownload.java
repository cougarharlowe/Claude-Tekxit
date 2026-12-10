package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Server to client: a plan as a ".schematic" file for the player's own schematics folder (Schematica's download). */
public class PacketDownload implements IMessage {

    public static final int PART_SIZE = 30000;

    public String name = "";
    public int part;
    public int total;
    public byte[] data = new byte[0];

    public PacketDownload() {
    }

    public PacketDownload(String name, int part, int total, byte[] data) {
        this.name = name;
        this.part = part;
        this.total = total;
        this.data = data;
    }

    /** Server side: send a whole file. */
    public static void send(EntityPlayerMP player, String name, byte[] bytes) {
        int total = Math.max(1, (bytes.length + PART_SIZE - 1) / PART_SIZE);
        for (int i = 0; i < total; i++) {
            int from = i * PART_SIZE;
            int to = Math.min(bytes.length, from + PART_SIZE);
            ProjectBench.NETWORK.sendTo(new PacketDownload(name, i, total, Arrays.copyOfRange(bytes, from, to)), player);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        name = ByteBufUtils.readUTF8String(buf);
        part = buf.readInt();
        total = buf.readInt();
        int len = buf.readInt();
        if (len < 0 || len > PART_SIZE) {
            throw new IllegalArgumentException("Bad download part length " + len);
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

    private static final Map<String, byte[][]> PARTS = new HashMap<>();

    public static class Handler implements IMessageHandler<PacketDownload, IMessage> {
        @Override
        public IMessage onMessage(PacketDownload msg, MessageContext ctx) {
            if (msg.total <= 0 || msg.total > 4096 || msg.part < 0 || msg.part >= msg.total) {
                return null;
            }
            synchronized (PARTS) {
                byte[][] parts = PARTS.get(msg.name);
                if (parts == null || parts.length != msg.total) {
                    parts = new byte[msg.total][];
                    PARTS.put(msg.name, parts);
                }
                parts[msg.part] = msg.data;
                for (byte[] p : parts) {
                    if (p == null) {
                        return null;
                    }
                }
                PARTS.remove(msg.name);
                ByteArrayOutputStream all = new ByteArrayOutputStream();
                for (byte[] p : parts) {
                    all.write(p, 0, p.length);
                }
                ProjectBench.proxy.handleDownload(msg.name, all.toByteArray());
            }
            return null;
        }
    }
}
