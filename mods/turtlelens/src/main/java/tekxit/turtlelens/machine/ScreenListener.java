package tekxit.turtlelens.machine;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

import java.util.Map;
import java.util.TreeMap;

/** Listens to a screen the way a game client would and keeps its progress bars ("window properties"). */
final class ScreenListener implements IContainerListener {

    final Map<Integer, Integer> props = new TreeMap<>();

    @Override
    public void sendAllContents(Container container, NonNullList<ItemStack> items) {
    }

    @Override
    public void sendSlotContents(Container container, int slot, ItemStack stack) {
    }

    @Override
    public void sendWindowProperty(Container container, int id, int value) {
        props.put(id, value);
    }

    @Override
    public void sendAllWindowProperties(Container container, IInventory inventory) {
        for (int i = 0; i < inventory.getFieldCount(); i++) props.put(i, inventory.getField(i));
    }
}
