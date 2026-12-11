package tekxit.turtlelens.link;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.turtlelens.Tags;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The Lens Link: put it against a machine and connect a computer to it (touching it, or through a wired
 * modem). The computer can then see that machine's screen and work it with peripheral "lens_link".
 */
public class BlockLensLink extends Block {

    public BlockLensLink() {
        super(Material.IRON);
        setHardness(2.0f);
        setResistance(10.0f);
        setSoundType(SoundType.METAL);
        setRegistryName(Tags.MOD_ID, "lens_link");
        setTranslationKey(Tags.MOD_ID + ".lens_link");
        setCreativeTab(CreativeTabs.REDSTONE);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(@Nonnull World world, @Nonnull IBlockState state) {
        return new TileLensLink();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileLensLink) {
            TileLensLink link = (TileLensLink) te;
            for (int i = 0; i < link.buffer.getSlots(); i++) {
                ItemStack st = link.buffer.getStackInSlot(i);
                if (!st.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), st);
            }
        }
        super.breakBlock(world, pos, state);
    }
}
