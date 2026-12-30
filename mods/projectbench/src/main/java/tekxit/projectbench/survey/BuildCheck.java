package tekxit.projectbench.survey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.client.MaterialList;
import tekxit.projectbench.util.BlockStateHelper;

import javax.annotation.Nullable;

/** The same comparison for the server's jobs, client previews and materials. */
public enum BuildCheck {
    UNKNOWN(null), DONE(null), PLACE("place"), REPLACE("replace"), TURN("turn"), DIG("dig");

    public final String job;

    BuildCheck(@Nullable String job) {
        this.job = job;
    }

    /** Call only for a loaded, non-void cell. Some machines expose their facing only on the server. */
    public static BuildCheck at(World world, BlockPos pos, IBlockState want, @Nullable String face) {
        return at(world, pos, want, face, null, -1);
    }

    public static BuildCheck at(World world, BlockPos pos, IBlockState want, @Nullable String face,
                                @Nullable Survey survey, int idx) {
        IBlockState have = world.getBlockState(pos);
        boolean wantAir = want.getBlock() == Blocks.AIR;
        if (have.getBlock().isAir(have, world, pos) || PBConfig.isExtraAirBlock(have.getBlock())) {
            return wantAir ? DONE : PLACE;
        }
        if (wantAir) return DIG;
        if (have.getBlock() != want.getBlock()) return REPLACE;
        if (survey != null && want.getBlock().hasTileEntity(want)) {
            String item = survey.paletteItems.get(idx);
            if (PartIdentity.supports(want)) {
                return PartIdentity.compare(survey.paletteParts.get(idx), item, PartIdentity.read(world, pos, have));
            }
            if (item != null && !"minecraft".equals(want.getBlock().getRegistryName().getNamespace())) {
                String actual = ModCompat.pickItem(world, pos.toImmutable(), have);
                if (actual == null) return UNKNOWN;
                if (!actual.equals(item.contains("@") ? item : item + "@0")) return REPLACE;
            }
        }
        if (!BlockStateHelper.areBlockStatesEqual(have, want)) {
            return MaterialList.sameMaterial(want, have) ? TURN : REPLACE;
        }
        if (face != null) {
            String actual = ModCompat.facingAt(world, pos);
            if (actual == null) return UNKNOWN;
            if (!actual.equals(face)) return TURN;
        }
        return DONE;
    }

    /** WorldClient treats its placeholder EmptyChunk as loaded unless allowEmpty is false. */
    public static boolean canInspect(World world, BlockPos pos) {
        return !world.isOutsideBuildHeight(pos) && world.isBlockLoaded(pos, false);
    }
}
