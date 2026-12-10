package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.block.TileSimulationStation;
import tekxit.projectbench.item.ItemPlanningDocument;
import tekxit.projectbench.CommonProxy;
import tekxit.projectbench.block.ContainerProjectBench;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.network.PacketSurveyPart;
import tekxit.projectbench.plan.PlacedPlan;
import tekxit.projectbench.survey.SurveySummary;

import java.util.ArrayList;
import java.util.List;

public class ClientProxy extends CommonProxy {

    /** Last survey list the server sent (when a bench screen opened). */
    public static List<SurveySummary> surveys = new ArrayList<>();

    @Override
    public void preInit() {
        KeyHandler.register();
        ClientRegistry.bindTileEntitySpecialRenderer(TileProjectionBench.class, new HologramRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSimulationStation.class, new SimulationRenderer());
    }

    @Override
    public void openProjectorScreen(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiProjectionBench(pos));
    }

    @Override
    public void openPlanEditor(EnumHand hand) {
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getHeldItem(hand);
        if (stack.getItem() instanceof ItemPlanningDocument) {
            mc.displayGuiScreen(GuiPlanMap.forDocument(hand, stack));
        }
    }

    @Override
    public void openPlanBench(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(GuiPlanMap.forHolder(pos, true));
    }

    @Override
    public void openSimulation(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(GuiPlanMap.forHolder(pos, false));
    }

    @Override
    public void openSaveSurveyScreen(ItemStack surveyor) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiSurveySave(null));
    }

    @Override
    public void openBlueprintScreen() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.player.getHeldItemMainhand().getItem() instanceof ItemBlueprint) {
            mc.displayGuiScreen(new GuiBlueprintControl(null));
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

    /** What the server allows: save, load (upload). The printer keeps its own flag. */
    public static boolean canSave = true;
    public static boolean canLoad = true;

    @Override
    public void handleCapabilities(tekxit.projectbench.network.PacketCapabilities caps) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            tekxit.projectbench.client.printer.Printer.allowedByServer = caps.printer;
            if (!caps.printer) {
                tekxit.projectbench.client.printer.Printer.setPrinting(false);
            }
            canSave = caps.save;
            canLoad = caps.load;
        });
    }

    @Override
    public void handleDownload(String name, byte[] data) {
        Minecraft.getMinecraft().addScheduledTask(() -> SchematicFiles.saveDownload(name, data));
    }

    @Override
    public void handlePlacedPlans(List<PlacedPlan> plans) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            for (PlacedPlan p : plans) {
                ClientSurveyCache.checkStamp(p.survey, p.stamp);
            }
            GhostRenderer.placedPlans = plans;
        });
    }

    @Override
    public void handleMarkers(List<tekxit.projectbench.plan.Markers.Mark> marks) {
        Minecraft.getMinecraft().addScheduledTask(() -> MarkerRenderer.marks = marks);
    }
}
