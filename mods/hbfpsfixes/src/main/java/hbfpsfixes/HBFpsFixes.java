package hbfpsfixes;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Tekxit Homebrew FPS Fixes: client-only render fixes for other mods, applied with Mixin (MixinBooter late loader).
 * Never edits other jars. clientSideOnly, so a dedicated server ignores it and doesn't need it.
 */
@Mod(modid = HBFpsFixes.MODID, name = "Tekxit Homebrew FPS Fixes", version = HBFpsFixes.VERSION,
     clientSideOnly = true, acceptableRemoteVersions = "*", dependencies = "required-after:mixinbooter;after:railcraft")
public class HBFpsFixes {
    public static final String MODID = "hbfpsfixes";
    public static final String VERSION = "0.2.1";
    public static final Logger LOG = LogManager.getLogger("hbfpsfixes");
}
