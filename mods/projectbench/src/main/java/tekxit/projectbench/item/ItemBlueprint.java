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
import tekxit.projectbench.survey.SurveySummary;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A printed blueprint. Right-click a block to place its ghost there (the box's low corner goes on
 * the face you click); right-click again to move it. Sneak + right-click: turn a quarter clockwise.
 * Right-click the air (or Numpad -): Schematica-style control screen (move, layers, hide, flip,
 * rotate, materials).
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
    private static final String LAYER_MODE = "LayerMode";
    private static final String HIDDEN = "Hidden";

    public static final int LAYERS_ALL = 0;
    public static final int LAYERS_SINGLE = 1;
    public static final int LAYERS_BELOW = 2;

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

    /** Layer shown, counted from the bottom of the blueprint. */
    public static int getLayer(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? 0 : Math.max(0, tag.getInteger(LAYER));
    }

    /** Schematica's layer modes: all, one layer, or everything up to the layer. */
    public static int getLayerMode(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? LAYERS_ALL : tag.getInteger(LAYER_MODE);
    }

    public static boolean shouldShowLayer(ItemStack stack, int y) {
        switch (getLayerMode(stack)) {
            case LAYERS_SINGLE:
                return y == getLayer(stack);
            case LAYERS_BELOW:
                return y <= getLayer(stack);
            default:
                return true;
        }
    }

    public static boolean isHidden(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.getBoolean(HIDDEN);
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
        rotate(stack, player, 1);
    }

    /** Quarter turn around the vertical axis: 1 clockwise seen from above, -1 the other way. */
    public static void rotate(ItemStack stack, EntityPlayer player, int dir) {
        if (!isPlaced(stack)) {
            player.sendStatusMessage(new TextComponentString("Place the blueprint first: right-click a block"), true);
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        int rot = (tag.getInteger(ROT) + (dir < 0 ? 3 : 1)) & 3;
        tag.setInteger(ROT, rot);
        player.sendStatusMessage(new TextComponentString("Blueprint turned to " + rot * 90 + " degrees"), true);
    }

    /** Flip east-west (zAxis false) or north-south (zAxis true). North-south is a mirror plus a half turn. */
    public static void flip(ItemStack stack, EntityPlayer player, boolean zAxis) {
        if (!isPlaced(stack)) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        tag.setBoolean(MIRROR, !tag.getBoolean(MIRROR));
        // The saved mirror runs before rotation. After a quarter turn its world axis swaps.
        if (zAxis != ((tag.getInteger(ROT) & 1) != 0)) {
            tag.setInteger(ROT, (tag.getInteger(ROT) + 2) & 3);
        }
        player.sendStatusMessage(new TextComponentString(zAxis ? "Blueprint flipped north-south" : "Blueprint flipped east-west"), true);
    }

    /**
     * Schematica's rotate around a horizontal axis and flip up-down: these change the blocks, not
     * just where they go, so the blueprint gets a turned copy of its survey (NAME_t1, NAME_t2...).
     */
    public static void transformSurvey(ItemStack stack, EntityPlayer player, boolean rotate, EnumFacing axis) {
        String name = getSurveyName(stack);
        if (name == null || !isPlaced(stack)) {
            return;
        }
        tekxit.projectbench.survey.Survey s = tekxit.projectbench.survey.SurveyStore.load(name);
        if (s == null) {
            player.sendStatusMessage(new TextComponentString("Survey " + name + " could not be read"), true);
            return;
        }
        tekxit.projectbench.survey.Survey t = rotate ? tekxit.projectbench.survey.SurveyTransform.rotate(s, getPlacement(stack).surveyRotationAxis(axis))
                : tekxit.projectbench.survey.SurveyTransform.flip(s, axis);
        String base = name.replaceFirst("_t[0-9]+$", "");
        if (base.length() > 42) {
            base = base.substring(0, 42);
        }
        String newName = null;
        for (int i = 1; i < 1000; i++) {
            String n = base + "_t" + i;
            if (!tekxit.projectbench.survey.SurveyStore.exists(n)) {
                newName = n;
                break;
            }
        }
        if (newName == null) {
            return;
        }
        t.name = newName;
        t.author = player.getName();
        try {
            tekxit.projectbench.survey.SurveyStore.save(t);
        } catch (java.io.IOException e) {
            player.sendStatusMessage(new TextComponentString("Could not save the turned copy: " + e.getMessage()), true);
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        setSurvey(tag, SurveySummary.of(t));
        if (tag.getInteger(LAYER) >= t.sizeY) {
            tag.setInteger(LAYER, t.sizeY - 1);
        }
        player.sendStatusMessage(new TextComponentString((rotate ? "Turned around " : "Flipped across ") + axis.getName() + ": now " + newName), true);
    }

    /** Printing and turning a blueprint must update the same dimensions and layer bounds. */
    public static void setSurvey(NBTTagCompound tag, SurveySummary summary) {
        tag.setString(SURVEY, summary.name);
        tag.setString("Author", summary.author);
        tag.setInteger("SizeX", summary.sizeX);
        tag.setInteger("SizeY", summary.sizeY);
        tag.setInteger("SizeZ", summary.sizeZ);
        tag.setInteger("Blocks", summary.blocks);
        tag.setInteger("Machines", summary.machines);
    }

    public static void toggleMirror(ItemStack stack, EntityPlayer player) {
        flip(stack, player, false);
    }

    public static void setAnchor(ItemStack stack, EntityPlayer player, BlockPos anchor) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || anchor.getY() < -64 || anchor.getY() > 320) {
            return;
        }
        tag.setBoolean(PLACED, true);
        tag.setLong(ANCHOR, anchor.toLong());
        tag.setInteger(DIM, player.world.provider.getDimension());
    }

    public static void toggleHidden(ItemStack stack, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        boolean hidden = !tag.getBoolean(HIDDEN);
        tag.setBoolean(HIDDEN, hidden);
        player.sendStatusMessage(new TextComponentString(hidden ? "Blueprint hidden" : "Blueprint shown"), true);
    }

    public static void setLayerMode(ItemStack stack, int mode, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        tag.setInteger(LAYER_MODE, mode);
        String[] names = {"Showing all layers", "Showing one layer", "Showing all layers below"};
        player.sendStatusMessage(new TextComponentString(names[Math.max(0, Math.min(2, mode))]), true);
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
        if (getLayerMode(stack) == LAYERS_ALL) {
            tag.setInteger(LAYER_MODE, LAYERS_SINGLE);
        }
        setLayer(stack, getLayer(stack) + delta, player);
    }

    public static void setLayer(ItemStack stack, int layer, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        int sizeY = Math.max(1, tag.getInteger("SizeY"));
        layer = Math.max(0, Math.min(sizeY - 1, layer));
        tag.setInteger(LAYER, layer);
        player.sendStatusMessage(new TextComponentString("Layer " + layer + " of " + (sizeY - 1)), true);
    }

    public static void remove(ItemStack stack, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        tag.setBoolean(PLACED, false);
        tag.removeTag(HIDDEN);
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
            tooltip.add(TextFormatting.DARK_GRAY + "Right-click a block: place. Sneak: rotate.");
            tooltip.add(TextFormatting.DARK_GRAY + "Right-click the air (or Numpad -): control screen.");
        }
    }
}
