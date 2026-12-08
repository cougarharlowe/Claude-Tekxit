package tekxit.projectbench;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import tekxit.projectbench.network.PacketSaveSurvey;

/**
 * Project Bench: survey a build with the Surveyor's Tool, look at it and simulate its fluid flow
 * on the Project Bench hologram, and rebuild it elsewhere from a Blueprint shown as ghost blocks.
 *
 * Stage 1: the Surveyor's Tool (mark two corners, save every block in the box), the bench block
 * (lists saved surveys), blank blueprints and the recipes.
 */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public class ProjectBench {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    @SidedProxy(clientSide = "tekxit.projectbench.client.ClientProxy", serverSide = "tekxit.projectbench.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        NETWORK.registerMessage(PacketSaveSurvey.Handler.class, PacketSaveSurvey.class, 0, Side.SERVER);
        LOGGER.info("{} {} loaded", Tags.MOD_NAME, Tags.VERSION);
    }
}
