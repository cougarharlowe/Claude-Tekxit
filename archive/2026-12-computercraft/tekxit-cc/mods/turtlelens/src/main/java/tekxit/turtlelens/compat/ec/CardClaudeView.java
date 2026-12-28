package tekxit.turtlelens.compat.ec;

import com.zuxelus.energycontrol.api.CardState;
import com.zuxelus.energycontrol.api.ICardReader;
import com.zuxelus.energycontrol.api.IItemCard;
import com.zuxelus.energycontrol.api.PanelSetting;
import com.zuxelus.energycontrol.api.PanelString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tekxit.turtlelens.live.LiveFeed;
import tekxit.turtlelens.machine.ScreenText;

import java.util.ArrayList;
import java.util.List;

/**
 * "What Claude is looking at": the last machine any computer viewed or worked through the lens.
 * Name the card after a feed channel (turtle-12, link-230-63-315, plethora-...) to follow only that one.
 */
public class CardClaudeView implements IItemCard {

    public static final int ID = 71;

    @Override
    public int getDamage() {
        return ID;
    }

    @Override
    public String getName() {
        return "turtlelens:lens_card_view";
    }

    @Override
    public String getUnlocalizedName() {
        return "item.turtlelens.lens_card_view";
    }

    @Override
    public CardState update(World world, ICardReader reader, int range, BlockPos panel) {
        String title = reader.getTitle();
        LiveFeed.Entry e = title != null && !title.isEmpty() && LiveFeed.get(title.trim()) != null
            ? LiveFeed.get(title.trim()) : LiveFeed.latest();
        List<String> lines = new ArrayList<>();
        if (e == null) {
            lines.add("H|Nothing seen yet.");
            lines.add("H|A computer has to look at a machine first.");
        } else {
            long ago = Math.max(0, (System.currentTimeMillis() - e.time) / 1000);
            lines.add("H|" + e.by + ", " + (ago < 120 ? ago + " s" : ago / 60 + " min") + " ago (" + e.channel + ")");
            lines.addAll(ScreenText.lines(e.data));
        }
        CardLines.store(reader, lines);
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
        return false;
    }

    @Override
    public int getKitFromCard() {
        return -1;
    }

    @Override
    public Object[] getRecipe() {
        return null;
    }
}
