package tekxit.turtlelens.link;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.LuaScreens;
import tekxit.turtlelens.machine.Patterns;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.getTable;
import static dan200.computercraft.api.lua.ArgumentHelper.optString;

/**
 * Peripheral "lens_link". Every method takes the machine's side first ("north", "up"...); nil picks the
 * first machine touching the link. Slots are the screen's slot numbers (see view().screen.slots);
 * buffer slots are 1 to 9.
 *
 *   view([side])                          what the machine shows
 *   sides()                               the machines touching the link
 *   move(side, from, to[, count])         slot to slot inside the machine's screen
 *   put(side, bufferSlot, slot[, count])  from the link's buffer into the machine
 *   take(side, slot[, bufferSlot[, count]])  from the machine into the buffer
 *   button(side, id)                      a standard screen button
 *   watch(side[, seconds[, everyTicks]])  keep the live feed updated for a while
 *   unwatch()                             stop
 *   buffer()                              what the link holds
 *   pattern(side, spec)                   make an AE2 pattern with one blank pattern from the buffer
 *   patternInfo(bufferSlot)               what an encoded pattern in the buffer does
 */
public class LinkPeripheral implements IPeripheral {

    private static final String[] METHODS = { "view", "sides", "move", "put", "take", "button", "watch", "unwatch", "buffer", "pattern", "patternInfo" };

    private final TileLensLink link;

    public LinkPeripheral(TileLensLink link) {
        this.link = link;
    }

    @Nonnull
    @Override
    public String getType() {
        return "lens_link";
    }

    @Nonnull
    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    private World world() {
        return link.getWorld();
    }

    private BlockPos at() {
        return link.getPos();
    }

    private String channel() {
        return "link-" + at().getX() + "-" + at().getY() + "-" + at().getZ();
    }

    private static String by(IComputerAccess c) {
        return "computer " + c.getID() + " via Lens Link";
    }

    /** The machine side to use. Must run on the server thread when side is nil (it looks at the neighbours). */
    private EnumFacing side(Object[] args) throws LuaException {
        String s = optString(args, 0, null);
        if (s == null || s.isEmpty()) {
            EnumFacing f = firstMachine();
            if (f == null) throw new LuaException("No machine touches this Lens Link");
            return f;
        }
        EnumFacing f = EnumFacing.byName(s.toLowerCase());
        if (f == null) throw new LuaException("Side must be north, south, east, west, up or down, not " + s);
        return f;
    }

    @Nullable
    private EnumFacing firstMachine() {
        for (EnumFacing f : EnumFacing.values()) {
            BlockPos p = at().offset(f);
            if (!world().isBlockLoaded(p)) continue;
            TileEntity te = world().getTileEntity(p);
            if (te == null || te instanceof TileLensLink) continue;
            ResourceLocation id = world().getBlockState(p).getBlock().getRegistryName();
            if (id != null && id.getNamespace().equals("computercraft")) continue;
            return f;
        }
        return null;
    }

    @Override
    public Object[] callMethod(@Nonnull IComputerAccess computer, @Nonnull ILuaContext context, int method, @Nonnull Object[] args)
        throws LuaException, InterruptedException {
        switch (METHODS[method]) {
            case "view": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.view(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer), () -> link.buffer,
                    LuaScreens.full(args, 1));
            }
            case "sides":
                return context.executeMainThreadTask(() -> {
                    Map<Object, Object> out = new LinkedHashMap<>();
                    for (EnumFacing f : EnumFacing.values()) {
                        BlockPos p = at().offset(f);
                        if (!world().isBlockLoaded(p) || world().isAirBlock(p)) continue;
                        Map<Object, Object> m = new LinkedHashMap<>();
                        m.put("block", String.valueOf(world().getBlockState(p).getBlock().getRegistryName()));
                        m.put("name", world().getBlockState(p).getBlock().getLocalizedName());
                        m.put("machine", world().getTileEntity(p) != null);
                        out.put(f.getName(), m);
                    }
                    return new Object[] { out };
                });
            case "move": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.act(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer),
                    LuaScreens.withFull(LuaScreens.move(args, 1), args, 4), () -> link.buffer);
            }
            case "put": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.act(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer),
                    LuaScreens.withFull(LuaScreens.put(args, 1), args, 4), () -> link.buffer);
            }
            case "take": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.act(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer),
                    LuaScreens.withFull(LuaScreens.take(args, 1), args, 4), () -> link.buffer);
            }
            case "button": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.act(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer),
                    LuaScreens.withFull(LuaScreens.button(args, 1), args, 2), () -> link.buffer);
            }
            case "watch": {
                EnumFacing side = sideOnMain(context, args);
                return LuaScreens.watch(context, world(), at().offset(side), side.getOpposite(), channel(), by(computer), args, 1);
            }
            case "unwatch":
                return new Object[] { LiveFeed.unwatch(channel()) };
            case "buffer":
                return context.executeMainThreadTask(() -> {
                    Map<Object, Object> out = new LinkedHashMap<>();
                    for (int i = 0; i < link.buffer.getSlots(); i++) {
                        ItemStack st = link.buffer.getStackInSlot(i);
                        if (st.isEmpty()) continue;
                        Map<Object, Object> m = new LinkedHashMap<>();
                        m.put("item", String.valueOf(st.getItem().getRegistryName()));
                        m.put("meta", st.getMetadata());
                        m.put("count", st.getCount());
                        m.put("label", st.getDisplayName());
                        out.put(i + 1, m);
                    }
                    return new Object[] { out };
                });
            case "pattern": {
                EnumFacing side = sideOnMain(context, args);
                return Patterns.encode(context, world(), at().offset(side), side.getOpposite(), by(computer), getTable(args, 1), () -> link.buffer);
            }
            case "patternInfo":
                return Patterns.info(context, world(), getInt(args, 0), () -> link.buffer);
            default:
                throw new LuaException("Unknown method");
        }
    }

    /** Main-thread results travel back as Lua values, so the side comes back by name. */
    private EnumFacing sideOnMain(ILuaContext context, Object[] args) throws LuaException, InterruptedException {
        // a side given by name needs no look at the world: one server tick per call instead of two
        if (args.length > 0 && args[0] instanceof String) {
            EnumFacing named = EnumFacing.byName(((String) args[0]).toLowerCase());
            if (named == null) throw new LuaException("Side must be north, south, east, west, up or down, not " + args[0]);
            return named;
        }
        Object[] r = context.executeMainThreadTask(() -> new Object[] { side(args).getName() });
        EnumFacing f = r.length > 0 && r[0] instanceof String ? EnumFacing.byName((String) r[0]) : null;
        if (f == null) throw new LuaException("No machine touches this Lens Link");
        return f;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof LinkPeripheral && ((LinkPeripheral) other).link == link;
    }
}
