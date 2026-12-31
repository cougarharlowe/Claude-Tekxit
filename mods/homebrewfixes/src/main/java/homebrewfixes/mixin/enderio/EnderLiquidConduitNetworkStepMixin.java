package homebrewfixes.mixin.enderio;

import com.enderio.core.common.fluid.IFluidWrapper;
import crazypants.enderio.conduits.conduit.liquid.EnderLiquidConduitNetwork;
import homebrewfixes.FluidSteps;
import homebrewfixes.HBState;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F16 fluid deposit steps, EnderIO 5.3.72 Ender fluid conduits (read from the 5.3.72 bytecode).
 *
 * Every transfer goes through EnderLiquidConduitNetwork.fillFrom(NetworkTank, FluidStack, boolean): conduit
 * extraction (extractFrom -> tryTransfer: simulate, drain what was accepted, real fill), a block pushing into the
 * conduit (EnderLiquidConduit.fill), "In / Out" faces and self feed. fillFrom walks the targets (round-robin or
 * priority order) and asks each one IFluidWrapper.offer (simulate) or IFluidWrapper.fill (real); a simulate stops at
 * the first target that takes anything, so the real fill goes to that same target.
 *
 * For a fluid in enderio.fluidDepositStepList each target is only given a whole multiple of its step:
 * - offer: the target's answer is rounded down to a multiple of the step (0 when it has less room than one step,
 *   so fillFrom moves on to the next target);
 * - fill: the target is first asked (offer) how much it would take, that is rounded down, and only that amount is
 *   filled. A target with room for less than one step gets nothing and the rest goes to the next target.
 * tryTransfer drains the source by exactly what the simulate returned, and the real fill puts exactly that into the
 * same target, so the source loses exactly what the target gained. Less than one step left in a source stays there.
 * Fluids without a step take the stock calls unchanged.
 *
 * Server side only (conduit networks only run on the server).
 */
@Mixin(value = EnderLiquidConduitNetwork.class, remap = false)
public abstract class EnderLiquidConduitNetworkStepMixin {
    private static final String FILL_FROM =
        "fillFrom(Lcrazypants/enderio/conduits/conduit/liquid/NetworkTank;Lnet/minecraftforge/fluids/FluidStack;Z)I";

    private static boolean hb$announced;

    @Redirect(method = FILL_FROM, require = 0, at = @At(value = "INVOKE",
        target = "Lcom/enderio/core/common/fluid/IFluidWrapper;offer(Lnet/minecraftforge/fluids/FluidStack;)I"))
    private int hb$offerInSteps(IFluidWrapper target, FluidStack stack) {
        int step = FluidSteps.step(stack);
        int room = target.offer(stack);
        if (step == 0) return room;
        hb$announce();
        FluidSteps.steppedOffers++;
        int n = FluidSteps.roundDown(room, step);
        if (n == 0 && room > 0) FluidSteps.refusedBelowStep++;
        return n;
    }

    @Redirect(method = FILL_FROM, require = 0, at = @At(value = "INVOKE",
        target = "Lcom/enderio/core/common/fluid/IFluidWrapper;fill(Lnet/minecraftforge/fluids/FluidStack;)I"))
    private int hb$fillInSteps(IFluidWrapper target, FluidStack stack) {
        int step = FluidSteps.step(stack);
        if (step == 0) return target.fill(stack);
        hb$announce();
        // stack is fillFrom's own throw-away copy (resource.copy()), so it may be changed here
        int want = stack.amount;
        int room = target.offer(stack);
        int n = FluidSteps.roundDown(Math.min(room, want), step);
        if (n == 0) {
            if (room > 0) FluidSteps.refusedBelowStep++;
            return 0;
        }
        stack.amount = n;
        int filled = target.fill(stack);
        FluidSteps.steppedFills++;
        if (filled != n) {
            FluidSteps.shortFills++;
            if (FluidSteps.shortFills <= 5)
                HBState.LOG.warn("[F16] a target offered room for {} mB of {} but took {} mB", n, stack.getFluid().getName(), filled);
        }
        return filled;
    }

    private static void hb$announce() {
        if (hb$announced) return;
        hb$announced = true;
        HBState.LOG.info("[F16] fluid deposit steps active on Ender fluid conduits");
    }
}
