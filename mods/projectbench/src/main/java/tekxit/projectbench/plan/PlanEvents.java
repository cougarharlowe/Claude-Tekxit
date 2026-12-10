package tekxit.projectbench.plan;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.network.PacketWorldPlans;

/** Server side: look at the plans folder every 5 seconds, and send the plans to each player who joins. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlanEvents {

    private static final int SCAN_EVERY_TICKS = 100;
    private static int ticks;

    private PlanEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (++ticks % SCAN_EVERY_TICKS != 0) {
            return;
        }
        try {
            if (WorldPlanStore.scan()) {
                WorldPlanStore.broadcast();
            }
        } catch (RuntimeException e) {
            ProjectBench.LOGGER.error("World plan scan failed", e);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            WorldPlanStore.scan();
            ProjectBench.NETWORK.sendTo(new PacketWorldPlans(WorldPlanStore.all()), (EntityPlayerMP) event.player);
        }
    }
}
