package tekxit.projectbench.client;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.network.PacketRequestSurvey;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

/** The client's copies of surveys, fetched from the server the first time a blueprint needs one. */
public final class ClientSurveyCache {

    private static final Map<String, Survey> SURVEYS = new HashMap<>();
    private static final Map<String, Long> REQUESTED = new HashMap<>();
    private static final Map<String, byte[][]> PARTS = new HashMap<>();
    private static final Map<String, Long> STAMPS = new HashMap<>();

    private ClientSurveyCache() {
    }

    /** The survey, or null while it's on its way (asks the server at most every 6 seconds). */
    @Nullable
    public static Survey get(String name) {
        Survey s = SURVEYS.get(name);
        if (s != null) {
            return s;
        }
        long now = System.currentTimeMillis();
        Long last = REQUESTED.get(name);
        if (last == null || now - last > 6000L) {
            REQUESTED.put(name, now);
            ProjectBench.NETWORK.sendToServer(new PacketRequestSurvey(name));
        }
        return null;
    }

    /** A shown plan's file stamp from the server: if it changed since we fetched it, fetch it again. */
    public static void checkStamp(String name, long stamp) {
        if (stamp == 0L) {
            return;
        }
        Long had = STAMPS.put(name, stamp);
        if (had != null && had != stamp) {
            SURVEYS.remove(name);
            REQUESTED.remove(name);
            GhostRenderer.markSurveyDirty(name);
            HologramRenderer.clearAll();
        }
    }

    static void receive(PacketSurveyPart part) {
        if (part.total <= 0 || part.total > 4096 || part.part < 0 || part.part >= part.total) {
            return;
        }
        byte[][] parts = PARTS.get(part.name);
        if (parts == null || parts.length != part.total) {
            parts = new byte[part.total][];
            PARTS.put(part.name, parts);
        }
        parts[part.part] = part.data;
        for (byte[] p : parts) {
            if (p == null) {
                return;
            }
        }
        PARTS.remove(part.name);
        try {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            for (byte[] p : parts) {
                all.write(p);
            }
            NBTTagCompound tag = CompressedStreamTools.readCompressed(new ByteArrayInputStream(all.toByteArray()));
            Survey s = Survey.readFromNBT(tag);
            SURVEYS.put(part.name, s);
            GhostRenderer.markSurveyDirty(part.name);
            HologramRenderer.clearAll();
        } catch (Exception e) {
            ProjectBench.LOGGER.error("Could not read survey {} from the server", part.name, e);
        }
    }

    /** Forget everything, e.g. when leaving a server. */
    public static void clear() {
        SURVEYS.clear();
        REQUESTED.clear();
        PARTS.clear();
        STAMPS.clear();
        HologramRenderer.clearAll();
    }
}
