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

    @Config.Comment("How far away ghost blocks are drawn, in chunks (Schematica's 'renderDistance').")
    @Config.RangeInt(min = 2, max = 32)
    public static int renderDistance = 16;

    @Config.Comment("Blocks counted as air when comparing a build with its plan, e.g. 'minecraft:tallgrass' (Schematica's 'extraAirBlocks').")
    public static String[] extraAirBlocks = {};

    @Config.Comment("Material list sort: NAME_ASC, NAME_DESC, SIZE_ASC or SIZE_DESC; remembered between sessions.")
    public static String sortType = "";

    @Config.Comment("Printer: ticks between placements (Schematica's 'placeDelay').")
    @Config.RangeInt(min = 0, max = 20)
    public static int placeDelay = 1;

    @Config.Comment("Printer: ticks before the same block is tried again (Schematica's 'timeout').")
    @Config.RangeInt(min = 0, max = 100)
    public static int timeout = 10;

    @Config.Comment("Printer: how far around you it works, in blocks (Schematica's 'placeDistance').")
    @Config.RangeInt(min = 1, max = 5)
    public static int placeDistance = 5;

    @Config.Comment("Printer: place every block in reach in one tick (Schematica's 'placeInstantly').")
    public static boolean placeInstantly = false;

    @Config.Comment("Printer, creative only: break blocks that are in the way (Schematica's 'destroyBlocks').")
    public static boolean destroyBlocks = false;

    @Config.Comment("Printer, creative only: break every block in reach in one tick (Schematica's 'destroyInstantly').")
    public static boolean destroyInstantly = false;

    @Config.Comment("Printer: only place against an existing solid block (Schematica's 'placeAdjacent').")
    public static boolean placeAdjacent = true;

    @Config.Comment("Printer: hotbar slots it may swap items into, 1-9 (Schematica's 'swapSlots').")
    public static boolean[] swapSlots = {false, false, false, false, false, true, true, true, true};

    @Config.Comment("Server: players may use the printer (Schematica's 'printerEnabled').")
    public static boolean printerEnabled = true;

    @Config.Comment("Server: players may save surveys (Schematica's 'saveEnabled').")
    public static boolean saveEnabled = true;

    @Config.Comment("Server: players may load schematics from their own computer into the server (Schematica's 'loadEnabled').")
    public static boolean loadEnabled = true;

    @Config.Comment("Server: most kilobytes of uploaded plans each player may keep (Schematica's 'playerQuotaKilobytes').")
    @Config.RangeInt(min = 0)
    public static int playerQuotaKilobytes = 8192;

    @Config.Comment("Server: seconds between drift-watch checks (one watched plan is checked each time, in turn).")
    @Config.RangeInt(min = 5, max = 3600)
    public static int watchSeconds = 10;

    @Config.Comment("Client: easy place - right-click where a ghost block belongs and the right block goes there from your inventory.")
    public static boolean easyPlace = false;

    @Config.Comment("Client: draw waypoints, labels, no-dig zones and plan names in the world.")
    public static boolean showMarkers = true;

    /** extraAirBlocks as blocks, rebuilt when the list changes. */
    private static java.util.Set<net.minecraft.block.Block> extraAir;
    private static String[] extraAirFrom;

    public static boolean isExtraAirBlock(net.minecraft.block.Block block) {
        if (extraAir == null || extraAirFrom != extraAirBlocks) {
            java.util.Set<net.minecraft.block.Block> set = new java.util.HashSet<>();
            for (String n : extraAirBlocks) {
                net.minecraft.block.Block b = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new net.minecraft.util.ResourceLocation(n.trim()));
                if (b != null && b != net.minecraft.init.Blocks.AIR) {
                    set.add(b);
                }
            }
            extraAir = set;
            extraAirFrom = extraAirBlocks;
        }
        return extraAir.contains(block);
    }

    public static void save() {
        ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
    }

    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
