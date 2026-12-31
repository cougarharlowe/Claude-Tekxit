package homebrewfixes.mixin.xu2;

import com.rwtema.extrautils2.blocks.BlockTeleporter;
import com.rwtema.extrautils2.dimensions.TeleporterBase;
import com.rwtema.extrautils2.dimensions.deep_dark.WorldProviderDeepDark;
import homebrewfixes.HBState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F17. Extra Utilities 2 (1.9.9): going back through the Deep Dark portal does not look for the portal on the other
 * side. TeleporterBase.placeInExistingPortal keeps the x/z and drops the player on the highest solid block of that
 * column, so a portal built underground (or under a tree or roof) puts the player on the surface above it.
 * (The trip INTO the Deep Dark already looks for a portal within 8 blocks: TeleporterDeepDark.)
 * Here: when leaving the Deep Dark, look for an XU2 Deep Dark teleporter within 8 blocks of the x/z (XU2's own
 * findTeleporterDest) and put the entity on a free spot right beside it (never on top: walking on it teleports).
 * No teleporter or no free spot: XU2's behaviour is unchanged.
 */
@Mixin(value = TeleporterBase.class, remap = false)
public abstract class TeleporterBaseReturnMixin {

    @Shadow @Final protected WorldServer field_85192_a;
    @Shadow @Final protected int startDim;

    @Shadow
    public abstract BlockPos findTeleporterDest(BlockPos pos, BlockTeleporter.Type type);

    @Unique
    private static final int[][] homebrewfixes$SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};

    @Inject(method = "func_180620_b", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$returnBesidePortal(Entity entity, float yaw, CallbackInfoReturnable<Boolean> cir) {
        try {
            WorldServer from = DimensionManager.getWorld(startDim);
            if (from == null || !(from.field_73011_w instanceof WorldProviderDeepDark)) return;
            if (field_85192_a.field_73011_w instanceof WorldProviderDeepDark) return;
            int x = (int) Math.floor(entity.field_70165_t);
            int z = (int) Math.floor(entity.field_70161_v);
            BlockPos portal = findTeleporterDest(new BlockPos(x, 64, z), BlockTeleporter.Type.DEEP_DARK);
            if (portal == null) {
                HBState.LOG.info("[F17] No Deep Dark portal within 8 blocks of {} {} in dimension {}; XU2 places {} as usual",
                    x, z, field_85192_a.field_73011_w.getDimension(), entity.func_70005_c_());
                return;
            }
            for (int[] s : homebrewfixes$SIDES) {
                BlockPos feet = portal.func_177982_a(s[0], 0, s[1]);
                for (int dy = 0; dy >= -1; dy--) {
                    BlockPos f = feet.func_177982_a(0, dy, 0);
                    if (homebrewfixes$standable(f)) {
                        entity.func_70012_b(f.func_177958_n() + 0.5, f.func_177956_o(), f.func_177952_p() + 0.5,
                            entity.field_70177_z, entity.field_70125_A);
                        entity.field_70159_w = 0; entity.field_70181_x = 0; entity.field_70179_y = 0;
                        HBState.LOG.info("[F17] {} left the Deep Dark: placed beside the portal at {} {} {} (feet {} {} {})",
                            entity.func_70005_c_(), portal.func_177958_n(), portal.func_177956_o(), portal.func_177952_p(),
                            f.func_177958_n(), f.func_177956_o(), f.func_177952_p());
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
            HBState.LOG.info("[F17] Portal at {} has no free spot beside it; XU2 places {} as usual", portal, entity.func_70005_c_());
        } catch (Throwable t) {
            HBState.LOG.warn("[F17] Deep Dark return lookup failed ({}); XU2 places the entity as usual", t.toString());
        }
    }

    @Unique
    private boolean homebrewfixes$standable(BlockPos feet) {
        IBlockState below = field_85192_a.func_180495_p(feet.func_177977_b());
        IBlockState atFeet = field_85192_a.func_180495_p(feet);
        IBlockState atHead = field_85192_a.func_180495_p(feet.func_177984_a());
        return below.func_185904_a().func_76230_c() && !below.func_185904_a().func_76224_d()
            && !atFeet.func_185904_a().func_76230_c() && !atFeet.func_185904_a().func_76224_d()
            && !atHead.func_185904_a().func_76230_c() && !atHead.func_185904_a().func_76224_d();
    }
}
