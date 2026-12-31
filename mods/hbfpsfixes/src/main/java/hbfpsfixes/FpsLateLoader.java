package hbfpsfixes;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import zone.rong.mixinbooter.Context;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.*;

/** Queues each mod's fixes only when that mod is loaded with the exact version they were written for. */
public class FpsLateLoader implements ILateMixinLoader {
    private static final Map<String, String[]> GATES = new LinkedHashMap<>();
    static {
        GATES.put("mixins.hbfpsfixes.railcraft.json", new String[]{"railcraft", "12.1.0-beta-8"});
        GATES.put("mixins.hbfpsfixes.valkyrie.json", new String[]{"valkyrie", "0.3-Dev-5"});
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
            HBFpsFixes.LOG.info("{}: '{}' is not installed, skipping", context.mixinConfig(), gate[0]);
            return false;
        }
        String version = "unknown";
        try {
            for (ModContainer mc : Loader.instance().getModList()) {
                if (gate[0].equals(mc.getModId())) version = mc.getVersion();
            }
        } catch (Throwable t) {
            HBFpsFixes.LOG.warn("Could not read the mod list: {}", t.toString());
        }
        if (!gate[1].equals(version)) {
            HBFpsFixes.LOG.warn("{}: '{}' is {} but this fix was written for {}; skipping it to be safe",
                context.mixinConfig(), gate[0], version, gate[1]);
            return false;
        }
        HBFpsFixes.LOG.info("{}: '{}' {} found, queueing", context.mixinConfig(), gate[0], version);
        return true;
    }
}
