package tekxit.projectbench.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import tekxit.projectbench.plan.PlanActions;
import tekxit.projectbench.plan.PlanActions.PlanException;
import tekxit.projectbench.plan.PlanCheck;
import tekxit.projectbench.plan.WorldPlan;
import tekxit.projectbench.plan.WorldPlanStore;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * /pb plans                         list the world plans
 * /pb show NAME [Y]                 show a plan for everyone (only layer Y if given)
 * /pb hide NAME                     hide it
 * /pb layers NAME all|single|below [Y]
 * /pb progress NAME                 how much of it is built
 * /pb reload                        read the plans folder now (operators)
 */
public class CommandPlans extends CommandBase {

    @Override
    public String getName() {
        return "pb";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/pb plans | show <name> [y] | hide <name> | layers <name> all|single|below [y] | progress <name> | reload";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    private static void say(ICommandSender sender, String text) {
        sender.sendMessage(new TextComponentString("[Project Bench] " + text));
    }

    @Nullable
    private static Integer y(String[] args, int i) throws CommandException {
        return args.length > i ? parseInt(args[i]) : null;
    }

    private static String name(String[] args) throws CommandException {
        if (args.length < 2) {
            throw new WrongUsageException("/pb " + args[0] + " <name>");
        }
        return args[1];
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }
        String who = sender.getName();
        try {
            switch (args[0].toLowerCase()) {
                case "plans":
                case "list": {
                    List<WorldPlan> plans = WorldPlanStore.all();
                    if (plans.isEmpty()) {
                        say(sender, "No world plans. Put NAME.json with NAME.pbs or NAME.schematic in world/projectbench/plans/.");
                    }
                    for (WorldPlan p : plans) {
                        BlockPos o = p.origin;
                        say(sender, p.name + (p.shown ? " [shown]" : " [hidden]") + " at " + o.getX() + " " + o.getY() + " " + o.getZ()
                                + ", " + p.placement().worldSizeX() + " x " + p.sizeY + " x " + p.placement().worldSizeZ()
                                + (p.note.isEmpty() ? "" : " - " + p.note));
                    }
                    return;
                }
                case "show": {
                    WorldPlan p = PlanActions.show(name(args), y(args, 2), who);
                    say(sender, p.name + " is shown" + (args.length > 2 ? " (layer y " + args[2] + ")" : ""));
                    return;
                }
                case "hide": {
                    WorldPlan p = PlanActions.hide(name(args), who);
                    say(sender, p.name + " is hidden");
                    return;
                }
                case "layers": {
                    if (args.length < 3) {
                        throw new WrongUsageException("/pb layers <name> all|single|below [y]");
                    }
                    WorldPlan p = PlanActions.layers(args[1], args[2], y(args, 3), who);
                    say(sender, p.name + ": " + WorldPlan.layerModeName(p.layerMode)
                            + (p.layerMode == 0 ? "" : " at y " + (p.origin.getY() + p.layer)));
                    return;
                }
                case "progress": {
                    PlanCheck.Result r = PlanActions.progress(name(args), 0, null, true, 0);
                    Map<Object, Object> m = PlanCheck.toLua(r);
                    say(sender, args[1] + ": " + m.get("percent") + "% built (" + r.done + " of " + r.total + " blocks), "
                            + r.missing + " to place, " + r.extra + " to clear, " + r.wrong + " wrong, " + r.facing + " facing wrong"
                            + (r.unloaded > 0 ? ", " + r.unloaded + " in unloaded chunks" : ""));
                    return;
                }
                case "reload": {
                    if (!sender.canUseCommand(2, getName())) {
                        say(sender, "Only operators can reload the plans folder.");
                        return;
                    }
                    WorldPlanStore.clear();
                    WorldPlanStore.scan();
                    WorldPlanStore.broadcast();
                    say(sender, WorldPlanStore.all().size() + " world plans loaded");
                    return;
                }
                default:
                    throw new WrongUsageException(getUsage(sender));
            }
        } catch (PlanException e) {
            say(sender, e.getMessage());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "plans", "show", "hide", "layers", "progress", "reload");
        }
        if (args.length == 2 && !"plans".equalsIgnoreCase(args[0]) && !"reload".equalsIgnoreCase(args[0])) {
            List<String> names = new ArrayList<>();
            for (WorldPlan p : WorldPlanStore.all()) {
                names.add(p.name);
            }
            return getListOfStringsMatchingLastWord(args, names);
        }
        if (args.length == 3 && "layers".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "all", "single", "below");
        }
        return Collections.emptyList();
    }
}
