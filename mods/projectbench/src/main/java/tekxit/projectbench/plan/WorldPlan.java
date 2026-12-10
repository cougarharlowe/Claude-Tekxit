package tekxit.projectbench.plan;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.survey.Placement;

/**
 * A world plan: a survey that belongs at fixed coordinates. Its ghost shows in place for everyone
 * while it's shown, without a Blueprint. The record lives in world/projectbench/plans/NAME.json and
 * the blocks in world/projectbench/surveys/NAME.pbs (imported from plans/NAME.pbs or
 * plans/NAME.schematic when those are newer).
 */
public final class WorldPlan {

    public String name = "";
    /** Low corner of the plan's box after turning, in world coordinates. */
    public BlockPos origin = BlockPos.ORIGIN;
    public int dimension;
    /** Quarter turns clockwise seen from above, 0 to 3. */
    public int rotation;
    public boolean mirror;
    public boolean shown;
    /** ItemBlueprint.LAYERS_ALL, LAYERS_SINGLE or LAYERS_BELOW. */
    public int layerMode = ItemBlueprint.LAYERS_ALL;
    /** Layer counted from the plan's bottom, 0 = its lowest row. */
    public int layer;
    public String note = "";
    /** Who made it ("claude", a player name...). */
    public String by = "";
    public int sizeX;
    public int sizeY;
    public int sizeZ;
    /** Changes whenever the plan's blocks change, so players' games fetch them again. */
    public long version;

    public Placement placement() {
        return new Placement(origin, rotation, mirror, sizeX, sizeY, sizeZ);
    }

    public static String layerModeName(int mode) {
        switch (mode) {
            case ItemBlueprint.LAYERS_SINGLE:
                return "single";
            case ItemBlueprint.LAYERS_BELOW:
                return "below";
            default:
                return "all";
        }
    }

    public static int layerModeOf(String name) {
        if ("single".equalsIgnoreCase(name) || "layer".equalsIgnoreCase(name)) {
            return ItemBlueprint.LAYERS_SINGLE;
        }
        if ("below".equalsIgnoreCase(name)) {
            return ItemBlueprint.LAYERS_BELOW;
        }
        return ItemBlueprint.LAYERS_ALL;
    }

    public WorldPlan copy() {
        WorldPlan p = new WorldPlan();
        p.name = name;
        p.origin = origin;
        p.dimension = dimension;
        p.rotation = rotation;
        p.mirror = mirror;
        p.shown = shown;
        p.layerMode = layerMode;
        p.layer = layer;
        p.note = note;
        p.by = by;
        p.sizeX = sizeX;
        p.sizeY = sizeY;
        p.sizeZ = sizeZ;
        p.version = version;
        return p;
    }

    public void write(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
        buf.writeLong(origin.toLong());
        buf.writeInt(dimension);
        buf.writeByte(rotation);
        buf.writeBoolean(mirror);
        buf.writeBoolean(shown);
        buf.writeByte(layerMode);
        buf.writeInt(layer);
        ByteBufUtils.writeUTF8String(buf, note.length() > 200 ? note.substring(0, 200) : note);
        ByteBufUtils.writeUTF8String(buf, by.length() > 32 ? by.substring(0, 32) : by);
        buf.writeInt(sizeX);
        buf.writeInt(sizeY);
        buf.writeInt(sizeZ);
        buf.writeLong(version);
    }

    public static WorldPlan read(ByteBuf buf) {
        WorldPlan p = new WorldPlan();
        p.name = ByteBufUtils.readUTF8String(buf);
        p.origin = BlockPos.fromLong(buf.readLong());
        p.dimension = buf.readInt();
        p.rotation = buf.readByte() & 3;
        p.mirror = buf.readBoolean();
        p.shown = buf.readBoolean();
        p.layerMode = buf.readByte();
        p.layer = buf.readInt();
        p.note = ByteBufUtils.readUTF8String(buf);
        p.by = ByteBufUtils.readUTF8String(buf);
        p.sizeX = buf.readInt();
        p.sizeY = buf.readInt();
        p.sizeZ = buf.readInt();
        p.version = buf.readLong();
        return p;
    }
}
