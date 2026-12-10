package tekxit.turtlelens.compat.ec;

import com.zuxelus.energycontrol.api.EnergyControlRegister;
import tekxit.turtlelens.TurtleLens;

/**
 * Energy Control add-on cards (only loaded when Energy Control is installed):
 * <ul>
 * <li>Machine Screen Card (made with the Machine Screen Kit on a machine): shows that machine's screen on an
 * info panel, the same view a computer gets.</li>
 * <li>Claude's View Card: shows whatever a computer last looked at through the lens. Rename the card on the
 * panel to a feed channel (turtle-12, link-230-63-315) to follow just that one.</li>
 * </ul>
 * Card and kit numbers 70 and 71 are above Energy Control's own (it keeps 0 to 49).
 */
public final class LensCards {

    private LensCards() {
    }

    public static void register() {
        EnergyControlRegister.registerKit(new KitMachineScreen());
        EnergyControlRegister.registerCard(new CardMachineScreen());
        EnergyControlRegister.registerCard(new CardClaudeView());
        TurtleLens.LOGGER.info("Energy Control cards added: Machine Screen Card (70), Claude's View Card (71)");
    }
}
