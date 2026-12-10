package tekxit.turtlelens.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.turtlelens.TurtleLens;

/** Server to game: "look from here and send me a picture". */
public class PacketPhotoRequest implements IMessage {

    public int id;
    public double x, y, z;
    public float yaw, pitch, fov;
    public int width, height;

    public PacketPhotoRequest() {
    }

    public PacketPhotoRequest(int id, double x, double y, double z, float yaw, float pitch, float fov, int width, int height) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.fov = fov;
        this.width = width;
        this.height = height;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        id = buf.readInt();
        x = buf.readDouble();
        y = buf.readDouble();
        z = buf.readDouble();
        yaw = buf.readFloat();
        pitch = buf.readFloat();
        fov = buf.readFloat();
        width = buf.readInt();
        height = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(id);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeFloat(fov);
        buf.writeInt(width);
        buf.writeInt(height);
    }

    public static class Handler implements IMessageHandler<PacketPhotoRequest, IMessage> {
        @Override
        public IMessage onMessage(PacketPhotoRequest message, MessageContext ctx) {
            // the client proxy moves this onto the game thread; the server proxy ignores it
            TurtleLens.proxy.handlePhotoRequest(message);
            return null;
        }
    }
}
