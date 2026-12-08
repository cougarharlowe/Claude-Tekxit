package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import tekxit.projectbench.CommonProxy;
import tekxit.projectbench.item.ItemSurveyor;

public class ClientProxy extends CommonProxy {

    @Override
    public void openSaveSurveyScreen(ItemStack surveyor) {
        int[] size = ItemSurveyor.getSize(surveyor);
        if (size != null) {
            Minecraft.getMinecraft().displayGuiScreen(new GuiSaveSurvey(size));
        }
    }
}
