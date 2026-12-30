// Alpha reading and writing ported from Schematica's SchematicAlpha (github.com/Lunatrius/Schematica,
// MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.survey;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.Constants;
import tekxit.projectbench.PBConfig;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Turns other mods' and vanilla's build files into surveys and back:
 * Schematica / MCEdit / WorldEdit ".schematic" (Alpha), vanilla structure blocks' ".nbt", and our ".pbs".
 */
public final class SchematicFormats {

    private SchematicFormats() {
    }

    /** Read any supported file's bytes (gzip NBT) into a survey called name. */
    public static Survey read(byte[] bytes, String name) throws IOException {
        NBTTagCompound tag = CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes));
        Survey s;
        if (tag.hasKey("Palette", Constants.NBT.TAG_LIST) && tag.hasKey("Blocks", Constants.NBT.TAG_INT_ARRAY)) {
            s = Survey.readFromNBT(tag);
        } else if (tag.hasKey("Blocks", Constants.NBT.TAG_BYTE_ARRAY) && tag.hasKey("Width")) {
            s = readAlpha(tag);
        } else if (tag.hasKey("size", Constants.NBT.TAG_LIST) && tag.hasKey("blocks", Constants.NBT.TAG_LIST)) {
            s = readStructure(tag);
        } else {
            throw new IOException("Not a schematic, structure or Project Bench plan");
        }
        s.name = name;
        if (tag.hasKey("ProjectBenchOrigin", Constants.NBT.TAG_LONG)) {
            s.origin = BlockPos.fromLong(tag.getLong("ProjectBenchOrigin"));
        }
        if (s.created == 0L) {
            s.created = System.currentTimeMillis();
        }
        return s;
    }

    private static int importVolume(Survey s) throws IOException {
        if (s.sizeX <= 0 || s.sizeY <= 0 || s.sizeZ <= 0) {
            throw new IOException("Invalid schematic dimensions");
        }
        if ((long) s.sizeX * s.sizeY > PBConfig.maxSurveyVolume * 16L / s.sizeZ) {
            throw new IOException("That schematic is too big for this server");
        }
        return s.volume();
    }

    private static int add(Survey s, Map<IBlockState, Integer> index, IBlockState state) {
        Integer id = index.get(state);
        if (id == null) {
            id = s.palette.size();
            s.palette.add(state);
            index.put(state, id);
        }
        return id;
    }

    @SuppressWarnings("deprecation")
    public static Survey readAlpha(NBTTagCompound tag) throws IOException {
        byte[] localBlocks = tag.getByteArray("Blocks");
        byte[] localMetadata = tag.getByteArray("Data");
        byte[] extraBlocks = null;
        if (tag.hasKey("AddBlocks")) {
            byte[] nibble = tag.getByteArray("AddBlocks");
            extraBlocks = new byte[nibble.length * 2];
            for (int i = 0; i < nibble.length; i++) {
                extraBlocks[i * 2] = (byte) ((nibble[i] >> 4) & 0xF);
                extraBlocks[i * 2 + 1] = (byte) (nibble[i] & 0xF);
            }
        } else if (tag.hasKey("Add")) {
            extraBlocks = tag.getByteArray("Add");
        }
        Survey s = new Survey();
        s.sizeX = tag.getShort("Width");
        s.sizeY = tag.getShort("Height");
        s.sizeZ = tag.getShort("Length");
        int volume = importVolume(s);
        if (localBlocks.length < volume || localMetadata.length < volume) {
            throw new IOException("Schematic is damaged");
        }
        s.author = tag.getString("Author");

        // Saved ids to block, by name where the file says which names it used (Schematica, MCEdit "BlockIDs").
        Map<Integer, Block> byId = new HashMap<>();
        if (tag.hasKey("SchematicaMapping")) {
            NBTTagCompound mapping = tag.getCompoundTag("SchematicaMapping");
            for (String n : mapping.getKeySet()) {
                Block b = Block.REGISTRY.getObject(new ResourceLocation(n));
                byId.put((int) mapping.getShort(n), b == Blocks.AIR && !"minecraft:air".equals(n) ? null : b);
                if (b == Blocks.AIR && !"minecraft:air".equals(n)) {
                    s.missingBlocks.add(n);
                }
            }
        } else if (tag.hasKey("BlockIDs")) {
            NBTTagCompound mapping = tag.getCompoundTag("BlockIDs");
            for (String k : mapping.getKeySet()) {
                String n = mapping.getString(k);
                Block b = Block.REGISTRY.getObject(new ResourceLocation(n));
                byId.put(Integer.parseInt(k), b == Blocks.AIR && !"minecraft:air".equals(n) ? null : b);
            }
        }

        Map<IBlockState, Integer> index = new HashMap<>();
        s.blocks = new int[volume];
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int i = x + (y * s.sizeZ + z) * s.sizeX;
                    int blockId = (localBlocks[i] & 0xFF) | (extraBlocks != null && i < extraBlocks.length ? (extraBlocks[i] & 0xFF) << 8 : 0);
                    int meta = localMetadata[i] & 0xFF;
                    Block block = byId.containsKey(blockId) ? byId.get(blockId) : Block.REGISTRY.getObjectById(blockId);
                    IBlockState state;
                    if (block == null) {
                        state = Blocks.STRUCTURE_VOID.getDefaultState();
                    } else {
                        try {
                            state = block.getStateFromMeta(meta);
                        } catch (RuntimeException e) {
                            state = block.getDefaultState();
                        }
                    }
                    s.blocks[s.index(x, y, z)] = add(s, index, state);
                }
            }
        }
        if (s.palette.isEmpty()) {
            s.palette.add(Blocks.AIR.getDefaultState());
        }
        s.tiles = tag.getTagList("TileEntities", Constants.NBT.TAG_COMPOUND);
        s.entities = tag.getTagList("Entities", Constants.NBT.TAG_COMPOUND);
        return s;
    }

    /** Vanilla structure block files: cells not listed are structure void, as in vanilla. */
    public static Survey readStructure(NBTTagCompound tag) throws IOException {
        NBTTagList size = tag.getTagList("size", Constants.NBT.TAG_INT);
        Survey s = new Survey();
        s.sizeX = size.getIntAt(0);
        s.sizeY = size.getIntAt(1);
        s.sizeZ = size.getIntAt(2);
        s.author = tag.getString("author");
        s.blocks = new int[importVolume(s)];
        s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
        Map<IBlockState, Integer> index = new HashMap<>();
        index.put(Blocks.STRUCTURE_VOID.getDefaultState(), 0);
        NBTTagList pal = tag.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        int[] palMap = new int[pal.tagCount()];
        for (int i = 0; i < pal.tagCount(); i++) {
            NBTTagCompound e = pal.getCompoundTagAt(i);
            IBlockState st = NBTUtil.readBlockState(e);
            if (st.getBlock() == Blocks.AIR && !"minecraft:air".equals(e.getString("Name"))) {
                s.missingBlocks.add(e.getString("Name"));
                st = Blocks.STRUCTURE_VOID.getDefaultState();
            }
            palMap[i] = add(s, index, st);
        }
        NBTTagList blocks = tag.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound b = blocks.getCompoundTagAt(i);
            NBTTagList pos = b.getTagList("pos", Constants.NBT.TAG_INT);
            int x = pos.getIntAt(0);
            int y = pos.getIntAt(1);
            int z = pos.getIntAt(2);
            int st = b.getInteger("state");
            if (x < 0 || y < 0 || z < 0 || x >= s.sizeX || y >= s.sizeY || z >= s.sizeZ || st < 0 || st >= palMap.length) {
                continue;
            }
            s.blocks[s.index(x, y, z)] = palMap[st];
            if (b.hasKey("nbt")) {
                NBTTagCompound t = b.getCompoundTag("nbt").copy();
                t.setInteger("x", x);
                t.setInteger("y", y);
                t.setInteger("z", z);
                s.tiles.appendTag(t);
            }
        }
        NBTTagList ents = tag.getTagList("entities", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < ents.tagCount(); i++) {
            NBTTagCompound e = ents.getCompoundTagAt(i);
            if (e.hasKey("nbt")) {
                NBTTagCompound t = e.getCompoundTag("nbt").copy();
                t.setTag("Pos", e.getTagList("pos", Constants.NBT.TAG_DOUBLE));
                s.entities.appendTag(t);
            }
        }
        return s;
    }

    /** A Schematica-compatible ".schematic" (Alpha with SchematicaMapping), gzip-compressed. */
    public static byte[] writeAlpha(Survey s) throws IOException {
        NBTTagCompound tag = new NBTTagCompound();
        int size = s.volume();
        byte[] localBlocks = new byte[size];
        byte[] localMetadata = new byte[size];
        byte[] extraBlocks = new byte[size];
        byte[] extraBlocksNibble = new byte[(int) Math.ceil(size / 2.0)];
        boolean extra = false;
        Map<String, Short> mappings = new HashMap<>();
        ItemStack icon = ItemStack.EMPTY;
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int i = x + (y * s.sizeZ + z) * s.sizeX;
                    IBlockState st = s.getState(x, y, z);
                    Block block = st.getBlock();
                    int blockId = Block.REGISTRY.getIDForObject(block);
                    localBlocks[i] = (byte) blockId;
                    localMetadata[i] = (byte) block.getMetaFromState(st);
                    if ((extraBlocks[i] = (byte) (blockId >> 8)) > 0) {
                        extra = true;
                    }
                    mappings.putIfAbsent(String.valueOf(Block.REGISTRY.getNameForObject(block)), (short) blockId);
                    if (icon.isEmpty() && block != Blocks.AIR && !Survey.isIgnored(st)) {
                        try {
                            icon = new ItemStack(block, 1, block.damageDropped(st));
                        } catch (RuntimeException e) {
                            icon = ItemStack.EMPTY;
                        }
                    }
                }
            }
        }
        for (int i = 0; i < extraBlocksNibble.length; i++) {
            if (i * 2 + 1 < extraBlocks.length) {
                extraBlocksNibble[i] = (byte) ((extraBlocks[i * 2] << 4) | extraBlocks[i * 2 + 1]);
            } else {
                extraBlocksNibble[i] = (byte) (extraBlocks[i * 2] << 4);
            }
        }
        NBTTagCompound iconTag = new NBTTagCompound();
        (icon.isEmpty() ? new ItemStack(Blocks.GRASS) : icon).writeToNBT(iconTag);
        tag.setTag("Icon", iconTag);
        tag.setShort("Width", (short) s.sizeX);
        tag.setShort("Length", (short) s.sizeZ);
        tag.setShort("Height", (short) s.sizeY);
        tag.setString("Materials", "Alpha");
        tag.setByteArray("Blocks", localBlocks);
        tag.setByteArray("Data", localMetadata);
        if (extra) {
            tag.setByteArray("AddBlocks", extraBlocksNibble);
        }
        tag.setTag("Entities", s.entities.copy());
        tag.setTag("TileEntities", s.tiles.copy());
        NBTTagCompound nbtMapping = new NBTTagCompound();
        for (Map.Entry<String, Short> e : mappings.entrySet()) {
            nbtMapping.setShort(e.getKey(), e.getValue());
        }
        tag.setTag("SchematicaMapping", nbtMapping);
        // Where it belongs, for our own reading back (Schematica ignores unknown tags).
        tag.setLong("ProjectBenchOrigin", s.origin.toLong());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CompressedStreamTools.writeCompressed(tag, out);
        return out.toByteArray();
    }

    /** Kept for callers using the original file API. */
    public static Survey readFile(byte[] bytes, String name) throws IOException {
        return read(bytes, name);
    }
}
