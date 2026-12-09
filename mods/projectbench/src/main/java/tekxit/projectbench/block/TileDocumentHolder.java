package tekxit.projectbench.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import tekxit.projectbench.item.ItemPlanningDocument;
import tekxit.projectbench.sim.Plan;

import javax.annotation.Nullable;

/**
 * A block that holds one Planning Document and shares it with nearby players: the Planning Bench
 * (edit it on a big screen) and the Simulation Station (watch it run as a 3D projection).
 */
public abstract class TileDocumentHolder extends TileEntity {

    private ItemStack document = ItemStack.EMPTY;
    /** Client side: bumped whenever a new plan arrives, so renderers know to re-solve. */
    private int version;
    @Nullable
    private Plan cached;

    public ItemStack getDocument() {
        return document;
    }

    public boolean hasDocument() {
        return !document.isEmpty();
    }

    public void setDocument(ItemStack stack) {
        document = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        cached = null;
        version++;
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    public Plan getPlan() {
        if (cached == null) {
            cached = hasDocument() ? ItemPlanningDocument.getPlan(document) : new Plan();
        }
        return cached;
    }

    public int getVersion() {
        return version;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (hasDocument()) {
            tag.setTag("Document", document.writeToNBT(new NBTTagCompound()));
        }
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readDocument(tag);
    }

    private void readDocument(NBTTagCompound tag) {
        document = tag.hasKey("Document") ? new ItemStack(tag.getCompoundTag("Document")) : ItemStack.EMPTY;
        cached = null;
        version++;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = new NBTTagCompound();
        if (hasDocument()) {
            tag.setTag("Document", document.writeToNBT(new NBTTagCompound()));
        }
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readDocument(pkt.getNbtCompound());
        if (world != null) {
            // The paper on the block's model comes and goes with the document.
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
    }
}
