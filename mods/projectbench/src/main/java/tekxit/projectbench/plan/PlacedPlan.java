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
    /** Draw the ghost blocks (off: still placed, so it can be watched, but nothing is drawn). */
    public final boolean ghost;
    /** Check it against the world now and then, and raise an alert when a finished build changes. */
    public final boolean watch;
    /** It has been seen complete (for the drift watch). */
    public final boolean finished;
    /** Edit mode: blocks players place or break inside the plan change the plan itself, at once. */
    public final boolean edit;

    public PlacedPlan(String survey, int dimension, BlockPos anchor, int layerMode, int layer, long stamp) {
        this(survey, dimension, anchor, layerMode, layer, stamp, true, false, false, false);
    }

    public PlacedPlan(String survey, int dimension, BlockPos anchor, int layerMode, int layer, long stamp,
                      boolean ghost, boolean watch, boolean finished, boolean edit) {
        this.survey = survey;
        this.dimension = dimension;
        this.anchor = anchor;
        this.layerMode = layerMode;
        this.layer = layer;
        this.stamp = stamp;
        this.ghost = ghost;
        this.watch = watch;
        this.finished = finished;
        this.edit = edit;
    }

    public PlacedPlan withLayers(int mode, int newLayer) {
        return new PlacedPlan(survey, dimension, anchor, mode, newLayer, stamp, ghost, watch, finished, edit);
    }

    public PlacedPlan withStamp(long newStamp) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, newStamp, ghost, watch, finished, edit);
    }

    public PlacedPlan withGhost(boolean on) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, stamp, on, watch, finished, edit);
    }

    public PlacedPlan withWatch(boolean on) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, stamp, ghost, on, on && finished, edit);
    }

    public PlacedPlan withEdit(boolean on) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, stamp, ghost, watch, finished, on);
    }

    public PlacedPlan withFinished(boolean on) {
        return new PlacedPlan(survey, dimension, anchor, layerMode, layer, stamp, ghost, watch, on, edit);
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
        t.setBoolean("Ghost", ghost);
        t.setBoolean("Watch", watch);
        t.setBoolean("Finished", finished);
        t.setBoolean("Edit", edit);
        return t;
    }

    public static PlacedPlan read(NBTTagCompound t) {
        return new PlacedPlan(t.getString("Survey"), t.getInteger("Dim"), BlockPos.fromLong(t.getLong("Anchor")),
                t.getInteger("LayerMode"), t.getInteger("Layer"), 0L, !t.hasKey("Ghost") || t.getBoolean("Ghost"),
                t.getBoolean("Watch"), t.getBoolean("Finished"), t.getBoolean("Edit"));
    }

    public void write(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, survey);
        buf.writeInt(dimension);
        buf.writeLong(anchor.toLong());
        buf.writeByte(layerMode);
        buf.writeInt(layer);
        buf.writeLong(stamp);
        buf.writeBoolean(ghost);
        buf.writeBoolean(watch);
        buf.writeBoolean(finished);
        buf.writeBoolean(edit);
    }

    public static PlacedPlan read(ByteBuf buf) {
        return new PlacedPlan(ByteBufUtils.readUTF8String(buf), buf.readInt(), BlockPos.fromLong(buf.readLong()),
                buf.readByte(), buf.readInt(), buf.readLong(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }

    /** Changes whenever what the ghost shows changes. */
    public String key() {
        return "plan|" + survey + "|" + dimension + "|" + anchor.toLong() + "|" + layerMode + "|" + layer + "|" + stamp;
    }
}
