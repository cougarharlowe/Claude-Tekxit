package homebrewfixes;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;

/**
 * Tekxit Homebrew Fixes: small, server-side mixin fixes for lag and memory leaks in other mods,
 * plus (0.4.0) a client-only sound-device recovery (key + auto-reload) that never loads on a dedicated server.
 * It never edits other jars. Every fix can be turned off in config/homebrewfixes.cfg.
 */
@Mod(modid = HomebrewFixes.MODID, name = "Tekxit Homebrew Fixes", version = HomebrewFixes.VERSION,
     acceptableRemoteVersions = "*", dependencies = "required-after:mixinbooter")
public class HomebrewFixes {
    public static final String MODID = "homebrewfixes";
    public static final String VERSION = "0.5.8";

    /** FML instantiates only the class for the running side; the client class is never loaded on a dedicated server. */
    @SidedProxy(clientSide = "homebrewfixes.client.HBClientProxy", serverSide = "homebrewfixes.HBCommonProxy")
    public static HBCommonProxy proxy;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
        if (net.minecraftforge.fml.common.Loader.isModLoaded("thermaldynamics") && HBConfig.enabled("thermaldynamics.coverLight")) {
            try { net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Class.forName("homebrewfixes.CoverLightQueue").newInstance()); }   // F19
            catch (Throwable t) { org.apache.logging.log4j.LogManager.getLogger("homebrewfixes").warn("[F19] cover light queue off: {}", t.toString()); }
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("draconicevolution") && HBConfig.enabled("draconic.containmentSurges")) {
            try { net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Class.forName("homebrewfixes.ReactorSurge").newInstance());
                  org.apache.logging.log4j.LogManager.getLogger("homebrewfixes").info("[F15] Draconic containment surges on (about every {} h of running)", HBConfig.getInt("draconic.surgeHours")); }
            catch (Throwable t) { org.apache.logging.log4j.LogManager.getLogger("homebrewfixes").warn("[F15] reactor surges off: {}", t.toString()); }
        }
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        SteelTierFix.run("load complete");   // F14
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        SteelTierFix.run("server start");    // F14, again after every mod
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        RConMainThreadFix.install(FMLCommonHandler.instance().getMinecraftServerInstance());   // F12
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        // single player: the next world opened in the same game session must not reuse this world's cached state
        HBState.resetPerServerState();
    }
}
