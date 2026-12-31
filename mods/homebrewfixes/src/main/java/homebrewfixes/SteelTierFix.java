package homebrewfixes;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * F14 (2026-12-27). Steel is a real tier: only the Railcraft blast furnace makes it.
 * Removes every machine recipe that turns something that is not steel into steel:
 * the vanilla furnace (and so every machine that copies it), the Thermal Induction Smelter and Redstone Furnace,
 * and Tinkers smeltery alloys. Recipes whose input is already steel (dust, nuggets, blocks, steel tools) stay.
 * Runs when loading finishes (so JEI shows the result) and again before the server starts (after every mod).
 */
public final class SteelTierFix {
    private static final Logger LOG = LogManager.getLogger("homebrewfixes");
    private static final String[] STEEL = {"ingotSteel", "dustSteel", "nuggetSteel", "blockSteel", "plateSteel", "gearSteel", "dustTinySteel"};

    private SteelTierFix() {}

    static boolean isSteel(ItemStack s) {
        if (s == null || s.func_190926_b()) return false;
        for (int id : OreDictionary.getOreIDs(s)) {
            String n = OreDictionary.getOreName(id);
            for (String t : STEEL) if (t.equals(n)) return true;
        }
        return false;
    }

    public static void run(String when) {
        if (!HBConfig.enabled("recipes.steelOnlyRailcraft")) return;
        int n = 0;
        try { n += vanilla(); } catch (Throwable t) { LOG.warn("[F14] furnace: {}", t.toString()); }
        if (Loader.isModLoaded("thermalexpansion")) {
            try { n += thermal(); } catch (Throwable t) { LOG.warn("[F14] Thermal: {}", t.toString()); }
        }
        if (Loader.isModLoaded("tconstruct")) {
            try { n += tinkers(); } catch (Throwable t) { LOG.warn("[F14] Tinkers: {}", t.toString()); }
        }
        if (Loader.isModLoaded("galacticraftcore")) {
            try { n += galacticraft(); } catch (Throwable t) { LOG.warn("[F14] Galacticraft: {}", t.toString()); }
        }
        if (Loader.isModLoaded("enderio")) {
            try { enderioCheck(); } catch (Throwable t) { LOG.warn("[F14] EnderIO check: {}", t.toString()); }
        }
        LOG.info("[F14] steel only from the Railcraft blast furnace ({}): removed {} recipes", when, n);
    }

    private static int vanilla() {
        int n = 0;
        Iterator<Map.Entry<ItemStack, ItemStack>> it = FurnaceRecipes.func_77602_a().func_77599_b().entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ItemStack, ItemStack> e = it.next();
            if (isSteel(e.getValue()) && !isSteel(e.getKey()) && !isSteelTool(e.getKey())) {
                LOG.info("[F14] furnace: {}:{} -> {}:{}", e.getKey().func_77973_b().getRegistryName(), e.getKey().func_77960_j(), e.getValue().func_77973_b().getRegistryName(), e.getValue().func_77960_j());
                it.remove(); n++;
            }
        }
        return n;
    }

    /** Steel tools and armour melt back into nuggets; they cost steel, so they stay. */
    private static boolean isSteelTool(ItemStack s) {
        String reg = String.valueOf(s.func_77973_b().getRegistryName());
        return reg.contains("steel") && !reg.contains("steeleaf");
    }

    private static int thermal() {
        int n = 0;
        List<ItemStack[]> drop = new ArrayList<>();
        for (cofh.thermalexpansion.util.managers.machine.SmelterManager.SmelterRecipe r
                : cofh.thermalexpansion.util.managers.machine.SmelterManager.getRecipeList()) {
            if ((isSteel(r.getPrimaryOutput()) || isSteel(r.getSecondaryOutput()))
                    && !isSteel(r.getPrimaryInput()) && !isSteel(r.getSecondaryInput())
                    && !isSteelTool(r.getPrimaryInput()) && !isSteelTool(r.getSecondaryInput())) {
                drop.add(new ItemStack[]{r.getPrimaryInput(), r.getSecondaryInput()});
            }
        }
        for (ItemStack[] d : drop) {
            if (cofh.thermalexpansion.util.managers.machine.SmelterManager.removeRecipe(d[0], d[1]) != null) {
                LOG.info("[F14] Induction Smelter: {}:{} + {}:{}", d[0].func_77973_b().getRegistryName(), d[0].func_77960_j(), d[1].func_77973_b().getRegistryName(), d[1].func_77960_j());
                n++;
            }
        }
        for (boolean pyro : new boolean[]{false, true}) {
            List<ItemStack> fdrop = new ArrayList<>();
            for (cofh.thermalexpansion.util.managers.machine.FurnaceManager.FurnaceRecipe r
                    : cofh.thermalexpansion.util.managers.machine.FurnaceManager.getRecipeList(pyro)) {
                if (isSteel(r.getOutput()) && !isSteel(r.getInput()) && !isSteelTool(r.getInput())) fdrop.add(r.getInput());
            }
            for (ItemStack in : fdrop) {
                Object gone = pyro ? cofh.thermalexpansion.util.managers.machine.FurnaceManager.removeRecipePyrolysis(in)
                                   : cofh.thermalexpansion.util.managers.machine.FurnaceManager.removeRecipe(in);
                if (gone != null) { LOG.info("[F14] Redstone Furnace{}: {}:{}", pyro ? " (pyrolysis)" : "", in.func_77973_b().getRegistryName(), in.func_77960_j()); n++; }
            }
        }
        return n;
    }

    private static int tinkers() {
        int n = 0;
        Iterator<slimeknights.tconstruct.library.smeltery.AlloyRecipe> it = slimeknights.tconstruct.library.TinkerRegistry.getAlloys().iterator();
        while (it.hasNext()) {
            FluidStack out = it.next().getResult();
            if (out != null && out.getFluid() != null && "steel".equals(out.getFluid().getName())) {
                it.remove(); n++;
                LOG.info("[F14] Tinkers alloy -> molten steel");
            }
        }
        return n;
    }

    /** EnderIO's own steel alloy recipes are turned off in config/enderio/recipes/user/user_recipes.xml; this only reports. */
    private static void enderioCheck() {
        int left = 0;
        for (crazypants.enderio.base.recipe.IManyToOneRecipe r
                : crazypants.enderio.base.recipe.alloysmelter.AlloyRecipeManager.getInstance().getRecipes()) {
            if (isSteel(r.getOutput())) left++;
        }
        LOG.info("[F14] EnderIO Alloy Smelter recipes still making steel: {}{}", left, left == 0 ? "" : " (turn them off in user_recipes.xml)");
    }

    /**
     * Galacticraft's compressors (both the basic and the electric one read CompressorRecipes): drop every recipe that makes
     * compressed steel (galacticraftcore:basic_item:9) from something that is not steel, i.e. compressed iron + coal.
     * Steel ingots -> compressed steel stays. Steel plates also count as compressed steel (questline-steel.zs oredict).
     */
    @SuppressWarnings("unchecked")
    private static int galacticraft() throws Exception {
        Class<?> c = Class.forName("micdoodle8.mods.galacticraft.api.recipe.CompressorRecipes");
        int n = 0;
        for (String f : new String[]{"recipes", "recipesAdventure"}) {
            java.lang.reflect.Field fl;
            try { fl = c.getDeclaredField(f); } catch (NoSuchFieldException e) { continue; }
            fl.setAccessible(true);
            Object v = fl.get(null);
            if (!(v instanceof List)) continue;
            Iterator<Object> it = ((List<Object>) v).iterator();
            while (it.hasNext()) {
                Object r = it.next();
                if (!(r instanceof net.minecraft.item.crafting.IRecipe)) continue;
                ItemStack out = ((net.minecraft.item.crafting.IRecipe) r).func_77571_b();
                if (out == null || out.func_190926_b() || out.func_77960_j() != 9
                        || !"galacticraftcore:basic_item".equals(String.valueOf(out.func_77973_b().getRegistryName()))) continue;
                List<ItemStack> ins = new ArrayList<>();
                collect(r, ins, 0);
                boolean steel = false;
                StringBuilder sb = new StringBuilder();
                for (ItemStack s : ins) {
                    if (isSteel(s)) steel = true;
                    if (sb.length() < 300) sb.append(s.func_77973_b().getRegistryName()).append(':').append(s.func_77960_j()).append(' ');
                }
                if (!steel && !ins.isEmpty()) {
                    it.remove(); n++;
                    LOG.info("[F14] Galacticraft compressor ({}): removed compressed steel from {}", f, sb.toString().trim());
                } else {
                    LOG.info("[F14] Galacticraft compressor ({}): kept compressed steel from {}", f, ins.isEmpty() ? "(inputs not readable)" : sb.toString().trim());
                }
            }
        }
        return n;
    }

    /** Every ItemStack held in a recipe's fields (ItemStacks, ore lists, arrays, Ingredients). */
    private static void collect(Object o, List<ItemStack> out, int depth) throws Exception {
        if (o == null || depth > 3) return;
        if (o instanceof ItemStack) { if (!((ItemStack) o).func_190926_b()) out.add((ItemStack) o); return; }
        if (o instanceof net.minecraft.item.crafting.Ingredient) {
            for (ItemStack s : ((net.minecraft.item.crafting.Ingredient) o).func_193365_a()) collect(s, out, depth + 1);
            return;
        }
        if (o instanceof Iterable) { for (Object x : (Iterable<?>) o) collect(x, out, depth + 1); return; }
        if (o instanceof Object[]) { for (Object x : (Object[]) o) collect(x, out, depth + 1); return; }
        if (depth > 0) return;
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Object v = f.get(o);
                if (v instanceof ItemStack && f.getName().toLowerCase().contains("output")) continue;
                if (v instanceof ItemStack || v instanceof Iterable || v instanceof Object[] || v instanceof net.minecraft.item.crafting.Ingredient) collect(v, out, depth + 1);
            }
        }
    }
}
