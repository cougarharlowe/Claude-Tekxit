package tekxit.projectbench.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.plan.PlacedPlan;
import tekxit.projectbench.plan.PlanControl;
import tekxit.projectbench.survey.SchematicFormats;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveyStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Client to server: one piece of a schematic file from the player's own schematics folder
 * (Schematica's Load). When all pieces are in, it becomes a survey on the server and shows in the
 * world: at its own corner if it carries one, otherwise where the player stands.
 */
public class PacketUpload implements IMessage {

    public static final int PART_SIZE = 30000;
    public static final int MAX_PARTS = 512;

    public String name = "";
    public int part;
    public int total;
    public byte[] data = new byte[0];

    public PacketUpload() {
    }

    public PacketUpload(String name, int part, int total, byte[] data) {
        this.name = name;
        this.part = part;
        this.total = total;
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        name = ByteBufUtils.readUTF8String(buf);
        part = buf.readInt();
        total = buf.readInt();
        int len = buf.readInt();
        if (len < 0 || len > PART_SIZE) {
            throw new IllegalArgumentException("Bad upload part length " + len);
        }
        data = new byte[len];
        buf.readBytes(data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, name);
        buf.writeInt(part);
        buf.writeInt(total);
        buf.writeInt(data.length);
        buf.writeBytes(data);
    }

    private static final Map<UUID, byte[][]> PENDING = new HashMap<>();

    public static class Handler implements IMessageHandler<PacketUpload, IMessage> {
        @Override
        public IMessage onMessage(PacketUpload msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> receive(player, msg));
            return null;
        }
    }

    private static void say(EntityPlayerMP player, String text) {
        player.sendMessage(new TextComponentString(text));
    }

    private static void receive(EntityPlayerMP player, PacketUpload msg) {
        if (!PBConfig.loadEnabled && !player.canUseCommand(2, "")) {
            say(player, "Loading schematics is turned off on this server");
            return;
        }
        if (msg.total <= 0 || msg.total > MAX_PARTS || msg.part < 0 || msg.part >= msg.total) {
            return;
        }
        byte[][] parts = PENDING.get(player.getUniqueID());
        if (parts == null || parts.length != msg.total || msg.part == 0) {
            parts = new byte[msg.total][];
            PENDING.put(player.getUniqueID(), parts);
        }
        parts[msg.part] = msg.data;
        for (byte[] p : parts) {
            if (p == null) {
                return;
            }
        }
        PENDING.remove(player.getUniqueID());
        try {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            for (byte[] p : parts) {
                all.write(p);
            }
            byte[] bytes = all.toByteArray();
            String name = SurveyStore.cleanName(msg.name);
            if (name == null) {
                say(player, "That file name can't be used");
                return;
            }
            if (!player.canUseCommand(2, "") && usedKilobytes(player.getName()) + bytes.length / 1024 > PBConfig.playerQuotaKilobytes) {
                say(player, "Your uploaded plans are over this server's limit of " + PBConfig.playerQuotaKilobytes + " KB; remove some first");
                return;
            }
            name = SurveyStore.availableName(name, SurveyStore::exists);
            Survey s = SchematicFormats.readFile(bytes, name);
            if (s.volume() > PBConfig.maxSurveyVolume * 16L) {
                say(player, "That schematic is too big for this server");
                return;
            }
            boolean hasOrigin = !s.origin.equals(BlockPos.ORIGIN);
            s.author = player.getName();
            BlockPos at = hasOrigin ? null : new BlockPos(player.posX, player.posY, player.posZ);
            int y = hasOrigin ? s.origin.getY() : at.getY();
            if (y < 0 || s.sizeY > 256 - y) {
                say(player, "The schematic won't fit at Y " + y + " (height " + s.sizeY + ")");
                return;
            }
            SurveyStore.save(s);
            PlacedPlan p;
            try {
                p = PlanControl.show(name, at, player.dimension);
            } catch (PlanControl.PlanException e) {
                say(player, "Saved " + name + " but could not show it. " + e.getMessage());
                return;
            }
            say(player, "Loaded " + name + " (" + s.sizeX + " x " + s.sizeY + " x " + s.sizeZ + ", " + s.countNonAir() + " blocks) at "
                    + p.anchor.getX() + " " + p.anchor.getY() + " " + p.anchor.getZ()
                    + (s.missingBlocks.isEmpty() ? "" : "; blocks from mods that aren't here: " + String.join(", ", s.missingBlocks)));
        } catch (Exception e) {
            ProjectBench.LOGGER.error("Could not load {} from {}", msg.name, player.getName(), e);
            say(player, "Could not load " + msg.name + ": " + e.getMessage());
        }
    }

    /** Kilobytes of survey files this player uploaded (author is their name). */
    private static long usedKilobytes(String author) {
        long total = 0;
        File[] files = SurveyStore.folder().listFiles((d, n) -> n.endsWith(SurveyStore.EXTENSION));
        if (files == null) {
            return 0;
        }
        for (File f : files) {
            tekxit.projectbench.survey.SurveySummary sum = SurveyStore.summary(f.getName().substring(0, f.getName().length() - SurveyStore.EXTENSION.length()));
            if (sum != null && author.equals(sum.author)) {
                total += f.length();
            }
        }
        return total / 1024;
    }
}
