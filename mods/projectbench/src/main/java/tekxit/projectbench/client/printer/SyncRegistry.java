// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import java.util.HashMap;

public class SyncRegistry {
    public static final SyncRegistry INSTANCE = new SyncRegistry();

    private HashMap<Block, NBTSync> map = new HashMap<Block, NBTSync>();

    public void register(final Block block, final NBTSync handler) {
        if (block == null || handler == null) {
            return;
        }

        this.map.put(block, handler);
    }

    public NBTSync getHandler(final Block block) {
        return this.map.get(block);
    }

    static {
        INSTANCE.register(Blocks.COMMAND_BLOCK, new NBTSyncCommandBlock());
        INSTANCE.register(Blocks.STANDING_SIGN, new NBTSyncSign());
        INSTANCE.register(Blocks.WALL_SIGN, new NBTSyncSign());
    }
}
