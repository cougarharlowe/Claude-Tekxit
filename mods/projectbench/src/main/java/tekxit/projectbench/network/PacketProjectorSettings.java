package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.block.TileProjectionBench.Setting;

/** Client to server: change one setting of a Projection Bench the player is standing near. */
public class PacketProjectorSettings implements IMessage {

    private long pos;
    private int setting;
    private int value;
    private String text = "";

    public PacketProjectorSettings() {
    }

    public PacketProjectorSettings(BlockPos pos, Setting setting, int value) {
        this(pos, setting, value, "");
    }

    public PacketProjectorSettings(BlockPos pos, Setting setting, int value, String text) {
        this.pos = pos.toLong();
        this.setting = setting.ordinal();
        this.value = value;
        this.text = text == null ? "" : text;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = buf.readLong();
        setting = buf.readByte();
        value = buf.readInt();
        text = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos);
        buf.writeByte(setting);
        buf.writeInt(value);
        ByteBufUtils.writeUTF8String(buf, text.length() > 64 ? text.substring(0, 64) : text);
    }

    public static class Handler implements IMessageHandler<PacketProjectorSettings, IMessage> {
        @Override
        public IMessage onMessage(PacketProjectorSettings msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                BlockPos p = BlockPos.fromLong(msg.pos);
                Setting s = Setting.byId(msg.setting);
                if (s == null || !player.world.isBlockLoaded(p) || player.getDistanceSqToCenter(p) > 64.0D) {
                    return;
                }
                TileEntity te = player.world.getTileEntity(p);
                if (te instanceof TileProjectionBench) {
                    ((TileProjectionBench) te).apply(s, msg.value, msg.text);
                }
            });
            return null;
        }
    }
}
