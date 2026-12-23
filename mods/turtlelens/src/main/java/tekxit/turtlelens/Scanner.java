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

    /**
     * Optional filter for lensScan(radius, opts):
     * names = {"minecraft:water", "railcraft:*", ...} only those blocks; tile = true only blocks with a tile entity;
     * liquid = true only liquids; count = true returns {name = count} instead of a list;
     * unloaded = true also lists unloaded spots (name "unloaded"), so a script never mistakes them for air.
     */
    public static final class Filter {
        java.util.List<String> names;
        boolean tile, liquid, count, unloaded;

        boolean wants(String name, boolean hasTile, boolean isLiquid) {
            if (tile && !hasTile) return false;
            if (liquid && !isLiquid) return false;
            if (names == null) return true;
            for (String n : names) {
                if (n.endsWith("*") ? name.startsWith(n.substring(0, n.length() - 1)) : name.equals(n)) return true;
            }
            return false;
        }
    }

    @javax.annotation.Nullable
    public static Filter filter(@javax.annotation.Nullable Map<?, ?> opts) {
        if (opts == null) return null;
        Filter f = new Filter();
        Object names = opts.get("names");
        if (names instanceof Map) {
            f.names = new java.util.ArrayList<>();
            for (Object v : ((Map<?, ?>) names).values()) f.names.add(String.valueOf(v));
        } else if (names instanceof String) {
            f.names = java.util.Collections.singletonList((String) names);
        }
        f.tile = Boolean.TRUE.equals(opts.get("tile"));
        f.liquid = Boolean.TRUE.equals(opts.get("liquid"));
        f.count = Boolean.TRUE.equals(opts.get("count"));
        f.unloaded = Boolean.TRUE.equals(opts.get("unloaded"));
        return f;
    }

    /** Every non-air block within `radius` of the turtle, as a Lua list. Unloaded spots are skipped. */
    public static Map<Integer, Object> scan(World world, BlockPos centre, int radius) {
        return scan(world, centre, radius, null);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static Map scan(World world, BlockPos centre, int radius, @javax.annotation.Nullable Filter f) {
        if (f != null) return filtered(world, centre, radius, f);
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

    private static Map<Object, Object> filtered(World world, BlockPos centre, int radius, Filter f) {
        Map<Object, Object> out = new java.util.LinkedHashMap<>();
        Map<String, Integer> counts = new java.util.TreeMap<>();
        int n = 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = -radius; dy <= radius; dy++) {
            int y = centre.getY() + dy;
            if (y < 0 || y > 255) continue;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    p.setPos(centre.getX() + dx, y, centre.getZ() + dz);
                    if (!world.isBlockLoaded(p)) {
                        if (!f.unloaded) continue;
                        if (f.count) {
                            counts.merge("unloaded", 1, Integer::sum);
                        } else {
                            Map<String, Object> m = new HashMap<>();
                            m.put("x", p.getX());
                            m.put("y", p.getY());
                            m.put("z", p.getZ());
                            m.put("name", "unloaded");
                            out.put(n++, m);
                        }
                        continue;
                    }
                    if (world.isAirBlock(p)) continue;
                    IBlockState st = world.getBlockState(p);
                    ResourceLocation id = st.getBlock().getRegistryName();
                    String name = id == null ? "unknown" : id.toString();
                    if (!f.wants(name, st.getBlock().hasTileEntity(st), st.getMaterial().isLiquid())) continue;
                    if (f.count) counts.merge(name, 1, Integer::sum);
                    else out.put(n++, describe(world, p.toImmutable(), st));
                }
            }
        }
        if (f.count) out.putAll(counts);
        return out;
    }
}
