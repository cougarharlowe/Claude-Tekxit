package tekxit.turtlelens.live;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.LensFiles;
import tekxit.turtlelens.TurtleLens;
import tekxit.turtlelens.machine.MachineView;
import tekxit.turtlelens.machine.ScreenText;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The live feed: the last thing each computer looked at, kept in memory (for the Energy Control cards)
 * and written to &lt;world&gt;/turtlelens/live/ while the server runs:
 * <ul>
 * <li>live/&lt;channel&gt;.json: the full last view of that channel (turtle-12, link-230-63-315, plethora...)</li>
 * <li>live/latest.json: the last view by anyone</li>
 * <li>live/events.jsonl: one line per look or action, newest last (rolled over at 5 MB)</li>
 * </ul>
 * Watches re-look at a machine every few ticks for a while, so a running machine shows up as it changes.
 * Claude reads these files from the PC; the console mirror (liveToConsole) puts the one-line summaries
 * in the server log as well.
 */
public final class LiveFeed {

    public static final class Entry {
        public final String channel, by;
        public final long time;
        public final Map<String, Object> data;

        Entry(String channel, String by, Map<String, Object> data) {
            this.channel = channel;
            this.by = by;
            this.data = data;
            this.time = System.currentTimeMillis();
        }
    }

    private static final class Watch {
        final String channel, by;
        final int dim;
        final BlockPos pos;
        final EnumFacing side;
        final int every;
        final long until;
        String lastSummary = "";
        long next;

        Watch(String channel, String by, int dim, BlockPos pos, @Nullable EnumFacing side, int every, long until) {
            this.channel = channel;
            this.by = by;
            this.dim = dim;
            this.pos = pos;
            this.side = side;
            this.every = every;
            this.until = until;
        }
    }

    private static final Map<String, Entry> LATEST = new ConcurrentHashMap<>();
    private static final Map<String, Watch> WATCHES = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_WRITE = new ConcurrentHashMap<>();
    /** channel -> {time, json}: a full write held back by the once-a-second limit. */
    private static final Map<String, Object[]> PENDING = new ConcurrentHashMap<>();
    private static volatile Entry last;
    private static ExecutorService io;
    private static long ticks;

    private LiveFeed() {
    }

    private static synchronized ExecutorService io() {
        if (io == null) {
            io = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "TurtleLens live feed");
                t.setDaemon(true);
                return t;
            });
        }
        return io;
    }

    public static void record(String channel, String by, Map<String, Object> data) {
        Entry e = new Entry(channel, by, data);
        LATEST.put(channel, e);
        last = e;
        if (!LensConfig.liveFeed) return;
        String summary = ScreenText.summary(data);
        if (LensConfig.liveToConsole) TurtleLens.LOGGER.info("[lens {}] {}", channel, summary);
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("t", e.time);
        line.put("channel", channel);
        line.put("by", by);
        line.put("block", data.get("block"));
        line.put("x", data.get("x"));
        line.put("y", data.get("y"));
        line.put("z", data.get("z"));
        line.put("summary", summary);
        String json = LensFiles.GSON.toJson(data);
        String event = LensFiles.COMPACT.toJson(line);
        long now = e.time;
        Long lw = LAST_WRITE.get(channel);
        boolean writeFull = lw == null || now - lw >= 1000;
        if (writeFull) {
            LAST_WRITE.put(channel, now);
            PENDING.remove(channel);
        } else {
            // too soon after the last full write: keep it, and tick() writes it once the second is over,
            // so the newest state always reaches <channel>.json and latest.json
            PENDING.put(channel, new Object[] { now, json });
        }
        File dir = new File(LensFiles.root(), "live");
        String file = safe(channel) + ".json";
        io().submit(() -> {
            try {
                dir.mkdirs();
                if (writeFull) {
                    write(new File(dir, file), json);
                    write(new File(dir, "latest.json"), json);
                }
                File log = new File(dir, "events.jsonl");
                if (log.length() > 5L * 1024 * 1024) {
                    Files.move(log.toPath(), new File(dir, "events-1.jsonl").toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                Files.write(log.toPath(), (event + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                TurtleLens.LOGGER.warn("Live feed write failed: {}", ex.toString());
            }
        });
    }

    private static void write(File target, String text) throws IOException {
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        Files.write(tmp.toPath(), text.getBytes(StandardCharsets.UTF_8));
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    static String safe(String s) {
        return s.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    @Nullable
    public static Entry get(String channel) {
        return channel == null ? null : LATEST.get(channel);
    }

    @Nullable
    public static Entry latest() {
        return last;
    }

    /** Re-look at a machine every `every` ticks for `seconds` seconds. Same channel = replaced. */
    public static String watch(String channel, String by, WorldServer world, BlockPos pos, @Nullable EnumFacing side, int seconds, int every) {
        if (WATCHES.size() >= LensConfig.maxWatches && !WATCHES.containsKey(channel)) {
            throw new IllegalStateException("Already watching " + WATCHES.size() + " machines (maxWatches in turtlelens.cfg)");
        }
        int ev = Math.max(LensConfig.minWatchTicks, every);
        long until = world.getTotalWorldTime() + Math.min(seconds, LensConfig.maxWatchSeconds) * 20L;
        WATCHES.put(channel, new Watch(channel, by, world.provider.getDimension(), pos.toImmutable(), side, ev, until));
        return channel;
    }

    public static boolean unwatch(String channel) {
        return WATCHES.remove(channel) != null;
    }

    public static List<Map<String, Object>> watches() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Watch w : WATCHES.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("channel", w.channel);
            m.put("x", w.pos.getX());
            m.put("y", w.pos.getY());
            m.put("z", w.pos.getZ());
            m.put("dim", w.dim);
            m.put("everyTicks", w.every);
            out.add(m);
        }
        return out;
    }

    /** Server tick: run the watches that are due. Only changed views are recorded. */
    public static void tick() {
        ticks++;
        if (!PENDING.isEmpty() && ticks % 5 == 0) flushPending();
        if (WATCHES.isEmpty()) return;
        for (Watch w : new ArrayList<>(WATCHES.values())) {
            WorldServer world = DimensionManager.getWorld(w.dim);
            if (world == null || world.getTotalWorldTime() > w.until) {
                WATCHES.remove(w.channel);
                continue;
            }
            if (ticks < w.next) continue;
            w.next = ticks + w.every;
            if (!world.isBlockLoaded(w.pos)) continue;
            try {
                Map<String, Object> v = MachineView.lookOnly(world, w.pos, w.side, w.by + " (watch)");
                String s = ScreenText.summary(v);
                if (!s.equals(w.lastSummary)) {
                    w.lastSummary = s;
                    record(w.channel, w.by + " (watch)", v);
                }
            } catch (Throwable t) {
                WATCHES.remove(w.channel);
                TurtleLens.LOGGER.warn("Stopped watching {}: {}", w.channel, t.toString());
            }
        }
    }

    private static void flushPending() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Object[]> p : new ArrayList<>(PENDING.entrySet())) {
            String channel = p.getKey();
            Long lw = LAST_WRITE.get(channel);
            if (lw != null && now - lw < 1000) continue;
            if (!PENDING.remove(channel, p.getValue())) continue;
            LAST_WRITE.put(channel, now);
            String json = (String) p.getValue()[1];
            File dir = new File(LensFiles.root(), "live");
            String file = safe(channel) + ".json";
            io().submit(() -> {
                try {
                    dir.mkdirs();
                    write(new File(dir, file), json);
                    write(new File(dir, "latest.json"), json);
                } catch (IOException ex) {
                    TurtleLens.LOGGER.warn("Live feed write failed: {}", ex.toString());
                }
            });
        }
    }

    public static void clear() {
        PENDING.clear();
        WATCHES.clear();
        LATEST.clear();
        LAST_WRITE.clear();
        last = null;
    }
}
