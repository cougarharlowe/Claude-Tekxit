package tekxit.projectbench.plan;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import tekxit.projectbench.ProjectBench;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Consumer;

/**
 * Alerts from the server side (a watched build changed, a turtle was stopped at a no-dig zone):
 * told to operators in chat, written to projectbench/alerts.log, and queued as a
 * "projectbench_alert" event (kind, plan, text) on every computer next to a Projection Bench.
 */
public final class Alerts {

    /** Set by the ComputerCraft compat when CC is installed: queues the event on attached computers. */
    public static Consumer<Object[]> computers;

    private Alerts() {
    }

    public static void send(String kind, String plan, String text) {
        ProjectBench.LOGGER.info("Alert ({}) {}: {}", kind, plan, text);
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s != null) {
            TextFormatting colour = "done".equals(kind) || "whole".equals(kind) ? TextFormatting.GREEN : TextFormatting.RED;
            TextComponentString msg = new TextComponentString(colour + "[Project Bench] " + TextFormatting.RESET + text);
            for (EntityPlayerMP p : s.getPlayerList().getPlayers()) {
                if (s.getPlayerList().canSendCommands(p.getGameProfile())) {
                    p.sendMessage(msg);
                }
            }
        }
        try {
            File root = DimensionManager.getCurrentSaveRootDirectory();
            if (root != null) {
                File dir = new File(root, "projectbench");
                dir.mkdirs();
                try (FileWriter w = new FileWriter(new File(dir, "alerts.log"), true)) {
                    w.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + " " + kind + " " + plan + ": " + text + "\n");
                }
            }
        } catch (IOException e) {
            ProjectBench.LOGGER.warn("Could not write alerts.log", e);
        }
        Consumer<Object[]> c = computers;
        if (c != null) {
            try {
                c.accept(new Object[]{kind, plan, text});
            } catch (RuntimeException e) {
                ProjectBench.LOGGER.warn("Could not tell computers about an alert", e);
            }
        }
    }
}
