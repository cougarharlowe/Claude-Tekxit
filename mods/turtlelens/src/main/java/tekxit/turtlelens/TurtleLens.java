package tekxit.turtlelens;

import dan200.computercraft.api.ComputerCraftAPI;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import tekxit.turtlelens.command.CommandLens;
import tekxit.turtlelens.link.LinkProvider;
import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.MachineView;
import tekxit.turtlelens.network.PacketPhotoPart;
import tekxit.turtlelens.network.PacketPhotoRequest;

/**
 * Turtle Lens: lets ComputerCraft programs (and Claude, who reads the files on the PC) see through a turtle.
 *
 * <ul>
 * <li>The Lens Modem turtle upgrade: an ender modem (so rednet keeps working) with extra methods:
 * lensPose, lensLook, lensScan, lensSketch (a picture drawn on the server from block colours, works with
 * nobody online) and lensPhoto (a real rendered picture from an opted-in game client).</li>
 * <li>A fleet list: every loaded turtle and computer written to world/turtlelens/turtles.json.</li>
 * <li>Notes for Claude: /lens pos1, /lens pos2, /lens note &lt;text&gt; (idea from ClaudeCraft's quill).</li>
 * <li>A block and item registry dump at server start, so plans use the pack's real block names.</li>
 * <li>Machine screens (0.2): a computer can open any machine's screen with no player, read it (slots in their
 * places, progress bars, energy, tanks) and work it (move items, put in, take out, press buttons). From a Lens
 * Modem turtle facing the machine, from the Lens Link block touching it, or through Plethora.</li>
 * <li>The live feed (0.2): every look goes to world/turtlelens/live/ while the server runs, and onto Energy
 * Control info panels through two cards, so the player sees what the computer sees.</li>
 * <li>Placing (0.3): lensPlace puts any block of the pack in front of, above or below a turtle facing the way a plan
 * says (turned with rotateBlock until it does), lensRotate and lensFacing; registry/placeable.json says which item
 * places which block.</li>
 * <li>Patterns (0.5): lensPattern encodes AE2 patterns on a Pattern Terminal or an AE2 Stuff Pattern Encoder, one blank each;
 * lensPatternInfo reads one.</li>
 * </ul>
 *
 * Ideas taken from ClaudeCraft (BigPixelLab, MIT): agent-eye screenshots by switching the client camera,
 * notes with marked areas, registry browsing; and from turtle-control (MIT): a block map from what turtles see.
 */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION, acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:computercraft;after:plethora-core;after:energycontrol;after:appliedenergistics2;after:ae2stuff")
public class TurtleLens {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    @Mod.Instance(Tags.MOD_ID)
    public static TurtleLens instance;

    @SidedProxy(clientSide = "tekxit.turtlelens.client.ClientProxy", serverSide = "tekxit.turtlelens.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        NETWORK.registerMessage(PacketPhotoRequest.Handler.class, PacketPhotoRequest.class, 0, Side.CLIENT);
        NETWORK.registerMessage(PacketPhotoPart.Handler.class, PacketPhotoPart.class, 1, Side.SERVER);
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
        MinecraftForge.EVENT_BUS.register(new SafetyRules());
        if (Loader.isModLoaded("energycontrol")) {
            try {
                // By name, so the jar still builds without Energy Control in libs/ (then the cards are left out).
                Class.forName("tekxit.turtlelens.compat.ec.LensCards").getMethod("register").invoke(null);
            } catch (Throwable t) {
                LOGGER.warn("Energy Control cards not added: {}", t.toString());
            }
        }
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ComputerCraftAPI.registerTurtleUpgrade(new LensUpgrade());
        ComputerCraftAPI.registerPeripheralProvider(new LinkProvider());
        proxy.init();
        LOGGER.info("{} {} loaded", Tags.MOD_NAME, Tags.VERSION);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandLens());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        if (LensConfig.dumpRegistryOnStart) {
            try {
                RegistryDump.write();
            } catch (Exception e) {
                LOGGER.warn("Registry dump failed", e);
            }
        }
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        PhotoService.clear();
        Notes.clearSelections();
        LiveFeed.clear();
        FleetFile.clear();
        SafetyRules.clear();
        tekxit.turtlelens.route.Routes.clear();
        MachineView.forget();
    }
}
