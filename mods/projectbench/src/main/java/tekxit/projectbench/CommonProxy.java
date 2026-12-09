package tekxit.projectbench;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.survey.SurveySummary;

import java.util.List;

/** Server side: nothing to show. The client proxy opens screens and keeps client copies of surveys. */
public class CommonProxy {

    public void preInit() {
    }

    public void openSaveSurveyScreen(ItemStack surveyor) {
    }

    public void openBlueprintScreen() {
    }

    public Object createBenchScreen(ContainerProjectBench container) {
        return null;
    }

    public void openProjectorScreen(BlockPos pos) {
    }

    public void handleSurveyList(List<SurveySummary> surveys) {
    }

    public void handleSurveyPart(PacketSurveyPart part) {
    }
}
