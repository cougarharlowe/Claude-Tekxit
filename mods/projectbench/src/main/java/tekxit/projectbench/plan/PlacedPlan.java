package tekxit.projectbench.plan;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;

/**
 * A survey shown in the world at fixed coordinates for everyone, without a blueprint in anyone's
 * inventory. Turned on and off from a computer next to a Projection Bench, or with /pbplan.
 * The anchor is the low (north-west, bottom) corner; plans made outside the game carry their real
 * world corner as the survey's origin, so they land exactly where they were drawn.
 */
public final class PlacedPlan {

    public static final int LAYERS_ALL = 0;
    public static final int LAYERS_SINGLE = 1;
    public static final int LAYERS_BELOW = 2;

    public final String survey;
    public final int dimension;
    public final BlockPos anchor;
    public final int layerMode;
    /** Layer number counted from the bottom of the plan (0 = its lowest layer). */
    public final int layer;
    /** The survey file's time stamp, so players' games fetch it again when the file changes. */
    public final long stamp;

    public PlacedPlan(String survey, int dimension, BlockPos anchor, int layerMode, int layer, long stamp) {
        this.survey = survey;
        this.dimension = dimension;
        this.anchor = anchor;
        this.layerMode = layerMode;
        this.layer = layer;
        this.stamp = stamp;
    }

    public PlacedPlan withLayers(int mode, int newLayer) {
        return new PlacedPlan(survey, dimension, anchor, mode, newLayer, stamp);
    }

    public PlacedPlan withStamp(long newStamp) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, newStamp);
    }

    public boolean showLayer(int y) {
        switch (layerMode) {
            case LAYERS_SINGLE:
                return y == layer;
            case LAYERS_BELOW:
                return y <= layer;
            default:
                return true;
        }
    }

    public static String layerModeName(int mode) {
        switch (mode) {
            case LAYERS_SINGLE:
                return "single";
            case LAYERS_BELOW:
                return "below";
            default:
                return "all";
        }
    }

    /** "all", "single" (or "layer") and "below"; -1 for anything else. */
    public static int layerModeByName(String name) {
        switch (name == null ? "" : name.toLowerCase()) {
            case "all":
                return LAYERS_ALL;
            case "single":
            case "layer":
            case "one":
                return LAYERS_SINGLE;
            case "below":
            case "up_to":
            case "upto":
                return LAYERS_BELOW;
            default:
                return -1;
        }
    }

    public NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Survey", survey);
        t.setInteger("Dim", dimension);
        t.setLong("Anchor", anchor.toLong());
        t.setInteger("LayerMode", layerMode);
        t.setInteger("Layer", layer);
        return t;
    }

    public static PlacedPlan read(NBTTagCompound t) {
        return new PlacedPlan(t.getString("Survey"), t.getInteger("Dim"), BlockPos.fromLong(t.getLong("Anchor")),
                t.getInteger("LayerMode"), t.getInteger("Layer"), 0L);
    }

    public void write(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, survey);
        buf.writeInt(dimension);
        buf.writeLong(anchor.toLong());
        buf.writeByte(layerMode);
        buf.writeInt(layer);
        buf.writeLong(stamp);
    }

    public static PlacedPlan read(ByteBuf buf) {
        return new PlacedPlan(ByteBufUtils.readUTF8String(buf), buf.readInt(), BlockPos.fromLong(buf.readLong()),
                buf.readByte(), buf.readInt(), buf.readLong());
    }

    /** Changes whenever what the ghost shows changes. */
    public String key() {
        return "plan|" + survey + "|" + dimension + "|" + anchor.toLong() + "|" + layerMode + "|" + layer + "|" + stamp;
    }
}
