package hbfpsfixes.mixin.valkyrie;

import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Valkyrie 0.3-dev-5 sets mipmapLevels = 4 every 5 ticks (and hides the button), so the game always saves 4 and the next
 * start builds the texture sheet with 4 mip levels. With big packs on AMD that makes animated texture uploads very slow.
 * Keep it at 0 instead. field_151442_I = GameSettings.mipmapLevels.
 */
@Mixin(targets = "dev.redstudio.valkyrie.handlers.ClientEventHandler", remap = false)
public abstract class ValkyrieMipmapMixin {
    @Redirect(method = "onPentaTickEvent", remap = false, at = @At(value = "FIELD", opcode = 181, remap = false,
        target = "Lnet/minecraft/client/settings/GameSettings;field_151442_I:I"))
    private static void hbfpsfixes$mipmapsOff(GameSettings settings, int forced) {
        settings.field_151442_I = 0;
    }
}
