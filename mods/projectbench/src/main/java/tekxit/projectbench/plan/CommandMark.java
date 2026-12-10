package tekxit.projectbench.plan;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * /pbmark: no-dig zones, waypoints and labels.
 * zone NAME x1 y1 z1 x2 y2 z2 | waypoint NAME [x y z] [colour] | label NAME x y z TEXT... | remove NAME | list
 */
public class CommandMark extends CommandBase {

    private static final List<String> SUB = Arrays.asList("list", "zone", "waypoint", "label", "remove");

    @Override
    public String getName() {
        return "pbmark";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/pbmark list | zone <name> x1 y1 z1 x2 y2 z2 | waypoint <name> [x y z] [colour] | label <name> x y z <text...> | remove <name>";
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
        sender.sendMessage(new TextComponentString(text));
    }

    private static BlockPos pos(ICommandSender sender, String[] args, int i) throws CommandException {
        BlockPos base = sender.getPosition();
        return new BlockPos(parseDouble(base.getX(), args[i], true), parseDouble(base.getY(), args[i + 1], false),
                parseDouble(base.getZ(), args[i + 2], true));
    }

    public static int colour(String s) {
        switch (s.toLowerCase()) {
            case "red": return 0xFF4040;
            case "green": return 0x40FF40;
            case "blue": return 0x4080FF;
            case "yellow": return 0xFFFF40;
            case "orange": return 0xFFA020;
            case "purple": return 0xC040FF;
            case "white": return 0xFFFFFF;
            case "cyan": return 0x40FFFF;
            default:
                try {
                    return Integer.parseInt(s.replace("#", ""), 16);
                } catch (NumberFormatException e) {
                    return 0x40FFFF;
                }
        }
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }
        if (!"list".equals(args[0]) && !sender.canUseCommand(2, getName())) {
            throw new CommandException("commands.generic.permission");
        }
        int dim = sender.getEntityWorld().provider.getDimension();
        try {
            switch (args[0]) {
                case "list": {
                    List<Markers.Mark> all = MarkerControl.all();
                    if (all.isEmpty()) {
                        say(sender, "No zones, waypoints or labels");
                    }
                    for (Markers.Mark m : all) {
                        say(sender, m.kind + " " + m.name + ": " + m.x0 + " " + m.y0 + " " + m.z0
                                + (Markers.ZONE.equals(m.kind) ? " to " + m.x1 + " " + m.y1 + " " + m.z1 : "")
                                + (m.text.isEmpty() ? "" : " \"" + m.text + "\"") + " (dim " + m.dimension + ")");
                    }
                    break;
                }
                case "zone": {
                    if (args.length < 8) {
                        throw new WrongUsageException("/pbmark zone <name> x1 y1 z1 x2 y2 z2");
                    }
                    Markers.Mark m = MarkerControl.add(args[1], Markers.ZONE, dim, pos(sender, args, 2), pos(sender, args, 5), 0xFF3030, "");
                    say(sender, "No-dig zone " + m.name + " set: " + (m.x1 - m.x0 + 1) + " x " + (m.y1 - m.y0 + 1) + " x " + (m.z1 - m.z0 + 1)
                            + ". Turtles and machines can't break blocks in it.");
                    break;
                }
                case "waypoint": {
                    if (args.length < 2) {
                        throw new WrongUsageException("/pbmark waypoint <name> [x y z] [colour]");
                    }
                    BlockPos at = args.length >= 5 ? pos(sender, args, 2) : sender.getPosition();
                    int col = colour(args.length >= 6 ? args[5] : args.length == 3 ? args[2] : "cyan");
                    Markers.Mark m = MarkerControl.add(args[1], Markers.WAYPOINT, dim, at, at, col, "");
                    say(sender, "Waypoint " + m.name + " at " + m.x0 + " " + m.y0 + " " + m.z0);
                    break;
                }
                case "label": {
                    if (args.length < 6) {
                        throw new WrongUsageException("/pbmark label <name> x y z <text...>");
                    }
                    BlockPos at = pos(sender, args, 2);
                    String text = String.join(" ", Arrays.copyOfRange(args, 5, args.length));
                    Markers.Mark m = MarkerControl.add(args[1], Markers.LABEL, dim, at, at, 0xFFFFFF, text);
                    say(sender, "Label " + m.name + " at " + m.x0 + " " + m.y0 + " " + m.z0 + ": " + m.text);
                    break;
                }
                case "remove":
                    if (args.length < 2) {
                        throw new WrongUsageException("/pbmark remove <name>");
                    }
                    say(sender, MarkerControl.remove(args[1]) ? "Removed " + args[1] : "No mark called " + args[1]);
                    break;
                default:
                    throw new WrongUsageException(getUsage(sender));
            }
        } catch (PlanControl.PlanException e) {
            throw new CommandException(e.getMessage());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos target) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUB);
        }
        if (args.length == 2 && "remove".equals(args[0])) {
            List<String> names = new ArrayList<>();
            try {
                for (Markers.Mark m : MarkerControl.all()) {
                    names.add(m.name);
                }
            } catch (PlanControl.PlanException ignored) {
                // none
            }
            return getListOfStringsMatchingLastWord(args, names);
        }
        if (args.length >= 3 && args.length <= 8 && "zone".equals(args[0])) {
            return getTabCompletionCoordinate(args, args.length <= 5 ? 2 : 5, target);
        }
        if (args.length >= 3 && args.length <= 5 && ("waypoint".equals(args[0]) || "label".equals(args[0]))) {
            return getTabCompletionCoordinate(args, 2, target);
        }
        return Collections.emptyList();
    }
}
