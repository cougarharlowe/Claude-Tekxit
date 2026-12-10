package tekxit.turtlelens;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

/** Block scans around a turtle (like Plethora's block scanner, for turtles without one). Main thread only. */
public final class Scanner {

    private Scanner() {
    }

    public static Map<String, Object> describe(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        ResourceLocation id = block.getRegistryName();
        Map<String, Object> out = new HashMap<>();
        out.put("x", pos.getX());
        out.put("y", pos.getY());
        out.put("z", pos.getZ());
        out.put("name", id == null ? "unknown" : id.toString());
        out.put("meta", block.getMetaFromState(state));
        out.put("tile", block.hasTileEntity(state));
        out.put("liquid", state.getMaterial().isLiquid());
        return out;
    }

    /** Every non-air block within `radius` of the turtle, as a Lua list. Unloaded spots are skipped. */
    public static Map<Integer, Object> scan(World world, BlockPos centre, int radius) {
        Map<Integer, Object> out = new HashMap<>();
        int n = 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = -radius; dy <= radius; dy++) {
            int y = centre.getY() + dy;
            if (y < 0 || y > 255) continue;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    p.setPos(centre.getX() + dx, y, centre.getZ() + dz);
                    if (!world.isBlockLoaded(p) || world.isAirBlock(p)) continue;
                    out.put(n++, describe(world, p.toImmutable(), world.getBlockState(p)));
                }
            }
        }
        return out;
    }
}
