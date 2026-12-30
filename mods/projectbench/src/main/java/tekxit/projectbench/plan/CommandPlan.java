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

    private static final List<String> SUB = Arrays.asList("list", "shown", "show", "hide", "layer", "progress", "next", "materials", "items", "preview", "job",
            "save", "delete", "replace", "rotate", "flip", "download", "snapshot", "snapshots", "undo", "watch", "ghost", "fromdoc", "layouts", "edit", "takeedits", "history");
    /** Anyone may use these; the rest need operator rights (level 2). */
    private static final List<String> OPEN = Arrays.asList("list", "shown", "progress", "next", "materials", "items", "preview", "job", "download", "snapshots", "layouts", "history");

    @Override
    public String getName() {
        return "pbplan";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/pbplan list | shown | show <plan> [x y z] | hide <plan|all> | layer <plan> all|single|below [n] | progress <plan> | next <plan> [n]"
                + " | materials <plan> | items <plan> | preview <plan> | job <plan> | save <name> x1 y1 z1 x2 y2 z2 | delete <plan> | replace <plan> <from> <to> | rotate <plan> <up|down|north|south|east|west>"
                + " | flip <plan> <up|north|west> | download <plan> | snapshot <plan> | snapshots <plan> | undo <plan> [snapshot]"
                + " | watch <plan> on|off | ghost <plan> on|off | fromdoc <name> [layout] | layouts"
                + " | edit <plan> on|off | takeedits <plan> [save-as] | history <plan>";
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

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }
        if (!OPEN.contains(args[0]) && !sender.canUseCommand(2, getName())) {
            throw new CommandException("commands.generic.permission");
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
                                + (p.layerMode == PlacedPlan.LAYERS_ALL ? "" : " " + p.layer) + (p.ghost ? "" : ", ghost off")
                                + (p.watch ? ", watched" + (p.finished ? ", finished" : "") : "") + (p.edit ? ", EDIT MODE" : "") + ")");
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
                            + r.wrongFacing + " facing wrong, " + r.shouldBeEmpty + " to dig, " + r.unloaded + " in unloaded chunks, " + r.unverified + " unverified");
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
                case "materials": {
                    need(args, 2, sender);
                    java.util.Map<String, Integer> m = PlanControl.materials(args[1]);
                    if (m.isEmpty()) {
                        say(sender, args[1] + ": nothing left to place");
                    }
                    for (java.util.Map.Entry<String, Integer> e : m.entrySet()) {
                        say(sender, e.getValue() + " x " + e.getKey());
                    }
                    break;
                }
                case "preview": {
                    need(args, 2, sender);
                    PlanControl.OrderPreview preview = PlanControl.orderPreview(args[1]);
                    if (preview.unidentified > 0) say(sender, preview.unidentified + " cells with no identifiable part item");
                    for (String key : preview.combined().keySet()) {
                        say(sender, key + "  " + preview.confirmed.getOrDefault(key, 0) + " confirmed, "
                                + preview.unchecked.getOrDefault(key, 0) + " unchecked");
                    }
                    say(sender, args[1] + " needs " + preview.confirmed.values().stream().mapToInt(Integer::intValue).sum()
                            + " confirmed, " + preview.unchecked.values().stream().mapToInt(Integer::intValue).sum() + " unchecked");
                    break;
                }
                case "items": {
                    need(args, 2, sender);
                    java.util.Map<String, Integer> m = PlanControl.itemsNeeded(args[1]);
                    int total = 0;
                    for (java.util.Map.Entry<String, Integer> e : m.entrySet()) {
                        say(sender, e.getValue() + " x " + e.getKey());
                        total += e.getValue();
                    }
                    say(sender, args[1] + ": " + total + " items still needed");
                    break;
                }
                case "job": {
                    need(args, 2, sender);
                    PlanControl.BuildJob j = PlanControl.buildJob(args[1]);
                    say(sender, "Turtle job " + j.name + ": corner " + j.x0 + " " + j.z0 + ", " + j.w + " x " + j.d + ", "
                            + j.layers.size() + " layers, " + j.palette.size() + " kinds");
                    for (PlanControl.BuildEntry e : j.palette) {
                        say(sender, "  " + e.item + (e.damage >= 0 ? "@" + e.damage : "") + " -> " + e.block
                                + (e.bmeta >= 0 ? ":" + e.bmeta : "") + (e.face != null ? " facing " + e.face : ""));
                    }
                    for (java.util.Map.Entry<Integer, String> e : j.layers.entrySet()) {
                        say(sender, "  y" + e.getKey() + " " + e.getValue());
                    }
                    if (!j.noItem.isEmpty()) {
                        say(sender, "  no item places: " + String.join(", ", j.noItem));
                    }
                    break;
                }
                case "snapshot": {
                    need(args, 2, sender);
                    say(sender, "Snapshot " + Snapshots.take(args[1], args.length > 2 ? args[2] : "") + " of " + args[1]
                            + " saved (undo with /pbplan undo " + args[1] + ")");
                    break;
                }
                case "snapshots": {
                    need(args, 2, sender);
                    List<String> snaps = Snapshots.list(args[1]);
                    say(sender, snaps.isEmpty() ? "No snapshots of " + args[1] : args[1] + " snapshots (oldest first): " + String.join(", ", snaps));
                    break;
                }
                case "undo": {
                    need(args, 2, sender);
                    Snapshots.Result r = Snapshots.undo(args[1], args.length > 2 ? args[2] : null);
                    say(sender, "Put back " + r.changed + " block(s) from snapshot " + r.snapshot + (r.skipped > 0 ? "; left " + r.skipped
                            + " alone (computers, turtles, no-dig zones)" : "") + (r.unloaded > 0 ? "; " + r.unloaded + " not loaded" : "")
                            + ". The world before this undo is snapshot " + r.before);
                    break;
                }
                case "watch":
                case "ghost": {
                    need(args, 3, sender);
                    boolean on = "on".equalsIgnoreCase(args[2]) || "true".equalsIgnoreCase(args[2]) || "yes".equalsIgnoreCase(args[2]);
                    PlacedPlan p = "watch".equals(args[0]) ? PlanControl.watch(args[1], on) : PlanControl.ghost(args[1], on);
                    say(sender, p.survey + ": " + args[0] + " " + (on ? "on" : "off"));
                    break;
                }
                case "edit": {
                    need(args, 3, sender);
                    boolean on = "on".equalsIgnoreCase(args[2]) || "true".equalsIgnoreCase(args[2]) || "yes".equalsIgnoreCase(args[2]);
                    PlacedPlan p = PlanEdits.setEdit(args[1], on);
                    say(sender, p.survey + ": edit mode " + (on ? "on - blocks players place or break inside it change the plan" : "off"));
                    break;
                }
                case "takeedits": {
                    need(args, 2, sender);
                    PlanEdits.Taken t = PlanEdits.take(args[1], args.length > 2 ? args[2] : null);
                    say(sender, t.changed == 0 ? "No changes since " + t.base : "Took " + t.changed + " change(s) since " + t.base + " into " + t.plan
                            + (t.history != null ? " (old version kept as history/" + t.history + ")" : ""));
                    break;
                }
                case "history": {
                    need(args, 2, sender);
                    List<String> h = PlanEdits.history(args[1]);
                    say(sender, h.isEmpty() ? "No old versions of " + args[1] : "Old versions (oldest first, in surveys/history): " + String.join(", ", h));
                    break;
                }
                case "layouts":
                    say(sender, "Layouts: " + String.join(", ", tekxit.projectbench.sim.LineToPlan.templates())
                            + " (or hold a Planning Document, or stand near a Planning Bench with one on it)");
                    break;
                case "fromdoc": {
                    need(args, 2, sender);
                    net.minecraft.item.ItemStack held = sender.getCommandSenderEntity() instanceof net.minecraft.entity.player.EntityPlayer
                            ? ((net.minecraft.entity.player.EntityPlayer) sender.getCommandSenderEntity()).getHeldItemMainhand() : null;
                    tekxit.projectbench.sim.LineToPlan.Result r = PlanControl.fromLayout(args[1], args.length > 2 ? args[2] : null,
                            sender.getEntityWorld(), sender.getPosition(), held, sender.getName());
                    say(sender, "Made plan " + r.survey.name + " (" + r.survey.sizeX + " x " + r.survey.sizeZ + "): " + r.machines + " machines, "
                            + r.pipes + " pipe blocks. Show it with /pbplan show " + r.survey.name + " (its corner goes where you stood)");
                    for (java.util.Map.Entry<String, Integer> e : r.skipped.entrySet()) {
                        say(sender, "  left out: " + e.getValue() + " x " + e.getKey());
                    }
                    if (!r.unknownBlocks.isEmpty()) {
                        say(sender, "  not in this pack: " + String.join(", ", r.unknownBlocks) + " (change sim/blocks.json)");
                    }
                    break;
                }
                case "save": {
                    need(args, 8, sender);
                    if (!tekxit.projectbench.PBConfig.saveEnabled && !sender.canUseCommand(2, getName())) {
                        throw new CommandException("Saving is turned off on this server");
                    }
                    BlockPos a = parseBlockPos(sender, args, 2, false);
                    BlockPos b = parseBlockPos(sender, args, 5, false);
                    tekxit.projectbench.survey.Survey s = PlanControl.save(args[1], sender.getEntityWorld(), a, b, sender.getName());
                    say(sender, "Saved " + s.name + " (" + s.sizeX + " x " + s.sizeY + " x " + s.sizeZ + ", " + s.countNonAir() + " blocks)");
                    break;
                }
                case "delete":
                    need(args, 2, sender);
                    PlanControl.delete(args[1]);
                    say(sender, "Moved " + args[1] + " to surveys/removed/ (move it back to restore it)");
                    break;
                case "replace": {
                    need(args, 4, sender);
                    int n = PlanControl.replace(args[1], args[2], args[3]);
                    say(sender, "Replaced " + n + " blocks in " + args[1]);
                    break;
                }
                case "rotate":
                case "flip": {
                    need(args, 3, sender);
                    net.minecraft.util.EnumFacing axis = net.minecraft.util.EnumFacing.byName(args[2].toLowerCase());
                    if (axis == null) {
                        throw new WrongUsageException("Axis is up, down, north, south, east or west");
                    }
                    String n = PlanControl.transform(args[1], args[0].equals("rotate"), axis);
                    say(sender, "Saved the " + (args[0].equals("rotate") ? "turned" : "flipped") + " copy as " + n);
                    break;
                }
                case "download": {
                    need(args, 2, sender);
                    if (!(sender instanceof net.minecraft.entity.player.EntityPlayerMP)) {
                        throw new CommandException("Only a player can download");
                    }
                    String n = PlanControl.existing(args[1]);
                    tekxit.projectbench.network.PacketDownload.send((net.minecraft.entity.player.EntityPlayerMP) sender, n, PlanControl.export(n));
                    say(sender, "Sending " + n + ".schematic");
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
        if (args.length == 3 && ("watch".equals(args[0]) || "ghost".equals(args[0]) || "edit".equals(args[0]))) {
            return getListOfStringsMatchingLastWord(args, "on", "off");
        }
        if (args.length == 3 && "fromdoc".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, tekxit.projectbench.sim.LineToPlan.templates());
        }
        if (args.length == 3 && "undo".equals(args[0])) {
            try {
                return getListOfStringsMatchingLastWord(args, Snapshots.list(args[1]));
            } catch (PlanControl.PlanException e) {
                return Collections.emptyList();
            }
        }
        if (args.length == 2 && !"list".equals(args[0]) && !"shown".equals(args[0]) && !"save".equals(args[0])
                && !"fromdoc".equals(args[0]) && !"layouts".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, PlanControl.available());
        }
        if (args.length == 3 && "layer".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, "all", "single", "below");
        }
        if (args.length == 3 && ("rotate".equals(args[0]) || "flip".equals(args[0]))) {
            return getListOfStringsMatchingLastWord(args, "up", "down", "north", "south", "east", "west");
        }
        if ("save".equals(args[0]) && args.length >= 3 && args.length <= 8) {
            return getTabCompletionCoordinate(args, args.length <= 5 ? 2 : 5, target);
        }
        return Collections.emptyList();
    }
}
