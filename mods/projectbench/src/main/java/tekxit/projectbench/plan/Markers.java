package tekxit.projectbench.plan;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Named marks in the world, kept with the world (data/projectbench_markers.dat):
 * no-dig zones (boxes turtles and other machines may not dig in), waypoints (a named spot with a
 * beam, turtles can go to them) and labels (floating text).
 */
public class Markers extends WorldSavedData {

    public static final String ID = "projectbench_markers";
    public static final int MAX = 256;

    public static final String ZONE = "zone";
    public static final String WAYPOINT = "waypoint";
    public static final String LABEL = "label";

    public static final class Mark {
        public final String name;
        public final String kind;
        public final int dimension;
        /** A point (waypoint, label) is x0 y0 z0 = x1 y1 z1. */
        public final int x0;
        public final int y0;
        public final int z0;
        public final int x1;
        public final int y1;
        public final int z1;
        public final int colour;
        public final String text;

        public Mark(String name, String kind, int dimension, BlockPos a, BlockPos b, int colour, String text) {
            this.name = name;
            this.kind = kind;
            this.dimension = dimension;
            this.x0 = Math.min(a.getX(), b.getX());
            this.y0 = Math.min(a.getY(), b.getY());
            this.z0 = Math.min(a.getZ(), b.getZ());
            this.x1 = Math.max(a.getX(), b.getX());
            this.y1 = Math.max(a.getY(), b.getY());
            this.z1 = Math.max(a.getZ(), b.getZ());
            this.colour = colour & 0xFFFFFF;
            this.text = text == null ? "" : text;
        }

        public boolean contains(int dim, int x, int y, int z) {
            return dim == dimension && x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }

        public NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("Name", name);
            t.setString("Kind", kind);
            t.setInteger("Dim", dimension);
            t.setIntArray("Box", new int[]{x0, y0, z0, x1, y1, z1});
            t.setInteger("Colour", colour);
            t.setString("Text", text);
            return t;
        }

        public static Mark read(NBTTagCompound t) {
            int[] b = t.getIntArray("Box");
            if (b.length != 6) {
                b = new int[6];
            }
            return new Mark(t.getString("Name"), t.getString("Kind"), t.getInteger("Dim"), new BlockPos(b[0], b[1], b[2]),
                    new BlockPos(b[3], b[4], b[5]), t.getInteger("Colour"), t.getString("Text"));
        }

        public void write(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, name);
            ByteBufUtils.writeUTF8String(buf, kind);
            buf.writeInt(dimension);
            buf.writeInt(x0);
            buf.writeInt(y0);
            buf.writeInt(z0);
            buf.writeInt(x1);
            buf.writeInt(y1);
            buf.writeInt(z1);
            buf.writeInt(colour);
            ByteBufUtils.writeUTF8String(buf, text);
        }

        public static Mark read(ByteBuf buf) {
            String name = ByteBufUtils.readUTF8String(buf);
            String kind = ByteBufUtils.readUTF8String(buf);
            int dim = buf.readInt();
            BlockPos a = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
            BlockPos b = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
            return new Mark(name, kind, dim, a, b, buf.readInt(), ByteBufUtils.readUTF8String(buf));
        }
    }

    private final Map<String, Mark> marks = new LinkedHashMap<>();

    public Markers() {
        super(ID);
    }

    public Markers(String id) {
        super(id);
    }

    public static Markers get(World world) {
        MapStorage storage = world.getMapStorage();
        Markers m = (Markers) storage.getOrLoadData(Markers.class, ID);
        if (m == null) {
            m = new Markers();
            storage.setData(ID, m);
        }
        return m;
    }

    public List<Mark> snapshot() {
        return new ArrayList<>(marks.values());
    }

    public Mark get(String name) {
        return marks.get(name.toLowerCase());
    }

    public int size() {
        return marks.size();
    }

    public void put(Mark m) {
        marks.put(m.name.toLowerCase(), m);
        markDirty();
    }

    public boolean remove(String name) {
        boolean had = marks.remove(name.toLowerCase()) != null;
        if (had) {
            markDirty();
        }
        return had;
    }

    /** The no-dig zone holding this block, or null. */
    public Mark zoneAt(int dim, int x, int y, int z) {
        for (Mark m : marks.values()) {
            if (ZONE.equals(m.kind) && m.contains(dim, x, y, z)) {
                return m;
            }
        }
        return null;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        marks.clear();
        NBTTagList list = tag.getTagList("Marks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            Mark m = Mark.read(list.getCompoundTagAt(i));
            if (!m.name.isEmpty()) {
                marks.put(m.name.toLowerCase(), m);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Mark m : marks.values()) {
            list.appendTag(m.write());
        }
        tag.setTag("Marks", list);
        return tag;
    }
}
