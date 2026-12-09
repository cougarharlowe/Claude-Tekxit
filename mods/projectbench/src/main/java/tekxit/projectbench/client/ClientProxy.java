package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import tekxit.projectbench.CommonProxy;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.item.ItemSurveyor;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.survey.SurveySummary;

import java.util.ArrayList;
import java.util.List;

public class ClientProxy extends CommonProxy {

    /** Last survey list the server sent (when a bench screen opened). */
    public static List<SurveySummary> surveys = new ArrayList<>();

    @Override
    public void preInit() {
        KeyHandler.register();
    }

    @Override
    public void openSaveSurveyScreen(ItemStack surveyor) {
        int[] size = ItemSurveyor.getSize(surveyor);
        if (size != null) {
            Minecraft.getMinecraft().displayGuiScreen(new GuiSaveSurvey(size));
        }
    }

    @Override
    public void openBlueprintScreen() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.player.getHeldItemMainhand().getItem() instanceof ItemBlueprint) {
            mc.displayGuiScreen(new GuiBlueprint());
        }
    }

    @Override
    public Object createBenchScreen(ContainerProjectBench container) {
        return new GuiProjectBench(container);
    }

    @Override
    public void handleSurveyList(List<SurveySummary> list) {
        Minecraft.getMinecraft().addScheduledTask(() -> surveys = list);
    }

    @Override
    public void handleSurveyPart(PacketSurveyPart part) {
        Minecraft.getMinecraft().addScheduledTask(() -> ClientSurveyCache.receive(part));
    }
}
