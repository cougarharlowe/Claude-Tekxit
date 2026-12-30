package tekxit.turtlelens;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.turtle.ITurtleAccess;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A "sketch": a picture of what the turtle faces, drawn on the server by casting one ray per pixel
 * through the blocks and colouring each hit with the block's map colour, shaded by which face was hit
 * and fogged with distance. It needs no game client, so it works with nobody online, and it also
 * gives the block name and distance behind every pixel (the .json file), which is what Claude reads
 * best. The rays are spread over several ticks (LensConfig.sketchRowsPerTick) to stay light.
 */
public final class Sketcher {

    private static final int SKY = 0x78A7FF;
    private static final int DARK = 0x1A1A1A;
    private static final int UNLOADED = 0x5A2A5A;
    private static final int FOG = 0x40485A;
    private static final int NO_COLOUR = 0x8A8A8A;

    private Sketcher() {
    }

    /** Camera: a position, three axis vectors and the image shape. */
    static final class View {
        double ox, oy, oz;
        double fx, fy, fz, rx, ry, rz, ux, uy, uz;
        double tanHalf, aspect;
        int w, h, range, skipX, skipY, skipZ, facing;
        World world;
    }

    static View view(ITurtleAccess turtle, int w, int h, double fov, int range, double yawOffset, double pitch) {
        View v = new View();
        BlockPos p = turtle.getPosition();
        EnumFacing f = turtle.getDirection();
        v.world = turtle.getWorld();
        v.ox = p.getX() + 0.5;
        v.oy = p.getY() + 0.5;
        v.oz = p.getZ() + 0.5;
        v.skipX = p.getX();
        v.skipY = p.getY();
        v.skipZ = p.getZ();
        v.facing = LensPeripheral.facingNumber(f);
        // heading: 0 north (-z), 90 east (+x), 180 south, 270 west; pitch up is positive
        double heading = Math.toRadians(v.facing * 90.0 + yawOffset);
        double up = Math.toRadians(pitch);
        v.fx = Math.sin(heading) * Math.cos(up);
        v.fy = Math.sin(up);
        v.fz = -Math.cos(heading) * Math.cos(up);
        v.rx = Math.cos(heading);
        v.ry = 0;
        v.rz = Math.sin(heading);
        // up = right x forward
        v.ux = v.ry * v.fz - v.rz * v.fy;
        v.uy = v.rz * v.fx - v.rx * v.fz;
        v.uz = v.rx * v.fy - v.ry * v.fx;
        v.w = w;
        v.h = h;
        v.range = range;
        v.tanHalf = Math.tan(Math.toRadians(fov) / 2);
        v.aspect = (double) w / h;
        return v;
    }

    static double num(Map<?, ?> opts, String key, double def) {
        Object o = opts.get(key);
        return o instanceof Number ? ((Number) o).doubleValue() : def;
    }

    static boolean bool(Map<?, ?> opts, String key) {
        Object o = opts.get(key);
        return o instanceof Boolean && (Boolean) o;
    }

    /** lensSketch(opts): width, height, fov, range, yaw (turn right, degrees), pitch (up, degrees), scale, blit. */
    public static Object[] run(ILuaContext ctx, ITurtleAccess turtle, int computerId, Map<?, ?> opts)
        throws LuaException, InterruptedException {
        final int w = LensPeripheral.clamp((int) num(opts, "width", 96), 16, LensConfig.sketchMaxWidth);
        final int h = LensPeripheral.clamp((int) num(opts, "height", 64), 16, LensConfig.sketchMaxHeight);
        final double fov = Math.max(20, Math.min(120, num(opts, "fov", 70)));
        final int range = LensPeripheral.clamp((int) num(opts, "range", 48), 4, LensConfig.maxRange);
        final double yaw = num(opts, "yaw", 0);
        final double pitch = Math.max(-89, Math.min(89, num(opts, "pitch", 0)));
        final int scale = LensPeripheral.clamp((int) num(opts, "scale", 4), 1, 8);
        final boolean blit = bool(opts, "blit");

        // Values made on the main thread are handed back through this holder, not through the task's
        // return value (that goes through Lua and would lose the Java object).
        final View[] holder = new View[1];
        ctx.executeMainThreadTask(() -> {
            holder[0] = view(turtle, w, h, fov, range, yaw, pitch);
            return null;
        });
        final View v = holder[0];
        final int[] rgb = new int[w * h];
        final int[] ids = new int[w * h];
        final short[] depth = new short[w * h];
        final Map<String, Integer> names = new LinkedHashMap<>();
        names.put("air", 0);

        int step = Math.max(1, LensConfig.sketchRowsPerTick);
        for (int row = 0; row < h; row += step) {
            final int from = row, to = Math.min(h, row + step);
            ctx.executeMainThreadTask(() -> {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                for (int py = from; py < to; py++) {
                    for (int px = 0; px < w; px++) trace(v, px, py, pos, rgb, ids, depth, names);
                }
                return null;
            });
        }

        // Files are written here, on the computer thread, not on the server thread.
        long now = System.currentTimeMillis();
        File dir = LensFiles.computerDir(computerId);
        File png = new File(dir, now + "-sketch.png");
        File json = new File(dir, now + "-sketch.json");
        Map<String, Integer> counts = new HashMap<>();
        List<String> palette = new ArrayList<>(names.keySet());
        int[][] idRows = new int[h][w];
        int[][] depthRows = new int[h][w];
        BufferedImage img = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                idRows[y][x] = ids[i];
                depthRows[y][x] = depth[i];
                String n = palette.get(ids[i]);
                counts.merge(n, 1, Integer::sum);
                for (int sy = 0; sy < scale; sy++)
                    for (int sx = 0; sx < scale; sx++) img.setRGB(x * scale + sx, y * scale + sy, rgb[i]);
            }
        }
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("kind", "sketch");
        meta.put("computer", computerId);
        meta.put("time", now);
        meta.put("origin", new double[] { v.ox, v.oy, v.oz });
        meta.put("facing", v.facing);
        meta.put("yaw", yaw);
        meta.put("pitch", pitch);
        meta.put("fov", fov);
        meta.put("range", range);
        meta.put("width", w);
        meta.put("height", h);
        meta.put("png", LensFiles.relative(png));
        meta.put("counts", counts);
        meta.put("palette", palette);
        boolean both = bool(opts, "writeOldFormat");
        try {
            LensFiles.writePng(png, img);
            if (both) {
                // the 0.5 layout (one number per cell, pretty printed), only on request: for checking the new one
                Map<String, Object> old = new LinkedHashMap<>(meta);
                old.put("ids", idRows);
                old.put("depth", depthRows);
                LensFiles.writeJson(new File(dir, now + "-sketch-v1.json"), old);
            }
            // format 2: each row run-length coded as "value*count,value,..." (lossless), written compact
            meta.put("format", 2);
            meta.put("ids", runLength(idRows));
            meta.put("depth", runLength(depthRows));
            LensFiles.writeCompactJson(json, meta);
            prune(dir, LensConfig.sketchesKept);
        } catch (IOException e) {
            throw new LuaException("Could not save the sketch: " + e.getMessage());
        }

        Map<String, Object> out = new HashMap<>();
        out.put("file", LensFiles.relative(png));
        out.put("json", LensFiles.relative(json));
        out.put("width", w);
        out.put("height", h);
        Map<String, Object> top = new HashMap<>();
        counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(12)
            .forEach(e -> top.put(e.getKey(), e.getValue()));
        out.put("seen", top);
        if (blit) out.put("blit", blitRows(rgb, w, h));
        return new Object[] { out };
    }

    /** One string per row: "v*n" for n equal values in a row, "v" for one. Decode by splitting on ',' and '*'. */
    static List<String> runLength(int[][] rows) {
        List<String> out = new ArrayList<>(rows.length);
        StringBuilder b = new StringBuilder();
        for (int[] row : rows) {
            b.setLength(0);
            int i = 0;
            while (i < row.length) {
                int v = row[i], n = 1;
                while (i + n < row.length && row[i + n] == v) n++;
                if (b.length() > 0) b.append(',');
                b.append(v);
                if (n > 1) b.append('*').append(n);
                i += n;
            }
            out.add(b.toString());
        }
        return out;
    }

    /** Keeps the newest `keep` sketches (png + json) in a computer's folder; 0 keeps all. */
    static void prune(File dir, int keep) {
        if (keep <= 0) return;
        File[] f = dir.listFiles((d, n) -> n.endsWith("-sketch.png"));
        if (f == null || f.length <= keep) return;
        java.util.Arrays.sort(f, (a, b) -> b.getName().compareTo(a.getName()));
        for (int i = keep; i < f.length; i++) {
            String stem = f[i].getName().substring(0, f[i].getName().length() - "-sketch.png".length());
            f[i].delete();
            new File(dir, stem + "-sketch.json").delete();
            new File(dir, stem + "-sketch-v1.json").delete();
        }
    }

    /** Rows for monitor.blit(text, fg, bg): one pixel per character cell, drawn as background colour. */
    static Map<Integer, Object> blitRows(int[] rgb, int w, int h) {
        Map<Integer, Object> rows = new HashMap<>();
        StringBuilder text = new StringBuilder(), fg = new StringBuilder(), bg = new StringBuilder();
        for (int y = 0; y < h; y++) {
            text.setLength(0);
            fg.setLength(0);
            bg.setLength(0);
            for (int x = 0; x < w; x++) {
                text.append(' ');
                fg.append('0');
                bg.append(Palette.nearest(rgb[y * w + x]));
            }
            Map<String, Object> row = new HashMap<>();
            row.put("text", text.toString());
            row.put("fg", fg.toString());
            row.put("bg", bg.toString());
            rows.put(y + 1, row);
        }
        return rows;
    }

    private static int nameIndex(Map<String, Integer> names, IBlockState state) {
        ResourceLocation id = state.getBlock().getRegistryName();
        return nameIndex(names, id == null ? "unknown" : id.toString());
    }

    private static int nameIndex(Map<String, Integer> names, String n) {
        Integer i = names.get(n);
        if (i == null) {
            i = names.size();
            names.put(n, i);
        }
        return i;
    }

    private static int mapColour(IBlockState state, World world, BlockPos pos) {
        try {
            MapColor c = state.getMapColor(world, pos);
            if (c != null && c.colorValue != 0) return c.colorValue;
        } catch (RuntimeException ignored) {
            // some modded blocks fail here; they get plain grey
        }
        return NO_COLOUR;
    }

    private static int mix(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int shade(int c, double f) {
        int r = (int) Math.min(255, ((c >> 16) & 255) * f);
        int g = (int) Math.min(255, ((c >> 8) & 255) * f);
        int b = (int) Math.min(255, (c & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    /** Walks one ray cell by cell (Amanatides and Woo) and fills pixel (px, py). */
    static void trace(View v, int px, int py, BlockPos.MutableBlockPos pos, int[] rgb, int[] ids, short[] depth,
                      Map<String, Integer> names) {
        double sx = (2 * (px + 0.5) / v.w - 1) * v.tanHalf * v.aspect;
        double sy = (1 - 2 * (py + 0.5) / v.h) * v.tanHalf;
        double dx = v.fx + v.rx * sx + v.ux * sy;
        double dy = v.fy + v.ry * sx + v.uy * sy;
        double dz = v.fz + v.rz * sx + v.uz * sy;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= len;
        dy /= len;
        dz /= len;

        int x = (int) Math.floor(v.ox), y = (int) Math.floor(v.oy), z = (int) Math.floor(v.oz);
        int stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1, stepZ = dz > 0 ? 1 : -1;
        double inf = Double.POSITIVE_INFINITY;
        double tMaxX = dx != 0 ? ((dx > 0 ? (x + 1 - v.ox) : (v.ox - x)) / Math.abs(dx)) : inf;
        double tMaxY = dy != 0 ? ((dy > 0 ? (y + 1 - v.oy) : (v.oy - y)) / Math.abs(dy)) : inf;
        double tMaxZ = dz != 0 ? ((dz > 0 ? (z + 1 - v.oz) : (v.oz - z)) / Math.abs(dz)) : inf;
        double tdX = dx != 0 ? 1 / Math.abs(dx) : inf;
        double tdY = dy != 0 ? 1 / Math.abs(dy) : inf;
        double tdZ = dz != 0 ? 1 / Math.abs(dz) : inf;

        int i = py * v.w + px;
        int tint = 0;          // colour picked up from water and glass on the way
        double pass = 1.0;     // how much light still gets through
        int firstSeeThrough = -1;
        double t = 0;
        int face = 1;
        while (t <= v.range) {
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX; t = tMaxX; tMaxX += tdX; face = 0;
            } else if (tMaxY < tMaxZ) {
                y += stepY; t = tMaxY; tMaxY += tdY; face = 1;
            } else {
                z += stepZ; t = tMaxZ; tMaxZ += tdZ; face = 2;
            }
            if (t > v.range) break;
            if (y < 0 || y > 255) break;
            if (x == v.skipX && y == v.skipY && z == v.skipZ) continue;
            pos.setPos(x, y, z);
            if (!v.world.isBlockLoaded(pos)) {
                rgb[i] = mix(UNLOADED, tint, 1 - pass);
                ids[i] = nameIndex(names, "unloaded");
                depth[i] = (short) t;
                return;
            }
            IBlockState state = v.world.getBlockState(pos);
            Material m = state.getMaterial();
            if (m == Material.AIR) continue;
            int base = mapColour(state, v.world, pos);
            if (m.isLiquid() || m == Material.GLASS || m == Material.ICE || m == Material.PACKED_ICE) {
                double keep = m.isLiquid() ? 0.78 : 0.9;
                // running average of the see-through layers, each weighted by the light it blocks
                tint = mix(tint, base, pass * (1 - keep) / Math.max(0.01, 1 - pass * keep));
                pass *= keep;
                if (firstSeeThrough < 0) firstSeeThrough = nameIndex(names, state);
                if (pass < 0.08) {
                    rgb[i] = tint;
                    ids[i] = firstSeeThrough;
                    depth[i] = (short) t;
                    return;
                }
                continue;
            }
            double light = face == 1 ? (stepY < 0 ? 1.0 : 0.5) : (face == 0 ? 0.82 : 0.66);
            int c = shade(base, light);
            c = mix(c, FOG, Math.min(0.6, t / v.range * 0.6));
            rgb[i] = pass >= 0.999 ? c : mix(tint, c, pass);
            ids[i] = nameIndex(names, state);
            depth[i] = (short) Math.round(t);
            return;
        }
        // nothing hit within range: sky if open to it, otherwise dark (a cave or a long tunnel)
        BlockPos end = new BlockPos(x, Math.max(0, Math.min(255, y)), z);
        boolean open = v.world.isBlockLoaded(end) && v.world.canSeeSky(end);
        int bg = open ? SKY : DARK;
        rgb[i] = pass >= 0.999 ? bg : mix(tint, bg, pass);
        ids[i] = firstSeeThrough >= 0 ? firstSeeThrough : 0;
        depth[i] = (short) v.range;
    }
}
