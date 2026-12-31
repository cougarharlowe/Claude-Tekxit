package homebrewfixes.mixin.ruins;

import atomicstryker.ruins.common.RuinsMod;
import homebrewfixes.HBState;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.concurrent.ConcurrentHashMap;

/**
 * F4. Ruins 17.2 creates a "world handle" for EVERY dimension the first time anything asks for it (world save,
 * block break, world generation): a FileHandler that starts a loader thread, parses all ruin templates into memory
 * and writes a log, plus a generator. But it only ever generates in the dimensions listed in allowedDimensions
 * (here 0, 1, -1), so 11 of the 14 handles here are never used. Here: if the dimension's ruins.txt (the same file
 * Ruins reads) doesn't allow this dimension, no handle is created. Every caller already handles "no handle".
 * If the file is missing or unreadable, Ruins behaves exactly as before.
 */
@Mixin(value = RuinsMod.class, remap = false)
public abstract class RuinsModMixin {

    @Shadow private ConcurrentHashMap<Integer, ?> generatorMap;

    @Shadow
    private static File getWorldSaveDir(World world) {
        throw new AssertionError();
    }

    @Inject(method = "getWorldHandle", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$skipDisallowed(World world, CallbackInfoReturnable<Object> cir) {
        if (world == null || world.field_72995_K) return;
        int dim = world.field_73011_w.getDimension();
        if (generatorMap.containsKey(dim)) return;
        Boolean allowed = HBState.ruinsAllowed.get(dim);
        if (allowed == null) {
            allowed = homebrewfixes$readAllowed(world, dim);
            HBState.ruinsAllowed.put(dim, allowed);
            if (!allowed) {
                HBState.LOG.info("[F4] Ruins: dimension {} is not in allowedDimensions; not loading Ruins templates for it", dim);
            }
        }
        if (!allowed) cir.setReturnValue(null);
    }

    @Unique
    private static boolean homebrewfixes$readAllowed(World world, int dim) {
        try {
            File file = null;
            File dir = getWorldSaveDir(world);
            if (dir != null) file = new File(dir, "ruins.txt");
            if (file == null || !file.isFile()) file = new File(Loader.instance().getConfigDir(), "ruins.txt");
            if (!file.isFile()) return true; // Ruins will create defaults; keep its behaviour
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.startsWith("allowedDimensions=")) {
                        for (String s : line.substring("allowedDimensions=".length()).split(",")) {
                            if (Integer.parseInt(s.trim()) == dim) return true;
                        }
                        return false;
                    }
                }
            }
            return dim == -1 || dim == 0 || dim == 1; // Ruins' built-in default list
        } catch (Throwable t) {
            HBState.LOG.warn("[F4] Ruins: could not read allowedDimensions for dimension {} ({}); leaving Ruins as is", dim, t.toString());
            return true;
        }
    }
}
