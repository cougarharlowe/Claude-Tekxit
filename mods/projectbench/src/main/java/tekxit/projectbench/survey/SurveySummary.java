package tekxit.projectbench.survey;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;

/** What the bench list shows about a survey, without its blocks. */
public final class SurveySummary {

    public final String name;
    public final String author;
    public final long created;
    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;
    public final int blocks;
    public final int machines;
    public final int missingMods;

    public SurveySummary(String name, String author, long created, int sizeX, int sizeY, int sizeZ, int blocks, int machines, int missingMods) {
        this.name = name;
        this.author = author;
        this.created = created;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.blocks = blocks;
        this.machines = machines;
        this.missingMods = missingMods;
    }

    public static SurveySummary of(Survey s) {
        return new SurveySummary(s.name, s.author, s.created, s.sizeX, s.sizeY, s.sizeZ, s.countNonAir(), s.tiles.tagCount(), s.missingBlocks.size());
    }

    /** Basic circuits needed to print this survey, on top of the blank blueprint. */
    public int circuitCost(int blocksPerCircuit) {
        return Math.max(1, (blocks + blocksPerCircuit - 1) / blocksPerCircuit);
    }

    public void write(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
        ByteBufUtils.writeUTF8String(buf, author);
        buf.writeLong(created);
        buf.writeInt(sizeX);
        buf.writeInt(sizeY);
        buf.writeInt(sizeZ);
        buf.writeInt(blocks);
        buf.writeInt(machines);
        buf.writeInt(missingMods);
    }

    public static SurveySummary read(ByteBuf buf) {
        return new SurveySummary(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf), buf.readLong(),
                buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }
}
