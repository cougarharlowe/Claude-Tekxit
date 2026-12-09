package tekxit.projectbench.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import tekxit.projectbench.ProjectBench;

import javax.annotation.Nullable;

/**
 * Simulation Station: put a Planning Document in and the plan floats above the station in 3D, with
 * the flow moving through its pipes and the bottlenecks in red. Right-click to see the numbers on
 * the map (read-only; edit on a Planning Bench or with the document in hand).
 */
public class BlockSimulationStation extends BlockDocumentHolder {

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.75D, 1.0D);

    public BlockSimulationStation() {
        super(Material.IRON);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.4F);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileSimulationStation();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Override
    protected void open(World world, BlockPos pos, EntityPlayer player) {
        ProjectBench.proxy.openSimulation(pos);
    }

    @Override
    protected String emptyMessage() {
        return "Put a Planning Document in: right-click with it.";
    }
}
