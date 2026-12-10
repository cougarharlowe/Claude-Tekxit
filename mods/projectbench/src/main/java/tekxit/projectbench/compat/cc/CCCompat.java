package tekxit.projectbench.compat.cc;

import dan200.computercraft.api.ComputerCraftAPI;

/**
 * ComputerCraft support. Only called (by reflection) when ComputerCraft is installed, and only
 * compiled when the CC: Tweaked jar is in libs/ (see gradle/scripts/dependencies.gradle).
 */
public final class CCCompat {

    private CCCompat() {
    }

    public static void register() {
        ComputerCraftAPI.registerPeripheralProvider(new ProjectorProvider());
    }
}
