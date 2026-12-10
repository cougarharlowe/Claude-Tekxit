package tekxit.projectbench.plan;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.network.PacketMarkers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * No-dig zones, waypoints and labels: adding and removing them, keeping players' games up to date,
 * and enforcing the zones. A block in a zone can't be broken by a turtle, quarry or any other
 * machine that breaks blocks as a fake player; players themselves still can.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class MarkerControl {

    private static final Map<String, Long> LAST_ZONE_ALERT = new HashMap<>();

    private MarkerControl() {
    }

    private static Markers data() throws PlanControl.PlanException {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s == null) {
            throw new PlanControl.PlanException("No server is running");
        }
        return Markers.get(s.getWorld(0));
    }

    public static List<Markers.Mark> all() throws PlanControl.PlanException {
        return data().snapshot();
    }

    public static Markers.Mark get(String name) throws PlanControl.PlanException {
        return data().get(name);
    }

    private static String clean(String raw) throws PlanControl.PlanException {
        String n = raw == null ? "" : raw.replaceAll("[^A-Za-z0-9 _.\\-]", "_").trim();
        if (n.isEmpty() || n.length() > 48) {
            throw new PlanControl.PlanException("Names are 1 to 48 letters, digits, spaces, _ . -");
        }
        return n;
    }

    public static Markers.Mark add(String raw, String kind, int dim, BlockPos a, BlockPos b, int colour, String text)
            throws PlanControl.PlanException {
        String name = clean(raw);
        Markers d = data();
        Markers.Mark old = d.get(name);
        if (old != null && !old.kind.equals(kind)) {
            throw new PlanControl.PlanException("'" + name + "' is already a " + old.kind);
        }
        if (old == null && d.size() >= Markers.MAX) {
            throw new PlanControl.PlanException("Already " + Markers.MAX + " marks; remove one first");
        }
        if (Markers.ZONE.equals(kind)) {
            long vol = (long) (Math.abs(a.getX() - b.getX()) + 1) * (Math.abs(a.getY() - b.getY()) + 1) * (Math.abs(a.getZ() - b.getZ()) + 1);
            if (vol > 64L * 1024 * 1024) {
                throw new PlanControl.PlanException("That zone is too big");
            }
        }
        Markers.Mark m = new Markers.Mark(name, kind, dim, a, b, colour, text);
        d.put(m);
        syncAll();
        return m;
    }

    public static boolean remove(String name) throws PlanControl.PlanException {
        boolean had = data().remove(name);
        if (had) {
            syncAll();
        }
        return had;
    }

    /** The no-dig zone holding this block, or null. */
    public static Markers.Mark zoneAt(int dim, BlockPos p) {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s == null) {
            return null;
        }
        return Markers.get(s.getWorld(0)).zoneAt(dim, p.getX(), p.getY(), p.getZ());
    }

    public static void syncAll() {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s != null) {
            ProjectBench.NETWORK.sendToAll(new PacketMarkers(Markers.get(s.getWorld(0)).snapshot()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s != null && event.player instanceof EntityPlayerMP) {
            ProjectBench.NETWORK.sendTo(new PacketMarkers(Markers.get(s.getWorld(0)).snapshot()), (EntityPlayerMP) event.player);
        }
    }

    /** Machines (turtles, quarries, block breakers) break blocks as fake players: not inside a zone. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof FakePlayer) || event.getWorld().isRemote) {
            return;
        }
        Markers.Mark z = zoneAt(event.getWorld().provider.getDimension(), event.getPos());
        if (z == null) {
            return;
        }
        event.setCanceled(true);
        long now = System.currentTimeMillis();
        Long last = LAST_ZONE_ALERT.get(z.name);
        if (last == null || now - last > 60000L) {
            LAST_ZONE_ALERT.put(z.name, now);
            BlockPos p = event.getPos();
            Alerts.send("zone", z.name, event.getPlayer().getName() + " tried to break " + event.getState().getBlock().getRegistryName()
                    + " at " + p.getX() + " " + p.getY() + " " + p.getZ() + " in no-dig zone " + z.name + " (stopped)");
        }
    }
}
