package tekxit.projectbench.survey;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every block in a box, Schematica style: a palette of block states (registry name + meta, so it
 * survives block id changes between worlds), one palette index per position, and the tile entity
 * data of machines, tanks and pipes with positions relative to the box's low corner.
 */
public class Survey {

    public static final int FORMAT_VERSION = 1;

    public String name;
    public String author = "";
    public long created;
    public int sizeX;
    public int sizeY;
    public int sizeZ;
    /** Where it was surveyed (low corner) and in which dimension; for information only. */
    public BlockPos origin = BlockPos.ORIGIN;
    public int dimension;

    public final List<IBlockState> palette = new ArrayList<>();
    public int[] blocks = new int[0];
    public NBTTagList tiles = new NBTTagList();
    /** Entities (item frames, paintings, armour stands...) with Pos relative to the low corner, as Schematica keeps them. */
    public NBTTagList entities = new NBTTagList();
    /**
     * Palette entries placed by an item other than the block's own (a BuildCraft pipe is one block,
     * pipe_holder, placed by many different pipe items): palette index to "mod:item" or "mod:item@damage".
     */
    public final Map<Integer, String> paletteItems = new HashMap<>();
    /**
     * Palette entries whose machine faces a way its block meta doesn't say (IC2, Thermal, Ender IO
     * and AE2 keep the facing in the machine's own data): palette index to a horizontal facing name.
     */
    public final Map<Integer, String> paletteFaces = new HashMap<>();

    /** Optional comma-separated sorted item keys for multi-part hosts, including duplicates. */
    public final Map<Integer, String> paletteParts = new HashMap<>();

    /** The item that places this palette entry: its override if it has one, else the block's own item. */
    public net.minecraft.item.ItemStack itemFor(int paletteIndex) {
        String o = paletteItems.get(paletteIndex);
        return o == null ? tekxit.projectbench.client.MaterialList.itemFor(palette.get(paletteIndex)) : itemByKey(o);
    }

    public static net.minecraft.item.ItemStack itemByKey(String o) {
        String[] p = o.split("@", 2);
        net.minecraft.item.Item it = net.minecraft.item.Item.getByNameOrId(p[0]);
        if (it == null) {
            return net.minecraft.item.ItemStack.EMPTY;
        }
        try {
            return new net.minecraft.item.ItemStack(it, 1, p.length > 1 ? Integer.parseInt(p[1]) : 0);
        } catch (NumberFormatException e) {
            return net.minecraft.item.ItemStack.EMPTY;
        }
    }

    public net.minecraft.item.ItemStack itemAt(int x, int y, int z) {
        return itemFor(blocks[index(x, y, z)]);
    }

    /** Registry names that did not exist when this survey was loaded (mod removed or renamed). */
    public final Set<String> missingBlocks = new LinkedHashSet<>();

    public static Survey capture(World world, BlockPos a, BlockPos b, String name, String author) {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        Survey s = new Survey();
        s.name = name;
        s.author = author;
        s.created = System.currentTimeMillis();
        s.sizeX = max.getX() - min.getX() + 1;
        s.sizeY = max.getY() - min.getY() + 1;
        s.sizeZ = max.getZ() - min.getZ() + 1;
        s.origin = min;
        s.dimension = world.provider.getDimension();
        s.blocks = new int[s.sizeX * s.sizeY * s.sizeZ];

        Map<Object, Integer> index = new HashMap<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    p.setPos(min.getX() + x, min.getY() + y, min.getZ() + z);
                    IBlockState state = world.getBlockState(p);
                    boolean hasTile = state.getBlock().hasTileEntity(state);
                    // Machines and pipes: the item that really places this one (a BuildCraft pipe's
                    // type, an AE2 cable's colour, an Ender IO conduit) and a facing kept in its data.
                    String item = hasTile ? ModCompat.pickItem(world, p.toImmutable(), state) : null;
                    String parts = hasTile ? PartIdentity.read(world, p.toImmutable(), state) : null;
                    item = PartIdentity.primary(item, parts);
                    String face = hasTile ? ModCompat.tileFacing(world, p.toImmutable(), state) : null;
                    Object key = item == null && face == null ? state : java.util.Arrays.asList(state, item, face, parts);
                    Integer id = index.get(key);
                    if (id == null) {
                        id = s.palette.size();
                        s.palette.add(state);
                        if (item != null) {
                            s.paletteItems.put(id, item);
                        }
                        if (face != null) {
                            s.paletteFaces.put(id, face);
                        }
                        if (parts != null) s.paletteParts.put(id, parts);
                        index.put(key, id);
                    }
                    s.blocks[s.index(x, y, z)] = id;
                    if (hasTile) {
                        TileEntity te = world.getTileEntity(p);
                        if (te != null) {
                            try {
                                NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
                                tag.setInteger("x", x);
                                tag.setInteger("y", y);
                                tag.setInteger("z", z);
                                s.tiles.appendTag(tag);
                            } catch (RuntimeException e) {
                                // A machine that can't save itself is still recorded as a block.
                            }
                        }
                    }
                }
            }
        }
        // Entities that belong to a build (not players), positions relative to the box.
        net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(min, max.add(1, 1, 1));
        for (net.minecraft.entity.Entity e : world.getEntitiesWithinAABBExcludingEntity(null, box)) {
            if (e instanceof net.minecraft.entity.player.EntityPlayer) {
                continue;
            }
            try {
                NBTTagCompound tag = new NBTTagCompound();
                if (e.writeToNBTOptional(tag)) {
                    NBTTagList pos = new NBTTagList();
                    pos.appendTag(new net.minecraft.nbt.NBTTagDouble(e.posX - min.getX()));
                    pos.appendTag(new net.minecraft.nbt.NBTTagDouble(e.posY - min.getY()));
                    pos.appendTag(new net.minecraft.nbt.NBTTagDouble(e.posZ - min.getZ()));
                    tag.setTag("Pos", pos);
                    if (e instanceof net.minecraft.entity.EntityHanging) {
                        BlockPos hp = ((net.minecraft.entity.EntityHanging) e).getHangingPosition();
                        tag.setInteger("TileX", hp.getX() - min.getX());
                        tag.setInteger("TileY", hp.getY() - min.getY());
                        tag.setInteger("TileZ", hp.getZ() - min.getZ());
                    }
                    tag.removeTag("UUIDMost");
                    tag.removeTag("UUIDLeast");
                    s.entities.appendTag(tag);
                }
            } catch (RuntimeException ex) {
                // skip an entity that can't save itself
            }
        }
        return s;
    }

    private transient Map<Integer, NBTTagCompound> tileIndex;

    /** The tile entity data saved for the block at (x, y, z), or null. */
    @javax.annotation.Nullable
    public NBTTagCompound tileAt(int x, int y, int z) {
        if (tileIndex == null) {
            Map<Integer, NBTTagCompound> m = new HashMap<>();
            for (int i = 0; i < tiles.tagCount(); i++) {
                NBTTagCompound t = tiles.getCompoundTagAt(i);
                m.put(index(t.getInteger("x"), t.getInteger("y"), t.getInteger("z")), t);
            }
            tileIndex = m;
        }
        return tileIndex.get(index(x, y, z));
    }

    public int index(int x, int y, int z) {
        return (y * sizeZ + z) * sizeX + x;
    }

    public IBlockState getState(int x, int y, int z) {
        return palette.get(blocks[index(x, y, z)]);
    }

    public int volume() {
        return sizeX * sizeY * sizeZ;
    }

    /**
     * True for a cell the survey says nothing about: structure void, which generated plans use for
     * "leave this block as it is", and blocks from mods that are not installed. Ghosts, holograms,
     * material lists and progress counts skip these cells.
     */
    public static boolean isIgnored(IBlockState state) {
        return state.getBlock() == Blocks.STRUCTURE_VOID;
    }

    public int countNonAir() {
        boolean[] air = new boolean[palette.size()];
        for (int i = 0; i < air.length; i++) {
            air[i] = palette.get(i).getBlock() == Blocks.AIR || isIgnored(palette.get(i));
        }
        int n = 0;
        for (int id : blocks) {
            if (!air[id]) {
                n++;
            }
        }
        return n;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Version", FORMAT_VERSION);
        tag.setString("Name", name);
        tag.setString("Author", author);
        tag.setLong("Created", created);
        tag.setInteger("SizeX", sizeX);
        tag.setInteger("SizeY", sizeY);
        tag.setInteger("SizeZ", sizeZ);
        tag.setLong("Origin", origin.toLong());
        tag.setInteger("Dimension", dimension);
        NBTTagList pal = new NBTTagList();
        for (int i = 0; i < palette.size(); i++) {
            IBlockState state = palette.get(i);
            NBTTagCompound e = new NBTTagCompound();
            ResourceLocation rl = state.getBlock().getRegistryName();
            e.setString("Name", rl == null ? "minecraft:air" : rl.toString());
            e.setInteger("Meta", state.getBlock().getMetaFromState(state));
            if (paletteParts.containsKey(i)) e.setString("Parts", paletteParts.get(i));
            if (paletteItems.containsKey(i)) {
                e.setString("Item", paletteItems.get(i));
            }
            if (paletteFaces.containsKey(i)) {
                e.setString("Face", paletteFaces.get(i));
            }
            pal.appendTag(e);
        }
        tag.setTag("Palette", pal);
        tag.setIntArray("Blocks", blocks);
        tag.setTag("Tiles", tiles);
        tag.setTag("Entities", entities);
        return tag;
    }

    @SuppressWarnings("deprecation")
    public static Survey readFromNBT(NBTTagCompound tag) {
        Survey s = new Survey();
        s.name = tag.getString("Name");
        s.author = tag.getString("Author");
        s.created = tag.getLong("Created");
        s.sizeX = tag.getInteger("SizeX");
        s.sizeY = tag.getInteger("SizeY");
        s.sizeZ = tag.getInteger("SizeZ");
        s.origin = BlockPos.fromLong(tag.getLong("Origin"));
        s.dimension = tag.getInteger("Dimension");
        NBTTagList pal = tag.getTagList("Palette", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < pal.tagCount(); i++) {
            NBTTagCompound e = pal.getCompoundTagAt(i);
            String blockName = e.getString("Name");
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(blockName));
            if (block == null || (block == Blocks.AIR && !"minecraft:air".equals(blockName))) {
                s.missingBlocks.add(blockName);
                s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
            } else {
                s.palette.add(block.getStateFromMeta(e.getInteger("Meta")));
            }
            if (e.hasKey("Item")) {
                s.paletteItems.put(i, e.getString("Item"));
                if (e.hasKey("Parts") && !e.getString("Parts").isEmpty()) s.paletteParts.put(i, e.getString("Parts"));
            }
            if (e.hasKey("Face")) {
                s.paletteFaces.put(i, e.getString("Face"));
            }
        }
        s.blocks = tag.getIntArray("Blocks");
        if (s.sizeX <= 0 || s.sizeY <= 0 || s.sizeZ <= 0 || (long) s.sizeX * s.sizeY > Integer.MAX_VALUE / s.sizeZ) {
            throw new IllegalArgumentException("Survey " + s.name + " has invalid dimensions");
        }
        int expected = s.volume();
        if (s.blocks.length != expected) {
            throw new IllegalArgumentException("Survey " + s.name + " is damaged: " + s.blocks.length + " blocks, expected " + expected);
        }
        for (int id : s.blocks) {
            if (id < 0 || id >= s.palette.size()) {
                throw new IllegalArgumentException("Survey " + s.name + " is damaged: block index " + id + " outside its palette");
            }
        }
        s.tiles = tag.getTagList("Tiles", Constants.NBT.TAG_COMPOUND);
        s.entities = tag.getTagList("Entities", Constants.NBT.TAG_COMPOUND);
        return s;
    }
}
