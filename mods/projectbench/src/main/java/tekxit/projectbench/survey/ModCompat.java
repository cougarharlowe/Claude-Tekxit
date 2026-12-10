package tekxit.projectbench.survey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.FakePlayerFactory;
import tekxit.projectbench.util.BlockStateHelper;

import javax.annotation.Nullable;

/**
 * What other mods keep in a machine's own data rather than its block: which item really places a
 * block (a BuildCraft pipe holder is every pipe; an AE2 cable bus is every cable colour; an Ender IO
 * conduit bundle is every conduit) and which way a machine faces (IC2, Thermal, Ender IO, AE2).
 */
public final class ModCompat {
    private ModCompat() {
    }

    /**
     * The item a player would pick from this block, as "mod:item@damage", when it is not the item
     * the block state alone gives; null when they are the same or nothing can be picked.
     */
    @Nullable
    public static String pickItem(World world, BlockPos pos, IBlockState state) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        ItemStack picked;
        try {
            RayTraceResult hit = new RayTraceResult(new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), EnumFacing.UP, pos);
            picked = state.getBlock().getPickBlock(state, hit, world, pos, FakePlayerFactory.getMinecraft((WorldServer) world));
        } catch (Throwable t) {
            return null; // some blocks want a real client player: keep the state's own item
        }
        if (picked == null || picked.isEmpty()) {
            picked = conduitItem(world.getTileEntity(pos));
        }
        if (picked == null || picked.isEmpty() || picked.getItem().getRegistryName() == null) {
            return null;
        }
        String key = picked.getItem().getRegistryName() + "@" + picked.getItemDamage();
        ItemStack plain;
        try {
            plain = tekxit.projectbench.client.MaterialList.itemFor(state);
        } catch (Throwable t) {
            plain = ItemStack.EMPTY;
        }
        if (!plain.isEmpty() && plain.getItem() == picked.getItem() && plain.getItemDamage() == picked.getItemDamage()) {
            return null;
        }
        return key;
    }

    /**
     * Ender IO conduit bundles only pick an item when the player looks at one conduit; take the
     * first conduit's own drop instead (a bundle of several still needs the rest added by hand).
     */
    private static ItemStack conduitItem(@Nullable TileEntity te) {
        if (te == null) {
            return ItemStack.EMPTY;
        }
        try {
            Object list = te.getClass().getMethod("getServerConduits").invoke(te);
            if (!(list instanceof Iterable)) {
                list = te.getClass().getMethod("getConduits").invoke(te);
            }
            for (Object c : (Iterable<?>) list) {
                Object drops = c.getClass().getMethod("getDrops").invoke(c);
                if (drops instanceof Iterable) {
                    for (Object d : (Iterable<?>) drops) {
                        if (d instanceof ItemStack && !((ItemStack) d).isEmpty()) {
                            return (ItemStack) d;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
            // not a conduit bundle
        }
        return ItemStack.EMPTY;
    }

    /** Pipes, cables, ducts and conduits keep a "facing" that doesn't matter for placing them. */
    private static boolean facingless(IBlockState state) {
        net.minecraft.util.ResourceLocation rl = state.getBlock().getRegistryName();
        String n = rl == null ? "" : rl.getPath();
        return n.contains("cable") || n.contains("pipe") || n.contains("duct") || n.contains("conduit") || n.contains("wire");
    }

    /**
     * The horizontal way a machine faces when its data says so and its block state doesn't
     * (or says otherwise); null for anything else.
     */
    @Nullable
    public static String tileFacing(World world, BlockPos pos, IBlockState state) {
        if (facingless(state)) {
            return null;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te == null) {
            return null;
        }
        NBTTagCompound t;
        try {
            t = te.writeToNBT(new NBTTagCompound());
        } catch (Throwable e) {
            return null;
        }
        EnumFacing f = null;
        for (String k : new String[]{"Facing", "facing"}) {
            if (t.hasKey(k, Constants.NBT.TAG_ANY_NUMERIC)) {
                int i = t.getInteger(k);
                if (i >= 0 && i < 6) {
                    f = EnumFacing.byIndex(i);
                }
                break;
            }
        }
        if (f == null && t.hasKey("forward", Constants.NBT.TAG_STRING)) {
            f = EnumFacing.byName(t.getString("forward").toLowerCase(java.util.Locale.ROOT));
        }
        if (f == null || !f.getAxis().isHorizontal()) {
            return null;
        }
        Object have = null;
        net.minecraft.block.properties.IProperty<?> p = BlockStateHelper.getProperty(state, "facing");
        if (p != null) {
            have = state.getValue(p);
        }
        return f.equals(have) ? null : f.getName();
    }

    /** The horizontal facing a machine's data gives at pos (for checking a placed one), or null. */
    @Nullable
    public static String facingAt(World world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        if (te == null) {
            return null;
        }
        NBTTagCompound t;
        try {
            t = te.writeToNBT(new NBTTagCompound());
        } catch (Throwable e) {
            return null;
        }
        for (String k : new String[]{"Facing", "facing"}) {
            if (t.hasKey(k, Constants.NBT.TAG_ANY_NUMERIC)) {
                int i = t.getInteger(k);
                return i >= 0 && i < 6 ? EnumFacing.byIndex(i).getName() : null;
            }
        }
        if (t.hasKey("forward", Constants.NBT.TAG_STRING)) {
            EnumFacing f = EnumFacing.byName(t.getString("forward").toLowerCase(java.util.Locale.ROOT));
            return f != null && f.getAxis().isHorizontal() ? f.getName() : null;
        }
        return null;
    }

    private static final String[] HOLDS_ITEMS = {"inv", "item", "input", "output", "result", "buffer", "queue", "content", "slot",
            "pattern", "upgrade", "stack", "storage"};

    /**
     * Takes out of a machine's saved data every part that holds items (chests, machine slots,
     * upgrades, patterns), so putting a machine back never copies what it held; parts that only
     * describe the block (an AE2 cable's parts, paint, settings) stay.
     */
    public static void stripItems(NBTTagCompound t) {
        for (String k : new java.util.ArrayList<>(t.getKeySet())) {
            String lk = k.toLowerCase(java.util.Locale.ROOT);
            boolean named = false;
            for (String h : HOLDS_ITEMS) {
                if (lk.contains(h)) {
                    named = true;
                    break;
                }
            }
            if (named && holdsStack(t.getTag(k), 0)) {
                t.removeTag(k);
            }
        }
    }

    private static boolean holdsStack(NBTBase b, int depth) {
        if (depth > 6 || b == null) {
            return false;
        }
        if (b instanceof NBTTagCompound) {
            NBTTagCompound c = (NBTTagCompound) b;
            if (c.hasKey("id", Constants.NBT.TAG_STRING) && c.hasKey("Count", Constants.NBT.TAG_ANY_NUMERIC)) {
                return true;
            }
            for (String k : c.getKeySet()) {
                if (holdsStack(c.getTag(k), depth + 1)) {
                    return true;
                }
            }
        } else if (b instanceof NBTTagList) {
            NBTTagList l = (NBTTagList) b;
            for (int i = 0; i < l.tagCount(); i++) {
                if (holdsStack(l.get(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }
}
