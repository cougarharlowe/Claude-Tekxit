package tekxit.turtlelens.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;
import tekxit.turtlelens.CommonProxy;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.ModItems;
import tekxit.turtlelens.Tags;
import tekxit.turtlelens.network.PacketPhotoRequest;

public class ClientProxy extends CommonProxy {

    static final KeyBinding TOGGLE_PHOTOS = new KeyBinding("key.turtlelens.photos", Keyboard.KEY_NONE, "key.categories.turtlelens");

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new ClientPhotoService());
    }

    @Override
    public void init() {
        ClientRegistry.registerKeyBinding(TOGGLE_PHOTOS);
    }

    @SubscribeEvent
    public void onModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(ModItems.LENS, 0, new ModelResourceLocation(ModItems.LENS.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(ModItems.LINK_ITEM, 0, new ModelResourceLocation(ModItems.LINK_ITEM.getRegistryName(), "inventory"));
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (!TOGGLE_PHOTOS.isPressed()) return;
        LensConfig.allowPhotos = !LensConfig.allowPhotos;
        ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            mc.player.sendStatusMessage(new TextComponentString("Turtle Lens photos: " + (LensConfig.allowPhotos
                ? "ON (turtles may borrow your view for a moment)" : "OFF")), true);
        }
    }

    @Override
    public void handlePhotoRequest(PacketPhotoRequest message) {
        Minecraft.getMinecraft().addScheduledTask(() -> ClientPhotoService.request(message));
    }
}
