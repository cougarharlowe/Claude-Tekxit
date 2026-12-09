package tekxit.projectbench.client;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import tekxit.projectbench.ModContent;
import tekxit.projectbench.Tags;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        model(Item.getItemFromBlock(ModContent.PROJECT_BENCH));
        model(Item.getItemFromBlock(ModContent.PROJECTION_BENCH));
        model(ModContent.SURVEYOR);
        model(ModContent.BLANK_BLUEPRINT);
        model(ModContent.BLUEPRINT);
    }

    private static void model(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
