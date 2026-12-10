package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.item.ItemSurveyor;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;

/** Client asks the server to save the box marked on the Surveyor's Tool in its main hand. */
public class PacketSaveSurvey implements IMessage {

    private String name = "";

    public PacketSaveSurvey() {
    }

    public PacketSaveSurvey(String name) {
        this.name = name;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        name = ByteBufUtils.readUTF8String(buf);
        if (name.length() > 64) {
            name = name.substring(0, 64);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
    }

    public static class Handler implements IMessageHandler<PacketSaveSurvey, IMessage> {
        @Override
        public IMessage onMessage(PacketSaveSurvey msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> save(player, msg.name));
            return null;
        }

        private static void save(EntityPlayerMP player, String rawName) {
            if (!tekxit.projectbench.PBConfig.saveEnabled && !player.canUseCommand(2, "")) {
                player.sendMessage(new net.minecraft.util.text.TextComponentTranslation("projectbench.message.save.disabled"));
                return;
            }
            ItemStack stack = player.getHeldItemMainhand();
            if (!(stack.getItem() instanceof ItemSurveyor)) {
                tell(player, TextFormatting.RED + "Hold the Surveyor's Tool in your main hand.");
                return;
            }
            BlockPos a = ItemSurveyor.getCorner(stack, 1);
            BlockPos b = ItemSurveyor.getCorner(stack, 2);
            int[] size = ItemSurveyor.getSize(stack);
            if (a == null || b == null || size == null) {
                tell(player, TextFormatting.RED + "Set both corners first.");
                return;
            }
            World world = player.world;
            if (ItemSurveyor.getDimension(stack) != world.provider.getDimension()) {
                tell(player, TextFormatting.RED + "Those corners are in another dimension.");
                return;
            }
            String problem = ItemSurveyor.checkSize(size);
            if (problem != null) {
                tell(player, TextFormatting.RED + problem);
                return;
            }
            BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
            BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
            if (!world.isAreaLoaded(min, max)) {
                tell(player, TextFormatting.RED + "Part of the box isn't loaded. Stand closer and try again.");
                return;
            }
            String name = SurveyStore.cleanName(rawName);
            if (name == null) {
                tell(player, TextFormatting.RED + "Give the survey a name.");
                return;
            }
            if (SurveyStore.exists(name)) {
                tell(player, TextFormatting.RED + "A survey called \"" + name + "\" already exists. Pick another name.");
                return;
            }
            try {
                long t0 = System.nanoTime();
                Survey survey = Survey.capture(world, a, b, name, player.getName());
                SurveyStore.save(survey);
                long ms = (System.nanoTime() - t0) / 1_000_000L;
                tell(player, TextFormatting.GREEN + "Saved survey \"" + name + "\": " + survey.sizeX + " x " + survey.sizeY + " x " + survey.sizeZ
                        + ", " + survey.countNonAir() + " blocks, " + survey.tiles.tagCount() + " machines and pipes, "
                        + survey.palette.size() + " kinds of block.");
                ProjectBench.LOGGER.info("{} saved survey {} ({} positions, {} blocks) in {} ms", player.getName(), name, survey.volume(), survey.countNonAir(), ms);
            } catch (Exception e) {
                ProjectBench.LOGGER.error("Saving survey {} failed", name, e);
                tell(player, TextFormatting.RED + "Saving failed: " + e.getMessage());
            }
        }

        private static void tell(EntityPlayerMP player, String text) {
            player.sendMessage(new TextComponentString(text));
        }
    }
}
