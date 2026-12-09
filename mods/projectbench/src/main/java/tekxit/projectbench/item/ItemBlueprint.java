package tekxit.projectbench.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A printed blueprint: names a saved survey. Stage 2 adds placing it as ghost blocks.
 */
public class ItemBlueprint extends Item {

    public static final String SURVEY = "Survey";

    public ItemBlueprint() {
        setMaxStackSize(1);
    }

    @Nullable
    public static String getSurveyName(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey(SURVEY) ? tag.getString(SURVEY) : null;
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
    }
}
