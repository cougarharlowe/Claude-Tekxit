package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.items.ItemStackHandler;
import tekxit.projectbench.ModContent;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.block.TileProjectBench;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.survey.SurveyStore;
import tekxit.projectbench.survey.SurveySummary;

/** Client to server: print the chosen survey at the bench whose screen is open. */
public class PacketBenchPrint implements IMessage {

    private String name = "";

    public PacketBenchPrint() {
    }

    public PacketBenchPrint(String name) {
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

    public static class Handler implements IMessageHandler<PacketBenchPrint, IMessage> {
        @Override
        public IMessage onMessage(PacketBenchPrint msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> print(player, msg.name));
            return null;
        }

        private static void print(EntityPlayerMP player, String rawName) {
            if (!(player.openContainer instanceof ContainerProjectBench)) {
                return;
            }
            ContainerProjectBench container = (ContainerProjectBench) player.openContainer;
            if (!container.canInteractWith(player)) {
                return;
            }
            TileProjectBench tile = container.getTile();
            String name = SurveyStore.cleanName(rawName);
            SurveySummary summary = name == null ? null : SurveyStore.summary(name);
            if (summary == null) {
                tell(player, TextFormatting.RED + "That survey no longer exists.");
                return;
            }
            ItemStackHandler inv = tile.getInventory();
            int cost = summary.circuitCost(PBConfig.blocksPerCircuit);
            ItemStack blank = inv.getStackInSlot(TileProjectBench.SLOT_BLANK);
            ItemStack circuits = inv.getStackInSlot(TileProjectBench.SLOT_CIRCUITS);
            // Creative players print for free (no blank, no circuits), so builds can be tried anywhere.
            boolean free = player.capabilities.isCreativeMode;
            if (!free && (blank.getItem() != ModContent.BLANK_BLUEPRINT || blank.isEmpty())) {
                tell(player, TextFormatting.RED + "Put a Blank Blueprint in the first slot.");
                return;
            }
            if (!free && (!TileProjectBench.isBasicCircuit(circuits) || circuits.getCount() < cost)) {
                tell(player, TextFormatting.RED + "This blueprint needs " + cost + " basic circuit" + (cost == 1 ? "" : "s") + " in the second slot.");
                return;
            }
            if (!inv.getStackInSlot(TileProjectBench.SLOT_OUTPUT).isEmpty()) {
                tell(player, TextFormatting.RED + "Take the last blueprint out first.");
                return;
            }
            if (!free) {
                blank.shrink(1);
                circuits.shrink(cost);
                inv.setStackInSlot(TileProjectBench.SLOT_BLANK, blank);
                inv.setStackInSlot(TileProjectBench.SLOT_CIRCUITS, circuits);
            }

            ItemStack out = new ItemStack(ModContent.BLUEPRINT);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(ItemBlueprint.SURVEY, summary.name);
            tag.setString("Author", summary.author);
            tag.setInteger("SizeX", summary.sizeX);
            tag.setInteger("SizeY", summary.sizeY);
            tag.setInteger("SizeZ", summary.sizeZ);
            tag.setInteger("Blocks", summary.blocks);
            tag.setInteger("Machines", summary.machines);
            out.setTagCompound(tag);
            inv.setStackInSlot(TileProjectBench.SLOT_OUTPUT, out);
            tile.setSelectedSurvey(summary.name);
            container.detectAndSendChanges();
        }

        private static void tell(EntityPlayerMP player, String text) {
            player.sendMessage(new TextComponentString(text));
        }
    }
}
