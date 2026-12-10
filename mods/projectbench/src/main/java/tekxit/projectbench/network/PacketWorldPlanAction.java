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
import tekxit.projectbench.plan.WorldPlanStore;

/** Client to server, from the Projection Bench screen: show or hide a world plan for everyone. */
public class PacketWorldPlanAction implements IMessage {

    public static final int HIDE = 0;
    public static final int SHOW = 1;

    private long bench;
    private String name = "";
    private int action;

    public PacketWorldPlanAction() {
    }

    public PacketWorldPlanAction(BlockPos bench, String name, int action) {
        this.bench = bench.toLong();
        this.name = name;
        this.action = action;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        bench = buf.readLong();
        name = ByteBufUtils.readUTF8String(buf);
        action = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(bench);
        ByteBufUtils.writeUTF8String(buf, name.length() > 64 ? name.substring(0, 64) : name);
        buf.writeByte(action);
    }

    public static class Handler implements IMessageHandler<PacketWorldPlanAction, IMessage> {
        @Override
        public IMessage onMessage(PacketWorldPlanAction msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                BlockPos p = BlockPos.fromLong(msg.bench);
                if (!player.world.isBlockLoaded(p) || player.getDistanceSqToCenter(p) > 64.0D) {
                    return;
                }
                TileEntity te = player.world.getTileEntity(p);
                if (!(te instanceof TileProjectionBench)) {
                    return;
                }
                if (msg.action == SHOW || msg.action == HIDE) {
                    WorldPlanStore.setShown(msg.name, msg.action == SHOW, player.getName());
                }
            });
            return null;
        }
    }
}
