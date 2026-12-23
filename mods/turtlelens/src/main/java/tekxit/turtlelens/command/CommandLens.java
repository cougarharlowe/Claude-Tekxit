package tekxit.turtlelens.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import tekxit.turtlelens.FleetList;
import tekxit.turtlelens.LensFiles;
import tekxit.turtlelens.Notes;
import tekxit.turtlelens.RegistryDump;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * /lens pos1 | pos2           mark a corner: the block you look at (or where you stand)
 * /lens note &lt;text&gt;          leave a note for Claude about the marked area
 * /lens notes                 list notes;  /lens unnote &lt;id&gt; removes one
 * /lens turtles               write the fleet list now
 * /lens registry              write the block and item lists now
 */
public class CommandLens extends CommandBase {

    @Override
    public String getName() {
        return "lens";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/lens pos1|pos2|note <text>|notes|unnote <id>|turtles|registry|names|guide reload|sweep start|resume <x> <y> <z>|sweep stop|status";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return sender.canUseCommand(getRequiredPermissionLevel(), getName());
    }

    private static void say(ICommandSender sender, String text) {
        sender.sendMessage(new TextComponentString("[Lens] " + text));
    }

    private static BlockPos target(EntityPlayerMP player) {
        Vec3d eye = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3d end = eye.add(player.getLook(1.0F).scale(8));
        RayTraceResult hit = player.world.rayTraceBlocks(eye, end, false, true, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) return hit.getBlockPos();
        return player.getPosition();
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        try {
            switch (args[0]) {
                case "pos1":
                case "pos2": {
                    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
                    BlockPos p = target(player);
                    Notes.select(player, args[0].equals("pos1") ? 0 : 1, p);
                    say(sender, args[0] + " = " + p.getX() + " " + p.getY() + " " + p.getZ());
                    return;
                }
                case "note": {
                    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
                    if (args.length < 2) throw new WrongUsageException("/lens note <what Claude should know>");
                    String text = buildString(args, 1);
                    Notes.Note n = Notes.add(player, text, target(player));
                    say(sender, "Note " + n.id + " saved for Claude at " + n.min[0] + " " + n.min[1] + " " + n.min[2]
                        + (n.max[0] != n.min[0] || n.max[1] != n.min[1] || n.max[2] != n.min[2]
                        ? " to " + n.max[0] + " " + n.max[1] + " " + n.max[2] : ""));
                    return;
                }
                case "notes": {
                    List<Notes.Note> notes = Notes.load();
                    if (notes.isEmpty()) say(sender, "No notes yet. /lens pos1, /lens pos2, /lens note <text>");
                    int from = Math.max(0, notes.size() - 10);
                    for (Notes.Note n : notes.subList(from, notes.size())) {
                        say(sender, n.id + ". " + (n.taken ? "[seen] " : "") + n.text + "  @" + n.min[0] + "," + n.min[1] + "," + n.min[2]);
                    }
                    return;
                }
                case "unnote": {
                    if (args.length < 2) throw new WrongUsageException("/lens unnote <id>");
                    int id = parseInt(args[1]);
                    List<Notes.Note> notes = Notes.load();
                    boolean removed = notes.removeIf(n -> n.id == id);
                    Notes.save(notes);
                    say(sender, removed ? "Removed note " + id : "No note " + id);
                    return;
                }
                case "turtles": {
                    File f = FleetList.write();
                    say(sender, "Fleet list written: " + LensFiles.relative(f));
                    return;
                }
                case "registry": {
                    File f = RegistryDump.write();
                    say(sender, "Registry written: " + LensFiles.relative(f));
                    return;
                }
                case "names": {
                    say(sender, "Item names written: " + LensFiles.relative(RegistryDump.names()));
                    return;
                }
                case "guide": {
                    tekxit.turtlelens.machine.ScreenGuide.forget();
                    say(sender, "Screen guide will be read again (jar, sweep/learned.json, screens-guide.json)");
                    return;
                }
                case "sweep": {
                    if (!sender.canUseCommand(2, getName())) {
                        say(sender, "Only operators can run a sweep (it places and removes blocks)");
                        return;
                    }
                    String what = args.length > 1 ? args[1] : "status";
                    if (what.equals("status")) {
                        say(sender, tekxit.turtlelens.machine.Sweep.status());
                    } else if (what.equals("stop")) {
                        say(sender, tekxit.turtlelens.machine.Sweep.stop());
                    } else if ((what.equals("start") || what.equals("resume")) && args.length >= 5) {
                        BlockPos at = parseBlockPos(sender, args, 2, false);
                        say(sender, tekxit.turtlelens.machine.Sweep.start(server.getWorld(0), at, what.equals("resume")));
                    } else {
                        throw new WrongUsageException("/lens sweep start|resume <x> <y> <z>, /lens sweep stop, /lens sweep status");
                    }
                    return;
                }
                default:
                    throw new WrongUsageException(getUsage(sender));
            }
        } catch (IOException e) {
            say(sender, "Could not write the file: " + e.getMessage());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "pos1", "pos2", "note", "notes", "unnote", "turtles", "registry", "names");
        }
        return Collections.emptyList();
    }
}
