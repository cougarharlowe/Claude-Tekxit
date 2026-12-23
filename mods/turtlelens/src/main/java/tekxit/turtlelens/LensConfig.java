package tekxit.turtlelens;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** config/turtlelens.cfg. The server reads the server settings, each game reads allowPhotos. */
@Config(modid = Tags.MOD_ID)
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class LensConfig {

    @Config.Comment("Largest sketch a turtle may draw, in pixels (one ray per pixel).")
    @Config.RangeInt(min = 16, max = 256)
    public static int sketchMaxWidth = 160;

    @Config.RangeInt(min = 16, max = 160)
    public static int sketchMaxHeight = 96;

    @Config.Comment("How far a sketch or lensLook can see, in blocks.")
    @Config.RangeInt(min = 8, max = 128)
    public static int maxRange = 96;

    @Config.Comment("Rows of a sketch drawn per server tick. Lower = gentler on the tick, slower picture.")
    @Config.RangeInt(min = 1, max = 64)
    public static int sketchRowsPerTick = 6;

    @Config.Comment("Seconds a turtle must wait between two pictures (sketch or photo).")
    @Config.RangeInt(min = 0, max = 600)
    public static int cooldownSeconds = 5;

    @Config.Comment("Largest lensScan radius (a cube of (2r+1)^3 blocks).")
    @Config.RangeInt(min = 1, max = 12)
    public static int maxScanRadius = 8;

    @Config.Comment("Players whose game may be asked to render photos (their game must also allow it).")
    public static String[] photoPlayers = new String[0];

    @Config.Comment("CLIENT: let the server ask this game to render turtle photos. While a photo is taken the "
        + "view switches to the turtle for a few frames. Toggle in game with the Turtle Lens key (Controls).")
    public static boolean allowPhotos = false;

    @Config.Comment("Route planning (lensRoute): search steps per server tick, shared by every turtle.")
    @Config.RangeInt(min = 100, max = 200000)
    public static int routeNodesPerTick = 4000;

    @Config.Comment("Route planning: most milliseconds of server time per tick, whatever the step count.")
    @Config.RangeInt(min = 1, max = 40)
    public static int routeMillisPerTick = 4;

    @Config.Comment("Route planning: most search steps for one route before it answers 'no route found'.")
    @Config.RangeInt(min = 1000, max = 2000000)
    public static int routeMaxNodes = 150000;

    @Config.Comment("Sketches kept per computer in world/turtlelens/<id>/ (older ones are deleted; 0 = keep all).")
    @Config.RangeInt(min = 0, max = 1000)
    public static int sketchesKept = 5;

    @Config.Comment("Seconds between writes of world/turtlelens/turtles.json (0 = off).")
    @Config.RangeInt(min = 0, max = 3600)
    public static int fleetListSeconds = 30;

    @Config.Comment("Write world/turtlelens/registry/blocks.json and items.json at server start.")
    public static boolean dumpRegistryOnStart = true;

    @Config.Comment("Let computers open machine screens with no player (Lens Modem turtles, the Lens Link block, Plethora).")
    public static boolean allowScreens = true;

    @Config.Comment("Let computers work those screens: move items between slots, put items in, take them out, press buttons.")
    public static boolean allowScreenActions = true;

    @Config.Comment("Blocks the lens never right-clicks, because clicking them does something (plays, toggles, turns on).\n"
        + "Use modid:* for a whole mod.")
    public static String[] screenDenylist = new String[] {
        "minecraft:jukebox", "minecraft:flower_pot", "minecraft:noteblock", "minecraft:bed",
        "minecraft:unpowered_comparator", "minecraft:powered_comparator", "minecraft:daylight_detector",
        "minecraft:daylight_detector_inverted", "minecraft:command_block", "minecraft:repeating_command_block",
        "minecraft:chain_command_block", "minecraft:structure_block", "minecraft:standing_sign", "minecraft:wall_sign",
        "minecraft:ender_chest", "minecraft:skull", "minecraft:standing_banner", "minecraft:wall_banner",
        "minecraft:mob_spawner", "minecraft:end_gateway", "minecraft:end_portal", "minecraft:piston_extension",
        "computercraft:*", "forgemultipartcbe:multipart_block", "turtlelens:*" };

    @Config.Comment("Include the machine's saved numbers (progress, energy, burn time...) in each view.")
    public static boolean showSavedNumbers = true;

    @Config.Comment("Write the live feed: <world>/turtlelens/live/<channel>.json, latest.json and events.jsonl.")
    public static boolean liveFeed = true;

    @Config.Comment("Also print each live feed line in the server console.")
    public static boolean liveToConsole = false;

    @Config.Comment("Most machines watched at once (a watch re-reads a machine every few ticks).")
    @Config.RangeInt(min = 0, max = 64)
    public static int maxWatches = 16;

    @Config.Comment("Fastest a watch may re-read a machine, in ticks.")
    @Config.RangeInt(min = 1, max = 1200)
    public static int minWatchTicks = 10;

    @Config.Comment("Longest one watch lasts, in seconds.")
    @Config.RangeInt(min = 10, max = 86400)
    public static int maxWatchSeconds = 3600;

    @Config.Comment("Let computers make AE2 patterns (lensPattern, Lens Link pattern): each one uses one blank pattern, like a player does.")
    public static boolean allowPatterns = true;

    @Config.Comment("Let Lens Modem turtles place blocks facing a chosen way (lensPlace) and turn blocks (lensRotate).")
    public static boolean allowPlacing = true;

    @Config.Comment("Items the lens never places and blocks it never turns (modid:* for a whole mod).")
    public static String[] placeDenylist = new String[] {
        "minecraft:command_block", "minecraft:repeating_command_block", "minecraft:chain_command_block",
        "minecraft:structure_block", "minecraft:structure_void", "minecraft:barrier", "minecraft:bedrock",
        "minecraft:mob_spawner", "minecraft:end_portal_frame" };

    @Config.Comment("Most turns lensPlace / lensRotate try to get a block to face the wanted way.")
    @Config.RangeInt(min = 0, max = 24)
    public static int maxTurns = 12;

    private LensConfig() {
    }

    @SubscribeEvent
    public static void onChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
