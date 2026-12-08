package tekxit.projectbench.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Project Bench. Stage 1: right-click lists the surveys saved in this world.
 * Stage 2 adds its screen (pick a survey, print blueprints), stage 3 the hologram above it.
 */
public class BlockProjectBench extends Block {

    public BlockProjectBench() {
        super(Material.IRON);
        setHardness(5.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileProjectBench();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && hand == EnumHand.MAIN_HAND) {
            List<String> names = SurveyStore.list();
            if (names.isEmpty()) {
                player.sendMessage(new TextComponentString(TextFormatting.AQUA + "Project Bench: no surveys yet. "
                        + TextFormatting.GRAY + "Mark a build with the Surveyor's Tool and save it."));
            } else {
                player.sendMessage(new TextComponentString(TextFormatting.AQUA + "Project Bench: " + names.size()
                        + " saved survey" + (names.size() == 1 ? "" : "s") + ": " + TextFormatting.WHITE + String.join(", ", names)));
            }
        }
        return true;
    }
}
