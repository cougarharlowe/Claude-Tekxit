package tekxit.turtlelens.place;

import tekxit.turtlelens.TurtleLens;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.machine.LensFakePlayer;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Places any block of the pack from a turtle slot, the way a player would (so the block's own placement rules,
 * Forge's place events and protection mods all apply), and turns it to the facing a plan asks for.
 *
 * Plain turtle.place() already places most blocks, but a machine then faces wherever the turtle happens to look.
 * Here the stand-in player is put where the block's front should point, and if the block still faces the wrong way
 * it is turned with Block.rotateBlock (what wrenches use), checking after every turn.
 *
 * Everything here runs on the server thread.
 */
public final class Placer {

    /** Methods machines commonly use to report the way they face (IC2, CoFH, many others). */
    private static final String[] TILE_FACING_METHODS = {
        "getFacing", "getFacingEnum", "getFacingDirection", "getDirection", "getFront", "getOrientation", "getRotation" };

    private Placer() {
    }

    /** A refusal in plain words; becomes "nil, reason" in Lua. */
    public static final class Refused extends RuntimeException {
        public Refused(String why) {
            super(why, null, false, false);
        }
    }

    /** What a plan asks for: which way, upper half, which neighbour to stick it on, which face to click, sneak. */
    public static final class Options {
        @Nullable public EnumFacing facing;
        @Nullable public EnumFacing against;
        @Nullable public EnumFacing face;
        public boolean top;
        public boolean sneak;
    }

    public static Options options(@Nullable Map<?, ?> t) {
        Options o = new Options();
        if (t == null) return o;
        o.facing = facingArg(t.get("facing"), "facing");
        o.against = facingArg(t.get("against"), "against");
        o.face = facingArg(t.get("face"), "face");
        o.top = Boolean.TRUE.equals(t.get("top"));
        o.sneak = Boolean.TRUE.equals(t.get("sneak"));
        return o;
    }

    @Nullable
    private static EnumFacing facingArg(@Nullable Object v, String what) {
        if (v == null) return null;
        EnumFacing f = EnumFacing.byName(String.valueOf(v).toLowerCase());
        if (f == null) throw new Refused(what + " must be north, south, east, west, up or down, not " + v);
        return f;
    }

    /**
     * @param from   where the turtle is
     * @param dir    the side the block goes on (the turtle's front, up or down)
     * @param look   which way the turtle faces (used when no facing is asked for)
     * @param inv    the turtle's inventory
     * @param slot   0-based slot holding the item
     */
    public static Map<String, Object> place(WorldServer world, BlockPos from, EnumFacing dir, EnumFacing look,
                                            IItemHandlerModifiable inv, int slot, Options o) {
        if (!LensConfig.allowPlacing) throw new Refused("Placing through the lens is turned off in turtlelens.cfg");
        if (slot < 0 || slot >= inv.getSlots()) throw new Refused("Slot must be 1 to " + inv.getSlots());
        ItemStack stack = inv.getStackInSlot(slot);
        if (stack.isEmpty()) throw new Refused("Slot " + (slot + 1) + " is empty");
        Item item = stack.getItem();
        if (item instanceof ItemBucket || (!(item instanceof ItemBlock)
            && stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null))) {
            throw new Refused("Buckets and fluid containers: use turtle.place() instead");
        }
        String itemName = String.valueOf(item.getRegistryName());
        if (listed(itemName, LensConfig.placeDenylist)) throw new Refused(itemName + " is on the lens place deny list");

        BlockPos target = from.offset(dir);
        if (!world.isBlockLoaded(target)) throw new Refused("That spot is not loaded");
        IBlockState before = world.getBlockState(target);
        boolean free = before.getBlock().isReplaceable(world, target);

        BlockPos clickPos;
        EnumFacing face;
        if (o.against != null) {
            if (!free) throw new Refused("Something is in the way: " + name(before));
            clickPos = target.offset(o.against);
            face = o.against.getOpposite();
        } else if (o.face != null) {
            clickPos = target; // e.g. a part onto a cable already there, or a log's axis
            face = o.face;
        } else {
            if (!free) throw new Refused("Something is in the way: " + name(before));
            clickPos = target;
            face = dir.getOpposite();
        }
        if (o.top && face == EnumFacing.UP) face = EnumFacing.DOWN;
        float hx = 0.5F + 0.5F * face.getXOffset();
        float hy = o.top ? 0.9F : 0.5F + 0.5F * face.getYOffset();
        float hz = 0.5F + 0.5F * face.getZOffset();

        LensFakePlayer player = LensFakePlayer.get(world);
        player.reset();
        aim(player, from, target, dir, look, o.facing);
        player.setSneaking(o.sneak);
        player.inventory.currentItem = 0;
        player.setHeldItem(EnumHand.MAIN_HAND, stack.copy());
        int countBefore = stack.getCount();
        EnumActionResult result = EnumActionResult.PASS;
        String refused = null;
        try {
            PlayerInteractEvent.RightClickBlock ev = ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, clickPos, face,
                new Vec3d(clickPos.getX() + hx, clickPos.getY() + hy, clickPos.getZ() + hz));
            if (ev.isCanceled() || ev.getUseItem() == Event.Result.DENY) {
                refused = "Placing there is not allowed (a protection or the block refused it)";
            } else {
                ItemStack held = player.getHeldItemMainhand();
                result = held.getItem().onItemUseFirst(player, world, clickPos, face, hx, hy, hz, EnumHand.MAIN_HAND);
                if (result == EnumActionResult.PASS) {
                    result = held.onItemUse(player, world, clickPos, EnumHand.MAIN_HAND, face, hx, hy, hz);
                }
            }
        } catch (RuntimeException crash) {
            // the block's own placement code failed. If the block is in the world now, one item was used,
            // even when the code crashed before taking it from the hand: never hand back the full stack.
            if (world.getBlockState(target) != before) {
                ItemStack held = player.getHeldItemMainhand();
                if (!held.isEmpty() && held.getCount() == countBefore && held.isItemEqual(stack)) held.shrink(1);
            }
            refused = "The block's own code failed while placing: " + crash;
            TurtleLens.LOGGER.warn("lensPlace: {} failed at {}: {}", name(before), target, crash.toString());
        } finally {
            player.setSneaking(false);
            giveBack(world, from, inv, slot, player);
            player.reset();
        }
        if (refused != null) throw new Refused(refused);

        IBlockState after = world.getBlockState(target);
        int used = countBefore - inv.getStackInSlot(slot).getCount();
        boolean changed = after != before;
        if (!changed && used <= 0) {
            throw new Refused(result == EnumActionResult.FAIL
                ? "The block refused to go there (needs support, a different spot, or a real player)"
                : "Nothing was placed; try against = the side it should stick to");
        }

        Map<String, Object> out = describe(world, target);
        out.put("used", used);
        out.put("item", itemName);
        if (o.facing != null) {
            out.put("wanted", o.facing.getName());
            Map<String, Object> how = new LinkedHashMap<>();
            int turns = turnTo(world, target, o.facing, how);
            out.put("rotated", Math.max(0, turns));
            EnumFacing now = facingOf(world, target, how);
            out.put("facing", now == null ? null : now.getName());
            out.put("facingKnown", now != null);
            out.put("facingFrom", how.get("from"));
            out.put("facingOk", now == o.facing);
        }
        return out;
    }

    /** Turn a block that is already in the world. */
    public static Map<String, Object> rotate(WorldServer world, BlockPos target, EnumFacing want) {
        if (!LensConfig.allowPlacing) throw new Refused("Placing and turning through the lens is turned off in turtlelens.cfg");
        if (!world.isBlockLoaded(target)) throw new Refused("That block is not loaded");
        IBlockState state = world.getBlockState(target);
        if (state.getBlock().isAir(state, world, target)) throw new Refused("There is no block there");
        String n = String.valueOf(state.getBlock().getRegistryName());
        if (listed(n, LensConfig.placeDenylist) || listed(n, new String[] { "computercraft:*" })) {
            throw new Refused(n + " is not turned by the lens");
        }
        Map<String, Object> how = new LinkedHashMap<>();
        int turns = turnTo(world, target, want, how);
        if (turns == -1) throw new Refused("This block does not say which way it faces");
        Map<String, Object> out = describe(world, target);
        EnumFacing now = facingOf(world, target, how);
        out.put("wanted", want.getName());
        out.put("rotated", Math.max(0, turns));
        out.put("facing", now == null ? null : now.getName());
        out.put("facingFrom", how.get("from"));
        out.put("facingOk", now == want);
        return out;
    }

    /** Which way a block faces, from its state (any EnumFacing property) or from its machine. */
    public static Map<String, Object> facing(WorldServer world, BlockPos target) {
        if (!world.isBlockLoaded(target)) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("name", "unloaded");
            out.put("facing", null);
            return out;
        }
        Map<String, Object> how = new LinkedHashMap<>();
        Map<String, Object> out = describe(world, target);
        EnumFacing f = facingOf(world, target, how);
        out.put("facing", f == null ? null : f.getName());
        out.put("facingFrom", how.get("from"));
        return out;
    }

    /**
     * Put the stand-in player so the block's front ends up facing {@code want}. Most machines face the player who
     * places them, so the player stands on that side looking back at the block. Up and down use the vertical rule
     * of pistons and dispensers (EnumFacing.getDirectionFromEntityLiving).
     */
    private static void aim(EntityPlayer p, BlockPos from, BlockPos target, EnumFacing dir, EnumFacing look, @Nullable EnumFacing want) {
        double x = target.getX() + 0.5, z = target.getZ() + 0.5;
        if (want == null) {
            float yaw = (dir.getAxis() == EnumFacing.Axis.Y ? look : dir).getHorizontalAngle();
            float pitch = dir == EnumFacing.DOWN ? 90F : dir == EnumFacing.UP ? -90F : 0F;
            p.setLocationAndAngles(from.getX() + 0.5, from.getY() + 0.5 - p.getEyeHeight(), from.getZ() + 0.5, yaw, pitch);
        } else if (want == EnumFacing.UP) {
            p.setLocationAndAngles(x, target.getY() + 3, z, look.getHorizontalAngle(), 90F);
        } else if (want == EnumFacing.DOWN) {
            p.setLocationAndAngles(x, target.getY() - 2, z, look.getHorizontalAngle(), -90F);
        } else {
            BlockPos stand = target.offset(want);
            p.setLocationAndAngles(stand.getX() + 0.5, target.getY(), stand.getZ() + 0.5, want.getOpposite().getHorizontalAngle(), 0F);
        }
        p.prevRotationYaw = p.rotationYaw;
        p.rotationYawHead = p.rotationYaw;
        p.prevRotationPitch = p.rotationPitch;
    }

    /** Whatever is left in the hand goes back to the slot; anything else the player picked up goes to the turtle. */
    private static void giveBack(World world, BlockPos at, IItemHandlerModifiable inv, int slot, LensFakePlayer player) {
        ItemStack held = player.getHeldItemMainhand();
        inv.setStackInSlot(slot, held.isEmpty() ? ItemStack.EMPTY : held.copy());
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        List<ItemStack> extra = new ArrayList<>(player.drops);
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack s = player.inventory.getStackInSlot(i);
            if (!s.isEmpty()) extra.add(s.copy());
        }
        player.inventory.clear();
        player.drops.clear();
        for (ItemStack s : extra) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inv, s, false);
            if (!rest.isEmpty()) InventoryHelper.spawnItemStack(world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, rest);
        }
    }

    /** -1: the block has no facing the lens can read; otherwise how many turns it took (or tried). */
    private static int turnTo(World world, BlockPos pos, EnumFacing want, Map<String, Object> how) {
        EnumFacing now = facingOf(world, pos, how);
        if (now == null) return -1;
        if (now == want) return 0;
        Block block = world.getBlockState(pos).getBlock();
        EnumFacing[] axes = want.getAxis() == EnumFacing.Axis.Y
            ? new EnumFacing[] { EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.UP }
            : new EnumFacing[] { EnumFacing.UP, EnumFacing.EAST, EnumFacing.SOUTH };
        int turns = 0;
        for (EnumFacing axis : axes) {
            for (int i = 0; i < 4 && turns < LensConfig.maxTurns; i++) {
                boolean turned;
                try {
                    turned = block.rotateBlock(world, pos, axis);
                } catch (RuntimeException e) {
                    turned = false;
                }
                if (!turned) break;
                turns++;
                now = facingOf(world, pos, how);
                if (now == want) return turns;
            }
        }
        return turns;
    }

    @Nullable
    @SuppressWarnings({ "unchecked", "rawtypes" })
    static EnumFacing facingOf(World world, BlockPos pos, Map<String, Object> how) {
        IBlockState st = world.getBlockState(pos);
        try {
            st = st.getActualState(world, pos);
        } catch (RuntimeException ignored) {
        }
        IProperty best = null;
        for (IProperty<?> p : st.getPropertyKeys()) {
            if (p.getValueClass() != EnumFacing.class) continue;
            if (best == null || p.getName().contains("facing")) best = p;
        }
        if (best != null) {
            how.put("from", "state:" + best.getName());
            return (EnumFacing) st.getValue(best);
        }
        TileEntity te = world.getTileEntity(pos);
        if (te != null) {
            for (String m : TILE_FACING_METHODS) {
                try {
                    Method method = te.getClass().getMethod(m);
                    EnumFacing f = toFacing(method.invoke(te));
                    if (f != null) {
                        how.put("from", "machine:" + m);
                        return f;
                    }
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                }
            }
        }
        return null;
    }

    @Nullable
    private static EnumFacing toFacing(@Nullable Object v) {
        if (v instanceof EnumFacing) return (EnumFacing) v;
        if (v instanceof Number) {
            int i = ((Number) v).intValue();
            return i >= 0 && i < 6 ? EnumFacing.byIndex(i) : null;
        }
        return null;
    }

    private static Map<String, Object> describe(World world, BlockPos pos) {
        IBlockState st = world.getBlockState(pos);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", String.valueOf(st.getBlock().getRegistryName()));
        out.put("meta", st.getBlock().getMetaFromState(st));
        out.put("x", pos.getX());
        out.put("y", pos.getY());
        out.put("z", pos.getZ());
        return out;
    }

    private static String name(IBlockState st) {
        ResourceLocation id = st.getBlock().getRegistryName();
        return id == null ? "?" : id.toString();
    }

    static boolean listed(String name, String[] list) {
        for (String deny : list) {
            if (deny.isEmpty()) continue;
            if (deny.endsWith(":*") ? name.startsWith(deny.substring(0, deny.length() - 1)) : name.equals(deny)) return true;
        }
        return false;
    }
}
