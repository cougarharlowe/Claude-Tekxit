package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.plan.PlanActions;
import tekxit.projectbench.plan.PlanActions.PlanException;
import tekxit.projectbench.plan.PlanCheck;
import tekxit.projectbench.plan.WorldPlan;
import tekxit.projectbench.plan.WorldPlanStore;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Peripheral "projection_bench": world plans from a computer. Heights are world y.
 *
 *   plans()                          every plan: name, x y z (low corner), x2 y2 z2, size, shown, layers, note
 *   info(name)                       one plan
 *   show(name[, y])                  show it for everyone (only layer y if given)
 *   hide(name)
 *   layers(name, "all"|"single"|"below"[, y])
 *   progress(name[, y])              done / missing / wrong / facing / extra / unloaded / total / percent
 *   todo(name[, limit[, y[, kinds]]])  progress plus the first positions to fix, lowest first:
 *                                    {x, y, z, kind = missing|wrong|facing|extra, block, meta, state, has}
 *                                    kinds: "missing,extra" etc. (default all); limit up to 4096
 *   project(name)                    also show it as this bench's hologram
 *   reload()                         read the plans folder now
 *
 * Every call that touches the world runs on the server thread.
 */
public class ProjectorPeripheral implements IPeripheral {

    private static final String[] METHODS = {"plans", "info", "show", "hide", "layers", "progress", "todo", "project", "reload"};

    private final TileProjectionBench bench;

    public ProjectorPeripheral(TileProjectionBench bench) {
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

    private static String who(IComputerAccess computer) {
        return "computer " + computer.getID();
    }

    private static String str(Object[] args, int i, String what) throws LuaException {
        if (args.length <= i || !(args[i] instanceof String)) {
            throw new LuaException("Argument #" + (i + 1) + " (" + what + ") must be a string");
        }
        return (String) args[i];
    }

    @Nullable
    private static String optStr(Object[] args, int i) throws LuaException {
        if (args.length <= i || args[i] == null) {
            return null;
        }
        if (!(args[i] instanceof String)) {
            throw new LuaException("Argument #" + (i + 1) + " must be a string");
        }
        return (String) args[i];
    }

    @Nullable
    private static Integer optInt(Object[] args, int i) throws LuaException {
        if (args.length <= i || args[i] == null) {
            return null;
        }
        if (!(args[i] instanceof Number)) {
            throw new LuaException("Argument #" + (i + 1) + " must be a number");
        }
        return ((Number) args[i]).intValue();
    }

    private interface Action {
        Object[] run() throws PlanException;
    }

    private static Object[] onMain(ILuaContext context, Action action) throws LuaException, InterruptedException {
        return context.executeMainThreadTask(() -> {
            try {
                return action.run();
            } catch (PlanException e) {
                throw new LuaException(e.getMessage());
            }
        });
    }

    @Override
    public Object[] callMethod(@Nonnull IComputerAccess computer, @Nonnull ILuaContext context, int method, @Nonnull Object[] args)
            throws LuaException, InterruptedException {
        if (method < 0 || method >= METHODS.length) {
            throw new LuaException("No such method");
        }
        String who = who(computer);
        switch (METHODS[method]) {
            case "plans":
                return onMain(context, () -> new Object[]{PlanActions.describeAll(WorldPlanStore.all())});
            case "info": {
                String name = str(args, 0, "plan name");
                return onMain(context, () -> new Object[]{PlanActions.describe(PlanActions.plan(name))});
            }
            case "show": {
                String name = str(args, 0, "plan name");
                Integer y = optInt(args, 1);
                return onMain(context, () -> new Object[]{PlanActions.describe(PlanActions.show(name, y, who))});
            }
            case "hide": {
                String name = str(args, 0, "plan name");
                return onMain(context, () -> new Object[]{PlanActions.describe(PlanActions.hide(name, who))});
            }
            case "layers": {
                String name = str(args, 0, "plan name");
                String mode = str(args, 1, "all, single or below");
                Integer y = optInt(args, 2);
                return onMain(context, () -> new Object[]{PlanActions.describe(PlanActions.layers(name, mode, y, who))});
            }
            case "progress": {
                String name = str(args, 0, "plan name");
                Integer y = optInt(args, 1);
                return onMain(context, () -> {
                    Map<Object, Object> m = PlanCheck.toLua(PlanActions.progress(name, 0, y, true, 0));
                    m.remove("todo");
                    return new Object[]{m};
                });
            }
            case "todo": {
                String name = str(args, 0, "plan name");
                Integer limit = optInt(args, 1);
                Integer y = optInt(args, 2);
                String kinds = optStr(args, 3);
                int lim = limit == null ? 64 : limit;
                return onMain(context, () -> new Object[]{PlanCheck.toLua(PlanActions.progress(name, lim, y, true, PlanCheck.kindsOf(kinds)))});
            }
            case "project": {
                String name = str(args, 0, "plan name");
                return onMain(context, () -> {
                    WorldPlan p = PlanActions.plan(name);
                    bench.apply(TileProjectionBench.Setting.SURVEY, 0, p.name);
                    bench.apply(TileProjectionBench.Setting.ON, 1, "");
                    return new Object[]{SurveyStore.exists(p.name)};
                });
            }
            case "reload":
                return onMain(context, () -> {
                    WorldPlanStore.clear();
                    WorldPlanStore.scan();
                    WorldPlanStore.broadcast();
                    Map<Object, Object> m = new LinkedHashMap<>();
                    m.put("plans", WorldPlanStore.all().size());
                    return new Object[]{m};
                });
            default:
                throw new LuaException("No such method");
        }
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof ProjectorPeripheral && ((ProjectorPeripheral) other).bench == bench;
    }
}
