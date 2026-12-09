package tekxit.projectbench.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import tekxit.projectbench.item.ItemPlanningDocument;

/**
 * A block that takes one Planning Document: right-click with a document to put it in, right-click
 * again to open it, sneak + right-click with an empty hand to take it back out. Breaking the block
 * drops the document. The DOCUMENT state shows the paper on the block's model.
 */
public abstract class BlockDocumentHolder extends Block {

    public static final PropertyBool DOCUMENT = PropertyBool.create("document");

    protected BlockDocumentHolder(Material material) {
        super(material);
        setDefaultState(blockState.getBaseState().withProperty(DOCUMENT, false));
    }

    /** Client side, with a document in: open its screen. */
    protected abstract void open(World world, BlockPos pos, EntityPlayer player);

    /** Status line when the block is empty. */
    protected abstract String emptyMessage();

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, DOCUMENT);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity te = world instanceof ChunkCache
                ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK)
                : world.getTileEntity(pos);
        return state.withProperty(DOCUMENT, te instanceof TileDocumentHolder && ((TileDocumentHolder) te).hasDocument());
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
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
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileDocumentHolder)) {
            return false;
        }
        TileDocumentHolder holder = (TileDocumentHolder) te;
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() instanceof ItemPlanningDocument && !holder.hasDocument()) {
            if (!world.isRemote) {
                holder.setDocument(held.splitStack(1));
            }
            return true;
        }
        if (hand != EnumHand.MAIN_HAND) {
            return false;
        }
        if (player.isSneaking() && held.isEmpty() && holder.hasDocument()) {
            if (!world.isRemote) {
                ItemStack doc = holder.getDocument().copy();
                holder.setDocument(ItemStack.EMPTY);
                if (!player.inventory.addItemStackToInventory(doc)) {
                    player.dropItem(doc, false);
                }
            }
            return true;
        }
        if (!holder.hasDocument()) {
            if (!world.isRemote) {
                player.sendStatusMessage(new TextComponentString(emptyMessage()), true);
            }
            return true;
        }
        if (world.isRemote) {
            open(world, pos, player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileDocumentHolder && ((TileDocumentHolder) te).hasDocument()) {
            InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), ((TileDocumentHolder) te).getDocument().copy());
        }
        super.breakBlock(world, pos, state);
    }
}
