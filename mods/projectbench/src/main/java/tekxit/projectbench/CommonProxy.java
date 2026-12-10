package tekxit.projectbench;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.plan.PlacedPlan;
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

    /** Planning Document in hand: the full map screen, editable. */
    public void openPlanEditor(EnumHand hand) {
    }

    /** Planning Bench: the map screen for the document on the bench, editable. */
    public void openPlanBench(BlockPos pos) {
    }

    /** Simulation Station: the map screen for its document, read-only. */
    public void openSimulation(BlockPos pos) {
    }

    public void handleSurveyList(List<SurveySummary> surveys) {
    }

    public void handleSurveyPart(PacketSurveyPart part) {
    }

    public void handlePlacedPlans(List<PlacedPlan> plans) {
    }

    public void handleCapabilities(tekxit.projectbench.network.PacketCapabilities caps) {
    }

    public void handleDownload(String name, byte[] data) {
    }

    public void handleMarkers(List<tekxit.projectbench.plan.Markers.Mark> marks) {
    }
}
