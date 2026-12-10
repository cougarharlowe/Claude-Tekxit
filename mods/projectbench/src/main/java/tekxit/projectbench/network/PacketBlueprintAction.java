package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.item.ItemBlueprint;

/** Client to server: adjust the blueprint in the main hand (the control screen and keys send these). */
public class PacketBlueprintAction implements IMessage {

    public enum Action { ROTATE, MIRROR, NUDGE, LAYER_UP, LAYER_DOWN, LAYER_ALL, REMOVE, SET_ANCHOR, SET_LAYER, LAYER_MODE, TOGGLE_HIDE, FLIP, TRANSFORM }

    private Action action = Action.ROTATE;
    private int a;
    private int b;
    private int c;

    public PacketBlueprintAction() {
    }

    public PacketBlueprintAction(Action action, int a) {
        this(action, a, 0, 0);
    }

    public PacketBlueprintAction(Action action, int a, int b, int c) {
        this.action = action;
        this.a = a;
        this.b = b;
        this.c = c;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int i = buf.readByte();
        Action[] all = Action.values();
        action = i >= 0 && i < all.length ? all[i] : Action.ROTATE;
        a = buf.readInt();
        b = buf.readInt();
        c = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        buf.writeInt(a);
        buf.writeInt(b);
        buf.writeInt(c);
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
                        ItemBlueprint.rotate(stack, player, msg.a < 0 ? -1 : 1);
                        break;
                    case MIRROR:
                        ItemBlueprint.flip(stack, player, false);
                        break;
                    case FLIP:
                        ItemBlueprint.flip(stack, player, msg.a == 1);
                        break;
                    case NUDGE:
                        if (msg.a >= 0 && msg.a < 6) {
                            ItemBlueprint.nudge(stack, EnumFacing.byIndex(msg.a));
                        }
                        break;
                    case SET_ANCHOR:
                        ItemBlueprint.setAnchor(stack, player, new BlockPos(msg.a, msg.b, msg.c));
                        break;
                    case LAYER_UP:
                        ItemBlueprint.changeLayer(stack, 1, player);
                        break;
                    case LAYER_DOWN:
                        ItemBlueprint.changeLayer(stack, -1, player);
                        break;
                    case SET_LAYER:
                        ItemBlueprint.setLayer(stack, msg.a, player);
                        break;
                    case LAYER_ALL:
                        ItemBlueprint.setLayerMode(stack, ItemBlueprint.LAYERS_ALL, player);
                        break;
                    case LAYER_MODE:
                        ItemBlueprint.setLayerMode(stack, (ItemBlueprint.getLayerMode(stack) + 1) % 3, player);
                        break;
                    case TOGGLE_HIDE:
                        ItemBlueprint.toggleHidden(stack, player);
                        break;
                    case TRANSFORM:
                        if (msg.b >= 0 && msg.b < 6) {
                            ItemBlueprint.transformSurvey(stack, player, msg.a == 0, EnumFacing.byIndex(msg.b));
                        }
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
