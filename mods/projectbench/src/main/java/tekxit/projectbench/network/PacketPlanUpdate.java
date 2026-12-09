package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.block.TilePlanningBench;
import tekxit.projectbench.item.ItemPlanningDocument;
import tekxit.projectbench.sim.Plan;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;

/**
 * Client to server: an edited plan (gzipped NBT, under 30 KB), for the Planning Document in the
 * player's main hand, off hand, or on a Planning Bench within reach.
 */
public class PacketPlanUpdate implements IMessage {

    private static final byte MAIN_HAND = 0;
    private static final byte OFF_HAND = 1;
    private static final byte BENCH = 2;

    public static final int MAX_BYTES = 30000;

    private byte target;
    private BlockPos pos = BlockPos.ORIGIN;
    private NBTTagCompound plan;

    public PacketPlanUpdate() {
    }

    private PacketPlanUpdate(byte target, BlockPos pos, NBTTagCompound plan) {
        this.target = target;
        this.pos = pos;
        this.plan = plan;
    }

    public static PacketPlanUpdate forHand(EnumHand hand, NBTTagCompound plan) {
        return new PacketPlanUpdate(hand == EnumHand.OFF_HAND ? OFF_HAND : MAIN_HAND, BlockPos.ORIGIN, plan);
    }

    public static PacketPlanUpdate forBench(BlockPos pos, NBTTagCompound plan) {
        return new PacketPlanUpdate(BENCH, pos, plan);
    }

    /** The plan as gzipped bytes, or null if it is too big to send. */
    public static byte[] pack(NBTTagCompound plan) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed(plan, bytes);
            byte[] b = bytes.toByteArray();
            return b.length > MAX_BYTES ? null : b;
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        target = buf.readByte();
        pos = BlockPos.fromLong(buf.readLong());
        int len = buf.readInt();
        if (len <= 0 || len > MAX_BYTES || len > buf.readableBytes()) {
            plan = null;
            return;
        }
        byte[] b = new byte[len];
        buf.readBytes(b);
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(b)))) {
            plan = CompressedStreamTools.read(in, new NBTSizeTracker(2_097_152L));
        } catch (Exception e) {
            plan = null;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(target);
        buf.writeLong(pos.toLong());
        byte[] b = plan == null ? null : pack(plan);
        if (b == null) {
            buf.writeInt(0);
        } else {
            buf.writeInt(b.length);
            buf.writeBytes(b);
        }
    }

    /** Re-read through Plan so the limits (machine and pipe counts, name lengths) apply. */
    private static NBTTagCompound clean(NBTTagCompound tag) {
        Plan p = Plan.read(tag);
        if (p.title.length() > 40) {
            p.title = p.title.substring(0, 40);
        }
        return p.write();
    }

    public static class Handler implements IMessageHandler<PacketPlanUpdate, IMessage> {
        @Override
        public IMessage onMessage(PacketPlanUpdate msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (msg.plan == null) {
                    return;
                }
                if (msg.target == BENCH) {
                    WorldServer world = player.getServerWorld();
                    if (!world.isBlockLoaded(msg.pos) || player.getDistanceSqToCenter(msg.pos) > 64.0D) {
                        return;
                    }
                    TileEntity te = world.getTileEntity(msg.pos);
                    if (!(te instanceof TilePlanningBench) || !((TilePlanningBench) te).hasDocument()) {
                        return;
                    }
                    TilePlanningBench bench = (TilePlanningBench) te;
                    ItemStack doc = bench.getDocument().copy();
                    ItemPlanningDocument.setPlan(doc, clean(msg.plan));
                    bench.setDocument(doc);
                    return;
                }
                ItemStack stack = player.getHeldItem(msg.target == OFF_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
                if (!(stack.getItem() instanceof ItemPlanningDocument)) {
                    return;
                }
                ItemPlanningDocument.setPlan(stack, clean(msg.plan));
                player.inventoryContainer.detectAndSendChanges();
            });
            return null;
        }
    }
}
