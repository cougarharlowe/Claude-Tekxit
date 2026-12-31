package homebrewfixes.mixin.animania;

import com.animania.common.handler.AddonHandler;
import homebrewfixes.HBState;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F1. Animania 2.0.3.28 AddonHandler.onWorldLoad runs on EVERY WorldEvent.Load: it clears the shared
 * AdvancementList and re-parses every advancement JSON (vanilla + custom + Forge + addons), 14 times per boot
 * here (once per dimension), each with hundreds of parse-error stack traces. The list is static and shared by
 * all dimensions, so a re-run only changes something if the list was changed since Animania's last run.
 * 0.2.2: decide by content instead of a once-per-start flag. After each real run the size of the server's
 * advancement list is recorded; a later world load skips the handler only while the size is still exactly that.
 * A vanilla /reload (AdvancementManager.reload) rebuilds the list without Animania's add-on entries, the size
 * changes, and Animania runs again on the next world load, exactly when stock would.
 */
@Mixin(value = AddonHandler.class, remap = false)
public abstract class AddonHandlerMixin {

    @Unique
    private static int homebrewfixes$size(World world) {
        MinecraftServer server = world.func_73046_m();
        if (server == null || server.func_191949_aK() == null) return -2;
        int n = 0;
        for (Advancement ignored : server.func_191949_aK().func_192780_b()) n++;
        return n;
    }

    @Inject(method = "onWorldLoad", at = @At("HEAD"), cancellable = true, remap = false)
    private static void homebrewfixes$skipIfUnchanged(WorldEvent.Load event, CallbackInfo ci) {
        World world = event.getWorld();
        if (world == null || world.field_72995_K) return; // client side: untouched
        int now = homebrewfixes$size(world);
        if (HBState.animaniaSizeAfterRun >= 0 && now == HBState.animaniaSizeAfterRun) {
            HBState.animaniaSkipped++;
            HBState.LOG.info("[F1] Animania advancements: list unchanged ({}), skipped the reload for dimension {} ({} skipped so far)",
                now, world.field_73011_w.getDimension(), HBState.animaniaSkipped);
            ci.cancel();
            return;
        }
        HBState.LOG.info("[F1] Animania advancements: loading (list size {} vs {} after its last run) for dimension {}",
            now, HBState.animaniaSizeAfterRun, world.field_73011_w.getDimension());
    }

    @Inject(method = "onWorldLoad", at = @At("RETURN"), remap = false)
    private static void homebrewfixes$recordSize(WorldEvent.Load event, CallbackInfo ci) {
        World world = event.getWorld();
        if (world == null || world.field_72995_K) return;
        HBState.animaniaSizeAfterRun = homebrewfixes$size(world);
    }
}
