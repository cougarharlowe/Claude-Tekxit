package tekxit.coverlight;

import java.util.Collections;
import java.util.List;
import net.minecraftforge.fml.common.Mod;
import zone.rong.mixinbooter.ILateMixinLoader;

@Mod(modid = "coverlight", name = "Thermal Cover Light", version = "1.0.0",
     dependencies = "required-after:mixinbooter;required-after:thermaldynamics@[2.5.6]")
public final class CoverLight implements ILateMixinLoader {
    public List<String> getMixinConfigs() {
        return Collections.singletonList("mixins.coverlight.json");
    }
}
