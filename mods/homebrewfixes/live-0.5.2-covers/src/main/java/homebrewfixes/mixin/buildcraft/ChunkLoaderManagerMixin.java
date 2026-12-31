package homebrewfixes.mixin.buildcraft;

import buildcraft.lib.BCLibConfig;
import buildcraft.lib.chunkload.ChunkLoaderManager;
import buildcraft.lib.chunkload.IChunkLoadingTile;
import buildcraft.lib.misc.NBTUtilBC;
import buildcraft.lib.misc.data.WorldPos;
import homebrewfixes.HBState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;
import java.util.Map;

/**
 * F2. BuildCraft 8.0.0 ChunkLoaderManager.rebindTickets is Forge's "tickets loaded" callback, called once per
 * dimension. The original:
 *  - starts with TICKETS.clear(), wiping the ticket map of every OTHER dimension, so machines there ask Forge for a
 *    second ticket later (duplicates that are saved and come back every restart);
 *  - looks up the tile entity BEFORE recording the ticket; loading the tile runs its onLoad, which requests a new
 *    ticket because the old one isn't recorded yet, and then the old one overwrites it: two tickets per machine.
 * Fixed version: only drops this dimension's entries, records the ticket before touching the tile, and releases
 * duplicates and tickets for missing machines.
 */
@Mixin(value = ChunkLoaderManager.class, remap = false)
public abstract class ChunkLoaderManagerMixin {

    @Shadow @Final private static Map<WorldPos, Ticket> TICKETS;

    @Shadow
    private static boolean canLoadFor(IChunkLoadingTile tile) {
        throw new AssertionError();
    }

    /**
     * @author homebrewfixes
     * @reason per-dimension rebind; record the ticket before loading the tile; release duplicate and stale tickets
     */
    @Overwrite(remap = false)
    public static void rebindTickets(List<Ticket> tickets, World world) {
        final int dim = world.field_73011_w.getDimension();
        TICKETS.keySet().removeIf(key -> key.dimension == dim);
        if (BCLibConfig.chunkLoadingLevel == BCLibConfig.ChunkLoaderLevel.NONE) {
            return;
        }
        int kept = 0, duplicates = 0, stale = 0, chunks = 0;
        for (Ticket ticket : tickets) {
            BlockPos pos = NBTUtilBC.readBlockPos(ticket.getModData().func_74781_a("location"));
            if (pos == null) {
                ForgeChunkManager.releaseTicket(ticket);
                stale++;
                continue;
            }
            WorldPos key = new WorldPos(world, pos);
            if (TICKETS.containsKey(key)) {
                ForgeChunkManager.releaseTicket(ticket);
                duplicates++;
                continue;
            }
            // record first, so the machine reuses this ticket if it loads (and asks for one) during getTileEntity
            TICKETS.put(key, ticket);
            TileEntity tile = world.func_175625_s(pos);
            if (!(tile instanceof IChunkLoadingTile) || !canLoadFor((IChunkLoadingTile) tile)) {
                TICKETS.remove(key, ticket);
                ForgeChunkManager.releaseTicket(ticket);
                stale++;
                continue;
            }
            if (TICKETS.get(key) != ticket) {
                // something replaced it while the tile loaded; keep theirs
                ForgeChunkManager.releaseTicket(ticket);
                duplicates++;
                continue;
            }
            for (ChunkPos cp : ChunkLoaderManager.getChunksToLoad((TileEntity & IChunkLoadingTile) tile)) {
                ForgeChunkManager.forceChunk(ticket, cp);
                chunks++;
            }
            kept++;
        }
        if (!tickets.isEmpty()) {
            HBState.LOG.info("[F2] BuildCraft tickets for dimension {}: kept {} ({} chunks), released {} duplicate and {} stale",
                dim, kept, chunks, duplicates, stale);
        }
    }
}
