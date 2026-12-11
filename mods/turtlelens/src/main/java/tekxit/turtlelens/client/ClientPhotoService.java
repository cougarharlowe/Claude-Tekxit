package tekxit.turtlelens.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.TurtleLens;
import tekxit.turtlelens.network.PacketPhotoPart;
import tekxit.turtlelens.network.PacketPhotoRequest;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Takes a turtle photo in this game: for a few frames the camera moves to a stand-in entity at the turtle,
 * the world is drawn without the HUD, and the picture is read right after the world pass, before the HUD
 * and screens. Then the view goes back to the player. This is the method ClaudeCraft uses for its agents'
 * screenshots (it reuses the main render path so shader and render mods keep working), done here for
 * Forge 1.12.2. Only runs when this game allows photos (config allowPhotos, toggled with the Turtle Lens key).
 */
public class ClientPhotoService {

    /** Frames to draw from the new spot before capturing, so the chunk list around it is rebuilt. */
    private static final int WARMUP_FRAMES = 4;
    private static final long GIVE_UP_MS = 4000;

    private static final Deque<PacketPhotoRequest> QUEUE = new ArrayDeque<>();
    private static PacketPhotoRequest active;
    private static EntityArmorStand stand;
    private static Entity savedView;
    private static boolean savedHideGui;
    private static int savedThirdPerson;
    private static int frames;
    private static long startedAt;
    private static BufferedImage captured;

    static void request(PacketPhotoRequest message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!LensConfig.allowPhotos) {
            TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(message.id,
                "photos are turned off in that game (Turtle Lens key in Controls)"));
            return;
        }
        if (mc.world == null || mc.player == null) {
            TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(message.id, "the game is not in a world"));
            return;
        }
        if (QUEUE.size() >= 4) {
            TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(message.id, "too many photos waiting"));
            return;
        }
        QUEUE.add(message);
    }

    private static void begin(Minecraft mc, PacketPhotoRequest m) {
        stand = new EntityArmorStand(mc.world);
        stand.setInvisible(true);
        double feetY = m.y - stand.getEyeHeight();
        stand.setPositionAndRotation(m.x, feetY, m.z, m.yaw, m.pitch);
        stand.prevPosX = stand.lastTickPosX = m.x;
        stand.prevPosY = stand.lastTickPosY = feetY;
        stand.prevPosZ = stand.lastTickPosZ = m.z;
        stand.prevRotationYaw = m.yaw;
        stand.prevRotationPitch = m.pitch;
        stand.rotationYawHead = stand.prevRotationYawHead = m.yaw;
        stand.chunkCoordX = MathHelper.floor(m.x) >> 4;
        stand.chunkCoordY = MathHelper.floor(feetY) >> 4;
        stand.chunkCoordZ = MathHelper.floor(m.z) >> 4;

        savedView = mc.getRenderViewEntity();
        savedHideGui = mc.gameSettings.hideGUI;
        savedThirdPerson = mc.gameSettings.thirdPersonView;
        mc.gameSettings.hideGUI = true;
        mc.gameSettings.thirdPersonView = 0;
        mc.setRenderViewEntity(stand);
        frames = 0;
        captured = null;
        startedAt = System.currentTimeMillis();
    }

    private static void restore(Minecraft mc) {
        mc.setRenderViewEntity(savedView != null ? savedView : mc.player);
        mc.gameSettings.hideGUI = savedHideGui;
        mc.gameSettings.thirdPersonView = savedThirdPerson;
        stand = null;
        savedView = null;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.START) {
            if (active == null) {
                active = QUEUE.poll();
                if (active == null) return;
                if (mc.world == null || mc.player == null) {
                    TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(active.id, "the game left the world"));
                    active = null;
                    return;
                }
                begin(mc, active);
            }
            return;
        }
        // END of the frame: hand the view back once the picture is taken (or the attempt timed out)
        if (active == null) return;
        if (captured != null) {
            PacketPhotoRequest done = active;
            BufferedImage image = captured;
            restore(mc);
            active = null;
            captured = null;
            if (mc.player != null) mc.player.sendStatusMessage(new TextComponentString("Turtle Lens: a turtle took a photo"), true);
            sendAsync(mc, done, image);
        } else if (mc.world == null || System.currentTimeMillis() - startedAt > GIVE_UP_MS) {
            int id = active.id;
            if (mc.world != null) restore(mc);
            active = null;
            TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(id, "the game could not draw the view"));
        }
    }

    @SubscribeEvent
    public void onWorldDrawn(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (active == null || stand == null || mc.getRenderViewEntity() != stand || captured != null) return;
        if (++frames < WARMUP_FRAMES) return;
        // read the frame now: the world is drawn, the hand, HUD and screens are not yet
        captured = ScreenShotHelper.createScreenshot(mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier event) {
        if (active != null && stand != null && event.getEntity() == stand) event.setFOV(active.fov);
    }

    /** Scale and encode off the game thread, then send the pieces from the game thread. */
    private static void sendAsync(Minecraft mc, PacketPhotoRequest req, BufferedImage full) {
        Thread t = new Thread(() -> {
            try {
                BufferedImage out = new BufferedImage(req.width, req.height, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = out.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                // keep the aspect: crop the middle of the window to the requested shape
                double want = (double) req.width / req.height, have = (double) full.getWidth() / full.getHeight();
                int cw = full.getWidth(), ch = full.getHeight(), cx = 0, cy = 0;
                if (have > want) {
                    cw = (int) (ch * want);
                    cx = (full.getWidth() - cw) / 2;
                } else {
                    ch = (int) (cw / want);
                    cy = (full.getHeight() - ch) / 2;
                }
                g.drawImage(full, 0, 0, req.width, req.height, cx, cy, cx + cw, cy + ch, null);
                g.dispose();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ImageIO.write(out, "png", bytes);
                byte[] png = bytes.toByteArray();
                int total = (png.length + PacketPhotoPart.PIECE - 1) / PacketPhotoPart.PIECE;
                mc.addScheduledTask(() -> {
                    for (int i = 0; i < total; i++) {
                        int from = i * PacketPhotoPart.PIECE, to = Math.min(png.length, from + PacketPhotoPart.PIECE);
                        TurtleLens.NETWORK.sendToServer(PacketPhotoPart.piece(req.id, i, total, Arrays.copyOfRange(png, from, to)));
                    }
                });
            } catch (IOException | RuntimeException e) {
                mc.addScheduledTask(() -> TurtleLens.NETWORK.sendToServer(PacketPhotoPart.refusal(req.id, "could not encode: " + e)));
            }
        }, "Turtle Lens photo");
        t.setDaemon(true);
        t.start();
    }
}
