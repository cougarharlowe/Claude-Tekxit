package tekxit.projectbench;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import tekxit.projectbench.network.PacketBenchPrint;
import tekxit.projectbench.network.PacketBlueprintAction;
import tekxit.projectbench.network.PacketPlanUpdate;
import tekxit.projectbench.network.PacketProjectorSettings;
import tekxit.projectbench.network.PacketRequestSurvey;
import tekxit.projectbench.network.PacketSaveSurvey;
import tekxit.projectbench.network.PacketSurveyList;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.network.PacketSurveyorCorners;
import tekxit.projectbench.network.PacketWorldPlanAction;
import tekxit.projectbench.network.PacketWorldPlans;
import tekxit.projectbench.command.CommandPlans;
import tekxit.projectbench.plan.PlanCheck;
import tekxit.projectbench.plan.WorldPlanStore;
import tekxit.projectbench.survey.SurveyStore;

/**
 * Project Bench: survey a build with the Surveyor's Tool, print it to a Blueprint at the Project
 * Bench, and rebuild it anywhere from the Blueprint's ghost blocks. The Projection Bench shows a
 * survey as a hologram; the Planning Bench and Planning Document lay out machines and pipes like the
 * refinery map page, and the Simulation Station projects that plan in 3D with the flow running.
 * World plans are surveys that belong at fixed coordinates: dropped into world/projectbench/plans/,
 * shown in place for everyone, switched with /pb, the Projection Bench screen or ComputerCraft.
 */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public class ProjectBench {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    @Mod.Instance(Tags.MOD_ID)
    public static ProjectBench instance;

    @SidedProxy(clientSide = "tekxit.projectbench.client.ClientProxy", serverSide = "tekxit.projectbench.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        int id = 0;
        NETWORK.registerMessage(PacketSaveSurvey.Handler.class, PacketSaveSurvey.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketBenchPrint.Handler.class, PacketBenchPrint.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketRequestSurvey.Handler.class, PacketRequestSurvey.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketBlueprintAction.Handler.class, PacketBlueprintAction.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketSurveyorCorners.Handler.class, PacketSurveyorCorners.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketSurveyList.Handler.class, PacketSurveyList.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketSurveyPart.Handler.class, PacketSurveyPart.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketProjectorSettings.Handler.class, PacketProjectorSettings.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketPlanUpdate.Handler.class, PacketPlanUpdate.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketWorldPlans.Handler.class, PacketWorldPlans.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketWorldPlanAction.Handler.class, PacketWorldPlanAction.class, id++, Side.SERVER);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        proxy.preInit();
        LOGGER.info("{} {} loaded", Tags.MOD_NAME, Tags.VERSION);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (Loader.isModLoaded("computercraft")) {
            try {
                // By name, so the mod still loads when it was built without the ComputerCraft jar.
                Class.forName("tekxit.projectbench.compat.cc.CCCompat").getMethod("register").invoke(null);
                LOGGER.info("Projection Bench is a ComputerCraft peripheral (projection_bench)");
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("ComputerCraft is installed but this build has no ComputerCraft support", e);
            }
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandPlans());
        WorldPlanStore.clear();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        SurveyStore.clearCache();
        WorldPlanStore.clear();
        PlanCheck.clear();
    }
}
