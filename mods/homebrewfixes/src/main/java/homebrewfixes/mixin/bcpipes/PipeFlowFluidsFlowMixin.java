package homebrewfixes.mixin.bcpipes;

import buildcraft.api.core.EnumPipePart;
import buildcraft.api.transport.pipe.IPipe;
import buildcraft.api.transport.pipe.PipeApi;
import buildcraft.api.transport.pipe.PipeEventFluid;
import buildcraft.api.transport.pipe.PipeFlow;
import buildcraft.lib.misc.CapUtil;
import buildcraft.transport.pipe.flow.PipeFlowFluids;
import homebrewfixes.HBConfig;
import homebrewfixes.HBState;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;

/**
 * F10. BuildCraft 8.0.0 fluid pipes (PipeFlowFluids). Two problems, both read from the 8.0.0 bytecode:
 *
 * 1. Stalls and back-flow ("direction memory"). Every pipe side has a 60-tick direction lock (IN or OUT). When the lock
 *    runs out the side is NONE, and BuildCraft then treats it as both input and output:
 *    - moveFromPipe pushes a NONE side's fluid out to the neighbour, even when that fluid had just come IN from that
 *      neighbour: the fluid goes back upstream and locks the upstream pipe's side IN, so for the next 3 s the upstream
 *      pipe cannot send downstream at all (the refinery copy of 2026-12-09 had the HX7 branch "locked IN, flowing
 *      backwards");
 *    - moveFromCenter sends centre fluid into a NONE side that was an input, i.e. back towards the source;
 *    - moveToCenter pulls fluid that was waiting to go OUT (the machine was full for 3 s) back into the centre and locks
 *      that side IN, so when the machine has room again the pipe cannot feed it for another 3 s.
 *    These feed each other and leave branches stalled or sloshing. The fix remembers each side's last real direction
 *    for directionMemoryTicks after its lock runs out, and only during that time it stops exactly those three
 *    reversals (by showing BuildCraft a 1-tick lock on that side for the duration of the one method call). Everything
 *    else is BuildCraft's own code: rates, events, locks, and input from machines or other mods.
 *
 * 2. Even split (fairSplit). moveFromCenter gives every output side at most rate / (number of sides) per tick, even
 *    when the other sides are full, and the unused share is lost for that tick. A 3-way stone junction therefore never
 *    feeds one branch more than 6 mB/t. Replaced with a split proportional to each side's room, with the same total
 *    limit (the centre still moves at most transferPerTick), the same SideCheck event, random order and OUT lock.
 *
 * Server side only: all of this runs inside onTick's server branch.
 */
@Mixin(value = PipeFlowFluids.class, remap = false)
public abstract class PipeFlowFluidsFlowMixin extends PipeFlow {

    @Shadow @Final private PipeApi.FluidTransferInfo fluidTransferInfo;
    @Shadow @Final private Map<EnumPipePart, ?> sections;
    @Shadow private FluidStack currentFluid;

    /** last real direction per side (EnumFacing index): +1 OUT, -1 IN, 0 never seen */
    @Unique private int[] homebrewfixes$lastDir;
    /** world time the side was last seen with that direction */
    @Unique private long[] homebrewfixes$lastSeen;
    /** sides this pipe masked for the current method call, and the value used (+1 / -1) */
    @Unique private int[] homebrewfixes$masked;

    @Unique private static int homebrewfixes$memoryTicks = -1;
    @Unique private static int homebrewfixes$fairSplit = -1;
    @Unique private static boolean homebrewfixes$logged;
    /** stats, server thread only: 0 push-backs stopped, 1 sends to source stopped, 2 pull-backs stopped, 3 extra mB through junctions */
    @Unique private static final long[] homebrewfixes$stats = new long[4];
    @Unique private static long homebrewfixes$statsSince = System.currentTimeMillis();

    private PipeFlowFluidsFlowMixin(IPipe pipe) {
        super(pipe);
    }

    @Unique
    private PipeFlowFluidsSectionAccessor homebrewfixes$side(EnumFacing face) {
        return (PipeFlowFluidsSectionAccessor) sections.get(EnumPipePart.fromFacing(face));
    }

    @Unique
    private static int homebrewfixes$memory() {
        if (homebrewfixes$memoryTicks < 0) homebrewfixes$memoryTicks = Math.max(0, HBConfig.getInt("buildcraft.fluidPipeDirectionMemoryTicks"));
        return homebrewfixes$memoryTicks;
    }

    @Unique
    private static boolean homebrewfixes$fair() {
        if (homebrewfixes$fairSplit < 0) homebrewfixes$fairSplit = HBConfig.enabled("buildcraft.fluidPipeFairSplit") ? 1 : 0;
        return homebrewfixes$fairSplit == 1;
    }

    @Unique
    private long homebrewfixes$now() {
        World w = pipe.getHolder().getPipeWorld();
        return w == null ? 0 : w.func_82737_E();                         // getTotalWorldTime()
    }

    // ---- direction memory ------------------------------------------------------------------------------------------

    @Inject(method = "onTick", at = @At("HEAD"), remap = false)
    private void homebrewfixes$remember(CallbackInfo ci) {
        World w = pipe.getHolder().getPipeWorld();
        if (w == null || w.field_72995_K) return;                          // isRemote
        if (homebrewfixes$lastDir == null) {
            homebrewfixes$lastDir = new int[6];
            homebrewfixes$lastSeen = new long[6];
            homebrewfixes$masked = new int[6];
            if (!homebrewfixes$logged) {
                homebrewfixes$logged = true;
                HBState.LOG.info("[F10] BuildCraft fluid pipes: direction memory {} ticks, fair split {}",
                    homebrewfixes$memory(), homebrewfixes$fair());
            }
        }
        long ms = System.currentTimeMillis();
        if (ms - homebrewfixes$statsSince >= 300_000L) {
            long[] s = homebrewfixes$stats;
            if (s[0] + s[1] + s[2] + s[3] > 0) HBState.LOG.info(
                "[F10] last {} min: {} push-backs upstream stopped, {} sends back to the source stopped, {} pull-backs from waiting outputs stopped; junctions moved {} mB more than the even split",
                (ms - homebrewfixes$statsSince) / 60_000L, s[0], s[1], s[2], s[3]);
            Arrays.fill(s, 0);
            homebrewfixes$statsSince = ms;
        }
        long now = w.func_82737_E();
        for (EnumFacing face : EnumFacing.values()) {
            int t = homebrewfixes$side(face).homebrewfixes$getTicksInDirection();
            if (t != 0) {
                homebrewfixes$lastDir[face.ordinal()] = t > 0 ? 1 : -1;
                homebrewfixes$lastSeen[face.ordinal()] = now;
            }
        }
    }

    /**
     * For the length of one move method: give every unlocked (NONE) side whose last real direction was `dir` and that is
     * still inside the memory window a 1-tick lock with that direction. -1 (IN) stops output there, +1 (OUT) stops input.
     */
    @Unique
    private void homebrewfixes$mask(int dir, int stat) {
        if (homebrewfixes$lastDir == null) return;
        int mem = homebrewfixes$memory();
        if (mem <= 0) return;
        long now = homebrewfixes$now();
        for (EnumFacing face : EnumFacing.values()) {
            int i = face.ordinal();
            homebrewfixes$masked[i] = 0;
            if (homebrewfixes$lastDir[i] != dir || now - homebrewfixes$lastSeen[i] > mem) continue;
            PipeFlowFluidsSectionAccessor s = homebrewfixes$side(face);
            if (s.homebrewfixes$getTicksInDirection() != 0) continue;
            if (stat == 1 ? s.homebrewfixes$fill(fluidTransferInfo.transferPerTick, false) > 0 : s.homebrewfixes$getAmount() > 0)
                homebrewfixes$stats[stat]++;
            s.homebrewfixes$setTicksInDirection(dir);
            homebrewfixes$masked[i] = dir;
        }
    }

    /** Undo homebrewfixes$mask, but never touch a side BuildCraft gave a real (60-tick) lock in the meantime. */
    @Unique
    private void homebrewfixes$unmask() {
        if (homebrewfixes$masked == null) return;
        for (EnumFacing face : EnumFacing.values()) {
            int i = face.ordinal();
            int m = homebrewfixes$masked[i];
            if (m == 0) continue;
            homebrewfixes$masked[i] = 0;
            PipeFlowFluidsSectionAccessor s = homebrewfixes$side(face);
            if (s.homebrewfixes$getTicksInDirection() == m) s.homebrewfixes$setTicksInDirection(0);
        }
    }

    @Inject(method = "moveFromPipe", at = @At("HEAD"), remap = false)
    private void homebrewfixes$noPushBack(CallbackInfo ci) {
        homebrewfixes$mask(-1, 0);                                         // don't push fluid back out where it came in
    }

    @Inject(method = "moveFromPipe", at = @At("RETURN"), remap = false)
    private void homebrewfixes$noPushBackEnd(CallbackInfo ci) {
        homebrewfixes$unmask();
    }

    @Inject(method = "moveToCenter", at = @At("HEAD"), remap = false)
    private void homebrewfixes$noReclaim(CallbackInfo ci) {
        homebrewfixes$mask(1, 2);                                            // leave fluid that is waiting to go out
    }

    @Inject(method = "moveToCenter", at = @At("RETURN"), remap = false)
    private void homebrewfixes$noReclaimEnd(CallbackInfo ci) {
        homebrewfixes$unmask();
    }

    // ---- centre -> sides -------------------------------------------------------------------------------------------

    @Inject(method = "moveFromCenter", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$fromCenter(CallbackInfo ci) {
        homebrewfixes$mask(-1, 1);                                         // don't send centre fluid back to the source
        if (!homebrewfixes$fair()) return;                                 // BuildCraft's even split; unmasked at RETURN
        ci.cancel();
        try {
            homebrewfixes$proportionalSplit();
        } finally {
            homebrewfixes$unmask();
        }
    }

    @Inject(method = "moveFromCenter", at = @At("RETURN"), remap = false)
    private void homebrewfixes$fromCenterEnd(CallbackInfo ci) {
        homebrewfixes$unmask();
    }

    @Unique
    private void homebrewfixes$proportionalSplit() {
        PipeFlowFluidsSectionAccessor center = (PipeFlowFluidsSectionAccessor) sections.get(EnumPipePart.CENTER);
        int maxDrained = center.homebrewfixes$getMaxDrained();
        if (maxDrained < 1) return;
        int rate = fluidTransferInfo.transferPerTick;

        // same side filter as BuildCraft: can output (not IN), has room this tick, has a fluid handler on that side
        Set<EnumFacing> faces = EnumSet.noneOf(EnumFacing.class);
        for (EnumFacing face : EnumFacing.values()) {
            PipeFlowFluidsSectionAccessor s = homebrewfixes$side(face);
            if (s.homebrewfixes$getTicksInDirection() < 0) continue;
            if (s.homebrewfixes$fill(rate, false) <= 0) continue;
            if (pipe.getHolder().getCapabilityFromPipe(face, CapUtil.CAP_FLUIDS) == null) continue;
            faces.add(face);
        }
        if (faces.isEmpty()) return;

        PipeEventFluid.SideCheck check = new PipeEventFluid.SideCheck(pipe.getHolder(), (PipeFlowFluids) (Object) this, currentFluid);
        check.disallowAllExcept(faces);
        pipe.getHolder().fireEvent(check);
        List<EnumFacing> order = new ArrayList<>(check.getOrder());
        if (order.isEmpty()) return;
        Collections.shuffle(order);

        int n = order.size();
        int[] room = new int[n];
        int totalRoom = 0;
        for (int i = 0; i < n; i++) {
            room[i] = homebrewfixes$side(order.get(i)).homebrewfixes$fill(rate, false);
            totalRoom += room[i];
        }
        if (totalRoom <= 0) return;
        int toMove = Math.min(maxDrained, totalRoom);

        // what BuildCraft's even split would have moved (same rounding), for the stats line
        float mult = Math.min(rate * faces.size(), maxDrained) / (float) rate / faces.size();
        int even = 0;
        for (int i = 0; i < n; i++) even += Math.min(room[i], Math.max(1, (int) (room[i] * mult)));
        even = Math.min(even, maxDrained);

        int left = toMove;
        // pass 1: proportional shares (rounded down, at least 1 like BuildCraft); pass 2: hand out what rounding left over
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (int i = 0; i < n && left > 0; i++) {
                if (room[i] <= 0) continue;
                int give;
                if (pass == 0) {
                    give = (int) ((long) room[i] * toMove / totalRoom);
                    if (give < 1) give = 1;
                } else {
                    give = room[i];
                }
                give = Math.min(give, Math.min(room[i], left));
                int drained = center.homebrewfixes$drainInternal(give, false);
                if (drained <= 0) return;                                  // centre has nothing more to give this tick
                PipeFlowFluidsSectionAccessor s = homebrewfixes$side(order.get(i));
                int filled = s.homebrewfixes$fill(drained, true);
                if (filled <= 0) { room[i] = 0; continue; }
                center.homebrewfixes$drainInternal(filled, true);
                s.homebrewfixes$setTicksInDirection(60);                  // BuildCraft's COOLDOWN_OUTPUT
                room[i] -= filled;
                left -= filled;
            }
        }
        int extra = (toMove - left) - even;
        if (extra > 0) homebrewfixes$stats[3] += extra;
    }
}
