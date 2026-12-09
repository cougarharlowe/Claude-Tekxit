package tekxit.projectbench.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tekxit.projectbench.PBConfig;
import tekxit.projectbench.ProjectBench;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Right-click a block: red point (corner 1). Sneak + right-click a block: blue point (corner 2).
 * Right-click the air: Schematica-style save screen (edit both points, name, save).
 * Sneak + right-click the air: clear both corners.
 */
public class ItemSurveyor extends Item {

    private static final String C1 = "Corner1";
    private static final String C2 = "Corner2";
    private static final String DIM = "Dim";

    public ItemSurveyor() {
        setMaxStackSize(1);
    }

    @Nullable
    public static BlockPos getCorner(ItemStack stack, int which) {
        NBTTagCompound tag = stack.getTagCompound();
        String key = which == 1 ? C1 : C2;
        return tag != null && tag.hasKey(key) ? BlockPos.fromLong(tag.getLong(key)) : null;
    }

    public static int getDimension(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null ? tag.getInteger(DIM) : 0;
    }

    /** Set both corners at once (the save screen's number fields and "Red point" / "Blue point" buttons). */
    public static void setCorners(ItemStack stack, int dim, BlockPos a, BlockPos b) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(DIM, dim);
        tag.setLong(C1, a.toLong());
        tag.setLong(C2, b.toLong());
    }

    /** Size of the marked box, or null when a corner is missing. */
    @Nullable
    public static int[] getSize(ItemStack stack) {
        BlockPos a = getCorner(stack, 1);
        BlockPos b = getCorner(stack, 2);
        if (a == null || b == null) {
            return null;
        }
        return new int[]{Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1, Math.abs(a.getZ() - b.getZ()) + 1};
    }

    /** Why this box can't be saved, or null when it's fine. */
    @Nullable
    public static String checkSize(int[] size) {
        int side = Math.max(size[0], Math.max(size[1], size[2]));
        long volume = (long) size[0] * size[1] * size[2];
        if (side > PBConfig.maxSurveySide) {
            return "Too big: the longest side is " + side + " blocks, the limit is " + PBConfig.maxSurveySide + ".";
        }
        if (volume > PBConfig.maxSurveyVolume) {
            return "Too big: " + volume + " blocks, the limit is " + PBConfig.maxSurveyVolume + ".";
        }
        return null;
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                           float hitX, float hitY, float hitZ, EnumHand hand) {
        // Runs before the clicked block reacts, so marking a chest or a machine doesn't open it.
        if (!world.isRemote) {
            ItemStack stack = player.getHeldItem(hand);
            NBTTagCompound tag = stack.getTagCompound();
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            int dim = world.provider.getDimension();
            if (tag.hasKey(DIM) && tag.getInteger(DIM) != dim) {
                tag.removeTag(C1);
                tag.removeTag(C2);
            }
            tag.setInteger(DIM, dim);
            int which = player.isSneaking() ? 2 : 1;
            tag.setLong(which == 1 ? C1 : C2, pos.toLong());
            String msg = (which == 1 ? "Red point" : "Blue point") + " set at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            int[] size = getSize(stack);
            if (size != null) {
                msg += "  (box " + size[0] + " x " + size[1] + " x " + size[2] + ")";
                String problem = checkSize(size);
                if (problem != null) {
                    msg += "  " + TextFormatting.RED + problem;
                }
            }
            player.sendStatusMessage(new TextComponentString(msg), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (!world.isRemote && stack.getTagCompound() != null) {
                stack.getTagCompound().removeTag(C1);
                stack.getTagCompound().removeTag(C2);
                player.sendStatusMessage(new TextComponentString("Corners cleared"), true);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (world.isRemote && hand == EnumHand.MAIN_HAND) {
            ProjectBench.proxy.openSaveSurveyScreen(stack);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        BlockPos a = getCorner(stack, 1);
        BlockPos b = getCorner(stack, 2);
        tooltip.add(TextFormatting.RED + "Red point: " + (a == null ? "not set" : a.getX() + ", " + a.getY() + ", " + a.getZ()));
        tooltip.add(TextFormatting.BLUE + "Blue point: " + (b == null ? "not set" : b.getX() + ", " + b.getY() + ", " + b.getZ()));
        int[] size = getSize(stack);
        if (size != null) {
            tooltip.add(TextFormatting.GRAY + "Box: " + size[0] + " x " + size[1] + " x " + size[2]);
        }
        tooltip.add(TextFormatting.DARK_GRAY + "Right-click: red point. Sneak + right-click: blue point.");
        tooltip.add(TextFormatting.DARK_GRAY + "Right-click the air (or Numpad *): save screen. Sneak: clear.");
    }
}
