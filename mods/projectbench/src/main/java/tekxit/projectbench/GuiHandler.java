package tekxit.projectbench;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.block.TileProjectBench;
import tekxit.projectbench.network.PacketSurveyList;
import tekxit.projectbench.survey.SurveyStore;

public class GuiHandler implements IGuiHandler {

    public static final int BENCH = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        if (id == BENCH && te instanceof TileProjectBench) {
            if (player instanceof EntityPlayerMP) {
                ProjectBench.NETWORK.sendTo(new PacketSurveyList(SurveyStore.summaries()), (EntityPlayerMP) player);
            }
            return new ContainerProjectBench(player.inventory, (TileProjectBench) te);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        if (id == BENCH && te instanceof TileProjectBench) {
            return ProjectBench.proxy.createBenchScreen(new ContainerProjectBench(player.inventory, (TileProjectBench) te));
        }
        return null;
    }
}
