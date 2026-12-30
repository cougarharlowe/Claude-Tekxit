package tekxit.turtlelens;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * world/turtlelens/registry/blocks.json and items.json: every block and item in the pack with the facts
 * plans need (has a tile entity, liquid, hardness, map colour). tile_blocks.json lists every block with a
 * tile entity: machines and containers that turtles should never dig. Idea from ClaudeCraft's registry tools.
 */
public final class RegistryDump {

    private RegistryDump() {
    }

    /**
     * placeable.json: for every block state ("modid:block:meta"), the item a turtle needs to place it and how:
     * "block" (an ItemBlock), "item" (doors, beds, redstone, pipes and other items that place a block), and which
     * property says where it faces. States with no item (technical blocks, fluids) are left out.
     */
    @SuppressWarnings("deprecation")
    static Map<String, Object> placeable(World world) {
        Map<String, Object> out = new LinkedHashMap<>();
        BlockPos probe = new BlockPos(0, 255, 0);
        for (Block block : ForgeRegistries.BLOCKS.getValuesCollection()) {
            if (block.getRegistryName() == null || block == Blocks.AIR) continue;
            for (int meta = 0; meta < 16; meta++) {
                IBlockState state;
                try {
                    state = block.getStateFromMeta(meta);
                    if (block.getMetaFromState(state) != meta) continue;
                } catch (RuntimeException | LinkageError e) {
                    continue;
                }
                ItemStack stack = ItemStack.EMPTY;
                try {
                    stack = block.getItem(world, probe, state);
                } catch (RuntimeException | LinkageError ignored) {
                }
                if (stack.isEmpty()) {
                    Item item = Item.getItemFromBlock(block);
                    if (item != Items.AIR) {
                        try {
                            stack = new ItemStack(item, 1, block.damageDropped(state));
                        } catch (RuntimeException | LinkageError ignored) {
                        }
                    }
                }
                if (stack.isEmpty() || stack.getItem().getRegistryName() == null) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("item", stack.getItem().getRegistryName().toString());
                m.put("itemMeta", stack.getMetadata());
                m.put("how", stack.getItem() instanceof ItemBlock && ((ItemBlock) stack.getItem()).getBlock() == block ? "block" : "item");
                String facing = null;
                for (IProperty<?> p : state.getPropertyKeys()) {
                    if (p.getValueClass() == EnumFacing.class && (facing == null || p.getName().contains("facing"))) facing = p.getName();
                }
                m.put("facing", facing == null ? "none" : "state:" + facing);
                out.put(block.getRegistryName() + ":" + meta, m);
            }
        }
        return out;
    }

    /**
     * names.json: every item as its mod lists it, plus damage values 0 to 15 of items with variants (old worlds still
     * hold variants a mod no longer lists), with its name key and the name the server shows. For finding broken names.
     */
    public static File names() throws IOException {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
            if (item.getRegistryName() == null || item == Items.AIR) continue;
            Map<Integer, Boolean> metas = new java.util.TreeMap<>();
            if (item.getHasSubtypes()) for (int i = 0; i < 16; i++) metas.put(i, false);
            else metas.put(0, false);
            net.minecraft.util.NonNullList<ItemStack> listed = net.minecraft.util.NonNullList.create();
            try {
                item.getSubItems(net.minecraft.creativetab.CreativeTabs.SEARCH, listed);
            } catch (RuntimeException | LinkageError ignored) {
            }
            for (ItemStack st : listed) if (!st.isEmpty()) metas.put(st.getMetadata(), true);
            for (Map.Entry<Integer, Boolean> e : metas.entrySet()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", item.getRegistryName().toString());
                m.put("meta", e.getKey());
                m.put("listed", e.getValue());
                try {
                    ItemStack st = new ItemStack(item, 1, e.getKey());
                    m.put("key", st.getTranslationKey());
                    m.put("name", st.getDisplayName());
                } catch (RuntimeException | LinkageError x) {
                    m.put("error", String.valueOf(x));
                }
                out.add(m);
            }
        }
        File f = new File(new File(LensFiles.root(), "registry"), "names.json");
        LensFiles.writeJson(f, out);
        return f;
    }

    public static File write() throws IOException {
        World world = DimensionManager.getWorld(0);
        List<Map<String, Object>> blocks = new ArrayList<>();
        List<String> tiles = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS.getValuesCollection()) {
            if (block.getRegistryName() == null) continue;
            IBlockState state = block.getDefaultState();
            Map<String, Object> m = new LinkedHashMap<>();
            String id = block.getRegistryName().toString();
            m.put("id", id);
            m.put("mod", block.getRegistryName().getNamespace());
            m.put("key", block.getTranslationKey());
            boolean tile = false;
            try {
                tile = block.hasTileEntity(state);
            } catch (RuntimeException ignored) {
            }
            m.put("tile", tile);
            if (tile) tiles.add(id);
            try {
                m.put("liquid", state.getMaterial().isLiquid());
                m.put("solid", state.getMaterial().isSolid());
            } catch (RuntimeException ignored) {
            }
            try {
                m.put("hardness", state.getBlockHardness(world, BlockPos.ORIGIN));
            } catch (RuntimeException ignored) {
            }
            try {
                MapColor c = state.getMapColor(world, BlockPos.ORIGIN);
                if (c != null) m.put("colour", String.format("#%06X", c.colorValue));
            } catch (RuntimeException ignored) {
            }
            blocks.add(m);
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
            if (item.getRegistryName() == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", item.getRegistryName().toString());
            m.put("key", item.getTranslationKey());
            m.put("stack", item.getItemStackLimit());
            m.put("damageable", item.isDamageable());
            m.put("subtypes", item.getHasSubtypes());
            m.put("block", item instanceof ItemBlock);
            items.add(m);
        }
        Map<String, Object> placeable = placeable(world);
        File dir = new File(LensFiles.root(), "registry");
        LensFiles.writeJson(new File(dir, "placeable.json"), placeable);
        LensFiles.writeJson(new File(dir, "blocks.json"), blocks);
        LensFiles.writeJson(new File(dir, "items.json"), items);
        LensFiles.writeJson(new File(dir, "tile_blocks.json"), tiles);
        TurtleLens.LOGGER.info("Registry dump: {} blocks ({} with tile entities), {} items, {} block states with an item that places them",
            blocks.size(), tiles.size(), items.size(), placeable.size());
        return dir;
    }
}
