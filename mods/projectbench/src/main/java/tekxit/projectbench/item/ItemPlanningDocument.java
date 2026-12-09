package tekxit.projectbench.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.sim.Plan;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Planning Document: a top-down plan of machines and pipes, like the refinery map page. Right-click
 * to open the map and edit it; put it in a Simulation Station to watch the flow run.
 */
public class ItemPlanningDocument extends Item {

    public static final String PLAN = "Plan";

    public ItemPlanningDocument() {
        setMaxStackSize(1);
    }

    public static Plan getPlan(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return Plan.read(tag == null || !tag.hasKey(PLAN) ? null : tag.getCompoundTag(PLAN));
    }

    public static void setPlan(ItemStack stack, NBTTagCompound plan) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setTag(PLAN, plan);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) {
            ProjectBench.proxy.openPlanEditor(hand);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        String title = tag == null ? "" : tag.getCompoundTag(PLAN).getString("Title");
        return title.isEmpty() ? super.getItemStackDisplayName(stack) : super.getItemStackDisplayName(stack) + ": " + title;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Plan p = getPlan(stack);
        tooltip.add(TextFormatting.GRAY + "" + p.nodes.size() + " machines, " + p.links.size() + " pipes");
        tooltip.add(TextFormatting.DARK_GRAY + "Right-click to edit. Put it in a Simulation Station to run it.");
    }
}
