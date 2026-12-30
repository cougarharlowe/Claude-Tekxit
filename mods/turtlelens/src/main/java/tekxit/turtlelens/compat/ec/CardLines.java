package tekxit.turtlelens.compat.ec;

import com.zuxelus.energycontrol.api.ICardReader;
import com.zuxelus.energycontrol.api.PanelSetting;
import com.zuxelus.energycontrol.api.PanelString;

import java.util.ArrayList;
import java.util.List;

/** Shared by both cards: lines are stored on the card by the server, shown by the panel on both sides. */
final class CardLines {

    static final int SLOTS = 1, BARS = 2, ENERGY = 4, NUMBERS = 8;
    static final int MAX_LINES = 24;

    private CardLines() {
    }

    static void store(ICardReader reader, List<String> lines) {
        reader.setString("lensLines", String.join("\n", lines.subList(0, Math.min(lines.size(), MAX_LINES))));
    }

    static List<PanelString> show(ICardReader reader, int settings) {
        List<PanelString> out = new ArrayList<>();
        String all = reader.getString("lensLines");
        if (all == null || all.isEmpty()) {
            out.add(new PanelString("Waiting for the first look"));
            return out;
        }
        if ((settings & 15) == 0) settings = 15;
        for (String line : all.split("\n")) {
            if (line.length() < 2) continue;
            char k = line.charAt(0);
            String text = line.substring(2);
            boolean show = k == 'H'
                || (k == 'S' && (settings & SLOTS) != 0)
                || (k == 'B' && (settings & BARS) != 0)
                || (k == 'E' && (settings & ENERGY) != 0)
                || (k == 'N' && (settings & NUMBERS) != 0);
            if (show) out.add(new PanelString(text));
        }
        return out;
    }

    static List<PanelSetting> settings(int cardId) {
        List<PanelSetting> s = new ArrayList<>();
        s.add(new PanelSetting("Slots", SLOTS, cardId));
        s.add(new PanelSetting("Progress bars", BARS, cardId));
        s.add(new PanelSetting("Energy and tanks", ENERGY, cardId));
        s.add(new PanelSetting("Saved numbers", NUMBERS, cardId));
        return s;
    }
}
