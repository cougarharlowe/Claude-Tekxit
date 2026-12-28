import java.lang.reflect.*;
public class Ext {
    static Class<?> k(String n) throws Exception { return Class.forName(n); }
    static Object inv(String c, String m, Object o) throws Exception { return k(c).getMethod(m).invoke(o); }
    static final String IS = "net.minecraft.item.ItemStack", IR = "net.minecraft.item.crafting.IRecipe", RE = "net.minecraftforge.registries.IForgeRegistryEntry";
    static String name(Object st) throws Exception { return inv(RE, "getRegistryName", inv(IS, "func_77973_b", st)) + ":" + inv(IS, "func_77952_i", st); }
    public static void run(Object world) throws Exception {
        java.io.PrintWriter pw = new java.io.PrintWriter("/tmp/hm/result.txt");
        try {
        Object reg = k("net.minecraftforge.fml.common.registry.ForgeRegistries").getField("RECIPES").get(null);
        Class<?> ic = k("net.minecraft.inventory.InventoryCrafting"), cm = k("net.minecraft.item.crafting.CraftingManager"), w0 = k("net.minecraft.world.World");
        Constructor<?> c = ic.getConstructor(k("net.minecraft.inventory.Container"), int.class, int.class);
        Field list = ic.getDeclaredField("field_70466_a"); list.setAccessible(true); Method find = cm.getMethod("func_82787_a", ic, w0);
        java.util.List<String> out = new java.util.ArrayList<>(); int n = 0;
        for (Object r : (Iterable<?>) reg) { n++;
            Object o = inv(IR, "func_77571_b", r); String on; try { on = name(o); } catch (Throwable x) { continue; }
            if (!on.startsWith("modularmachinery:")) continue;
            java.util.List<?> ing = (java.util.List<?>) inv(IR, "func_192400_c", r); int w = 3;
            Class<?> sh = k("net.minecraftforge.common.crafting.IShapedRecipe"); if (sh.isInstance(r)) w = (Integer) sh.getMethod("getRecipeWidth").invoke(r);
            Object g = c.newInstance(null, 3, 3); java.util.List<Object> grid = (java.util.List<Object>) list.get(g); StringBuilder b = new StringBuilder();
            for (int i = 0; i < ing.size(); i++) {
                Object[] st = (Object[]) inv("net.minecraft.item.crafting.Ingredient", "func_193365_a", ing.get(i));
                if (st.length == 0) { b.append("- "); continue; }
                Object one = inv(IS, "func_77946_l", st[0]); if (one == null) one = st[0];
                grid.set(i / w * 3 + i % w, one); b.append(name(one)).append(' ');
            }
            Object got = find.invoke(null, g, world); String gn = name(got);
            out.add(on + " | " + (gn.equals(on) ? "OK" : "MISMATCH got " + gn) + " | " + inv(RE, "getRegistryName", r) + " | " + b);
        }
        java.util.Collections.sort(out); for (String x : out) pw.println(x); pw.println("done " + n + " recipes in the game");
        } catch (Throwable t) { t.printStackTrace(pw); } finally { pw.close(); }
    }
}
