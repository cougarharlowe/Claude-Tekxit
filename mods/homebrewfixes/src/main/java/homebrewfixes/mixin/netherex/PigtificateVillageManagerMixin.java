package homebrewfixes.mixin.netherex;

import homebrewfixes.HBState;
import logictechcorp.netherex.village.PigtificateVillageManager;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F5. NetherEx 2.2.5 PigtificateVillageManager.onWorldTick calls getVillageData(world, false) every tick for every
 * dimension. For a dimension with no Pigtificate village data (all of them but the Nether here) that ends in
 * MapStorage.getOrLoadData, which checks the disk for the file every time (vanilla doesn't remember misses):
 * ~20 file-system calls per second per loaded dimension, the biggest single mod cost on the idle server.
 * NetherEx already loads saved data when the world loads (onWorldLoad -> loadVillageData) and puts newly created
 * data into its map, so a tick for a dimension that isn't in the map can only find nothing. Skip it.
 */
@Mixin(value = PigtificateVillageManager.class, remap = false)
public abstract class PigtificateVillageManagerMixin {

    @Shadow
    public abstract boolean hasData(World world);

    @Unique private static boolean homebrewfixes$logged;

    @Inject(method = "onWorldTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$skipWorldsWithoutData(TickEvent.WorldTickEvent event, CallbackInfo ci) {
        World world = event.world;
        if (world == null || world.field_72995_K || event.phase != TickEvent.Phase.END) return;
        if (!hasData(world)) {
            if (!homebrewfixes$logged) {
                homebrewfixes$logged = true;
                HBState.LOG.info("[F5] NetherEx: skipping the per-tick village-data disk lookup for dimensions without village data (first: {})",
                    world.field_73011_w.getDimension());
            }
            ci.cancel();
        }
    }
}
