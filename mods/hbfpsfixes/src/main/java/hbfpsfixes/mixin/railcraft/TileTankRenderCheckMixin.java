package hbfpsfixes.mixin.railcraft;

import mods.railcraft.common.blocks.TileLogic;
import mods.railcraft.common.blocks.logic.StructureLogic;
import mods.railcraft.common.blocks.logic.ValveLogic;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Railcraft 12.1.0-beta-8 iron/steel tanks (and their valves). Every tank block has an infinite render box, so it is
 * never culled, and TileTank.shouldRenderInPass runs a stream pipeline plus a master-block lookup for every block,
 * every pass, every frame. TESRHollowTank then repeats the lookup and draws nothing unless the block is the tank's
 * valid master (the fluid) or a valve.
 *
 * This keeps the same rules but works them out at most once every RECHECK_TICKS per block, and says "don't render"
 * for blocks the renderer would draw nothing for, so they are skipped before the renderer is even called.
 * The only visible difference: a tank that just formed or broke updates its fluid within half a second.
 */
@Mixin(targets = "mods.railcraft.common.blocks.structures.TileTank", remap = false)
public abstract class TileTankRenderCheckMixin {
    @Unique private static final long RECHECK_TICKS = 10;
    @Unique private boolean hbfpsfixes$checked;                             // false until the first check
    @Unique private long hbfpsfixes$checkedAt;
    @Unique private boolean hbfpsfixes$master;
    @Unique private boolean hbfpsfixes$draws;

    @Inject(method = "shouldRenderInPass", at = @At("HEAD"), cancellable = true, remap = false)
    private void hbfpsfixes$cachedRenderCheck(int pass, CallbackInfoReturnable<Boolean> cir) {
        World world = ((TileEntity) (Object) this).func_145831_w();          // getWorld()
        if (world == null) return;
        long now = world.func_82737_E();                                       // getTotalWorldTime()
        if (!hbfpsfixes$checked || now < hbfpsfixes$checkedAt || now - hbfpsfixes$checkedAt >= RECHECK_TICKS) {
            hbfpsfixes$checked = true;
            hbfpsfixes$checkedAt = now;
            boolean master = false, draws = false;
            Optional<StructureLogic> opt = ((TileLogic) (Object) this).getLogic(StructureLogic.class);
            if (opt.isPresent()) {
                StructureLogic s = opt.get();
                master = s.isValidMaster();
                // TESRHollowTank.render: draws only if the structure is valid, and then only the valve parts
                // (ValveLogic present) and/or the fluid (valid master).
                draws = s.isStructureValid() && (master || s.getLogic(ValveLogic.class).isPresent());
            }
            hbfpsfixes$master = master;
            hbfpsfixes$draws = draws;
        }
        if (!hbfpsfixes$draws) {
            cir.setReturnValue(false);
            return;
        }
        // Railcraft's own rule: the master renders in pass 0, every other tank block in pass 1.
        cir.setReturnValue(hbfpsfixes$master ? pass == 0 : pass == 1);
    }
}
