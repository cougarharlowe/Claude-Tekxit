package tekxit.projectbench.client;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a blueprint still needs, item by item, against what's in your inventory. */
public final class MaterialList {

    public static final class Line {
        public final ItemStack stack;
        public final String name;
        public int need;
        public int have;

        Line(ItemStack stack, String name) {
            this.stack = stack;
            this.name = name;
        }
    }

    private MaterialList() {
    }

    /**
     * @param placement where it's placed, or null to count every block of the survey
     */
    public static List<Line> compute(Survey s, @Nullable Placement placement, World world, EntityPlayer player) {
        int n = s.palette.size();
        IBlockState[] want = new IBlockState[n];
        ItemStack[] items = new ItemStack[n];
        for (int i = 0; i < n; i++) {
            want[i] = placement == null ? s.palette.get(i) : placement.transform(s.palette.get(i));
            items[i] = itemFor(want[i], world);
        }
        int[] needed = new int[n];
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    if (want[idx].getBlock() == Blocks.AIR) {
                        continue;
                    }
                    if (placement != null) {
                        BlockPos local = placement.toLocal(x, y, z);
                        wp.setPos(placement.anchor.getX() + local.getX(), placement.anchor.getY() + local.getY(), placement.anchor.getZ() + local.getZ());
                        if (world.isBlockLoaded(wp)) {
                            IBlockState have = world.getBlockState(wp);
                            if (have.getBlock() == want[idx].getBlock()
                                    && have.getBlock().getMetaFromState(have) == want[idx].getBlock().getMetaFromState(want[idx])) {
                                continue;
                            }
                        }
                    }
                    needed[idx]++;
                }
            }
        }
        Map<String, Line> lines = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            if (needed[i] == 0) {
                continue;
            }
            ItemStack st = items[i];
            String key;
            String name;
            if (st.isEmpty()) {
                Block b = want[i].getBlock();
                key = "block:" + b.getRegistryName();
                name = b.getLocalizedName();
            } else {
                key = st.getItem().getRegistryName() + ":" + st.getMetadata();
                name = st.getDisplayName();
            }
            Line line = lines.get(key);
            if (line == null) {
                line = new Line(st, name);
                lines.put(key, line);
            }
            line.need += needed[i];
        }
        for (Line line : lines.values()) {
            if (line.stack.isEmpty()) {
                continue;
            }
            for (ItemStack inv : player.inventory.mainInventory) {
                if (!inv.isEmpty() && inv.getItem() == line.stack.getItem()
                        && (!inv.getHasSubtypes() || inv.getMetadata() == line.stack.getMetadata())) {
                    line.have += inv.getCount();
                }
            }
        }
        List<Line> out = new ArrayList<>(lines.values());
        Collections.sort(out, (a, b) -> Integer.compare(b.need - Math.min(b.need, b.have), a.need - Math.min(a.need, a.have)));
        return out;
    }

    @SuppressWarnings("deprecation")
    private static ItemStack itemFor(IBlockState state, World world) {
        Block b = state.getBlock();
        if (b == Blocks.AIR) {
            return ItemStack.EMPTY;
        }
        try {
            Item item = Item.getItemFromBlock(b);
            if (item != Items.AIR) {
                return new ItemStack(item, 1, b.damageDropped(state));
            }
            ItemStack st = b.getItem(world, BlockPos.ORIGIN, state);
            return st == null ? ItemStack.EMPTY : st;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }
}
