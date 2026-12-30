package tekxit.projectbench.survey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

/**
 * Where a blueprint sits in the world: the low corner of the placed box, quarter turns clockwise
 * (seen from above), and an east-west mirror applied before turning. Same order for positions and
 * block states, so stairs, pipes and machines face the right way.
 */
public final class Placement {

    private static final Rotation[] ROTATIONS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    public final BlockPos anchor;
    public final int rotation;
    public final boolean mirror;
    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;

    public Placement(BlockPos anchor, int rotation, boolean mirror, int sizeX, int sizeY, int sizeZ) {
        this.anchor = anchor;
        this.rotation = rotation & 3;
        this.mirror = mirror;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
    }

    public int worldSizeX() {
        return rotation % 2 == 0 ? sizeX : sizeZ;
    }

    public int worldSizeZ() {
        return rotation % 2 == 0 ? sizeZ : sizeX;
    }

    /** Offset from the anchor of the survey's block (x, y, z). */
    public BlockPos toLocal(int x, int y, int z) {
        if (mirror) {
            x = sizeX - 1 - x;
        }
        int wx;
        int wz;
        switch (rotation) {
            case 1:
                wx = sizeZ - 1 - z;
                wz = x;
                break;
            case 2:
                wx = sizeX - 1 - x;
                wz = sizeZ - 1 - z;
                break;
            case 3:
                wx = z;
                wz = sizeX - 1 - x;
                break;
            default:
                wx = x;
                wz = z;
        }
        return new BlockPos(wx, y, wz);
    }

    /** Allocation-free inverse for section scans. Inputs are offsets inside the placed box. */
    public int surveyIndex(int wx, int y, int wz) {
        int x, z;
        switch (rotation) {
            case 1: x = wz; z = sizeZ - 1 - wx; break;
            case 2: x = sizeX - 1 - wx; z = sizeZ - 1 - wz; break;
            case 3: x = sizeX - 1 - wz; z = wx; break;
            default: x = wx; z = wz;
        }
        if (mirror) x = sizeX - 1 - x;
        return (y * sizeZ + z) * sizeX + x;
    }

    /** The survey position at a world position inside the placed box (inverse of toLocal), or null. */
    public int[] fromWorld(BlockPos pos) {
        if (!contains(pos)) {
            return null;
        }
        int y = pos.getY() - anchor.getY();
        int i = surveyIndex(pos.getX() - anchor.getX(), y, pos.getZ() - anchor.getZ());
        return new int[]{i % sizeX, y, i / sizeX % sizeZ};
    }

    public BlockPos toWorld(int x, int y, int z) {
        return anchor.add(toLocal(x, y, z));
    }

    public IBlockState transform(IBlockState state) {
        IBlockState s = state;
        try {
            if (mirror) {
                s = s.withMirror(Mirror.FRONT_BACK);
            }
            return s.withRotation(ROTATIONS[rotation]);
        } catch (RuntimeException e) {
            return state;
        }
    }

    @Nullable
    public String transformFace(@Nullable String face) {
        EnumFacing f = face == null ? null : EnumFacing.byName(face);
        if (f == null) return null;
        if (mirror && f.getAxis() == EnumFacing.Axis.X) f = f.getOpposite();
        return ROTATIONS[rotation].rotate(f).getName();
    }

    /** Convert a world-space turn to the survey's axes. Reflection reverses handedness. */
    public EnumFacing surveyRotationAxis(EnumFacing axis) {
        EnumFacing local = ROTATIONS[(4 - rotation) & 3].rotate(axis);
        return mirror && local.getAxis() != EnumFacing.Axis.X ? local.getOpposite() : local;
    }

    public AxisAlignedBB worldBox() {
        return new AxisAlignedBB(anchor, anchor.add(worldSizeX(), sizeY, worldSizeZ()));
    }

    public boolean contains(BlockPos p) {
        return p.getX() >= anchor.getX() && p.getX() < anchor.getX() + worldSizeX()
                && p.getY() >= anchor.getY() && p.getY() < anchor.getY() + sizeY
                && p.getZ() >= anchor.getZ() && p.getZ() < anchor.getZ() + worldSizeZ();
    }

    /** A key that changes whenever the placement moves, turns or flips. */
    public String key() {
        return anchor.toLong() + "/" + rotation + "/" + mirror;
    }
}
