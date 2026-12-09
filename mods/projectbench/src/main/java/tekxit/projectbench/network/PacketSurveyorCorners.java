package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.item.ItemSurveyor;

/** Client to server: set both corners of the Surveyor's Tool in the main hand (from the save screen). */
public class PacketSurveyorCorners implements IMessage {

    private long a;
    private long b;

    public PacketSurveyorCorners() {
    }

    public PacketSurveyorCorners(BlockPos a, BlockPos b) {
        this.a = a.toLong();
        this.b = b.toLong();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        a = buf.readLong();
        b = buf.readLong();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(a);
        buf.writeLong(b);
    }

    public static class Handler implements IMessageHandler<PacketSurveyorCorners, IMessage> {
        @Override
        public IMessage onMessage(PacketSurveyorCorners msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                ItemStack stack = player.getHeldItemMainhand();
                if (stack.getItem() instanceof ItemSurveyor) {
                    ItemSurveyor.setCorners(stack, player.world.provider.getDimension(), BlockPos.fromLong(msg.a), BlockPos.fromLong(msg.b));
                }
            });
            return null;
        }
    }
}
