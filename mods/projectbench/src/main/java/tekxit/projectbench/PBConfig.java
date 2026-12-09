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

    @Config.Comment("Ghost blocks see-through (Schematica's 'enableAlpha'). Off: solid ghosts, as Schematica draws them by default.")
    public static boolean enableAlpha = false;

    @Config.Comment("How solid see-through ghost blocks are, 0 to 1 (Schematica's 'alpha').")
    @Config.RangeDouble(min = 0.0, max = 1.0)
    public static double alpha = 1.0;

    @Config.Comment("Colour missing, wrong and wrong-facing blocks (Schematica's 'highlight').")
    public static boolean highlight = true;

    @Config.Comment("Colour blocks that should be air (Schematica's 'highlightAir').")
    public static boolean highlightAir = true;

    @Config.Comment("How far the coloured boxes stick out past the block, to avoid flicker (Schematica's 'blockDelta').")
    @Config.RangeDouble(min = 0.0, max = 0.2)
    public static double blockDelta = 0.005;

    @Config.Comment("Blueprint lines on the F3 screen (Schematica's 'showDebugInfo').")
    public static boolean showDebugInfo = true;

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
