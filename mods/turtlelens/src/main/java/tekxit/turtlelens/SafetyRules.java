package tekxit.turtlelens;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.event.TurtleAttackEvent;
import dan200.computercraft.api.turtle.event.TurtleBlockEvent;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.items.CapabilityItemHandler;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Safety rules for every turtle on the server (any program, with or without a lens), read from
 * world/turtlelens/rules.json. A refused dig or place fails like any other: turtle.dig() returns false and the
 * reason, starting "Turtle Lens rules:".
 * <ul>
 * <li>keepZones: boxes where no turtle digs or places. Each may list allowJobs: job names (or their start, from the
 * fleet file) that may work there.</li>
 * <li>noMachines: never dig a block that holds items or energy (machines, chests, pipes with buffers). A turtle may
 * always pick up an ender chest it set down itself (its dump chest), whatever the other rules say: the owner of each
 * ender chest is kept in world/turtlelens/ender-chests.json, so this holds across restarts. An ender chest another
 * turtle or a player set down is refused. One from before 0.6.0 (no owner known) may be picked up by programs other
 * than the shared job program (old programs only ever dig their own dump chest), not by the shared job program.</li>
 * <li>waterDistance: never dig a block with water or lava within this many blocks in any direction, diagonals
 * included (default 3, Cougar's standing rule; 0 = off; 1 = right beside).</li>
 * <li>torches: never dig a block a torch stands on or hangs from.</li>
 * <li>attack: false = turtles never attack.</li>
 * </ul>
 * The file is written with these defaults and NO zones the first time; it is read again when it changes.
 */
public final class SafetyRules {

    public static final class Zone {
        public String name = "";
        public int x0, y0, z0, x1, y1, z1;
        public int dim;
        public List<String> allowJobs = new ArrayList<>();

        boolean contains(int d, BlockPos p) {
            return d == dim && p.getX() >= Math.min(x0, x1) && p.getX() <= Math.max(x0, x1) && p.getY() >= Math.min(y0, y1)
                && p.getY() <= Math.max(y0, y1) && p.getZ() >= Math.min(z0, z1) && p.getZ() <= Math.max(z0, z1);
        }
    }

    public static final class Rules {
        public String note = "Turtle Lens safety rules. Zones are empty until Cougar confirms them. Edit, save; read again within a few seconds.";
        public boolean enabled = true;
        public List<Zone> keepZones = new ArrayList<>();
        public boolean noMachines = true;
        public int waterDistance = 3;
        public boolean torches = true;
        public boolean attack = false;
        /** job names (or their start) that may ignore noMachines / waterDistance / torches */
        public List<String> machineJobs = new ArrayList<>();
        public List<String> waterJobs = new ArrayList<>();
        public List<String> torchJobs = new ArrayList<>();
    }

    private static Rules rules = new Rules();
    private static long readAt, fileTime = -1;
    /** who set each ender chest down: "dim:x,y,z" -> "turtle:<id>" or "player:<name>" (world/turtlelens/ender-chests.json) */
    private static Map<String, String> CHESTS;

    public static synchronized Rules rules() {
        long now = System.currentTimeMillis();
        if (now - readAt < 3000) return rules;
        readAt = now;
        File f = new File(LensFiles.root(), "rules.json");
        try {
            if (!f.exists()) {
                LensFiles.writeJson(f, new Rules());
            }
            if (f.lastModified() != fileTime) {
                Rules r = LensFiles.GSON.fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), Rules.class);
                if (r != null) {
                    rules = r;
                    if (rules.keepZones == null) rules.keepZones = new ArrayList<>();
                    TurtleLens.LOGGER.info("Turtle Lens rules read: {} keep zone(s), machines {}, water {}, torches {}, attack {}",
                        rules.keepZones.size(), rules.noMachines, rules.waterDistance, rules.torches, rules.attack);
                }
                fileTime = f.lastModified();
            }
        } catch (IOException | RuntimeException e) {
            TurtleLens.LOGGER.warn("Could not read {}: {} (the last good rules stay in force)", f, e.toString());
        }
        return rules;
    }

    private static int id(ITurtleAccess t) {
        try {
            TileEntity te = t.getWorld().getTileEntity(t.getPosition());
            if (te instanceof TileTurtle) return ((TileTurtle) te).getComputerID();
        } catch (RuntimeException ignored) {
        }
        return -1;
    }

    private static String job(ITurtleAccess t) {
        Object j = FleetFile.job(id(t));
        return j == null ? "" : j.toString();
    }

    private static boolean allowed(List<String> jobs, String job) {
        if (jobs == null || job.isEmpty()) return false;
        for (String j : jobs) if (!j.isEmpty() && job.startsWith(j)) return true;
        return false;
    }

    private static String name(IBlockState s) {
        ResourceLocation r = s.getBlock().getRegistryName();
        return r == null ? "unknown" : r.toString();
    }

    /** null = allowed, else the reason */
    static String digRefusal(ITurtleAccess t, World w, BlockPos pos, IBlockState state) {
        Rules r = rules();
        if (!r.enabled) return null;
        String job = job(t);
        int dim = w.provider.getDimension();
        for (Zone z : r.keepZones) {
            if (z.contains(dim, pos) && !allowed(z.allowJobs, job)) return "keep zone '" + z.name + "' at " + str(pos);
        }
        String n = name(state);
        if (n.startsWith("enderstorage:")) {
            // a turtle's own dump chest always comes back (it was set into an open cell, so taking it opens nothing)
            String owner = chestOwner(dim, pos);
            int me = id(t);
            if (owner == null) {
                if (job.isEmpty()) return null;   // from before 0.6.0, dug by an old program: only its own dump chest
                return n + " at " + str(pos) + " was set down before Turtle Lens 0.6.0 (owner not known)";
            }
            if (owner.equals("turtle:" + me)) return null;
            if (owner.startsWith("turtle:")) return n + " at " + str(pos) + " is turtle " + owner.substring(7) + "'s ender chest";
            return n + " at " + str(pos) + " was set down by " + owner.substring(7);
        }
        if (r.noMachines && !allowed(r.machineJobs, job)) {
            TileEntity te = state.getBlock().hasTileEntity(state) ? w.getTileEntity(pos) : null;
            if (te != null && (hasCap(te, true) || hasCap(te, false))) return n + " at " + str(pos) + " is a machine or container";
        }
        if (r.waterDistance > 0 && !allowed(r.waterJobs, job)) {
            int d = r.waterDistance;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int dx = -d; dx <= d; dx++)
                for (int dy = -d; dy <= d; dy++)
                    for (int dz = -d; dz <= d; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;   // every block in the cube around it
                        m.setPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                        if (!w.isBlockLoaded(m)) continue;
                        IBlockState s = w.getBlockState(m);
                        if (s.getMaterial().isLiquid()) return n + " at " + str(pos) + " is next to " + name(s) + " (water rule: " + d + ")";
                    }
        }
        if (r.torches && !allowed(r.torchJobs, job)) {
            for (EnumFacing f : EnumFacing.values()) {
                BlockPos q = pos.offset(f);
                if (!w.isBlockLoaded(q)) continue;
                String qn = name(w.getBlockState(q));
                if (qn.contains("torch") && f != EnumFacing.DOWN) return n + " at " + str(pos) + " holds a torch (" + qn + ")";
            }
            if (n.contains("torch")) return "torches are never dug (" + n + " at " + str(pos) + ")";
        }
        return null;
    }

    private static boolean hasCap(TileEntity te, boolean items) {
        try {
            for (EnumFacing f : new EnumFacing[] { null, EnumFacing.UP, EnumFacing.NORTH }) {
                if (items ? te.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, f)
                    : te.hasCapability(CapabilityEnergy.ENERGY, f)) return true;
            }
        } catch (RuntimeException ignored) {
            return true; // a block that fails to answer is treated as a machine: the safe side
        }
        return false;
    }

    private static String key(int dim, BlockPos p) {
        return dim + ":" + str(p);
    }

    @SuppressWarnings("unchecked")
    private static synchronized Map<String, String> chests() {
        if (CHESTS == null) {
            CHESTS = new HashMap<>();
            File f = new File(LensFiles.root(), "ender-chests.json");
            try {
                if (f.exists()) {
                    Map<String, String> m = LensFiles.GSON.fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), Map.class);
                    if (m != null) CHESTS.putAll(m);
                }
            } catch (IOException | RuntimeException e) {
                TurtleLens.LOGGER.warn("Could not read {}: {}", f, e.toString());
            }
        }
        return CHESTS;
    }

    private static synchronized String chestOwner(int dim, BlockPos p) {
        return chests().get(key(dim, p));
    }

    private static synchronized void setChest(int dim, BlockPos p, String owner) {
        Map<String, String> m = chests();
        String k = key(dim, p);
        if (owner == null ? m.remove(k) == null : owner.equals(m.put(k, owner))) return;
        try {
            LensFiles.writeCompactJson(new File(LensFiles.root(), "ender-chests.json"), new java.util.TreeMap<>(m));
        } catch (IOException | RuntimeException e) {
            TurtleLens.LOGGER.warn("Could not write ender-chests.json: {}", e.toString());
        }
    }

    /** a player sets an ender chest down: theirs (turtles set theirs down through onPlace below) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerPlace(BlockEvent.PlaceEvent e) {
        if (e.isCanceled() || e.getPlayer() == null || e.getPlayer() instanceof FakePlayer) return;
        if (!name(e.getPlacedBlock()).startsWith("enderstorage:")) return;
        setChest(e.getWorld().provider.getDimension(), e.getPos(), "player:" + e.getPlayer().getName());
    }

    /** ender chests that may have just been taken: checked on the next tick (a break event alone is no proof: turtles
     *  fire one as a permission check before they dig) */
    private static final List<Object[]> GONE_CHECK = new ArrayList<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !name(e.getState()).startsWith("enderstorage:")) return;
        synchronized (SafetyRules.class) {
            GONE_CHECK.add(new Object[] { e.getWorld(), e.getPos().toImmutable() });
        }
    }

    @SubscribeEvent
    public void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        List<Object[]> todo;
        synchronized (SafetyRules.class) {
            if (GONE_CHECK.isEmpty()) return;
            todo = new ArrayList<>(GONE_CHECK);
            GONE_CHECK.clear();
        }
        for (Object[] c : todo) {
            World w = (World) c[0];
            BlockPos p = (BlockPos) c[1];
            if (w.isBlockLoaded(p) && !name(w.getBlockState(p)).startsWith("enderstorage:")) setChest(w.provider.getDimension(), p, null);
        }
    }

    private static String str(BlockPos p) {
        return p.getX() + "," + p.getY() + "," + p.getZ();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onDig(TurtleBlockEvent.Dig e) {
        String why = digRefusal(e.getTurtle(), e.getWorld(), e.getPos(), e.getBlock());
        if (why != null) e.setCanceled(true, "Turtle Lens rules: " + why);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onPlace(TurtleBlockEvent.Place e) {
        Rules r = rules();
        if (r.enabled) {
            int dim = e.getWorld().provider.getDimension();
            String job = job(e.getTurtle());
            for (Zone z : r.keepZones) {
                if (z.contains(dim, e.getPos()) && !allowed(z.allowJobs, job)) {
                    e.setCanceled(true, "Turtle Lens rules: keep zone '" + z.name + "' at " + str(e.getPos()));
                    return;
                }
            }
        }
        ResourceLocation item = e.getStack().getItem().getRegistryName();
        if (item != null && item.getNamespace().equals("enderstorage") 
            && e.getWorld().getBlockState(e.getPos()).getBlock().isReplaceable(e.getWorld(), e.getPos())) {
            setChest(e.getWorld().provider.getDimension(), e.getPos(), "turtle:" + id(e.getTurtle()));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(TurtleAttackEvent e) {
        if (rules().enabled && !rules().attack) e.setCanceled(true, "Turtle Lens rules: turtles never attack");
    }

    public static synchronized void clear() {
        readAt = 0;
        fileTime = -1;
        CHESTS = null;
        GONE_CHECK.clear();
    }
}
