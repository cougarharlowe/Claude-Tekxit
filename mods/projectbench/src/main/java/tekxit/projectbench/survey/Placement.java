package tekxit.projectbench.survey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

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

    /** The survey position at a world position inside the placed box (inverse of toLocal), or null. */
    public int[] fromWorld(BlockPos pos) {
        if (!contains(pos)) {
            return null;
        }
        int wx = pos.getX() - anchor.getX();
        int y = pos.getY() - anchor.getY();
        int wz = pos.getZ() - anchor.getZ();
        int x;
        int z;
        switch (rotation) {
            case 1:
                x = wz;
                z = sizeZ - 1 - wx;
                break;
            case 2:
                x = sizeX - 1 - wx;
                z = sizeZ - 1 - wz;
                break;
            case 3:
                z = wx;
                x = sizeX - 1 - wz;
                break;
            default:
                x = wx;
                z = wz;
        }
        if (mirror) {
            x = sizeX - 1 - x;
        }
        return new int[]{x, y, z};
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
