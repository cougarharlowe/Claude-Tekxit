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
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.survey.Placement;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A printed blueprint. Right-click a block to place its ghost there (the box's low corner goes on
 * the face you click); right-click again to move it. Sneak + right-click: turn a quarter clockwise.
 * Right-click the air: blueprint screen with the material list and the other controls.
 * The ghost shows while the blueprint is anywhere in your inventory.
 */
public class ItemBlueprint extends Item {

    public static final String SURVEY = "Survey";
    private static final String PLACED = "Placed";
    private static final String ANCHOR = "Anchor";
    private static final String DIM = "Dim";
    private static final String ROT = "Rot";
    private static final String MIRROR = "Mirror";
    private static final String LAYER = "Layer";

    public ItemBlueprint() {
        setMaxStackSize(1);
    }

    @Nullable
    public static String getSurveyName(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey(SURVEY) ? tag.getString(SURVEY) : null;
    }

    public static boolean isPlaced(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.getBoolean(PLACED) && tag.hasKey(SURVEY);
    }

    public static int getDimension(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? 0 : tag.getInteger(DIM);
    }

    /** Layer shown, counted from the bottom of the blueprint, or -1 for all layers. */
    public static int getLayer(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null || !tag.hasKey(LAYER) ? -1 : tag.getInteger(LAYER);
    }

    @Nullable
    public static Placement getPlacement(ItemStack stack) {
        if (!isPlaced(stack)) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound();
        return new Placement(BlockPos.fromLong(tag.getLong(ANCHOR)), tag.getInteger(ROT), tag.getBoolean(MIRROR),
                tag.getInteger("SizeX"), tag.getInteger("SizeY"), tag.getInteger("SizeZ"));
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                           float hitX, float hitY, float hitZ, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (getSurveyName(stack) == null) {
            return EnumActionResult.PASS;
        }
        if (player.isSneaking()) {
            if (!world.isRemote) {
                rotate(stack, player);
            }
            return EnumActionResult.SUCCESS;
        }
        if (!world.isRemote) {
            NBTTagCompound tag = stack.getTagCompound();
            BlockPos anchor = pos.offset(side);
            tag.setBoolean(PLACED, true);
            tag.setLong(ANCHOR, anchor.toLong());
            tag.setInteger(DIM, world.provider.getDimension());
            if (!tag.hasKey(ROT)) {
                tag.setInteger(ROT, 0);
            }
            player.sendStatusMessage(new TextComponentString("Blueprint placed at " + anchor.getX() + ", " + anchor.getY() + ", " + anchor.getZ()
                    + TextFormatting.GRAY + "  (sneak + right-click turns it, right-click the air for the list)"), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (getSurveyName(stack) == null) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (player.isSneaking()) {
            if (!world.isRemote) {
                rotate(stack, player);
            }
        } else if (world.isRemote && hand == EnumHand.MAIN_HAND) {
            ProjectBench.proxy.openBlueprintScreen();
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    public static void rotate(ItemStack stack, EntityPlayer player) {
        if (!isPlaced(stack)) {
            player.sendStatusMessage(new TextComponentString("Place the blueprint first: right-click a block"), true);
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        int rot = (tag.getInteger(ROT) + 1) & 3;
        tag.setInteger(ROT, rot);
        player.sendStatusMessage(new TextComponentString("Blueprint turned to " + rot * 90 + " degrees"), true);
    }

    public static void toggleMirror(ItemStack stack, EntityPlayer player) {
        if (!isPlaced(stack)) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        boolean m = !tag.getBoolean(MIRROR);
        tag.setBoolean(MIRROR, m);
        player.sendStatusMessage(new TextComponentString(m ? "Blueprint mirrored" : "Blueprint not mirrored"), true);
    }

    public static void nudge(ItemStack stack, EnumFacing dir) {
        if (!isPlaced(stack)) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        BlockPos anchor = BlockPos.fromLong(tag.getLong(ANCHOR)).offset(dir);
        if (anchor.getY() < -64 || anchor.getY() > 320) {
            return;
        }
        tag.setLong(ANCHOR, anchor.toLong());
    }

    public static void changeLayer(ItemStack stack, int delta, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        int sizeY = Math.max(1, tag.getInteger("SizeY"));
        int layer = getLayer(stack);
        if (layer < 0) {
            layer = delta > 0 ? 0 : sizeY - 1;
        } else {
            layer = Math.max(0, Math.min(sizeY - 1, layer + delta));
        }
        setLayer(stack, layer, player);
    }

    public static void setLayer(ItemStack stack, int layer, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        tag.setInteger(LAYER, layer);
        player.sendStatusMessage(new TextComponentString(layer < 0 ? "Showing all layers"
                : "Showing layer " + (layer + 1) + " of " + tag.getInteger("SizeY")), true);
    }

    public static void remove(ItemStack stack, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        tag.setBoolean(PLACED, false);
        player.sendStatusMessage(new TextComponentString("Blueprint picked up"), true);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String name = getSurveyName(stack);
        tooltip.add(TextFormatting.GRAY + (name == null ? "Empty: print one at a Project Bench" : "Plan: " + name));
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("SizeX")) {
            tooltip.add(TextFormatting.GRAY.toString() + tag.getInteger("SizeX") + " x " + tag.getInteger("SizeY") + " x " + tag.getInteger("SizeZ")
                    + ", " + tag.getInteger("Blocks") + " blocks");
        }
        Placement p = getPlacement(stack);
        if (p != null) {
            tooltip.add(TextFormatting.AQUA + "Placed at " + p.anchor.getX() + ", " + p.anchor.getY() + ", " + p.anchor.getZ()
                    + ", turned " + p.rotation * 90 + (p.mirror ? ", mirrored" : ""));
        }
        if (name != null) {
            tooltip.add(TextFormatting.DARK_GRAY + "Right-click a block: place. Sneak: turn. Air: list.");
            tooltip.add(TextFormatting.DARK_GRAY + "Arrow keys and Page Up/Down move it.");
        }
    }
}
