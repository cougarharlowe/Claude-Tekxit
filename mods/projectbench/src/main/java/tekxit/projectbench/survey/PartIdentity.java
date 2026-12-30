package tekxit.projectbench.survey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import tekxit.projectbench.plan.PlanControl;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/** Installed items only. Never capture inventories, upgrades or network state as building materials. */
public final class PartIdentity {
    private static final String PIPE = "buildcrafttransport:pipe_holder";
    private static final String BUS = "appliedenergistics2:cable_bus";
    private static final String BUNDLE = "enderio:block_conduit_bundle";

    private PartIdentity() {}

    public static boolean supports(IBlockState state) {
        String id = String.valueOf(state.getBlock().getRegistryName());
        return PIPE.equals(id) || BUS.equals(id) || BUNDLE.equals(id);
    }

    /** A sorted multiset. An unreadable or partially loaded host must never look like an empty one. */
    @Nullable
    public static String read(World world, BlockPos pos, IBlockState state) {
        String id = String.valueOf(state.getBlock().getRegistryName());
        try {
            if (PIPE.equals(id)) {
                RayTraceResult hit = new RayTraceResult(new Vec3d(pos).add(0.5, 0.5, 0.5), EnumFacing.UP, pos);
                return PlanControl.itemKey(state.getBlock().getPickBlock(state, hit, world, pos, null));
            }
            if (!BUS.equals(id) && !BUNDLE.equals(id)) return null;
            TileEntity tile = world.getTileEntity(pos);
            if (tile == null) return null;
            List<String> parts = new ArrayList<>();
            // Resolve optional interfaces only when that mod's block is actually encountered.
            if (BUS.equals(id)) {
                Class<?> slot = Class.forName("appeng.api.util.AEPartLocation");
                Class<?> mode = Class.forName("appeng.api.parts.PartItemStack");
                Method getPart = tile.getClass().getMethod("getPart", slot);
                Method stack = Class.forName("appeng.api.parts.IPart").getMethod("getItemStack", mode);
                Object pick = mode.getField("PICK").get(null);
                for (Object side : slot.getEnumConstants()) {
                    Object part = getPart.invoke(tile, side);
                    if (part != null) parts.add(PlanControl.itemKey((ItemStack) stack.invoke(part, pick)));
                }
            } else {
                Method create = Class.forName("crazypants.enderio.base.conduit.IConduit").getMethod("createItem");
                Iterable<?> conduits = (Iterable<?>) tile.getClass().getMethod("getConduits").invoke(tile);
                for (Object conduit : conduits) parts.add(PlanControl.itemKey((ItemStack) create.invoke(conduit)));
            }
            if (parts.isEmpty() || parts.contains(null)) return null;
            Collections.sort(parts);
            return String.join(",", parts);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            return null;
        }
    }

    /** Keep the player's picked part as the primary item when available. */
    @Nullable
    public static String primary(@Nullable String picked, @Nullable String parts) {
        if (parts == null) return picked;
        List<String> all = Arrays.asList(parts.split(","));
        return all.contains(picked) ? picked : all.get(0);
    }

    public static BuildCheck compare(@Nullable String parts, @Nullable String legacy, @Nullable String actual) {
        if (actual == null) return BuildCheck.UNKNOWN;
        if (parts != null) return parts.equals(actual) ? BuildCheck.DONE : BuildCheck.REPLACE;
        if (legacy == null) return BuildCheck.UNKNOWN;
        String key = legacy.contains("@") ? legacy : legacy + "@0";
        return Arrays.asList(actual.split(",")).contains(key) ? BuildCheck.DONE : BuildCheck.REPLACE;
    }

    @Nullable
    public static String missingPart(String parts, String actual) {
        List<String> left = new ArrayList<>(Arrays.asList(actual.split(",")));
        for (String key : parts.split(",")) if (!left.remove(key)) return key;
        return null;
    }

    /** Remove exactly one matching component at a time, including repeated identical side parts. */
    public static void count(String parts, @Nullable String actual, BuildCheck check, BiConsumer<String, BuildCheck> add) {
        List<String> left = actual == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(actual.split(",")));
        for (String part : parts.split(",")) {
            add.accept(part, check == BuildCheck.UNKNOWN ? check : left.remove(part) ? BuildCheck.DONE : BuildCheck.PLACE);
        }
    }

    public static void materials(Survey survey, int idx, World world, BlockPos pos, boolean placed, boolean loaded,
                                 BiConsumer<String, BuildCheck> add) {
        String parts = survey.paletteParts.get(idx);
        IBlockState state = survey.palette.get(idx);
        String actual = null;
        BuildCheck check = BuildCheck.PLACE;
        if (placed && !loaded) check = BuildCheck.UNKNOWN;
        else if (placed && world.getBlockState(pos).getBlock() == state.getBlock()) {
            actual = read(world, pos, state);
            check = compare(parts, null, actual);
        }
        count(parts, actual, check, add);
    }
}
