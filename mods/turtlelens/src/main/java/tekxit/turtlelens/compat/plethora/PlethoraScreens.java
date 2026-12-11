package tekxit.turtlelens.compat.plethora;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.tileentity.TileEntity;
import org.squiddev.plethora.api.method.wrapper.FromTarget;
import org.squiddev.plethora.api.method.wrapper.Optional;
import org.squiddev.plethora.api.method.wrapper.PlethoraMethod;
import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.MachineView;
import tekxit.turtlelens.machine.ScreenException;

import net.minecraft.world.WorldServer;
import java.util.Map;


/**
 * Plethora methods (found by Plethora's annotation scan; this class is only loaded when Plethora is there).
 * Any machine a computer can reach through Plethora (touching it, or through a wired modem) gains:
 *
 *   getScreen()                      the machine's screen with no player: slots, progress bars, energy, tanks
 *   screenMove(from, to[, count])    move items between two of the screen's slots
 *   screenButton(id)                 press a standard screen button
 *   screenWatch([seconds[, ticks]])  keep the live feed updated for a while
 *
 * To put items in or take them out from another inventory, use Plethora's own pushItems / pullItems.
 */
public final class PlethoraScreens {

    private PlethoraScreens() {
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> lua(Object v) {
        return (Map<Object, Object>) MachineView.toLua(v);
    }

    private static String channel(TileEntity te) {
        return "plethora-" + te.getPos().getX() + "-" + te.getPos().getY() + "-" + te.getPos().getZ();
    }

    @PlethoraMethod(doc = "function():table -- Open this machine's screen with no player and read it: slots in their places, "
        + "progress bars, energy and tanks (Turtle Lens).")
    public static Map<Object, Object> getScreen(@FromTarget TileEntity te) {
        return lua(MachineView.view(te.getWorld(), te.getPos(), null, channel(te), "plethora"));
    }

    @PlethoraMethod(doc = "function(from:int, to:int[, count:int]):table -- Move items between two of this machine's screen slots, "
        + "like a player dragging them (Turtle Lens).")
    public static Map<Object, Object> screenMove(@FromTarget TileEntity te, int from, int to, @Optional(defInt = 64) int count) throws LuaException {
        try {
            return lua(MachineView.act(te.getWorld(), te.getPos(), null, channel(te), "plethora",
                new MachineView.Action(MachineView.Kind.MOVE, from, to, count), null));
        } catch (ScreenException e) {
            throw new LuaException(e.getMessage());
        }
    }

    @PlethoraMethod(doc = "function(id:int):table -- Press a screen button that uses Minecraft's standard button message (Turtle Lens).")
    public static Map<Object, Object> screenButton(@FromTarget TileEntity te, int id) throws LuaException {
        try {
            return lua(MachineView.act(te.getWorld(), te.getPos(), null, channel(te), "plethora",
                new MachineView.Action(MachineView.Kind.BUTTON, id, 0, 1), null));
        } catch (ScreenException e) {
            throw new LuaException(e.getMessage());
        }
    }

    @PlethoraMethod(doc = "function([seconds:int[, everyTicks:int]]):string -- Re-read this machine for a while and put every "
        + "change on the Turtle Lens live feed. Returns the feed channel.")
    public static String screenWatch(@FromTarget TileEntity te, @Optional(defInt = 60) int seconds, @Optional(defInt = 20) int everyTicks)
        throws LuaException {
        String why = MachineView.blocked(te.getWorld(), te.getPos());
        if (why != null) throw new LuaException(why);
        try {
            return LiveFeed.watch(channel(te), "plethora", (WorldServer) te.getWorld(), te.getPos(), null, seconds, everyTicks);
        } catch (IllegalStateException e) {
            throw new LuaException(e.getMessage());
        }
    }
}
