package tekxit.turtlelens.machine;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.ILockableContainer;
import net.minecraft.world.IInteractionObject;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The invisible "hand" that opens a machine's screen for a computer. Instead of sending the screen to a game
 * client, it keeps the server half of the screen (the Container) so the lens can read and work it.
 * Items it would drop are caught and handed back, never thrown into the world by accident.
 */
public final class LensFakePlayer extends FakePlayer {

    static final GameProfile PROFILE = new GameProfile(UUID.fromString("6c656e73-7475-4000-8000-7475726c6c65"), "[TurtleLens]");
    private static final Map<World, LensFakePlayer> PLAYERS = new WeakHashMap<>();

    Container captured;
    String capturedMod;
    int capturedId = -1;
    String capturedTitle;
    public final List<ItemStack> drops = new ArrayList<>();

    private LensFakePlayer(WorldServer world) {
        super(world, PROFILE);
        new LensNetHandler(world.getMinecraftServer(), this); // sets this.connection
    }

    public static LensFakePlayer get(WorldServer world) {
        LensFakePlayer p = PLAYERS.get(world);
        if (p == null) {
            p = new LensFakePlayer(world);
            PLAYERS.put(world, p);
        }
        return p;
    }

    /** The screen the last click opened, or null. */
    @Nullable
    public Container captured() {
        return captured;
    }

    static void forget() {
        PLAYERS.clear();
    }

    /** A dimension unloaded: let its stand-in (which holds that world) go. */
    public static void forget(World world) {
        PLAYERS.remove(world);
    }

    public void reset() {
        captured = null;
        capturedMod = null;
        capturedId = -1;
        capturedTitle = null;
        drops.clear();
        inventory.clear();
        openContainer = inventoryContainer;
    }

    /** Mod screens: build the server half of the screen and keep it. */
    @Override
    public void openGui(Object mod, int modGuiId, World world, int x, int y, int z) {
        ModContainer mc = FMLCommonHandler.instance().findContainerFor(mod);
        if (mc == null) return;
        Container c = NetworkRegistry.INSTANCE.getRemoteGuiContainer(mc, this, modGuiId, world, x, y, z);
        if (c != null) {
            captured = c;
            capturedMod = mc.getModId();
            capturedId = modGuiId;
        }
    }

    /** Vanilla screens such as the furnace, brewing stand, hopper and dispenser. */
    @Override
    public void displayGui(IInteractionObject owner) {
        captured = owner.createContainer(inventory, this);
        capturedMod = "minecraft";
        capturedTitle = owner.getDisplayName().getUnformattedText();
    }

    /** Chests and anything else that opens like a chest. */
    @Override
    public void displayGUIChest(IInventory inv) {
        if (inv instanceof ILockableContainer && ((ILockableContainer) inv).isLocked()) return;
        captured = inv instanceof IInteractionObject
            ? ((IInteractionObject) inv).createContainer(inventory, this)
            : new ContainerChest(inventory, inv, this);
        capturedMod = "minecraft";
        capturedTitle = inv.getDisplayName().getUnformattedText();
    }

    @Nullable
    @Override
    public EntityItem dropItem(ItemStack stack, boolean dropAround, boolean traceItem) {
        if (!stack.isEmpty()) drops.add(stack.copy());
        return null;
    }
}
