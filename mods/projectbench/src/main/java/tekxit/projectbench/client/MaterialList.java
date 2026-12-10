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

        public String getFormattedAmountMissing(String strAvailable, String strMissing) {
            final int need = total - (inventory + placed);
            if (inventory != -1 && need > 0) {
                return String.format("§c%s: %d", strMissing, need);
            }
            return String.format("§a%s", strAvailable);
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
        IBlockState[] want = new IBlockState[n];
        ItemStack[] items = new ItemStack[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) {
            want[i] = placement == null ? s.palette.get(i) : placement.transform(s.palette.get(i));
            items[i] = s.paletteItems.containsKey(i) ? s.itemFor(i) : itemFor(want[i]);
            Block b = want[i].getBlock();
            counts[i] = b instanceof BlockSlab && ((BlockSlab) b).isDouble() ? 2 : 1;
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
                    if (want[idx].getBlock() == Blocks.AIR || Survey.isIgnored(want[idx]) || items[idx].isEmpty()) {
                        continue;
                    }
                    Line line = lineFor[idx];
                    if (line == null) {
                        for (Line l : list) {
                            if (l.itemStack.isItemEqual(items[idx])) {
                                line = l;
                                break;
                            }
                        }
                        if (line == null) {
                            line = new Line(items[idx].copy());
                            list.add(line);
                        }
                        lineFor[idx] = line;
                    }
                    boolean placed = false;
                    if (placement != null) {
                        BlockPos local = placement.toLocal(x, y, z);
                        wp.setPos(placement.anchor.getX() + local.getX(), placement.anchor.getY() + local.getY(), placement.anchor.getZ() + local.getZ());
                        IBlockState have = world.getBlockState(wp);
                        placed = have.getBlock() == want[idx].getBlock()
                                && have.getBlock().getMetaFromState(have) == want[idx].getBlock().getMetaFromState(want[idx]);
                    }
                    if (placed) {
                        line.placed += counts[idx];
                    }
                    line.total += counts[idx];
                }
            }
        }
        for (Line line : list) {
            if (player.capabilities.isCreativeMode) {
                line.inventory = -1;
            } else {
                int count = 0;
                for (ItemStack inv : player.inventory.mainInventory) {
                    if (!inv.isEmpty() && inv.getItem() == line.itemStack.getItem()
                            && (!inv.getHasSubtypes() || inv.getItemDamage() == line.itemStack.getItemDamage())) {
                        count += inv.getCount();
                    }
                }
                line.inventory = count;
            }
        }
        return list;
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
