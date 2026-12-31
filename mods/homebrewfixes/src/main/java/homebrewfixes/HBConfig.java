package homebrewfixes;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** config/homebrewfixes.cfg: one "key=value" per fix. Missing keys get their default and the file is rewritten. */
public final class HBConfig {
    private static final Map<String, String[]> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put("animania.advancementsOncePerStart", new String[]{"true",
            "Animania rebuilds the whole advancement list on every dimension load (14x per boot). Do it once per server start."});
        DEFAULTS.put("buildcraft.rebindTicketsFix", new String[]{"true",
            "BuildCraft forgets other dimensions' chunk tickets and registers quarry tickets twice. Keep one ticket per machine."});
        DEFAULTS.put("buildcraft.quarryIdleRelease", new String[]{"true",
            "A quarry with nothing to do for quarryIdleTicks stops chunk-loading its area, and loads it again as soon as it has work."});
        DEFAULTS.put("buildcraft.quarryIdleTicks", new String[]{"1200",
            "Idle ticks before a quarry releases its chunks (20 ticks = 1 second)."});
        DEFAULTS.put("buildcraft.quarryChunkUnloadCleanup", new String[]{"true",
            "When a quarry's chunk unloads, unregister its block-change listener so the old quarry can be freed (leak + lag)."});
        DEFAULTS.put("buildcraft.fluidPipeFix", new String[]{"true",
            "BuildCraft fluid pipes fix (uses the two settings below). Turn off to get BuildCraft 8.0.0's pipes unchanged."});
        DEFAULTS.put("buildcraft.fluidPipeDirectionMemoryTicks", new String[]{"0",
            "EXPERIMENTAL, off. Ticks a pipe side keeps its last direction after BuildCraft's lock runs out, to stop fluid flowing back. Tested 2026-12-11 on the refinery: 200 made it slower (BuildCraft's reversals also move fluid away from full machines to other branches). 0 = BuildCraft's own behaviour."});
        DEFAULTS.put("buildcraft.fluidPipeFairSplit", new String[]{"true",
            "Junction pipes share fluid by how much room each output has, instead of at most 1/N per side (a 3-way stone junction never fed one branch more than 6 mB/t). Same total rate."});
        DEFAULTS.put("forge.loginOrderFix", new String[]{"true",
            "Forge can switch a joining player to the play state before the login packet is sent, which kicks them with 'Can't serialize unregistered packet'. Send it first."});
        DEFAULTS.put("rcon.mainThreadCommands", new String[]{"true",
            "Run RCON commands on the server thread instead of the RCON thread. Block-changing commands sent over RCON (fill, setblock) can otherwise crash the server with 'TickNextTick list out of synch'."});
        DEFAULTS.put("ruins.skipDisallowedDimensions", new String[]{"true",
            "Ruins starts a template loader for every dimension, even ones it never generates in. Skip dimensions not in allowedDimensions."});
        DEFAULTS.put("netherex.skipEmptyVillageDataLookups", new String[]{"true",
            "NetherEx looks for a village-data file on disk every tick in every dimension that has none. Skip those lookups."});
        DEFAULTS.put("hyxcate.skipChunkLoadPacketWithoutMeteor", new String[]{"true",
            "Hyxcate sends its whole world-data packet to every player on every chunk load. Only do it when a meteor was waiting in that chunk."});
        DEFAULTS.put("simplyjetpacks.dropDeadPlayerKeyStates", new String[]{"true",
            "Simply Jetpacks keeps old (dead) player objects in its key maps until logout. Drop them."});
        DEFAULTS.put("fluidlogged.collisionWithoutChunkCache", new String[]{"true",
            "Fluidlogged API builds a new ChunkCache for every moving entity on every move. Do the same lookups on the world instead."});
        DEFAULTS.put("ftbquests.fastDependencyCheck", new String[]{"true",
            "F12: FTB Quests checks quest dependencies for loops with one graph search instead of walking every path (a well-linked book froze the server on start)"});
        DEFAULTS.put("recipes.steelOnlyRailcraft", new String[]{"true",
            "F14: steel is only made in the Railcraft blast furnace. Removes furnace, Thermal Induction Smelter / Redstone Furnace and Tinkers alloy recipes that turn non-steel into steel."});
        DEFAULTS.put("draconic.containmentSurges", new String[]{"true",
            "F15: a running Draconic reactor has a rare containment surge (on average once every draconic.surgeHours hours of running, never within 1 hour of the last one). Players within 128 blocks get a 30 s warning, then for 20 s the shield loses an extra 1.5% of its maximum each second (30% in all). A surge never takes the shield below 15%, so it only hurts a reactor that is already badly managed."});
        DEFAULTS.put("draconic.surgeHours", new String[]{"3",
            "F15: average hours of reactor running time between containment surges."});
        DEFAULTS.put("enderio.fluidDepositSteps", new String[]{"true",
            "F16: Ender fluid conduits give each machine only whole steps of the fluids in enderio.fluidDepositStepList (for example 50 mB of raw ore fluid), so a shared ore line never leaves a part-batch in a machine. Other fluids are not touched."});
        DEFAULTS.put("enderio.fluidDepositStepList", new String[]{"if.ore_fluid_raw=50,if.ore_fluid_fermented=100",
            "F16: comma-separated fluidname=step in mB, using Forge fluid names."});
        DEFAULTS.put("thermaldynamics.coverEdgeCulling", new String[]{"true",
            "F18, CLIENT ONLY. Thermal Dynamics covers draw every face, so two glass covers side by side still show a seam where they touch. Hide a cover's edge face when the cover next to it (same side) or a solid block hides it, like normal blocks do."});
        DEFAULTS.put("thermaldynamics.coverLight", new String[]{"true",
            "F19: Thermal Dynamics covers made of light-giving blocks (glowstone, sea lantern...) give off light like the block itself. Needs to be on for the server and each client."});
        DEFAULTS.put("weaponmaster.clientPacketWorldGuard", new String[]{"true",
            "CLIENT ONLY. Weaponmaster packets that arrive after leaving a server (no world loaded) crash the game. Skip them."});
        DEFAULTS.put("client.autoReloadSound", new String[]{"true",
            "CLIENT ONLY. When the audio output device disconnects (e.g. Bluetooth headphones die) or the default output device changes, restart the sound system automatically (checked every 2 s, at most once per 5 s)."});
        DEFAULTS.put("client.reloadSoundKey", new String[]{"F8",
            "CLIENT ONLY. Default key for 'Reload sound' (LWJGL key name such as F8, F9, NONE). Only used until the key is changed in Controls, which then wins."});
    }
    private static Properties props;
    private static int quarryIdleTicks = -1;

    /** cached: read on every quarry tick */
    public static int quarryIdleTicks() {
        if (quarryIdleTicks < 0) quarryIdleTicks = Math.max(20, getInt("buildcraft.quarryIdleTicks"));
        return quarryIdleTicks;
    }

    public static synchronized boolean enabled(String key) {
        return Boolean.parseBoolean(get(key).trim());
    }

    public static synchronized String getString(String key) {
        return get(key).trim();
    }

    public static synchronized int getInt(String key) {
        try {
            return Integer.parseInt(get(key).trim());
        } catch (NumberFormatException e) {
            return Integer.parseInt(DEFAULTS.get(key)[0]);
        }
    }

    private static String get(String key) {
        if (props == null) load();
        String v = props.getProperty(key);
        return v != null ? v : DEFAULTS.get(key)[0];
    }

    private static void load() {
        props = new Properties();
        File f = new File(new File(gameDir(), "config"), "homebrewfixes.cfg");
        if (f.isFile()) {
            try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
                props.load(r);
            } catch (IOException e) {
                HBState.LOG.warn("Could not read {} ({}); using defaults", f, e.toString());
            }
        }
        boolean missing = false;
        for (String k : DEFAULTS.keySet()) if (!props.containsKey(k)) missing = true;
        if (!missing) return;
        try (PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            w.println("# Tekxit Homebrew Fixes - set a fix to false to turn it off. Restart the server (or game, for client.*) after changing.");
            for (Map.Entry<String, String[]> e : DEFAULTS.entrySet()) {
                w.println();
                w.println("# " + e.getValue()[1]);
                w.println(e.getKey() + "=" + props.getProperty(e.getKey(), e.getValue()[0]));
            }
        } catch (IOException e) {
            HBState.LOG.warn("Could not write {} ({})", f, e.toString());
        }
    }

    /**
     * The game/server folder (--gameDir). The process working directory is not always that folder (launchers differ),
     * so prefer LaunchWrapper's minecraftHome, which FML also uses; fall back to the working directory.
     */
    private static File gameDir() {
        try {
            File home = net.minecraft.launchwrapper.Launch.minecraftHome;
            if (home != null) return home;
        } catch (Throwable ignored) {
        }
        return new File(".");
    }

    private HBConfig() {}
}
