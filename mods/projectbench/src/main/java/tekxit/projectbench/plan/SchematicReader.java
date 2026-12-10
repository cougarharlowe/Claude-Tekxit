/*
 * Reading MCEdit / Schematica ".schematic" files is ported from Schematica's SchematicAlpha
 * (github.com/Lunatrius/Schematica, 1.12.2 branch), Copyright (c) Jadran "Lunatrius" Kotnik,
 * MIT licence: see LICENSE-SCHEMATICA-MIT.
 */
package tekxit.projectbench.plan;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import tekxit.projectbench.survey.Survey;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * A ".schematic" file as a Survey. Block ids go through the file's SchematicaMapping (block name to
 * the id used in the file) when it has one, so a schematic made in another world still gets the
 * right blocks; without a mapping the ids are taken as this game's ids. Tile entity data is kept
 * with its positions, as Survey keeps it.
 */
public final class SchematicReader {

    private SchematicReader() {
    }

    public static Survey read(File file, String name) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return fromNBT(CompressedStreamTools.readCompressed(in), name);
        }
    }

    @SuppressWarnings("deprecation")
    public static Survey fromNBT(NBTTagCompound tag, String name) {
        byte[] blocks = tag.getByteArray("Blocks");
        byte[] meta = tag.getByteArray("Data");
        byte[] extra = null;
        if (tag.hasKey("AddBlocks")) {
            // MCEdit: two 4-bit high parts per byte, the first position in the upper half.
            byte[] nibbles = tag.getByteArray("AddBlocks");
            extra = new byte[nibbles.length * 2];
            for (int i = 0; i < nibbles.length; i++) {
                extra[i * 2] = (byte) ((nibbles[i] >> 4) & 0xF);
                extra[i * 2 + 1] = (byte) (nibbles[i] & 0xF);
            }
        } else if (tag.hasKey("Add")) {
            // Schematica's own: one high byte per position.
            extra = tag.getByteArray("Add");
        }
        int width = tag.getShort("Width");
        int height = tag.getShort("Height");
        int length = tag.getShort("Length");
        int volume = width * height * length;
        if (width <= 0 || height <= 0 || length <= 0 || blocks.length < volume || meta.length < volume) {
            throw new IllegalArgumentException("Schematic " + name + " is damaged or empty (" + width + " x " + height + " x " + length + ")");
        }

        Map<Integer, Block> byOldId = new HashMap<>();
        if (tag.hasKey("SchematicaMapping")) {
            NBTTagCompound mapping = tag.getCompoundTag("SchematicaMapping");
            for (String blockName : mapping.getKeySet()) {
                Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(blockName));
                byOldId.put((int) mapping.getShort(blockName), b == null ? Blocks.AIR : b);
            }
        }

        Survey s = new Survey();
        s.name = name;
        s.author = "schematic";
        s.created = System.currentTimeMillis();
        s.sizeX = width;
        s.sizeY = height;
        s.sizeZ = length;
        s.blocks = new int[volume];
        Map<IBlockState, Integer> index = new HashMap<>();
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    int i = x + (y * length + z) * width;
                    int id = (blocks[i] & 0xFF) | (extra != null && i < extra.length ? (extra[i] & 0xFF) << 8 : 0);
                    Block block = byOldId.containsKey(id) ? byOldId.get(id) : Block.getBlockById(id);
                    IBlockState state;
                    try {
                        state = block.getStateFromMeta(meta[i] & 0xF);
                    } catch (RuntimeException e) {
                        state = block.getDefaultState();
                    }
                    Integer pi = index.get(state);
                    if (pi == null) {
                        pi = s.palette.size();
                        s.palette.add(state);
                        index.put(state, pi);
                    }
                    s.blocks[s.index(x, y, z)] = pi;
                }
            }
        }
        NBTTagList tiles = tag.getTagList("TileEntities", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < tiles.tagCount(); i++) {
            NBTTagCompound te = tiles.getCompoundTagAt(i).copy();
            // Schematic tile entities already carry x, y, z relative to the schematic's corner.
            s.tiles.appendTag(te);
        }
        return s;
    }
}
