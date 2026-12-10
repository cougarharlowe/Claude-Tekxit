package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.util.math.BlockPos;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.plan.PlacedPlan;
import tekxit.projectbench.plan.PlanControl;
import tekxit.projectbench.survey.Survey;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Projection Bench as a computer peripheral ("projection_bench"): show plans in the world at
 * their own coordinates, hide them, pick layers, see how far the build is, get the next blocks to
 * place, and choose what the bench's hologram shows. Everything runs on the server thread.
 *
 * <pre>
 * local pb = peripheral.find("projection_bench")
 * pb.list()                      -- names of every plan on the server
 * pb.info("brain")               -- size, origin (where it belongs) and block count
 * pb.show("brain")               -- ghost blocks at its own x y z, for everyone
 * pb.show("brain", x, y, z)      -- or with its low corner somewhere else
 * pb.shown()                     -- what is shown, where, and which layers
 * pb.layer("brain", "single", 3) -- "all", "single" or "below", layer counted from the plan's bottom
 * pb.progress("brain")           -- {total, done, missing, wrong, wrongFacing, shouldBeEmpty, unloaded}
 * pb.next("brain", 16)           -- up to 16 cells still to do: {x, y, z, kind, block, meta}
 * pb.hide("brain")   pb.hideAll()
 * pb.project("brain")            -- the bench's own small hologram
 * pb.materials("brain")          -- {["mod:block:meta"] = count} still to place
 * pb.items("brain")              -- {["mod:item@damage"] = count} items still needed, ready for AE2 (Plethora findItem)
 * pb.export("brain")             -- the shown plan as a turtle build job for build.lua
 * pb.save("room", x1,y1,z1, x2,y2,z2) -- survey a box in the world into a plan
 * pb.rotate("brain", "north")    -- turned copy (any axis); pb.flip("brain", "up") flipped copy; both return the new name
 * pb.replace("brain", "minecraft:glass", "chisel:glass:8") -- swap a block everywhere in the plan
 * </pre>
 */
public class ProjectionPeripheral implements IPeripheral {

    private static final String[] METHODS = {"list", "info", "show", "hide", "hideAll", "shown", "layer", "progress", "next", "project",
            "materials", "save", "rotate", "flip", "replace", "items", "export"};

    private final TileProjectionBench bench;

    public ProjectionPeripheral(TileProjectionBench bench) {
        this.bench = bench;
    }

    @Nonnull
    @Override
    public String getType() {
        return "projection_bench";
    }

    @Nonnull
    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    private static String str(Object[] a, int i) throws LuaException {
        if (i >= a.length || !(a[i] instanceof String)) {
            throw new LuaException("bad argument #" + (i + 1) + " (string expected)");
        }
        return (String) a[i];
    }

    private static boolean has(Object[] a, int i) {
        return i < a.length && a[i] != null;
    }

    private static int num(Object[] a, int i) throws LuaException {
        if (i >= a.length || !(a[i] instanceof Number)) {
            throw new LuaException("bad argument #" + (i + 1) + " (number expected)");
        }
        return (int) Math.floor(((Number) a[i]).doubleValue());
    }

    private static Map<Object, Object> list(List<?> items) {
        Map<Object, Object> t = new HashMap<>();
        for (int i = 0; i < items.size(); i++) {
            t.put(i + 1, items.get(i));
        }
        return t;
    }

    private static Map<Object, Object> pos(BlockPos p) {
        Map<Object, Object> t = new HashMap<>();
        t.put("x", p.getX());
        t.put("y", p.getY());
        t.put("z", p.getZ());
        return t;
    }

    private static Map<Object, Object> table(PlacedPlan p) {
        Map<Object, Object> t = pos(p.anchor);
        t.put("name", p.survey);
        t.put("dimension", p.dimension);
        t.put("layers", PlacedPlan.layerModeName(p.layerMode));
        t.put("layer", p.layer);
        return t;
    }

    @Nullable
    @Override
    public Object[] callMethod(@Nonnull IComputerAccess computer, @Nonnull ILuaContext context, int method, @Nonnull Object[] a)
            throws LuaException, InterruptedException {
        // Check the arguments here, on the computer's thread; do the work on the server thread.
        switch (method) {
            case 0:
                return context.executeMainThreadTask(() -> new Object[]{list(PlanControl.available())});
            case 1: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    Survey s = PlanControl.survey(PlanControl.existing(name));
                    Map<Object, Object> t = new HashMap<>();
                    t.put("name", s.name);
                    t.put("sizeX", s.sizeX);
                    t.put("sizeY", s.sizeY);
                    t.put("sizeZ", s.sizeZ);
                    t.put("origin", pos(s.origin));
                    t.put("blocks", s.countNonAir());
                    t.put("author", s.author);
                    t.put("missingMods", list(new java.util.ArrayList<>(s.missingBlocks)));
                    return t;
                }));
            }
            case 2: {
                String name = str(a, 0);
                BlockPos at = has(a, 1) ? new BlockPos(num(a, 1), num(a, 2), num(a, 3)) : null;
                return context.executeMainThreadTask(() -> run(() -> {
                    int dim = bench.getWorld() == null ? 0 : bench.getWorld().provider.getDimension();
                    return table(PlanControl.show(name, at, dim));
                }));
            }
            case 3: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> PlanControl.hide(name)));
            }
            case 4:
                return context.executeMainThreadTask(() -> run(PlanControl::hideAll));
            case 5:
                return context.executeMainThreadTask(() -> run(() -> {
                    java.util.List<Object> out = new java.util.ArrayList<>();
                    for (PlacedPlan p : PlanControl.shown()) {
                        out.add(table(p));
                    }
                    return list(out);
                }));
            case 6: {
                String name = str(a, 0);
                int mode = PlacedPlan.layerModeByName(str(a, 1));
                if (mode < 0) {
                    throw new LuaException("bad argument #2 (expected \"all\", \"single\" or \"below\")");
                }
                int layer = has(a, 2) ? num(a, 2) : 0;
                return context.executeMainThreadTask(() -> run(() -> table(PlanControl.layers(name, mode, layer))));
            }
            case 7: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    PlanControl.Progress r = PlanControl.progress(name);
                    Map<Object, Object> t = new HashMap<>();
                    t.put("total", r.total);
                    t.put("done", r.done);
                    t.put("missing", r.missing);
                    t.put("wrong", r.wrong);
                    t.put("wrongFacing", r.wrongFacing);
                    t.put("shouldBeEmpty", r.shouldBeEmpty);
                    t.put("unloaded", r.unloaded);
                    return t;
                }));
            }
            case 8: {
                String name = str(a, 0);
                int limit = has(a, 1) ? Math.max(1, Math.min(num(a, 1), 4096)) : 64;
                return context.executeMainThreadTask(() -> run(() -> {
                    java.util.List<Object> out = new java.util.ArrayList<>();
                    for (PlanControl.Job j : PlanControl.jobs(name, limit)) {
                        Map<Object, Object> t = pos(j.pos);
                        t.put("kind", j.kind);
                        t.put("block", j.block);
                        t.put("meta", j.meta);
                        out.add(t);
                    }
                    return list(out);
                }));
            }
            case 9: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    String n = PlanControl.existing(name);
                    bench.apply(TileProjectionBench.Setting.SURVEY, 0, n);
                    bench.apply(TileProjectionBench.Setting.ON, 1, "");
                    return true;
                }));
            }
            case 10: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    Map<Object, Object> t = new HashMap<>();
                    t.putAll(PlanControl.materials(name));
                    return t;
                }));
            }
            case 11: {
                String name = str(a, 0);
                BlockPos p1 = new BlockPos(num(a, 1), num(a, 2), num(a, 3));
                BlockPos p2 = new BlockPos(num(a, 4), num(a, 5), num(a, 6));
                return context.executeMainThreadTask(() -> run(() -> {
                    if (bench.getWorld() == null) {
                        throw new PlanControl.PlanException("The bench is not in a world");
                    }
                    Survey s = PlanControl.save(name, bench.getWorld(), p1, p2, "computer");
                    return s.countNonAir();
                }));
            }
            case 12:
            case 13: {
                String name = str(a, 0);
                net.minecraft.util.EnumFacing axis = net.minecraft.util.EnumFacing.byName(str(a, 1).toLowerCase());
                if (axis == null) {
                    throw new LuaException("bad argument #2 (expected up, down, north, south, east or west)");
                }
                boolean rotate = method == 12;
                return context.executeMainThreadTask(() -> run(() -> PlanControl.transform(name, rotate, axis)));
            }
            case 14: {
                String name = str(a, 0);
                String from = str(a, 1);
                String to = str(a, 2);
                return context.executeMainThreadTask(() -> run(() -> PlanControl.replace(name, from, to)));
            }
            case 15: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    Map<Object, Object> t = new HashMap<>();
                    t.putAll(PlanControl.itemsNeeded(name));
                    return t;
                }));
            }
            case 16: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    PlanControl.BuildJob job = PlanControl.buildJob(name);
                    Map<Object, Object> t = new HashMap<>();
                    t.put("name", job.name);
                    t.put("x0", job.x0);
                    t.put("z0", job.z0);
                    t.put("w", job.w);
                    t.put("d", job.d);
                    java.util.List<Object> pal = new java.util.ArrayList<>();
                    for (PlanControl.BuildEntry e : job.palette) {
                        Map<Object, Object> m = new HashMap<>();
                        m.put("item", e.item);
                        m.put("block", e.block);
                        if (e.damage >= 0) {
                            m.put("damage", e.damage);
                        }
                        if (e.bmeta >= 0) {
                            m.put("bmeta", e.bmeta);
                        }
                        if (e.face != null) {
                            m.put("face", e.face);
                        }
                        pal.add(m);
                    }
                    t.put("palette", list(pal));
                    Map<Object, Object> layers = new HashMap<>();
                    for (Map.Entry<Integer, String> e : job.layers.entrySet()) {
                        layers.put(String.valueOf(e.getKey()), e.getValue());
                    }
                    t.put("layers", layers);
                    t.put("noItem", list(job.noItem));
                    return t;
                }));
            }
            default:
                return null;
        }
    }

    private interface Work {
        Object get() throws PlanControl.PlanException;
    }

    /** Errors come back as nil plus the message, the usual Lua way. */
    private static Object[] run(Work w) {
        try {
            return new Object[]{w.get()};
        } catch (PlanControl.PlanException e) {
            return new Object[]{null, e.getMessage()};
        }
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof ProjectionPeripheral && ((ProjectionPeripheral) other).bench == bench;
    }
}
