// Ported from Schematica's SchematicPrinter (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik);
// see LICENSE-SCHEMATICA-MIT. Changed to print every Project Bench ghost in reach (blueprints and plans
// shown in the world) instead of one loaded schematic.
package tekxit.projectbench.client.printer;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.client.CPacketEntityAction;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.Tags;
import tekxit.projectbench.client.ClientSurveyCache;
import tekxit.projectbench.client.ActivePlans;
import tekxit.projectbench.client.GhostRenderer;
import tekxit.projectbench.client.MaterialList;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.util.BlockStateHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The printer: while it's on, it places the blocks of every ghost around you from your inventory,
 * the way Schematica's printer does (facing rules from PlacementRegistry, sign text and command
 * block commands copied over, optional creative-mode breaking of blocks in the way).
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class Printer {

    private static final Minecraft MC = Minecraft.getMinecraft();

    /** The server allows it (sent at login); true in single player. */
    public static boolean allowedByServer = true;
    private static boolean printing;
    private static int ticks;
    private static final Map<BlockPos, Integer> TIMEOUT = new HashMap<>();
    private static final Map<BlockPos, Integer> SYNC_BLACKLIST = new HashMap<>();
    private static ArrayDeque<Integer> swapSlotsQueue;
    private static boolean[] swapSlotsFrom;

    private Printer() {
    }

    public static boolean isPrinting() {
        return printing;
    }

    public static boolean toggle() {
        printing = !printing && allowedByServer;
        refresh();
        if (MC.player != null) {
            MC.player.sendStatusMessage(new TextComponentTranslation(printing ? "projectbench.message.printer.on"
                    : allowedByServer ? "projectbench.message.printer.off" : "projectbench.message.printer.disabled"), true);
        }
        return printing;
    }

    public static void setPrinting(boolean on) {
        printing = on && allowedByServer;
        refresh();
    }

    public static void refresh() {
        TIMEOUT.clear();
        SYNC_BLACKLIST.clear();
    }

    private static ArrayDeque<Integer> swapSlots() {
        if (swapSlotsQueue == null || swapSlotsFrom != PBConfig.swapSlots) {
            swapSlotsQueue = new ArrayDeque<>();
            for (int i = 0; i < PBConfig.swapSlots.length && i < 9; i++) {
                if (PBConfig.swapSlots[i]) {
                    swapSlotsQueue.offer(i);
                }
            }
            swapSlotsFrom = PBConfig.swapSlots;
        }
        return swapSlotsQueue;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !printing) {
            return;
        }
        if (MC.world == null || MC.player == null || MC.playerController == null) {
            printing = false;
            return;
        }
        if (MC.currentScreen != null || ticks-- > 0) {
            return;
        }
        ticks = PBConfig.placeDelay;
        try {
            print(MC.world, MC.player);
        } catch (RuntimeException e) {
            ProjectBench.LOGGER.error("Printer stopped", e);
            printing = false;
        }
    }

    private static final class Target {
        final Survey survey;
        final Placement placement;
        final GhostRenderer.Ghost ghost;

        Target(Survey survey, Placement placement, GhostRenderer.Ghost ghost) {
            this.survey = survey;
            this.placement = placement;
            this.ghost = ghost;
        }
    }

    // Distinguish a disputed target from open terrain, where vanilla placement is fine.
    private static final Target CONFLICT = new Target(null, null, null);

    private static void print(WorldClient world, EntityPlayerSP player) {
        double px = player.posX;
        double py = player.posY + player.getEyeHeight();
        double pz = player.posZ;
        int range = PBConfig.placeDistance;
        List<Target> targets = new ArrayList<>();
        for (GhostRenderer.Ghost g : GhostRenderer.all()) {
            Survey s = ClientSurveyCache.get(g.getSurvey());
            Placement p = g.getPlacement();
            // A second plan that is still downloading could claim this same spot.
            if (s == null || p.sizeX != s.sizeX || p.sizeY != s.sizeY || p.sizeZ != s.sizeZ) return;
            if (p.worldBox().grow(range + 1).contains(new Vec3d(px, py, pz))) {
                targets.add(new Target(s, p, g));
            }
        }
        if (targets.isEmpty()) {
            return;
        }

        final int slot = player.inventory.currentItem;
        final boolean isSneaking = player.isSneaking();
        syncSneaking(player, true);

        final double reach = MC.playerController.getBlockReachDistance() - 0.1;
        final double reachSq = reach * reach;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int bx = (int) Math.floor(px);
        int by = (int) Math.floor(py);
        int bz = (int) Math.floor(pz);
        try {
            // Same order as Schematica: x, then z, then y (bottom up).
            for (int y = by - range; y <= by + range; y++) {
                for (int z = bz - range; z <= bz + range; z++) {
                    for (int x = bx - range; x <= bx + range; x++) {
                        double dx = x + 0.5 - px;
                        double dy = y + 0.5 - py;
                        double dz = z + 0.5 - pz;
                        if (dx * dx + dy * dy + dz * dz > reachSq) {
                            continue;
                        }
                        at.setPos(x, y, z);
                        Target t = select(targets, at);
                        if (t != null && t != CONFLICT && placeBlock(world, player, t, t.placement.fromWorld(at), at.toImmutable())) return;
                    }
                }
            }
        } finally {
            player.inventory.currentItem = slot;
            syncSneaking(player, isSneaking);
        }
    }

    /**
     * What a ghost wants at this spot: null when no ghost covers it (or the plan leaves it alone),
     * else the wanted state. Treat a conflict as protected air for Easy Place.
     */
    @javax.annotation.Nullable
    public static IBlockState ghostWants(BlockPos pos) {
        Target t = targetAt(pos);
        if (t == CONFLICT) return Blocks.AIR.getDefaultState();
        if (t == null) {
            return null;
        }
        int[] local = t.placement.fromWorld(pos);
        IBlockState raw = t.survey.getState(local[0], local[1], local[2]);
        return Survey.isIgnored(raw) ? null : t.placement.transform(raw);
    }

    @javax.annotation.Nullable
    private static Target targetAt(BlockPos pos) {
        List<Target> matches = new ArrayList<>();
        for (GhostRenderer.Ghost g : GhostRenderer.all()) {
            Survey s = ClientSurveyCache.get(g.getSurvey());
            Placement p = g.getPlacement();
            if (s == null || p.sizeX != s.sizeX || p.sizeY != s.sizeY || p.sizeZ != s.sizeZ) return null;
            if (p.contains(pos)) matches.add(new Target(s, p, g));
        }
        return select(matches, pos);
    }

    @javax.annotation.Nullable
    private static Target select(List<Target> candidates, BlockPos pos) {
        Target first = null;
        int firstIndex = -1;
        for (Target t : candidates) {
            int[] local = t.placement.fromWorld(pos);
            if (local == null || !t.ghost.showLayer(local[1])) continue;
            int i = t.survey.blocks[t.survey.index(local[0], local[1], local[2])];
            if (Survey.isIgnored(t.survey.palette.get(i))) continue;
            if (first == null) {
                first = t;
                firstIndex = i;
            } else if (!BuildIntent.agree(first.survey, firstIndex, first.placement, t.survey, i, t.placement)
                    || !java.util.Objects.equals(atTile(first, pos), atTile(t, pos))) {
                ActivePlans.conflict();
                return CONFLICT;
            }
        }
        return first;
    }

    private static NBTTagCompound atTile(Target t, BlockPos pos) {
        int[] xyz = t.placement.fromWorld(pos);
        return t.survey.tileAt(xyz[0], xyz[1], xyz[2]);
    }

    /**
     * Easy place: put the ghost's block at this one spot from the inventory, turned the right way.
     * Returns true if a block was placed (or its settings copied).
     */
    public static boolean placeAt(BlockPos pos) {
        WorldClient world = MC.world;
        EntityPlayerSP player = MC.player;
        if (world == null || player == null || MC.playerController == null) {
            return false;
        }
        Target t = targetAt(pos);
        if (t == null || t == CONFLICT) {
            return false;
        }
        int[] local = t.placement.fromWorld(pos);
        TIMEOUT.remove(pos);
        IBlockState before = world.getBlockState(pos);
        final int slot = player.inventory.currentItem;
        final boolean isSneaking = player.isSneaking();
        syncSneaking(player, true);
        try {
            placeBlock(world, player, t, local, pos);
        } finally {
            player.inventory.currentItem = slot;
            syncSneaking(player, isSneaking);
        }
        return world.getBlockState(pos) != before;
    }

    /** True when the printer is done for this tick. */
    private static boolean placeBlock(WorldClient world, EntityPlayerSP player, Target t, int[] local, BlockPos realPos) {
        Integer wait = TIMEOUT.get(realPos);
        if (wait != null && wait > 0) {
            TIMEOUT.put(realPos, wait - 1);
            return false;
        }

        final IBlockState raw = t.survey.getState(local[0], local[1], local[2]);
        if (Survey.isIgnored(raw)) {
            return false;
        }
        final IBlockState blockState = t.placement.transform(raw);
        final IBlockState realBlockState = world.getBlockState(realPos);
        final Block realBlock = realBlockState.getBlock();

        if (BlockStateHelper.areBlockStatesEqual(blockState, realBlockState)) {
            final NBTSync handler = SyncRegistry.INSTANCE.getHandler(realBlock);
            NBTTagCompound want = t.survey.tileAt(local[0], local[1], local[2]);
            if (handler != null && want != null) {
                TIMEOUT.put(realPos, PBConfig.timeout);

                Integer tries = SYNC_BLACKLIST.get(realPos);
                if (tries == null) {
                    tries = 0;
                } else if (tries >= 10) {
                    return false;
                }

                final boolean success = handler.execute(player, want, world, realPos);
                if (success) {
                    SYNC_BLACKLIST.put(realPos, tries + 1);
                }
                return success;
            }
            return false;
        }

        boolean realIsAir = world.isAirBlock(realPos) || PBConfig.isExtraAirBlock(realBlock);
        if (PBConfig.destroyBlocks && !realIsAir && MC.playerController.isInCreativeMode()) {
            MC.playerController.clickBlock(realPos, EnumFacing.DOWN);
            TIMEOUT.put(realPos, PBConfig.timeout);
            return !PBConfig.destroyInstantly;
        }

        if (blockState.getBlock() == Blocks.AIR) {
            return false;
        }

        if (!realBlock.isReplaceable(world, realPos)) {
            return false;
        }

        final ItemStack itemStack = t.survey.itemAt(local[0], local[1], local[2]);
        if (itemStack.isEmpty()) {
            return false;
        }

        if (placeBlock(world, player, realPos, blockState, itemStack)) {
            TIMEOUT.put(realPos, PBConfig.timeout);
            return !PBConfig.placeInstantly;
        }
        return false;
    }

    private static boolean isSolid(final World world, final BlockPos pos, final EnumFacing side) {
        final BlockPos offset = pos.offset(side);
        final IBlockState blockState = world.getBlockState(offset);
        final Block block = blockState.getBlock();
        if (block.isAir(blockState, world, offset)) {
            return false;
        }
        if (block instanceof BlockFluidBase) {
            return false;
        }
        return !block.isReplaceable(world, offset);
    }

    private static List<EnumFacing> getSolidSides(final World world, final BlockPos pos) {
        if (!PBConfig.placeAdjacent) {
            return Arrays.asList(EnumFacing.VALUES);
        }
        final List<EnumFacing> list = new ArrayList<>();
        for (final EnumFacing side : EnumFacing.VALUES) {
            if (isSolid(world, pos, side)) {
                list.add(side);
            }
        }
        return list;
    }

    private static boolean placeBlock(final WorldClient world, final EntityPlayerSP player, final BlockPos pos, final IBlockState blockState, final ItemStack itemStack) {
        if (itemStack.getItem() instanceof ItemBucket) {
            return false;
        }

        final PlacementData data = PlacementRegistry.INSTANCE.getPlacementData(blockState, itemStack);
        if (data != null && !data.isValidPlayerFacing(blockState, player, pos, world)) {
            return false;
        }

        final List<EnumFacing> solidSides = getSolidSides(world, pos);
        if (solidSides.isEmpty()) {
            return false;
        }

        final EnumFacing direction;
        final float offsetX;
        final float offsetY;
        final float offsetZ;
        final int extraClicks;

        if (data != null) {
            final List<EnumFacing> validDirections = data.getValidBlockFacings(solidSides, blockState);
            if (validDirections.isEmpty()) {
                return false;
            }
            direction = validDirections.get(0);
            offsetX = data.getOffsetX(blockState);
            offsetY = data.getOffsetY(blockState);
            offsetZ = data.getOffsetZ(blockState);
            extraClicks = data.getExtraClicks(blockState);
        } else {
            direction = solidSides.get(0);
            offsetX = 0.5f;
            offsetY = 0.5f;
            offsetZ = 0.5f;
            extraClicks = 0;
        }

        if (!swapToItem(player.inventory, itemStack, true)) {
            return false;
        }

        return placeBlock(world, player, pos, direction, offsetX, offsetY, offsetZ, extraClicks);
    }

    private static boolean placeBlock(final WorldClient world, final EntityPlayerSP player, final BlockPos pos, final EnumFacing direction,
                                      final float offsetX, final float offsetY, final float offsetZ, final int extraClicks) {
        final EnumHand hand = EnumHand.MAIN_HAND;
        final ItemStack itemStack = player.getHeldItem(hand);

        if (!MC.playerController.isInCreativeMode() && !itemStack.isEmpty() && itemStack.getCount() <= extraClicks) {
            return false;
        }

        final BlockPos offset = pos.offset(direction);
        final EnumFacing side = direction.getOpposite();
        final Vec3d hitVec = new Vec3d(offset.getX() + offsetX, offset.getY() + offsetY, offset.getZ() + offsetZ);

        boolean success = click(world, player, offset, side, hitVec, hand);
        for (int i = 0; success && i < extraClicks; i++) {
            success = click(world, player, offset, side, hitVec, hand);
        }

        if (itemStack.getCount() == 0 && success) {
            player.inventory.mainInventory.set(player.inventory.currentItem, ItemStack.EMPTY);
        }
        return success;
    }

    private static boolean click(final WorldClient world, final EntityPlayerSP player, final BlockPos pos, final EnumFacing side, final Vec3d hitVec, final EnumHand hand) {
        // Without an adjacent block, click the air block itself from the far side (air is replaceable).
        final BlockPos actualPos = PBConfig.placeAdjacent ? pos : pos.offset(side);
        // The local player's isSneaking() reads movementInput, not the flag set by setSneaking.
        boolean wasSneaking = player.movementInput.sneak;
        try {
            player.movementInput.sneak = true;
            Vec3d hit = PBConfig.placeAdjacent ? hitVec : hitVec.add(side.getXOffset(), side.getYOffset(), side.getZOffset());
            if (MC.playerController.processRightClickBlock(player, world, actualPos, side, hit, hand) != EnumActionResult.SUCCESS) {
                return false;
            }
            player.swingArm(hand);
            return true;
        } finally {
            player.movementInput.sneak = wasSneaking;
        }
    }

    private static void syncSneaking(final EntityPlayerSP player, final boolean isSneaking) {
        player.setSneaking(isSneaking);
        player.connection.sendPacket(new CPacketEntityAction(player, isSneaking ? CPacketEntityAction.Action.START_SNEAKING : CPacketEntityAction.Action.STOP_SNEAKING));
    }

    private static boolean swapToItem(final InventoryPlayer inventory, final ItemStack itemStack, final boolean swapSlots) {
        final int slot = getInventorySlotWithItem(inventory, itemStack);
        ArrayDeque<Integer> queue = swapSlots();

        if (MC.playerController.isInCreativeMode() && (slot < 0 || slot >= 9) && !queue.isEmpty()) {
            inventory.currentItem = getNextSlot(queue);
            inventory.setInventorySlotContents(inventory.currentItem, itemStack.copy());
            MC.playerController.sendSlotPacket(inventory.getStackInSlot(inventory.currentItem), 36 + inventory.currentItem);
            return true;
        }

        if (slot >= 0 && slot < 9) {
            inventory.currentItem = slot;
            return true;
        } else if (swapSlots && slot >= 9 && slot < 36) {
            if (!queue.isEmpty()) {
                swapSlots(slot, getNextSlot(queue));
                return swapToItem(inventory, itemStack, false);
            }
        }
        return false;
    }

    private static int getInventorySlotWithItem(final InventoryPlayer inventory, final ItemStack itemStack) {
        for (int i = 0; i < inventory.mainInventory.size(); i++) {
            if (inventory.mainInventory.get(i).isItemEqual(itemStack)) {
                return i;
            }
        }
        return -1;
    }

    private static int getNextSlot(ArrayDeque<Integer> queue) {
        final int slot = queue.poll() % 9;
        queue.offer(slot);
        return slot;
    }

    private static boolean swapSlots(final int from, final int to) {
        return MC.playerController.windowClick(MC.player.inventoryContainer.windowId, from, to, ClickType.SWAP, MC.player) == ItemStack.EMPTY;
    }
}
