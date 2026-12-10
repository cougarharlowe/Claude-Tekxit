package tekxit.projectbench;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.Loader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * For testing only: if config/projectbench/devtest-keeploaded.txt exists, the chunks it lists
 * ("x z" block coordinates, one per line) stay loaded and ticking with nobody online, so computers
 * and turtles can be tested on an empty server. Without that file this does nothing.
 */
final class DevKeepLoaded {

    private DevKeepLoaded() {
    }

    static File file() {
        return new File(Loader.instance().getConfigDir(), "projectbench/devtest-keeploaded.txt");
    }

    static void init() {
        if (file().isFile()) {
            ForgeChunkManager.setForcedChunkLoadingCallback(ProjectBench.instance, (tickets, world) -> {
                for (ForgeChunkManager.Ticket t : tickets) {
                    ForgeChunkManager.releaseTicket(t);
                }
            });
        }
    }

    static void apply(World world) {
        File f = file();
        if (!f.isFile()) {
            return;
        }
        ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(ProjectBench.instance, world, ForgeChunkManager.Type.NORMAL);
        if (ticket == null) {
            return;
        }
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                String[] p = line.trim().split(" +");
                if (p.length == 2) {
                    ChunkPos c = new ChunkPos(Integer.parseInt(p[0]) >> 4, Integer.parseInt(p[1]) >> 4);
                    ForgeChunkManager.forceChunk(ticket, c);
                    ProjectBench.LOGGER.warn("Test switch {}: keeping chunk {} loaded", f.getName(), c);
                }
            }
        } catch (IOException | NumberFormatException e) {
            ProjectBench.LOGGER.warn("Could not read {}", f, e);
        }
    }
}
