package homebrewfixes.mixin.simplyjetpacks;

import homebrewfixes.HBState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tonius.simplyjetpacks.handler.SyncHandler;

import java.util.Map;

/**
 * F7. Simply Jetpacks 2 (1.12.2-2.2.20.0) SyncHandler keeps six HashMaps keyed by the EntityPlayer object (jetpack
 * key states). Entries are removed on logout and dimension change, but not on respawn: every death leaves the old,
 * dead player object (and through it the world and its inventory) in these maps until that player logs out.
 * Here: whenever a key update comes in, entries for dead (replaced) player objects are dropped first.
 */
@Mixin(value = SyncHandler.class, remap = false)
public abstract class SyncHandlerMixin {

    @Shadow @Final private static Map<EntityPlayer, Boolean> flyKeyState;
    @Shadow @Final private static Map<EntityPlayer, Boolean> descendKeyState;
    @Shadow @Final private static Map<EntityPlayer, Boolean> forwardKeyState;
    @Shadow @Final private static Map<EntityPlayer, Boolean> backwardKeyState;
    @Shadow @Final private static Map<EntityPlayer, Boolean> leftKeyState;
    @Shadow @Final private static Map<EntityPlayer, Boolean> rightKeyState;

    @Unique private static int homebrewfixes$removed;

    @Inject(method = "processKeyUpdate", at = @At("HEAD"), remap = false)
    private static void homebrewfixes$dropDeadPlayers(EntityPlayer player, boolean fly, boolean descend, boolean forward,
                                                      boolean backward, boolean left, boolean right, CallbackInfo ci) {
        // Only on a dedicated server, where every call comes through the server thread (MessageKeyboardSync is
        // scheduled there). In single player the client thread (KeybindHandler) and the integrated server thread
        // both write these plain HashMaps, and iterating them here could throw ConcurrentModificationException.
        if (player == null || player.field_70170_p == null || player.field_70170_p.field_72995_K
                || !FMLCommonHandler.instance().getSide().isServer()) return;
        int before = flyKeyState.size();
        try {
            homebrewfixes$clean(flyKeyState);
            homebrewfixes$clean(descendKeyState);
            homebrewfixes$clean(forwardKeyState);
            homebrewfixes$clean(backwardKeyState);
            homebrewfixes$clean(leftKeyState);
            homebrewfixes$clean(rightKeyState);
        } catch (RuntimeException e) {
            return; // never break jetpack input over a cleanup; the next key update tries again
        }
        int gone = before - flyKeyState.size();
        if (gone > 0) {
            homebrewfixes$removed += gone;
            HBState.LOG.info("[F7] Simply Jetpacks: dropped key state of {} dead player object(s) ({} so far)", gone, homebrewfixes$removed);
        }
    }

    @Unique
    private static void homebrewfixes$clean(Map<EntityPlayer, Boolean> map) {
        map.keySet().removeIf(p -> p == null || p.field_70128_L);
    }
}
