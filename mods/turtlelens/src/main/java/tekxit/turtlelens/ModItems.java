package tekxit.turtlelens;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;
import tekxit.turtlelens.link.BlockLensLink;
import tekxit.turtlelens.link.TileLensLink;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The Lens item (craft it onto a turtle like a modem) and the Lens Link block (a computer's hand on a machine).
 * Recipes are in assets/turtlelens/recipes/.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ModItems {

    public static final Item LENS = new Item()
        .setRegistryName(Tags.MOD_ID, "lens")
        .setTranslationKey(Tags.MOD_ID + ".lens")
        .setCreativeTab(CreativeTabs.REDSTONE);

    public static final Block LINK = new BlockLensLink();
    public static final Item LINK_ITEM = new ItemBlock(LINK).setRegistryName(Tags.MOD_ID, "lens_link");

    private ModItems() {
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(LINK);
        GameRegistry.registerTileEntity(TileLensLink.class, new ResourceLocation(Tags.MOD_ID, "lens_link"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(LENS);
        event.getRegistry().register(LINK_ITEM);
    }
}
