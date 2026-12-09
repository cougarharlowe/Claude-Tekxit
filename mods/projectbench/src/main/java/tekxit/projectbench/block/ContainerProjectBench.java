package tekxit.projectbench.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

public class ContainerProjectBench extends Container {

    /** Slot positions, shared with the screen. */
    public static final int BLANK_X = 126;
    public static final int CIRCUITS_X = 146;
    public static final int OUTPUT_X = 218;
    public static final int MACHINE_Y = 100;
    public static final int PLAYER_X = 44;
    public static final int PLAYER_Y = 140;

    private final TileProjectBench tile;

    public ContainerProjectBench(InventoryPlayer playerInv, TileProjectBench tile) {
        this.tile = tile;
        ItemStackHandler inv = tile.getInventory();
        addSlotToContainer(new SlotItemHandler(inv, TileProjectBench.SLOT_BLANK, BLANK_X, MACHINE_Y));
        addSlotToContainer(new SlotItemHandler(inv, TileProjectBench.SLOT_CIRCUITS, CIRCUITS_X, MACHINE_Y));
        addSlotToContainer(new SlotItemHandler(inv, TileProjectBench.SLOT_OUTPUT, OUTPUT_X, MACHINE_Y) {
            @Override
            public boolean isItemValid(@Nonnull ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, PLAYER_X + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInv, col, PLAYER_X + col * 18, PLAYER_Y + 58));
        }
    }

    public TileProjectBench getTile() {
        return tile;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.getWorld().getTileEntity(tile.getPos()) == tile
                && player.getDistanceSq(tile.getPos().getX() + 0.5D, tile.getPos().getY() + 0.5D, tile.getPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        int machineSlots = 3;
        int end = inventorySlots.size();
        if (index < machineSlots) {
            if (!mergeItemStack(stack, machineSlots, end, true)) {
                return ItemStack.EMPTY;
            }
        } else if (inventorySlots.get(TileProjectBench.SLOT_BLANK).isItemValid(stack)) {
            if (!mergeItemStack(stack, TileProjectBench.SLOT_BLANK, TileProjectBench.SLOT_BLANK + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (inventorySlots.get(TileProjectBench.SLOT_CIRCUITS).isItemValid(stack)) {
            if (!mergeItemStack(stack, TileProjectBench.SLOT_CIRCUITS, TileProjectBench.SLOT_CIRCUITS + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }
}
