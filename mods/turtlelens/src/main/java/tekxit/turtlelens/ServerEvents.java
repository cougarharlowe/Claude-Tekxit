package tekxit.turtlelens;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.LensFakePlayer;

/** Server tick: photo time-outs, machine watches and the fleet list. */
public class ServerEvents {

    private int ticks;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PhotoService.tick();
        LiveFeed.tick();
        tekxit.turtlelens.route.Routes.tick();
        ticks++;
        if (LensConfig.fleetListSeconds > 0 && ticks % (LensConfig.fleetListSeconds * 20) == 0) {
            try {
                FleetList.write();
                FleetFile.update();
            } catch (Exception e) {
                TurtleLens.LOGGER.warn("Could not write the fleet list: {}", e.toString());
            }
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) LensFakePlayer.forget(event.getWorld());
    }
}
