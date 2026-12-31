package homebrewfixes.mixin.thermaldynamics;

import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.tiles.TileGrid;
import homebrewfixes.CoverLightQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F19 (both sides): covers made of light-giving blocks (glowstone, sea lantern, lit redstone lamp...) give off light.
 * CoFH's BlockCoreTile asks TileCore.getLightValue(); TileGrid only takes its duct units into account and ignores
 * covers, and adding/removing a cover never re-checks the light. Here the duct's light is the brightest of its own
 * value and its covers' (capped at 15), and the light is re-checked when a cover is added or removed, when the client
 * gets the tile's update packet, and (one tick later, see CoverLightQueue) for glowing covers already in the world.
 */
@Mixin(value = TileGrid.class, remap = false)
public abstract class TileGridCoverLightMixin {

    @Inject(method = "getLightValue", at = @At("RETURN"), cancellable = true, remap = false)
    private void homebrewfixes$coverLight(CallbackInfoReturnable<Integer> cir) {
        try {
            int original = cir.getReturnValue();
            int light = CoverLightQueue.coverLight((TileGrid) (Object) this);
            if (light > original) cir.setReturnValue(Math.min(15, light));
        } catch (Throwable t) { /* keep the original value */ }
    }

    @Inject(method = "addCover", at = @At("RETURN"), remap = false)
    private void homebrewfixes$coverAdded(Cover cover, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) CoverLightQueue.relight((TileGrid) (Object) this);
    }

    @Inject(method = "removeCover", at = @At("RETURN"), remap = false)
    private void homebrewfixes$coverRemoved(byte side, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) CoverLightQueue.relight((TileGrid) (Object) this);
    }

    /** client only: handleTilePacket is @SideOnly(CLIENT) and stripped on a dedicated server, hence require = 0 */
    @Inject(method = "handleTilePacket", at = @At("TAIL"), require = 0, remap = false)
    private void homebrewfixes$packet(CallbackInfo ci) {
        CoverLightQueue.relight((TileGrid) (Object) this);
    }

    @Inject(method = "onLoad", at = @At("TAIL"), remap = false)
    private void homebrewfixes$loaded(CallbackInfo ci) {
        CoverLightQueue.queueIfGlowing((TileGrid) (Object) this);
    }
}
