package tekxit.projectbench;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Tags.MOD_ID)
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class PBConfig {

    @Config.Comment("Longest side of a survey box, in blocks.")
    @Config.RangeInt(min = 1, max = 256)
    public static int maxSurveySide = 128;

    @Config.Comment("Most blocks (air included) a single survey may hold. 262144 = 64 x 64 x 64.")
    @Config.RangeInt(min = 1, max = 4194304)
    public static int maxSurveyVolume = 262144;

    @Config.Comment("Printing a blueprint costs one basic circuit per this many non-air blocks (rounded up), on top of the blank blueprint.")
    @Config.RangeInt(min = 1)
    public static int blocksPerCircuit = 4096;

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
