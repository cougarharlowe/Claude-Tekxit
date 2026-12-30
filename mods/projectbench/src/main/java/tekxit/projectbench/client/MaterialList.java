package tekxit.projectbench.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidBlock;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.survey.BuildCheck;
import tekxit.projectbench.survey.PartIdentity;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A blueprint's material list, counted the way Schematica's BlockList does (MIT, Jadran
 * "Lunatrius" Kotnik): one line per item, how many are already placed, how many in total, and
 * how many you carry (-1 in creative).
 */
public final class MaterialList {

    /** Schematica's WrappedItemStack. */
    public static final class Line {
        public final ItemStack itemStack;
        public int placed;
        public int total;
        public int inventory;
        public int adjust;
        public int unchecked;

        Line(ItemStack itemStack) {
            this.itemStack = itemStack;
        }

        public String getItemStackDisplayName() {
            return itemStack.getItem().getItemStackDisplayName(itemStack);
        }

        public String getFormattedAmount() {
            final char color = placed < total ? 'c' : 'a';
            return String.format("§%c%d§r/%d", color, placed, total);
        }

        /** Only verified shortages. A stair facing the wrong way can be reused. */
        public int missing() {
            return inventory < 0 ? 0 : Math.max(0, total - placed - adjust - unchecked - inventory);
        }

        void count(int units, @Nullable BuildCheck check) {
            total += units;
            if (check == null || check == BuildCheck.UNKNOWN) unchecked += units;
            else if (check == BuildCheck.DONE) placed += units;
            else if (check == BuildCheck.TURN) adjust += units;
        }
    }

    private MaterialList() {
    }

    /**
     * @param placement where the blueprint is placed, or null when it isn't (nothing counts as placed)
     * @param blueprint the blueprint stack, for its layer mode
     */
    public static List<Line> compute(Survey s, @Nullable Placement placement, ItemStack blueprint, World world, EntityPlayer player) {
        int n = s.palette.size();
        boolean sameDimension = placement == null || ItemBlueprint.getDimension(blueprint) == world.provider.getDimension();
        if (placement != null) {
            placement = new Placement(placement.anchor, placement.rotation, placement.mirror, s.sizeX, s.sizeY, s.sizeZ);
        }
        IBlockState[] want = new IBlockState[n];
        String[] faces = new String[n];
        ItemStack[] items = new ItemStack[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) {
            want[i] = placement == null ? s.palette.get(i) : placement.transform(s.palette.get(i));
            items[i] = s.paletteItems.containsKey(i) ? s.itemFor(i) : itemFor(want[i]);
            faces[i] = placement == null ? null : placement.transformFace(s.paletteFaces.get(i));
            counts[i] = unitsFor(want[i]);
        }
        List<Line> list = new ArrayList<>();
        Line[] lineFor = new Line[n];
        BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            if (!ItemBlueprint.shouldShowLayer(blueprint, y)) {
                continue;
            }
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.blocks[s.index(x, y, z)];
                    if (want[idx].getBlock() == Blocks.AIR || Survey.isIgnored(want[idx])) continue;
                    if (placement != null) {
                        BlockPos local = placement.toLocal(x, y, z);
                        wp.setPos(placement.anchor.getX() + local.getX(), placement.anchor.getY() + local.getY(), placement.anchor.getZ() + local.getZ());
                    }
                    boolean loaded = placement != null && sameDimension && BuildCheck.canInspect(world, wp);
                    if (s.paletteParts.containsKey(idx)) {
                        PartIdentity.materials(s, idx, world, wp, placement != null, loaded, (key, check) -> {
                            ItemStack part = Survey.itemByKey(key);
                            if (!part.isEmpty()) lineFor(list, part).count(1, check);
                        });
                        continue;
                    }
                    if (items[idx].isEmpty()) continue;
                    if (lineFor[idx] == null) lineFor[idx] = lineFor(list, items[idx]);
                    BuildCheck check = placement == null ? BuildCheck.PLACE : loaded
                            ? BuildCheck.at(world, wp, want[idx], faces[idx], s, idx) : BuildCheck.UNKNOWN;
                    lineFor[idx].count(counts[idx], check);
                }
            }
        }
        refreshInventory(list, player);
        return list;
    }

    private static Line lineFor(List<Line> list, ItemStack stack) {
        for (Line line : list) if (line.itemStack.isItemEqual(stack)) return line;
        Line line = new Line(stack.copy());
        list.add(line);
        return line;
    }

    public static int unitsFor(IBlockState state) {
        Block b = state.getBlock();
        return b instanceof BlockSlab && ((BlockSlab) b).isDouble() ? 2 : 1;
    }

    /** Different wool colours need different items. Different stair facings use the same item. */
    public static boolean sameMaterial(IBlockState want, IBlockState have) {
        if (want.getBlock() != have.getBlock()) return false;
        ItemStack item = itemFor(want);
        return item.isEmpty() || item.isItemEqual(itemFor(have));
    }

    static boolean refreshInventory(List<Line> list, EntityPlayer player) {
        boolean changed = false;
        for (Line line : list) {
            int count = player.capabilities.isCreativeMode ? -1
                    : carried(line.itemStack, player.inventory.mainInventory) + carried(line.itemStack, player.inventory.offHandInventory);
            if (count != line.inventory) {
                changed = true;
                line.inventory = count;
            }
        }
        return changed;
    }

    private static int carried(ItemStack item, Iterable<ItemStack> stacks) {
        int count = 0;
        for (ItemStack inv : stacks) {
            if (!inv.isEmpty() && inv.isItemEqual(item)) count += inv.getCount();
        }
        return count;
    }

    @SuppressWarnings("deprecation")
    public static ItemStack itemFor(IBlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.AIR) {
            return ItemStack.EMPTY;
        }
        try {
            if (b instanceof IFluidBlock || b instanceof BlockLiquid) {
                Fluid fluid = b instanceof IFluidBlock ? ((IFluidBlock) b).getFluid() : FluidRegistry.lookupFluidForBlock(b);
                if (fluid != null) {
                    ItemStack bucket = FluidUtil.getFilledBucket(new net.minecraftforge.fluids.FluidStack(fluid, 1000));
                    if (!bucket.isEmpty()) {
                        return bucket;
                    }
                }
                return new ItemStack(Items.BUCKET);
            }
            Item item = Item.getItemFromBlock(b);
            if (item != Items.AIR) {
                return new ItemStack(item, 1, b.damageDropped(state));
            }
            ItemStack st = b.getItem(null, BlockPos.ORIGIN, state);
            return st == null ? ItemStack.EMPTY : st;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }
}
