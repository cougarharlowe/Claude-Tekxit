package homebrewfixes.client;

import homebrewfixes.HBCommonProxy;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client side only (named as a string in @SidedProxy): registers the sound key and the device watcher. */
@SideOnly(Side.CLIENT)
public class HBClientProxy extends HBCommonProxy {
    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.register(new HBSoundReloader());
    }
}
