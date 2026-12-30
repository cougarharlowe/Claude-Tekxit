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
 * pb.progress("brain")           -- {total, done, missing, wrong, wrongFacing, shouldBeEmpty, unloaded, unverified}
 * pb.next("brain", 16)           -- up to 16 cells still to do: {x, y, z, kind, block, meta}
 * pb.hide("brain")   pb.hideAll()
 * pb.project("brain")            -- the bench's own small hologram
 * pb.materials("brain")          -- {["mod:block:meta"] = count} still to place
 * pb.preview("brain")            -- {confirmed = {...}, unchecked = {...}} by item key
 * pb.items("brain")              -- {["mod:item@damage"] = count} items still needed, ready for AE2 (Plethora findItem)
 * pb.export("brain")             -- the shown plan as a turtle build job for build.lua
 * pb.snapshot("brain")  pb.snapshots("brain")  pb.undo("brain" [, snapshot]) -- undo a build
 * pb.watch("brain", true)        -- drift watch: "projectbench_alert" events when a finished build changes
 * pb.ghost("brain", false)       -- stop drawing the ghost, keep the plan placed
 * pb.status()                    -- every shown plan with its progress (for a build board)
 * pb.marks()  pb.addZone(name, x1,y1,z1, x2,y2,z2)  pb.addWaypoint(name, x,y,z [, colour])
 * pb.addLabel(name, text, x,y,z)  pb.removeMark(name) -- no-dig zones, waypoints, labels
 * pb.fromLayout("refinery2" [, "refinery"]) -- a Planning Bench layout (bench within 8 blocks, or a built-in one) as a plan
 * pb.layouts()                   -- the built-in layouts
 * pb.edit("brain", true)         -- edit mode: blocks players place or break inside change the plan
 * pb.takeEdits("brain" [, "brain-v2"]) -- everything changed in its box since edit mode went on goes into the plan
 * pb.history("brain")            -- old versions kept before edits
 * pb.save("room", x1,y1,z1, x2,y2,z2) -- survey a box in the world into a plan
 * pb.rotate("brain", "north")    -- turned copy (any axis); pb.flip("brain", "up") flipped copy; both return the new name
 * pb.replace("brain", "minecraft:glass", "chisel:glass:8") -- swap a block everywhere in the plan
 * </pre>
 */
public class ProjectionPeripheral implements IPeripheral {

    private static final String[] METHODS = {"list", "info", "show", "hide", "hideAll", "shown", "layer", "progress", "next", "project",
            "materials", "save", "rotate", "flip", "replace", "items", "export",
            "snapshot", "snapshots", "undo", "watch", "ghost", "status", "marks", "addZone", "addWaypoint", "addLabel", "removeMark",
            "fromLayout", "layouts", "edit", "takeEdits", "history", "preview"};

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
        t.put("ghost", p.ghost);
        t.put("watch", p.watch);
        t.put("finished", p.finished);
        t.put("edit", p.edit);
        return t;
    }

    private static Map<Object, Object> progressTable(PlanControl.Progress r) {
        Map<Object, Object> t = new HashMap<>();
        t.put("total", r.total);
        t.put("done", r.done);
        t.put("missing", r.missing);
        t.put("wrong", r.wrong);
        t.put("wrongFacing", r.wrongFacing);
        t.put("shouldBeEmpty", r.shouldBeEmpty);
        t.put("unloaded", r.unloaded);
        t.put("unverified", r.unverified);
        return t;
    }

    private static Map<Object, Object> markTable(tekxit.projectbench.plan.Markers.Mark m) {
        Map<Object, Object> t = new HashMap<>();
        t.put("name", m.name);
        t.put("kind", m.kind);
        t.put("dimension", m.dimension);
        t.put("x", m.x0);
        t.put("y", m.y0);
        t.put("z", m.z0);
        t.put("x1", m.x1);
        t.put("y1", m.y1);
        t.put("z1", m.z1);
        t.put("colour", m.colour);
        t.put("text", m.text);
        return t;
    }

    private static boolean bool(Object[] a, int i) throws LuaException {
        if (i >= a.length || !(a[i] instanceof Boolean)) {
            throw new LuaException("bad argument #" + (i + 1) + " (boolean expected)");
        }
        return (Boolean) a[i];
    }

    /** The programs that come with the mod (planlink, planserver, board, build ...), read-only. */
    private static dan200.computercraft.api.filesystem.IMount programs;
    private final Map<IComputerAccess, String> mounted = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void attach(@Nonnull IComputerAccess computer) {
        CCCompat.ATTACHED.add(computer);
        try {
            if (programs == null) {
                programs = dan200.computercraft.api.ComputerCraftAPI.createResourceMount(ProjectionPeripheral.class, "projectbench", "lua");
            }
            if (programs != null) {
                String at = computer.mount("projectbench", programs);
                if (at != null) {
                    mounted.put(computer, at);
                }
            }
        } catch (RuntimeException e) {
            tekxit.projectbench.ProjectBench.LOGGER.warn("Could not give computer {} the Project Bench programs", computer.getID(), e);
        }
    }

    @Override
    public void detach(@Nonnull IComputerAccess computer) {
        CCCompat.ATTACHED.remove(computer);
        String at = mounted.remove(computer);
        if (at != null) {
            try {
                computer.unmount(at);
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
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
                return context.executeMainThreadTask(() -> run(() -> progressTable(PlanControl.progress(name))));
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
            case 17: {
                String name = str(a, 0);
                String why = has(a, 1) ? str(a, 1) : "";
                return context.executeMainThreadTask(() -> run(() -> tekxit.projectbench.plan.Snapshots.take(name, why)));
            }
            case 18: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> list(tekxit.projectbench.plan.Snapshots.list(name))));
            }
            case 19: {
                String name = str(a, 0);
                String snap = has(a, 1) ? str(a, 1) : null;
                return context.executeMainThreadTask(() -> run(() -> {
                    tekxit.projectbench.plan.Snapshots.Result r = tekxit.projectbench.plan.Snapshots.undo(name, snap);
                    Map<Object, Object> t = new HashMap<>();
                    t.put("snapshot", r.snapshot);
                    t.put("before", r.before);
                    t.put("changed", r.changed);
                    t.put("skipped", r.skipped);
                    t.put("unloaded", r.unloaded);
                    return t;
                }));
            }
            case 20:
            case 21: {
                String name = str(a, 0);
                boolean on = bool(a, 1);
                boolean watch = method == 20;
                return context.executeMainThreadTask(() -> run(() -> table(watch ? PlanControl.watch(name, on) : PlanControl.ghost(name, on))));
            }
            case 22:
                return context.executeMainThreadTask(() -> run(() -> {
                    java.util.List<Object> out = new java.util.ArrayList<>();
                    for (PlacedPlan p : PlanControl.shown()) {
                        Map<Object, Object> t = table(p);
                        try {
                            t.put("progress", progressTable(PlanControl.progress(p.survey)));
                        } catch (PlanControl.PlanException e) {
                            t.put("error", e.getMessage());
                        }
                        out.add(t);
                    }
                    return list(out);
                }));
            case 23:
                return context.executeMainThreadTask(() -> run(() -> {
                    java.util.List<Object> out = new java.util.ArrayList<>();
                    for (tekxit.projectbench.plan.Markers.Mark m : tekxit.projectbench.plan.MarkerControl.all()) {
                        out.add(markTable(m));
                    }
                    return list(out);
                }));
            case 24: {
                String name = str(a, 0);
                BlockPos p1 = new BlockPos(num(a, 1), num(a, 2), num(a, 3));
                BlockPos p2 = new BlockPos(num(a, 4), num(a, 5), num(a, 6));
                return context.executeMainThreadTask(() -> run(() -> markTable(tekxit.projectbench.plan.MarkerControl.add(name,
                        tekxit.projectbench.plan.Markers.ZONE, dim(), p1, p2, 0xFF3030, ""))));
            }
            case 25: {
                String name = str(a, 0);
                BlockPos p1 = new BlockPos(num(a, 1), num(a, 2), num(a, 3));
                int col = has(a, 4) ? (a[4] instanceof Number ? num(a, 4) : tekxit.projectbench.plan.CommandMark.colour(str(a, 4))) : 0x40FFFF;
                return context.executeMainThreadTask(() -> run(() -> markTable(tekxit.projectbench.plan.MarkerControl.add(name,
                        tekxit.projectbench.plan.Markers.WAYPOINT, dim(), p1, p1, col, ""))));
            }
            case 26: {
                String name = str(a, 0);
                String text = str(a, 1);
                BlockPos p1 = new BlockPos(num(a, 2), num(a, 3), num(a, 4));
                return context.executeMainThreadTask(() -> run(() -> markTable(tekxit.projectbench.plan.MarkerControl.add(name,
                        tekxit.projectbench.plan.Markers.LABEL, dim(), p1, p1, 0xFFFFFF, text))));
            }
            case 27: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> tekxit.projectbench.plan.MarkerControl.remove(name)));
            }
            case 28: {
                String name = str(a, 0);
                String layout = has(a, 1) ? str(a, 1) : null;
                return context.executeMainThreadTask(() -> run(() -> {
                    tekxit.projectbench.sim.LineToPlan.Result r = PlanControl.fromLayout(name, layout, bench.getWorld(), bench.getPos(), null, "computer");
                    Map<Object, Object> t = new HashMap<>();
                    t.put("name", r.survey.name);
                    t.put("sizeX", r.survey.sizeX);
                    t.put("sizeZ", r.survey.sizeZ);
                    t.put("machines", r.machines);
                    t.put("pipes", r.pipes);
                    Map<Object, Object> sk = new HashMap<>();
                    sk.putAll(r.skipped);
                    t.put("leftOut", sk);
                    t.put("notInPack", list(new java.util.ArrayList<>(r.unknownBlocks)));
                    return t;
                }));
            }
            case 29:
                return new Object[]{list(tekxit.projectbench.sim.LineToPlan.templates())};
            case 30: {
                String name = str(a, 0);
                boolean on = bool(a, 1);
                return context.executeMainThreadTask(() -> run(() -> table(tekxit.projectbench.plan.PlanEdits.setEdit(name, on))));
            }
            case 31: {
                String name = str(a, 0);
                String saveAs = has(a, 1) ? str(a, 1) : null;
                return context.executeMainThreadTask(() -> run(() -> {
                    tekxit.projectbench.plan.PlanEdits.Taken t = tekxit.projectbench.plan.PlanEdits.take(name, saveAs);
                    Map<Object, Object> r = new HashMap<>();
                    r.put("plan", t.plan);
                    r.put("changed", t.changed);
                    r.put("base", t.base);
                    if (t.history != null) {
                        r.put("history", t.history);
                    }
                    return r;
                }));
            }
            case 32: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> list(tekxit.projectbench.plan.PlanEdits.history(name))));
            }
            case 33: {
                String name = str(a, 0);
                return context.executeMainThreadTask(() -> run(() -> {
                    PlanControl.OrderPreview preview = PlanControl.orderPreview(name);
                    Map<Object, Object> t = new HashMap<>();
                    t.put("confirmed", preview.confirmed);
                    t.put("unchecked", preview.unchecked);
                    t.put("unidentified", preview.unidentified);
                    return t;
                }));
            }
            default:
                return null;
        }
    }

    private int dim() {
        return bench.getWorld() == null ? 0 : bench.getWorld().provider.getDimension();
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
