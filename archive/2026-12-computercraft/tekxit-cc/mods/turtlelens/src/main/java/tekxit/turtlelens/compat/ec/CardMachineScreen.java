package tekxit.turtlelens.compat.ec;

import com.zuxelus.energycontrol.api.CardState;
import com.zuxelus.energycontrol.api.ICardReader;
import com.zuxelus.energycontrol.api.IItemCard;
import com.zuxelus.energycontrol.api.PanelSetting;
import com.zuxelus.energycontrol.api.PanelString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.turtlelens.machine.MachineView;
import tekxit.turtlelens.machine.ScreenText;

import java.util.List;

/** Shows one machine's screen on an info panel. Range works like other remote cards (range upgrades help). */
public class CardMachineScreen implements IItemCard {

    public static final int ID = 70;

    @Override
    public int getDamage() {
        return ID;
    }

    @Override
    public String getName() {
        return "turtlelens:lens_card_screen";
    }

    @Override
    public String getUnlocalizedName() {
        return "item.turtlelens.lens_card_screen";
    }

    @Override
    public CardState update(World world, ICardReader reader, int range, BlockPos panel) {
        BlockPos target = reader.getTarget();
        if (target == null || !world.isBlockLoaded(target) || world.getTileEntity(target) == null) return CardState.NO_TARGET;
        CardLines.store(reader, ScreenText.lines(MachineView.viewCached(world, target, "info panel")));
        return CardState.OK;
    }

    @Override
    public List<PanelString> getStringData(int settings, ICardReader reader, boolean isServer, boolean showLabels) {
        return CardLines.show(reader, settings);
    }

    @Override
    public List<PanelSetting> getSettingsList() {
        return CardLines.settings(ID);
    }

    @Override
    public boolean isRemoteCard() {
        return true;
    }

    @Override
    public int getKitFromCard() {
        return KitMachineScreen.ID;
    }

    @Override
    public Object[] getRecipe() {
        return null;
    }
}
