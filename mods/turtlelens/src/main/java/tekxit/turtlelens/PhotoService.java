package tekxit.turtlelens;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.turtle.ITurtleAccess;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.FMLCommonHandler;
import tekxit.turtlelens.network.PacketPhotoPart;
import tekxit.turtlelens.network.PacketPhotoRequest;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Real photos. A dedicated server cannot render, so it asks the game of an opted-in player (named in
 * photoPlayers, with allowPhotos on in their own game) to look from the turtle for a few frames and send
 * the picture back in pieces. The idea comes from ClaudeCraft, which switches the client camera to its
 * agent. The turtle must be within that player's view distance, since only loaded chunks can be drawn.
 * When the picture is saved, the turtle gets the event lens_photo(id, true, path); on failure
 * lens_photo(id, false, reason).
 */
public final class PhotoService {

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final long TIMEOUT_MS = 15000;

    static final class Pending {
        int id;
        IComputerAccess computer;
        int computerId;
        String player;
        long deadline;
        int total = -1;
        int bytes;
        final TreeMap<Integer, byte[]> parts = new TreeMap<>();
    }

    private static final Map<Integer, Pending> PENDING = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT = new AtomicInteger(1);

    private PhotoService() {
    }

    static double num(Map<?, ?> opts, String key, double def) {
        Object o = opts.get(key);
        return o instanceof Number ? ((Number) o).doubleValue() : def;
    }

    /** Main thread. Returns the request id; the picture arrives later as a lens_photo event. */
    public static int request(IComputerAccess computer, ITurtleAccess turtle, Map<?, ?> opts) throws LuaException {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        EntityPlayerMP player = pick(server, turtle);
        if (player == null) {
            throw new LuaException("No game can take photos here: one of " + String.join(", ", LensConfig.photoPlayers)
                + " must be online near the turtle, with photos allowed (lensSketch works without)");
        }
        int w = LensPeripheral.clamp((int) num(opts, "width", 640), 64, 1280);
        int h = LensPeripheral.clamp((int) num(opts, "height", 360), 64, 720);
        float fov = (float) Math.max(30, Math.min(110, num(opts, "fov", 70)));
        double yawOffset = num(opts, "yaw", 0);
        double pitchUp = Math.max(-89, Math.min(89, num(opts, "pitch", 0)));

        BlockPos p = turtle.getPosition();
        int facing = LensPeripheral.facingNumber(turtle.getDirection());
        double heading = facing * 90.0 + yawOffset;
        double rad = Math.toRadians(heading);
        // camera near the front face of the turtle, inside its own block so the turtle doesn't hide the view
        double x = p.getX() + 0.5 + Math.sin(rad) * 0.45;
        double y = p.getY() + 0.5;
        double z = p.getZ() + 0.5 - Math.cos(rad) * 0.45;
        float mcYaw = (float) (heading + 180.0);   // Minecraft: 0 south, 90 west, 180 north, 270 east
        float mcPitch = (float) -pitchUp;          // Minecraft: positive looks down

        Pending pending = new Pending();
        pending.id = NEXT.getAndIncrement();
        pending.computer = computer;
        pending.computerId = computer.getID();
        pending.player = player.getName();
        pending.deadline = System.currentTimeMillis() + TIMEOUT_MS;
        PENDING.put(pending.id, pending);
        TurtleLens.NETWORK.sendTo(new PacketPhotoRequest(pending.id, x, y, z, mcYaw, mcPitch, fov, w, h), player);
        return pending.id;
    }

    private static EntityPlayerMP pick(MinecraftServer server, ITurtleAccess turtle) {
        if (server == null) return null;
        int reach = 112; // a 1.12 game draws about 7-10 chunks around the player; farther chunks aren't there
        BlockPos t = turtle.getPosition();
        for (String name : LensConfig.photoPlayers) {
            EntityPlayerMP pl = server.getPlayerList().getPlayerByUsername(name);
            if (pl == null || pl.world != turtle.getWorld()) continue;
            double dx = pl.posX - t.getX(), dz = pl.posZ - t.getZ();
            if (dx * dx + dz * dz <= (double) reach * reach) return pl;
        }
        return null;
    }

    /** Main thread: a piece of a picture (or a refusal) from a player's game. */
    public static void receive(EntityPlayerMP from, PacketPhotoPart part) {
        Pending p = PENDING.get(part.id);
        if (p == null || !p.player.equals(from.getName())) return;
        if (part.total < 0) {
            fail(p, part.message == null || part.message.isEmpty() ? "the game said no" : part.message);
            return;
        }
        if (part.total == 0 || part.total > 400 || part.index < 0 || part.index >= part.total || part.data == null) {
            fail(p, "bad picture data");
            return;
        }
        p.total = part.total;
        if (!p.parts.containsKey(part.index)) {
            p.bytes += part.data.length;
            p.parts.put(part.index, part.data);
        }
        if (p.bytes > MAX_BYTES) {
            fail(p, "picture too big");
            return;
        }
        if (p.parts.size() < p.total) return;

        PENDING.remove(p.id);
        ByteArrayOutputStream all = new ByteArrayOutputStream(p.bytes);
        for (byte[] b : p.parts.values()) all.write(b, 0, b.length);
        byte[] png = all.toByteArray();
        if (png.length < 8 || (png[0] & 0xFF) != 0x89 || png[1] != 'P' || png[2] != 'N' || png[3] != 'G') {
            event(p, false, "not a PNG picture");
            return;
        }
        File file = new File(LensFiles.computerDir(p.computerId), System.currentTimeMillis() + "-photo.png");
        try {
            LensFiles.writeBytes(file, png);
            event(p, true, LensFiles.relative(file));
        } catch (IOException e) {
            event(p, false, "could not save: " + e.getMessage());
        }
    }

    /** Server tick: give up on pictures that never came. */
    public static void tick() {
        long now = System.currentTimeMillis();
        for (Pending p : new ArrayList<>(PENDING.values())) {
            if (now > p.deadline) fail(p, "the game did not send the picture in time");
        }
    }

    private static void fail(Pending p, String why) {
        PENDING.remove(p.id);
        event(p, false, why);
    }

    private static void event(Pending p, boolean ok, String detail) {
        try {
            p.computer.queueEvent("lens_photo", new Object[] { p.id, ok, detail });
        } catch (RuntimeException ignored) {
            // the turtle was unloaded or turned off meanwhile
        }
    }

    public static void clear() {
        PENDING.clear();
    }
}
