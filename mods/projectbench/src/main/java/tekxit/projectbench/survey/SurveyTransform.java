// Rotation and flip rules ported from Schematica's RotationHelper and FlipHelper
// (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.survey;

import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.common.util.Constants;
import tekxit.projectbench.util.BlockStateHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns a survey a quarter around any axis (Schematica's Rotate with a direction) or flips it
 * across any axis, as a new survey. Block states that face somewhere turn with it.
 */
public final class SurveyTransform {

    private static final EnumFacing[][] FACINGS = new EnumFacing[EnumFacing.VALUES.length][];
    private static final EnumFacing.Axis[][] AXISES = new EnumFacing.Axis[EnumFacing.Axis.values().length][];
    private static final BlockLog.EnumAxis[][] AXISES_LOG = new BlockLog.EnumAxis[EnumFacing.Axis.values().length][];
    private static final BlockQuartz.EnumType[][] AXISES_QUARTZ = new BlockQuartz.EnumType[EnumFacing.Axis.values().length][];

    private SurveyTransform() {
    }

    private static Vec3i rotateDimensions(EnumFacing axis, int width, int height, int length) {
        switch (axis) {
            case DOWN:
            case UP:
                return new Vec3i(length, height, width);
            case NORTH:
            case SOUTH:
                return new Vec3i(height, width, length);
            default:
                return new Vec3i(width, length, height);
        }
    }

    private static int[] rotatePos(int x, int y, int z, EnumFacing axis, Vec3i d) {
        switch (axis) {
            case DOWN:
                return new int[]{z, y, d.getZ() - 1 - x};
            case UP:
                return new int[]{d.getX() - 1 - z, y, x};
            case NORTH:
                return new int[]{d.getX() - 1 - y, x, z};
            case SOUTH:
                return new int[]{y, d.getY() - 1 - x, z};
            case WEST:
                return new int[]{x, d.getY() - 1 - z, y};
            default:
                return new int[]{x, z, d.getZ() - 1 - y};
        }
    }

    private static int[] flipPos(int x, int y, int z, EnumFacing axis, Vec3i d) {
        switch (axis) {
            case DOWN:
            case UP:
                return new int[]{x, d.getY() - 1 - y, z};
            case NORTH:
            case SOUTH:
                return new int[]{x, y, d.getZ() - 1 - z};
            default:
                return new int[]{d.getX() - 1 - x, y, z};
        }
    }

    public static Survey rotate(Survey s, EnumFacing axis) {
        Vec3i d = rotateDimensions(axis, s.sizeX, s.sizeY, s.sizeZ);
        return transform(s, d, true, axis);
    }

    public static Survey flip(Survey s, EnumFacing axis) {
        return transform(s, new Vec3i(s.sizeX, s.sizeY, s.sizeZ), false, axis);
    }

    private static Survey transform(Survey s, Vec3i d, boolean rotate, EnumFacing axis) {
        Survey out = new Survey();
        out.name = s.name;
        out.author = s.author;
        out.created = System.currentTimeMillis();
        out.origin = s.origin;
        out.dimension = s.dimension;
        out.sizeX = d.getX();
        out.sizeY = d.getY();
        out.sizeZ = d.getZ();
        out.blocks = new int[s.blocks.length];
        out.missingBlocks.addAll(s.missingBlocks);
        Map<Object, Integer> index = new HashMap<>();
        int[] remap = new int[s.palette.size()];
        for (int i = 0; i < remap.length; i++) {
            IBlockState st = s.palette.get(i);
            IBlockState t = rotate ? rotateBlock(st, axis) : flipBlock(st, axis);
            // Keep which item places it (a pipe's type) and turn a facing kept in the machine's data.
            String item = s.paletteItems.get(i);
            String parts = s.paletteParts.get(i);
            String face = s.paletteFaces.get(i);
            if (face != null) {
                EnumFacing f = EnumFacing.byName(face);
                if (f != null) {
                    EnumFacing g = rotate ? getRotatedFacing(axis, f) : (f.getAxis() == axis.getAxis() ? f.getOpposite() : f);
                    face = g.getAxis().isHorizontal() ? g.getName() : null;
                }
            }
            Object key = item == null && face == null ? t : java.util.Arrays.asList(t, item, face, parts);
            Integer id = index.get(key);
            if (id == null) {
                id = out.palette.size();
                out.palette.add(t);
                if (item != null) {
                    out.paletteItems.put(id, item);
                }
                if (face != null) {
                    out.paletteFaces.put(id, face);
                }
                if (parts != null) out.paletteParts.put(id, parts);
                index.put(key, id);
            }
            remap[i] = id;
        }
        for (int y = 0; y < s.sizeY; y++) {
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int[] p = rotate ? rotatePos(x, y, z, axis, d) : flipPos(x, y, z, axis, d);
                    out.blocks[out.index(p[0], p[1], p[2])] = remap[s.blocks[s.index(x, y, z)]];
                }
            }
        }
        for (int i = 0; i < s.tiles.tagCount(); i++) {
            NBTTagCompound t = s.tiles.getCompoundTagAt(i).copy();
            int[] p = rotate ? rotatePos(t.getInteger("x"), t.getInteger("y"), t.getInteger("z"), axis, d)
                    : flipPos(t.getInteger("x"), t.getInteger("y"), t.getInteger("z"), axis, d);
            t.setInteger("x", p[0]);
            t.setInteger("y", p[1]);
            t.setInteger("z", p[2]);
            out.tiles.appendTag(t);
        }
        for (int i = 0; i < s.entities.tagCount(); i++) {
            NBTTagCompound e = s.entities.getCompoundTagAt(i).copy();
            NBTTagList pos = e.getTagList("Pos", Constants.NBT.TAG_DOUBLE);
            if (pos.tagCount() == 3) {
                // Entity positions are continuous: use the same rule on the block they stand in, keep the fraction.
                double ex = pos.getDoubleAt(0);
                double ey = pos.getDoubleAt(1);
                double ez = pos.getDoubleAt(2);
                int bx = (int) Math.floor(ex);
                int by = (int) Math.floor(ey);
                int bz = (int) Math.floor(ez);
                int[] p = rotate ? rotatePos(bx, by, bz, axis, d) : flipPos(bx, by, bz, axis, d);
                NBTTagList np = new NBTTagList();
                np.appendTag(new NBTTagDouble(p[0] + 0.5));
                np.appendTag(new NBTTagDouble(p[1] + (ey - by)));
                np.appendTag(new NBTTagDouble(p[2] + 0.5));
                e.setTag("Pos", np);
            }
            out.entities.appendTag(e);
        }
        return out;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static IBlockState rotateBlock(IBlockState blockState, EnumFacing axisRotation) {
        IProperty propertyFacing = BlockStateHelper.getProperty(blockState, "facing");
        if (propertyFacing instanceof PropertyDirection) {
            Comparable value = blockState.getValue(propertyFacing);
            if (value instanceof EnumFacing) {
                EnumFacing facing = getRotatedFacing(axisRotation, (EnumFacing) value);
                if (propertyFacing.getAllowedValues().contains(facing)) {
                    return blockState.withProperty(propertyFacing, facing);
                }
            }
        } else if (propertyFacing instanceof PropertyEnum) {
            if (BlockLever.EnumOrientation.class.isAssignableFrom(propertyFacing.getValueClass())) {
                BlockLever.EnumOrientation orientation = (BlockLever.EnumOrientation) blockState.getValue(propertyFacing);
                BlockLever.EnumOrientation rotated = getRotatedLeverFacing(axisRotation, orientation);
                if (propertyFacing.getAllowedValues().contains(rotated)) {
                    return blockState.withProperty(propertyFacing, rotated);
                }
            }
        }
        IProperty propertyAxis = BlockStateHelper.getProperty(blockState, "axis");
        if (propertyAxis instanceof PropertyEnum) {
            if (EnumFacing.Axis.class.isAssignableFrom(propertyAxis.getValueClass())) {
                EnumFacing.Axis axis = (EnumFacing.Axis) blockState.getValue(propertyAxis);
                return blockState.withProperty(propertyAxis, getRotatedAxis(axisRotation, axis));
            }
            if (BlockLog.EnumAxis.class.isAssignableFrom(propertyAxis.getValueClass())) {
                BlockLog.EnumAxis axis = (BlockLog.EnumAxis) blockState.getValue(propertyAxis);
                return blockState.withProperty(propertyAxis, getRotatedLogAxis(axisRotation, axis));
            }
        }
        IProperty propertyVariant = BlockStateHelper.getProperty(blockState, "variant");
        if (propertyVariant instanceof PropertyEnum && BlockQuartz.EnumType.class.isAssignableFrom(propertyVariant.getValueClass())) {
            BlockQuartz.EnumType type = (BlockQuartz.EnumType) blockState.getValue(propertyVariant);
            return blockState.withProperty(propertyVariant, getRotatedQuartzType(axisRotation, type));
        }
        return blockState;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static IBlockState flipBlock(IBlockState blockState, EnumFacing axis) {
        if (axis.getAxis() == EnumFacing.Axis.Y) {
            if (blockState.getBlock() instanceof BlockStairs) return blockState.cycleProperty(BlockStairs.HALF);
            if (blockState.getBlock() instanceof BlockTrapDoor) return blockState.cycleProperty(BlockTrapDoor.HALF);
            if (blockState.getBlock() instanceof BlockSlab && !((BlockSlab) blockState.getBlock()).isDouble()) {
                return blockState.cycleProperty(BlockSlab.HALF);
            }
        }
        IProperty propertyFacing = BlockStateHelper.getProperty(blockState, "facing");
        if (propertyFacing instanceof PropertyDirection) {
            Comparable value = blockState.getValue(propertyFacing);
            if (value instanceof EnumFacing) {
                EnumFacing side = (EnumFacing) value;
                EnumFacing facing = axis.getAxis() == side.getAxis() ? side.getOpposite() : side;
                if (propertyFacing.getAllowedValues().contains(facing)) {
                    return blockState.withProperty(propertyFacing, facing);
                }
            }
        } else if (propertyFacing instanceof PropertyEnum) {
            if (BlockLever.EnumOrientation.class.isAssignableFrom(propertyFacing.getValueClass())) {
                BlockLever.EnumOrientation side = (BlockLever.EnumOrientation) blockState.getValue(propertyFacing);
                if (axis.getAxis() == side.getFacing().getAxis()) {
                    EnumFacing facing;
                    if (side == BlockLever.EnumOrientation.UP_Z || side == BlockLever.EnumOrientation.DOWN_Z) {
                        facing = EnumFacing.NORTH;
                    } else if (side == BlockLever.EnumOrientation.UP_X || side == BlockLever.EnumOrientation.DOWN_X) {
                        facing = EnumFacing.WEST;
                    } else {
                        facing = side.getFacing();
                    }
                    BlockLever.EnumOrientation flipped = BlockLever.EnumOrientation.forFacings(side.getFacing().getOpposite(), facing);
                    if (propertyFacing.getAllowedValues().contains(flipped)) {
                        return blockState.withProperty(propertyFacing, flipped);
                    }
                }
            }
        }
        return blockState;
    }

    static EnumFacing getRotatedFacing(final EnumFacing source, final EnumFacing side) {
        return FACINGS[source.ordinal()][side.ordinal()];
    }

    private static EnumFacing.Axis getRotatedAxis(final EnumFacing source, final EnumFacing.Axis axis) {
        return AXISES[source.getAxis().ordinal()][axis.ordinal()];
    }

    private static BlockLog.EnumAxis getRotatedLogAxis(final EnumFacing source, final BlockLog.EnumAxis axis) {
        return AXISES_LOG[source.getAxis().ordinal()][axis.ordinal()];
    }

    private static BlockQuartz.EnumType getRotatedQuartzType(final EnumFacing source, final BlockQuartz.EnumType type) {
        return AXISES_QUARTZ[source.getAxis().ordinal()][type.ordinal()];
    }

    private static BlockLever.EnumOrientation getRotatedLeverFacing(final EnumFacing source, final BlockLever.EnumOrientation side) {
        final EnumFacing facing;
        if (source.getAxis().isVertical() && side.getFacing().getAxis().isVertical()) {
            facing = side == BlockLever.EnumOrientation.UP_X || side == BlockLever.EnumOrientation.DOWN_X ? EnumFacing.NORTH : EnumFacing.WEST;
        } else {
            facing = side.getFacing();
        }

        final EnumFacing facingRotated = getRotatedFacing(source, side.getFacing());
        return BlockLever.EnumOrientation.forFacings(facingRotated, facing);
    }

    static {
        FACINGS[EnumFacing.DOWN.ordinal()] = new EnumFacing[] {
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.NORTH
        };
        FACINGS[EnumFacing.UP.ordinal()] = new EnumFacing[] {
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.EAST, EnumFacing.WEST, EnumFacing.NORTH, EnumFacing.SOUTH
        };
        FACINGS[EnumFacing.NORTH.ordinal()] = new EnumFacing[] {
                EnumFacing.EAST, EnumFacing.WEST, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.DOWN, EnumFacing.UP
        };
        FACINGS[EnumFacing.SOUTH.ordinal()] = new EnumFacing[] {
                EnumFacing.WEST, EnumFacing.EAST, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.UP, EnumFacing.DOWN
        };
        FACINGS[EnumFacing.WEST.ordinal()] = new EnumFacing[] {
                EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.UP, EnumFacing.DOWN, EnumFacing.WEST, EnumFacing.EAST
        };
        FACINGS[EnumFacing.EAST.ordinal()] = new EnumFacing[] {
                EnumFacing.SOUTH, EnumFacing.NORTH, EnumFacing.DOWN, EnumFacing.UP, EnumFacing.WEST, EnumFacing.EAST
        };

        AXISES[EnumFacing.Axis.X.ordinal()] = new EnumFacing.Axis[] {
                EnumFacing.Axis.X, EnumFacing.Axis.Z, EnumFacing.Axis.Y
        };
        AXISES[EnumFacing.Axis.Y.ordinal()] = new EnumFacing.Axis[] {
                EnumFacing.Axis.Z, EnumFacing.Axis.Y, EnumFacing.Axis.X
        };
        AXISES[EnumFacing.Axis.Z.ordinal()] = new EnumFacing.Axis[] {
                EnumFacing.Axis.Y, EnumFacing.Axis.X, EnumFacing.Axis.Z
        };

        AXISES_LOG[EnumFacing.Axis.X.ordinal()] = new BlockLog.EnumAxis[] {
                BlockLog.EnumAxis.X, BlockLog.EnumAxis.Z, BlockLog.EnumAxis.Y, BlockLog.EnumAxis.NONE
        };
        AXISES_LOG[EnumFacing.Axis.Y.ordinal()] = new BlockLog.EnumAxis[] {
                BlockLog.EnumAxis.Z, BlockLog.EnumAxis.Y, BlockLog.EnumAxis.X, BlockLog.EnumAxis.NONE
        };
        AXISES_LOG[EnumFacing.Axis.Z.ordinal()] = new BlockLog.EnumAxis[] {
                BlockLog.EnumAxis.Y, BlockLog.EnumAxis.X, BlockLog.EnumAxis.Z, BlockLog.EnumAxis.NONE
        };

        AXISES_QUARTZ[EnumFacing.Axis.X.ordinal()] = new BlockQuartz.EnumType[] {
                BlockQuartz.EnumType.DEFAULT,
                BlockQuartz.EnumType.CHISELED,
                BlockQuartz.EnumType.LINES_Z,
                BlockQuartz.EnumType.LINES_X,
                BlockQuartz.EnumType.LINES_Y
        };
        AXISES_QUARTZ[EnumFacing.Axis.Y.ordinal()] = new BlockQuartz.EnumType[] {
                BlockQuartz.EnumType.DEFAULT,
                BlockQuartz.EnumType.CHISELED,
                BlockQuartz.EnumType.LINES_Y,
                BlockQuartz.EnumType.LINES_Z,
                BlockQuartz.EnumType.LINES_X
        };
        AXISES_QUARTZ[EnumFacing.Axis.Z.ordinal()] = new BlockQuartz.EnumType[] {
                BlockQuartz.EnumType.DEFAULT,
                BlockQuartz.EnumType.CHISELED,
                BlockQuartz.EnumType.LINES_X,
                BlockQuartz.EnumType.LINES_Y,
                BlockQuartz.EnumType.LINES_Z
        };
    }

}
