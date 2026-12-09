package tekxit.projectbench.block;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Simulation Station: holds a Planning Document and projects it in 3D, with the flow running, above itself. */
public class TileSimulationStation extends TileDocumentHolder {

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos.getX() - 4, pos.getY(), pos.getZ() - 4, pos.getX() + 5, pos.getY() + 6, pos.getZ() + 5);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return 64.0D * 64.0D;
    }
}
