package tekxit.projectbench.plan;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * /pbplan list | shown | show NAME [x y z] | hide NAME|all | layer NAME all|single|below [N] | progress NAME | next NAME [N]
 * The same controls as the Projection Bench's computer peripheral, for operators.
 */
public class CommandPlan extends CommandBase {

    private static final List<String> SUB = Arrays.asList("list", "shown", "show", "hide", "layer", "progress", "next");

    @Override
    public String getName() {
        return "pbplan";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/pbplan list | shown | show <plan> [x y z] | hide <plan|all> | layer <plan> all|single|below [n] | progress <plan> | next <plan> [n]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    private static void say(ICommandSender sender, String text) {
        sender.sendMessage(new TextComponentString(text));
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }
        try {
            switch (args[0]) {
                case "list":
                    say(sender, "Plans: " + String.join(", ", PlanControl.available()));
                    break;
                case "shown":
                    List<PlacedPlan> shown = PlanControl.shown();
                    if (shown.isEmpty()) {
                        say(sender, "No plans shown");
                    }
                    for (PlacedPlan p : shown) {
                        say(sender, p.survey + " at " + p.anchor.getX() + " " + p.anchor.getY() + " " + p.anchor.getZ()
                                + " (dim " + p.dimension + ", layers " + PlacedPlan.layerModeName(p.layerMode)
                                + (p.layerMode == PlacedPlan.LAYERS_ALL ? "" : " " + p.layer) + ")");
                    }
                    break;
                case "show": {
                    need(args, 2, sender);
                    BlockPos at = null;
                    if (args.length >= 5) {
                        BlockPos base = sender.getPosition();
                        at = new BlockPos(parseDouble(base.getX(), args[2], true), parseDouble(base.getY(), args[3], false), parseDouble(base.getZ(), args[4], true));
                    }
                    PlacedPlan p = PlanControl.show(args[1], at, sender.getEntityWorld().provider.getDimension());
                    say(sender, "Showing " + p.survey + " at " + p.anchor.getX() + " " + p.anchor.getY() + " " + p.anchor.getZ());
                    break;
                }
                case "hide":
                    need(args, 2, sender);
                    if ("all".equals(args[1])) {
                        say(sender, "Hid " + PlanControl.hideAll() + " plans");
                    } else {
                        say(sender, PlanControl.hide(args[1]) ? "Hid " + args[1] : args[1] + " was not shown");
                    }
                    break;
                case "layer": {
                    need(args, 3, sender);
                    int mode = PlacedPlan.layerModeByName(args[2]);
                    if (mode < 0) {
                        throw new WrongUsageException("Layer mode is all, single or below");
                    }
                    int n = args.length >= 4 ? parseInt(args[3], 0) : 0;
                    PlacedPlan p = PlanControl.layers(args[1], mode, n);
                    say(sender, p.survey + ": layers " + PlacedPlan.layerModeName(p.layerMode) + (mode == PlacedPlan.LAYERS_ALL ? "" : " " + p.layer
                            + " (y " + (p.anchor.getY() + p.layer) + ")"));
                    break;
                }
                case "progress": {
                    need(args, 2, sender);
                    PlanControl.Progress r = PlanControl.progress(args[1]);
                    say(sender, args[1] + ": " + r.done + "/" + r.total + " right, " + r.missing + " to place, " + r.wrong + " wrong, "
                            + r.wrongFacing + " facing wrong, " + r.shouldBeEmpty + " to dig, " + r.unloaded + " in unloaded chunks");
                    break;
                }
                case "next": {
                    need(args, 2, sender);
                    int n = args.length >= 3 ? parseInt(args[2], 1, 50) : 5;
                    List<PlanControl.Job> jobs = PlanControl.jobs(args[1], n);
                    if (jobs.isEmpty()) {
                        say(sender, args[1] + ": nothing left to do in the shown layers");
                    }
                    for (PlanControl.Job j : jobs) {
                        say(sender, j.kind + " " + j.pos.getX() + " " + j.pos.getY() + " " + j.pos.getZ() + " " + j.block + ":" + j.meta);
                    }
                    break;
                }
                default:
                    throw new WrongUsageException(getUsage(sender));
            }
        } catch (PlanControl.PlanException e) {
            throw new CommandException(e.getMessage());
        }
    }

    private void need(String[] args, int n, ICommandSender sender) throws WrongUsageException {
        if (args.length < n) {
            throw new WrongUsageException(getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos target) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUB);
        }
        if (args.length == 2 && !"list".equals(args[0]) && !"shown".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, PlanControl.available());
        }
        if (args.length == 3 && "layer".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, "all", "single", "below");
        }
        return Collections.emptyList();
    }
}
