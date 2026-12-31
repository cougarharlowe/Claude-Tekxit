package homebrewfixes.mixin.forge;

import homebrewfixes.HBState;
import io.netty.channel.Channel;
import io.netty.util.concurrent.Future;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F11. Forge 14.23.5.2860 login race: "Can't serialize unregistered packet".
 * The server thread queues the login-success packet on the connection's netty thread, then right away starts Forge's
 * handshake, which switches the connection to PLAY from the server thread. If netty has not encoded the queued packet
 * yet, it is no longer valid for the new state and the player is kicked.
 * Fix: before the handshake, wait until the netty thread has run everything queued so far (its queue is in order).
 * Normally well under a millisecond; never longer than 2 s, after which Forge carries on as before.
 */
@Mixin(value = NetworkDispatcher.class, remap = false)
public abstract class NetworkDispatcherLoginOrderMixin {
    @Shadow @Final public NetworkManager manager;
    @Unique private static boolean homebrewfixes$logged;

    @Inject(method = "serverToClientHandshake", at = @At("HEAD"), remap = false)
    private void homebrewfixes$sendQueuedLoginPacketsFirst(EntityPlayerMP player, CallbackInfo ci) {
        Channel ch = manager.channel();
        if (ch == null || !ch.isOpen() || ch.eventLoop().inEventLoop()) return;
        long t0 = System.nanoTime();
        try {
            Future<?> done = ch.eventLoop().submit(() -> { });
            if (!done.await(2000L)) HBState.LOG.warn("[F11] login packets still queued after 2 s, continuing anyway");
            else if (!homebrewfixes$logged) {
                homebrewfixes$logged = true;
                HBState.LOG.info("[F11] login order fix active (first wait {} us)", (System.nanoTime() - t0) / 1000L);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {                                     // event loop shutting down
            HBState.LOG.warn("[F11] could not wait for login packets: {}", e.toString());
        }
    }
}
