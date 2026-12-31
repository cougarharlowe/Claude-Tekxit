package homebrewfixes;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import zone.rong.mixinbooter.Context;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.*;

/**
 * Queues one mixin config per target mod, but only when that mod is loaded with the exact version the fixes
 * were written and tested against. Anything else is skipped with a warning, so a mod update can't break the server.
 */
public class HBLateLoader implements ILateMixinLoader {
    /** mixin config -> { modid, tested version } */
    private static final Map<String, String[]> GATES = new LinkedHashMap<>();
    static {
        GATES.put("mixins.homebrewfixes.animania.json", new String[]{"animania", "2.0.3.28"});
        GATES.put("mixins.homebrewfixes.buildcraft.json", new String[]{"buildcraftbuilders", "8.0.0"});
        GATES.put("mixins.homebrewfixes.bcpipes.json", new String[]{"buildcrafttransport", "8.0.0"});
        GATES.put("mixins.homebrewfixes.forge.json", new String[]{"forge", "14.23.5.2860"});
        GATES.put("mixins.homebrewfixes.ruins.json", new String[]{"ruins", "17.2"});
        GATES.put("mixins.homebrewfixes.netherex.json", new String[]{"netherex", "2.2.5"});
        GATES.put("mixins.homebrewfixes.nyx.json", new String[]{"nyx", "1.2.4"});
        GATES.put("mixins.homebrewfixes.simplyjetpacks.json", new String[]{"simplyjetpacks", "1.12.2-2.2.20.0"});
        GATES.put("mixins.homebrewfixes.fluidlogged.json", new String[]{"fluidlogged_api", "3.3.3"});
        GATES.put("mixins.homebrewfixes.enderio.json", new String[]{"enderioconduits", "5.3.72"});
        GATES.put("mixins.homebrewfixes.xu2.json", new String[]{"extrautils2", "1.0"}); // XU2 1.9.9 reports version 1.0
        GATES.put("mixins.homebrewfixes.weaponmaster.json", new String[]{"weaponmaster_ydm", "4.2.3"}); // client-only mixins
        GATES.put("mixins.homebrewfixes.thermaldynamics.json", new String[]{"thermaldynamics", "2.5.6"}); // jar 2.5.6.1; its @Mod says 2.5.6
    }

    @Override
    public List<String> getMixinConfigs() {
        return new ArrayList<>(GATES.keySet());
    }

    @Override
    public boolean shouldMixinConfigQueue(Context context) {
        String[] gate = GATES.get(context.mixinConfig());
        if (gate == null) return false;
        if (!context.isModPresent(gate[0])) {
            HBState.LOG.info("{}: mod '{}' is not installed, skipping", context.mixinConfig(), gate[0]);
            return false;
        }
        String version = modVersion(gate[0]);
        if (!gate[1].equals(version)) {
            HBState.LOG.warn("{}: '{}' is version {} but these fixes were tested on {}; SKIPPING them to be safe",
                context.mixinConfig(), gate[0], version, gate[1]);
            return false;
        }
        HBState.LOG.info("{}: '{}' {} found, queueing its fixes", context.mixinConfig(), gate[0], version);
        return true;
    }

    private static String modVersion(String modid) {
        try {
            for (ModContainer mc : Loader.instance().getModList()) {
                if (modid.equals(mc.getModId())) return mc.getVersion();
            }
        } catch (Throwable t) {
            HBState.LOG.warn("Could not read the mod list: {}", t.toString());
        }
        return "unknown";
    }
}
