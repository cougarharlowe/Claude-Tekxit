package tekxit.projectbench.block;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import tekxit.projectbench.ModContent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The bench's three slots: blank blueprints, basic circuits, and the printed blueprint.
 * Hoppers and pipes can feed blanks and circuits and take printed blueprints out.
 */
public class TileProjectBench extends TileEntity {

    public static final int SLOT_BLANK = 0;
    public static final int SLOT_CIRCUITS = 1;
    public static final int SLOT_OUTPUT = 2;

    private String selectedSurvey = "";

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            switch (slot) {
                case SLOT_BLANK:
                    return stack.getItem() == ModContent.BLANK_BLUEPRINT;
                case SLOT_CIRCUITS:
                    return isBasicCircuit(stack);
                default:
                    return false;
            }
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
        }
    };

    public static boolean isBasicCircuit(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        int wanted = OreDictionary.getOreID("circuitBasic");
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == wanted) {
                return true;
            }
        }
        return false;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public String getSelectedSurvey() {
        return selectedSurvey;
    }

    public void setSelectedSurvey(String name) {
        selectedSurvey = name == null ? "" : name;
        markDirty();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("Survey", selectedSurvey);
        tag.setTag("Inventory", inventory.serializeNBT());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        selectedSurvey = tag.getString("Survey");
        if (tag.hasKey("Inventory")) {
            inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(inventory);
        }
        return super.getCapability(capability, facing);
    }
}
