package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;

/** Server to client at login: what this server lets players do (Schematica's MessageCapabilities). */
public class PacketCapabilities implements IMessage {

    public boolean printer;
    public boolean save;
    public boolean load;

    public PacketCapabilities() {
        printer = PBConfig.printerEnabled;
        save = PBConfig.saveEnabled;
        load = PBConfig.loadEnabled;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        printer = buf.readBoolean();
        save = buf.readBoolean();
        load = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(printer);
        buf.writeBoolean(save);
        buf.writeBoolean(load);
    }

    public static class Handler implements IMessageHandler<PacketCapabilities, IMessage> {
        @Override
        public IMessage onMessage(PacketCapabilities msg, MessageContext ctx) {
            ProjectBench.proxy.handleCapabilities(msg);
            return null;
        }
    }
}
