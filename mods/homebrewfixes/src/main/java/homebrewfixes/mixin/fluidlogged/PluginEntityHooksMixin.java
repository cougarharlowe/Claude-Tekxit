package homebrewfixes.mixin.fluidlogged;

import git.jbredwards.fluidlogged_api.api.util.FluidState;
import git.jbredwards.fluidlogged_api.mod.FluidloggedAPI;
import git.jbredwards.fluidlogged_api.mod.asm.plugins.vanilla.entity.PluginEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.util.ReportedException;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockPos$PooledMutableBlockPos;
import net.minecraft.util.math.BlockPos$MutableBlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * F8. Fluidlogged API 3.3.3 replaces vanilla Entity.doBlockCollisions for every moving entity with
 * PluginEntity$Hooks.doBlockCollisions. After checking world.isAreaLoaded(min, max) it builds a NEW ChunkCache over the
 * entity's box on every call, only to do two lookups per position: getBlockState and FluidState.get. That allocation
 * was ~3% of the server thread at the player's base. Inside an area that isAreaLoaded just confirmed, both lookups
 * return exactly the same through the World: World.getBlockState and ChunkCache.getBlockState both read the same
 * loaded chunk (air outside y 0..255 in both), and FluidState.get(World|ChunkCache) both go through the default
 * IChunkProvider.getFluidState -> getChunk -> chunk capability. The collision callbacks (isAABBInsideLiquid,
 * onEntityCollision) already receive entity.world in the original. This is the original method, line for line,
 * with entity.world in place of the per-call ChunkCache.
 */
@Mixin(targets = "git.jbredwards.fluidlogged_api.mod.asm.plugins.vanilla.entity.PluginEntity$Hooks", remap = false)
public abstract class PluginEntityHooksMixin {

    /**
     * @author homebrewfixes
     * @reason same lookups against the world instead of a fresh ChunkCache per entity per call
     */
    @Overwrite(remap = false)
    public static void doBlockCollisions(Entity entity, double offset) {
        AxisAlignedBB bb = entity.func_174813_aQ();
        BlockPos$PooledMutableBlockPos min = BlockPos$PooledMutableBlockPos.func_185345_c(bb.field_72340_a + offset, bb.field_72338_b + offset, bb.field_72339_c + offset);
        bb = entity.func_174813_aQ();
        BlockPos$PooledMutableBlockPos max = BlockPos$PooledMutableBlockPos.func_185345_c(bb.field_72336_d - offset, bb.field_72337_e - offset, bb.field_72334_f - offset);
        World world = entity.field_70170_p;
        if (world.func_175707_a(min, max)) {
            for (BlockPos$MutableBlockPos pos : BlockPos.func_177975_b(min, max)) {
                IBlockState state = world.func_180495_p(pos);
                if (!Boolean.FALSE.equals(state.func_177230_c().isAABBInsideLiquid(entity.field_70170_p, pos, entity.func_174813_aQ()))) {
                    try {
                        state.func_177230_c().func_180634_a(entity.field_70170_p, pos, state, entity);
                        ((PluginEntity.Accessor) entity).onInsideBlock_Public(state);
                    } catch (Throwable t) {
                        CrashReport report = CrashReport.func_85055_a(t, "Colliding entity with block");
                        CrashReportCategory.func_175750_a(report.func_85058_a("Block being collided with"), pos, state);
                        throw new ReportedException(report);
                    }
                }
                IBlockState fluid = FluidState.get(world, pos).getState();
                if (!Boolean.FALSE.equals(fluid.func_177230_c().isAABBInsideLiquid(entity.field_70170_p, pos, entity.func_174813_aQ()))) {
                    try {
                        fluid.func_177230_c().func_180634_a(entity.field_70170_p, pos, fluid, entity);
                        ((PluginEntity.Accessor) entity).onInsideBlock_Public(fluid);
                    } catch (Throwable t) {
                        CrashReport report = CrashReport.func_85055_a(t, "Colliding entity with fluid");
                        CrashReportCategory.func_175750_a(report.func_85058_a("Fluid being collided with"), pos, fluid);
                        throw new ReportedException(report);
                    }
                }
                if (FluidloggedAPI.isImmersiveEngineering) PluginEntity.IEHooks.doBlockCollision(entity, pos);
            }
        }
        min.func_185344_t();
        max.func_185344_t();
    }
}
