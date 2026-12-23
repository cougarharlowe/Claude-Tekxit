package tekxit.turtlelens;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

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
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The small fleet file: world/turtlelens/fleet.json, one compact line per turtle, about 200 bytes each.
 * <p>
 * Position, facing, fuel and when it was last seen come from the server, for every turtle (with or without a
 * Lens Modem). Job, percent done, state, the reason it waits, and the program's version come from the turtle's
 * own file {@code fleet-status.txt} (key=value lines), which the shared program writes. A turtle in an unloaded
 * chunk keeps its last line, marked loaded=false, instead of disappearing.
 * <p>
 * fleet-events.jsonl only gets a line when something changes (state, reason, job, a turtle lost or back), so a
 * check reads the small file or the new events, never every log. Files are written off the server thread.
 */
public final class FleetFile {

    private static final Map<Integer, Map<String, Object>> LAST = new TreeMap<>();
    private static final Map<Integer, String> LAST_KEY = new TreeMap<>();
    private static ExecutorService io;
    private static boolean loaded;

    private FleetFile() {
    }

    private static synchronized ExecutorService io() {
        if (io == null) {
            io = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "TurtleLens fleet file");
                t.setDaemon(true);
                return t;
            });
        }
        return io;
    }

    /** Server thread: gathers the fleet (cheap), then hands the writing to the file thread. */
    public static synchronized void update() {
        File root = LensFiles.root();
        if (!loaded) {
            loaded = true;
            readOld(new File(root, "fleet.json"));
        }
        long now = System.currentTimeMillis();
        File computers = new File(DimensionManager.getCurrentSaveRootDirectory(), "computer");
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        List<String> events = new ArrayList<>();
        for (WorldServer world : DimensionManager.getWorlds()) {
            int dim = world.provider.getDimension();
            for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
                if (!(te instanceof TileTurtle) || te.isInvalid()) continue;
                TileComputerBase c = (TileComputerBase) te;
                int id = c.getComputerID();
                if (id < 0) continue;
                ITurtleAccess t = ((TileTurtle) te).getAccess();
                BlockPos p = t.getPosition();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", id);
                m.put("name", c.getLabel() == null ? String.valueOf(id) : c.getLabel());
                m.put("dim", dim);
                m.put("x", p.getX());
                m.put("y", p.getY());
                m.put("z", p.getZ());
                m.put("f", LensPeripheral.facingNumber(t.getDirection()));
                m.put("fuel", t.getFuelLevel());
                m.put("lens", hasLens(t));
                m.put("loaded", true);
                m.put("seen", now);
                status(new File(computers, String.valueOf(id)), m);
                Map<String, Object> before = LAST.get(id);
                if (before != null && Objects.equals(before.get("x"), m.get("x")) && Objects.equals(before.get("y"), m.get("y"))
                    && Objects.equals(before.get("z"), m.get("z")) && before.get("moved") != null) {
                    m.put("moved", before.get("moved"));
                } else {
                    m.put("moved", now);
                }
                seen.add(id);
                LAST.put(id, m);
                change(id, m, events, now);
            }
        }
        for (Map.Entry<Integer, Map<String, Object>> e : LAST.entrySet()) {
            if (seen.contains(e.getKey())) continue;
            Map<String, Object> m = e.getValue();
            if (Boolean.TRUE.equals(m.get("loaded"))) {
                m.put("loaded", false);
                change(e.getKey(), m, events, now);
            }
        }
        StringBuilder b = new StringBuilder("{\"time\":").append(now).append(",\"turtles\":[\n");
        boolean first = true;
        for (Map<String, Object> m : LAST.values()) {
            if (!first) b.append(",\n");
            first = false;
            b.append(LensFiles.COMPACT.toJson(m));
        }
        b.append("\n]}\n");
        String text = b.toString();
        io().submit(() -> {
            try {
                root.mkdirs();
                File tmp = new File(root, "fleet.json.tmp");
                Files.write(tmp.toPath(), text.getBytes(StandardCharsets.UTF_8));
                move(tmp, new File(root, "fleet.json"));
                if (!events.isEmpty()) {
                    File log = new File(root, "fleet-events.jsonl");
                    if (log.length() > 1024L * 1024) {
                        Files.move(log.toPath(), new File(root, "fleet-events-1.jsonl").toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                    Files.write(log.toPath(), (String.join("\n", events) + "\n").getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                }
            } catch (IOException ex) {
                TurtleLens.LOGGER.warn("Could not write the fleet file: {}", ex.toString());
            }
        });
    }

    /** Windows refuses to replace a file another program has open for a moment: try again a few times. */
    static void move(File from, File to) throws IOException {
        IOException last = null;
        for (int i = 0; i < 5; i++) {
            try {
                Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                last = e;
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw last;
    }

    private static boolean hasLens(ITurtleAccess t) {
        for (dan200.computercraft.api.turtle.TurtleSide s : dan200.computercraft.api.turtle.TurtleSide.values()) {
            dan200.computercraft.api.turtle.ITurtleUpgrade u = t.getUpgrade(s);
            if (u != null && u.getUpgradeID().getNamespace().equals(Tags.MOD_ID)) return true;
        }
        return false;
    }

    private static final String[] STATUS_KEYS = { "job", "pct", "state", "why", "prog", "since" };

    /** Reads the turtle's own fleet-status.txt (written by the shared program), at most 1 KB. */
    private static void status(File dir, Map<String, Object> m) {
        File f = new File(dir, "fleet-status.txt");
        if (!f.isFile() || f.length() > 1024) return;
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = line.substring(0, eq).trim(), v = line.substring(eq + 1).trim();
                for (String allowed : STATUS_KEYS) {
                    if (!allowed.equals(k)) continue;
                    if (k.equals("pct") || k.equals("since")) {
                        try {
                            m.put(k, Long.parseLong(v));
                        } catch (NumberFormatException ignored) {
                        }
                    } else {
                        m.put(k, v.length() > 120 ? v.substring(0, 120) : v);
                    }
                }
            }
        } catch (IOException ignored) {
            // the turtle may be writing it right now; next time
        }
    }

    private static void change(int id, Map<String, Object> m, List<String> events, long now) {
        String key = m.get("loaded") + "|" + m.get("state") + "|" + m.get("why") + "|" + m.get("job");
        String before = LAST_KEY.put(id, key);
        if (key.equals(before)) return;
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("t", now);
        e.put("name", m.get("name"));
        e.put("id", id);
        e.put("loaded", m.get("loaded"));
        e.put("state", m.get("state"));
        e.put("why", m.get("why"));
        e.put("job", m.get("job"));
        e.put("at", m.get("x") + "," + m.get("y") + "," + m.get("z"));
        events.add(LensFiles.COMPACT.toJson(e));
    }

    @SuppressWarnings("unchecked")
    private static void readOld(File f) {
        if (!f.isFile()) return;
        try {
            Map<String, Object> old = LensFiles.COMPACT.fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), Map.class);
            Object list = old.get("turtles");
            if (!(list instanceof List)) return;
            for (Object o : (List<Object>) list) {
                if (!(o instanceof Map)) continue;
                Map<String, Object> m = new LinkedHashMap<>((Map<String, Object>) o);
                Object id = m.get("id");
                if (!(id instanceof Number)) continue;
                for (String k : new String[] { "id", "dim", "x", "y", "z", "f", "fuel", "pct", "seen", "moved", "since" }) {
                    if (m.get(k) instanceof Number) m.put(k, ((Number) m.get(k)).longValue());
                }
                m.put("loaded", false);
                LAST.put(((Number) id).intValue(), m);
                LAST_KEY.put(((Number) id).intValue(), m.get("loaded") + "|" + m.get("state") + "|" + m.get("why") + "|" + m.get("job"));
            }
        } catch (Exception e) {
            TurtleLens.LOGGER.warn("Could not read the old fleet file: {}", e.toString());
        }
    }

    /** The job a turtle's program last reported (fleet-status.txt), or null. */
    public static synchronized Object job(int id) {
        Map<String, Object> m = LAST.get(id);
        return m == null ? null : m.get("job");
    }

    public static synchronized void clear() {
        LAST.clear();
        LAST_KEY.clear();
        loaded = false;
    }
}
