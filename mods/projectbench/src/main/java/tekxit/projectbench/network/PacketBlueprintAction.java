package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.item.ItemBlueprint;

/** Client to server: adjust the placed blueprint in the main hand. */
public class PacketBlueprintAction implements IMessage {

    public enum Action { ROTATE, MIRROR, NUDGE, LAYER_UP, LAYER_DOWN, LAYER_ALL, REMOVE }

    private Action action = Action.ROTATE;
    private int arg;

    public PacketBlueprintAction() {
    }

    public PacketBlueprintAction(Action action, int arg) {
        this.action = action;
        this.arg = arg;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int a = buf.readByte();
        Action[] all = Action.values();
        action = a >= 0 && a < all.length ? all[a] : Action.ROTATE;
        arg = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        buf.writeByte(arg);
    }

    public static class Handler implements IMessageHandler<PacketBlueprintAction, IMessage> {
        @Override
        public IMessage onMessage(PacketBlueprintAction msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                ItemStack stack = player.getHeldItemMainhand();
                if (!(stack.getItem() instanceof ItemBlueprint)) {
                    return;
                }
                switch (msg.action) {
                    case ROTATE:
                        ItemBlueprint.rotate(stack, player);
                        break;
                    case MIRROR:
                        ItemBlueprint.toggleMirror(stack, player);
                        break;
                    case NUDGE:
                        if (msg.arg >= 0 && msg.arg < 6) {
                            ItemBlueprint.nudge(stack, EnumFacing.byIndex(msg.arg));
                        }
                        break;
                    case LAYER_UP:
                        ItemBlueprint.changeLayer(stack, 1, player);
                        break;
                    case LAYER_DOWN:
                        ItemBlueprint.changeLayer(stack, -1, player);
                        break;
                    case LAYER_ALL:
                        ItemBlueprint.setLayer(stack, -1, player);
                        break;
                    case REMOVE:
                        ItemBlueprint.remove(stack, player);
                        break;
                    default:
                        break;
                }
            });
            return null;
        }
    }
}
