package homebrewfixes.mixin.weaponmaster;

import homebrewfixes.HBState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F9 (client only). YDM's Weaponmaster 4.2.3: every client packet handler starts with
 * Minecraft.getMinecraft().world.playerEntities. Packets the client thread runs after leaving a server (or while
 * switching dimensions) find world == null and crash the game (crash-2026-12-07_23.19.14-client.txt,
 * ItemStackCPacket$Handler.handle line 58). With no world there is no player to update, so skip the packet.
 * Listed under "client" in the mixin config, so it is never applied on a dedicated server.
 */
@Mixin(targets = {
    "com.minecraftserverzone.weaponmaster.setup.networking.client.BlacklistCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.HandActionCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.HideTickCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.ItemStackCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.PositionsCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.RemovePlayerCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.RotationsCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.ScaleCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.SelectedSlotCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.SendHandshakeCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.SlotAttachmentCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.SlotMoverCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.ToggleCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.UniqueItemSettingsCPacket$Handler",
    "com.minecraftserverzone.weaponmaster.setup.networking.client.WhitelistCPacket$Handler"
}, remap = false)
public abstract class ClientPacketWorldGuardMixin {

    @Unique private static int homebrewfixes$skipped;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$skipWithoutWorld(CallbackInfo ci) {
        Minecraft mc = Minecraft.func_71410_x();
        if (mc == null || mc.field_71441_e == null) {                 // Minecraft.world
            homebrewfixes$skipped++;
            if (homebrewfixes$skipped <= 5 || homebrewfixes$skipped % 100 == 0) {
                HBState.LOG.info("[F9] Weaponmaster: skipped a packet that arrived with no world loaded ({} so far)", homebrewfixes$skipped);
            }
            ci.cancel();
        }
    }
}
