package tekxit.projectbench.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.network.PacketSurveyList;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nullable;

/**
 * The Projection Bench: a half-height projector that shows a saved survey as a turning 3D
 * hologram above itself. Right-click to pick the survey and set size, turn, spin and layers.
 * Projector textures are OpenComputers' hologram projector art (public domain, CC0).
 */
public class BlockProjectionBench extends Block {

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    public BlockProjectionBench() {
        super(Material.IRON);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.5F);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileProjectionBench();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return face == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof TileProjectionBench)) {
            return false;
        }
        if (world.isRemote) {
            ProjectBench.proxy.openProjectorScreen(pos);
        } else if (player instanceof EntityPlayerMP) {
            ProjectBench.NETWORK.sendTo(new PacketSurveyList(SurveyStore.summaries()), (EntityPlayerMP) player);
        }
        return true;
    }
}
