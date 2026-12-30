package tekxit.projectbench.client;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.Tags;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;

import java.util.List;

/**
 * Blueprint lines on the F3 screen, as Schematica adds its own (OverlayHandler, MIT, Jadran
 * "Lunatrius" Kotnik): size and position on the left, and on the right the blueprint's block
 * where you're looking, marked [PB].
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class DebugOverlay {

    private static final String PREFIX = "[" + TextFormatting.GOLD + "Project Bench" + TextFormatting.RESET + "] ";
    private static final String SUFFIX = " [" + TextFormatting.GOLD + "PB" + TextFormatting.RESET + "]";

    private DebugOverlay() {
    }

    @SubscribeEvent
    public static void onText(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getMinecraft();
        ActivePlans.hud(event.getLeft());
        BuildGuide.addHud(event.getLeft());
        if (!mc.gameSettings.showDebugInfo || !PBConfig.showDebugInfo) {
            return;
        }
        List<String> left = event.getLeft();
        List<String> right = event.getRight();
        RayTraceResult rtr = mc.objectMouseOver;
        for (GhostRenderer.Ghost g : GhostRenderer.all()) {
            Placement p = g.getPlacement();
            left.add("");
            left.add(PREFIX + g.getSurvey() + ": " + p.worldSizeX() + " x " + p.sizeY + " x " + p.worldSizeZ()
                    + " at " + p.anchor.getX() + " " + p.anchor.getY() + " " + p.anchor.getZ());
            left.add(PREFIX + g.toBuild + " to place, " + g.wrong + " wrong, " + g.wrongFacing + " wrong state, "
                    + g.shouldBeEmpty + " should be air, " + g.done + " done, " + g.unchecked + " unchecked");
            if (rtr == null || rtr.typeOfHit != RayTraceResult.Type.BLOCK) {
                continue;
            }
            Survey s = ClientSurveyCache.get(g.getSurvey());
            for (BlockPos pos : new BlockPos[]{rtr.getBlockPos(), rtr.getBlockPos().offset(rtr.sideHit)}) {
                int[] at = s == null ? null : p.fromWorld(pos);
                if (at == null || at[0] >= s.sizeX || at[1] >= s.sizeY || at[2] >= s.sizeZ || !g.showLayer(at[1])) {
                    continue;
                }
                IBlockState state = p.transform(s.getState(at[0], at[1], at[2]));
                if (Survey.isIgnored(state)) {
                    continue;
                }
                right.add("");
                right.add(String.valueOf(Block.REGISTRY.getNameForObject(state.getBlock())) + SUFFIX);
                right.add("meta " + state.getBlock().getMetaFromState(state) + SUFFIX);
                left.add(PREFIX + String.format("Looking at: %d %d %d (%d %d %d)", at[0], at[1], at[2], pos.getX(), pos.getY(), pos.getZ()));
                break;
            }
        }
    }
}
