package homebrewfixes.mixin.bcpipes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** F10 helper. Reaches the package-private members of BuildCraft 8.0.0's private PipeFlowFluids.Section class. */
@Mixin(targets = "buildcraft.transport.pipe.flow.PipeFlowFluids$Section", remap = false)
public interface PipeFlowFluidsSectionAccessor {
    @Invoker(value = "getMaxDrained", remap = false) int homebrewfixes$getMaxDrained();
    @Invoker(value = "fill", remap = false) int homebrewfixes$fill(int amount, boolean doFill);
    @Invoker(value = "drainInternal", remap = false) int homebrewfixes$drainInternal(int amount, boolean doDrain);
    @Accessor(value = "amount", remap = false) int homebrewfixes$getAmount();
    @Accessor(value = "ticksInDirection", remap = false) int homebrewfixes$getTicksInDirection();
    @Accessor(value = "ticksInDirection", remap = false) void homebrewfixes$setTicksInDirection(int ticks);
}
