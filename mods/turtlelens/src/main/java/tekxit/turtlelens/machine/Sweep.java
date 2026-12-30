package tekxit.turtlelens.machine;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import tekxit.turtlelens.LensConfig;
import tekxit.turtlelens.LensFiles;
import tekxit.turtlelens.TurtleLens;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * /lens sweep: tries every block of the pack that holds data (a tile entity), one per server tick, at one spot.
 * Each is placed, given energy if it takes any, looked at the way the lens looks (screen, slots, bars, energy,
 * tanks, saved numbers), studied (which test items each slot takes, which screen fields the bars come from),
 * then removed. Results go to world/turtlelens/sweep/:
 * <ul>
 * <li>results.jsonl: one line per block state;</li>
 * <li>summary.json: counts by result and by mod, and the list of each;</li>
 * <li>learned.json: the screen guide it worked out (bar names, slot roles, progress bars), which the lens uses
 * straight away (see {@link ScreenGuide}).</li>
 * </ul>
 * progress.json is written before each block, so if one crashes the server, "/lens sweep resume" skips it and
 * notes it as a crash. Only on a test copy: it places and removes blocks at the given spot.
 */
public final class Sweep {

    private static Sweep running;

    private final WorldServer world;
    private final BlockPos pos;
    private final List<IBlockState> todo;
    private int index;
    private final File dir;
    private final Map<String, Map<String, Object>> learned = new TreeMap<>();
    private boolean stop;

    private static final String[] NEVER = { "turtlelens:", "computercraft:", "dimdoors:", "minecraft:end_portal",
        "minecraft:end_gateway", "minecraft:mob_spawner", "minecraft:command_block", "minecraft:chain_command_block",
        "minecraft:repeating_command_block", "minecraft:structure_block", "minecraft:piston_extension" };

    private Sweep(WorldServer world, BlockPos pos, List<IBlockState> todo, int start) {
        this.world = world;
        this.pos = pos;
        this.todo = todo;
        this.index = start;
        this.dir = new File(LensFiles.root(), "sweep");
        dir.mkdirs();
    }

    public static String status() {
        if (running == null) return "No sweep running";
        return "Sweep at " + running.index + " of " + running.todo.size() + " (" + running.pos + ")";
    }

    public static String stop() {
        if (running == null) return "No sweep running";
        running.stop = true;
        return "Stopping after this block";
    }

    /** start: fresh; resume: carry on after the block in progress.json (it is noted as a crash). */
    public static String start(WorldServer world, BlockPos pos, boolean resume) throws IOException {
        if (running != null) return "A sweep is already running: " + status();
        List<IBlockState> todo = candidates(world);
        int start = 0;
        File dir = new File(LensFiles.root(), "sweep");
        Sweep s;
        if (resume) {
            File prog = new File(dir, "progress.json");
            if (!prog.isFile()) return "Nothing to resume (no progress.json)";
            String text = new String(Files.readAllBytes(prog.toPath()), StandardCharsets.UTF_8);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"index\"\\s*:\\s*(\\d+)").matcher(text);
            if (!m.find()) return "progress.json has no index";
            int crashed = Integer.parseInt(m.group(1));
            s = new Sweep(world, pos, todo, crashed + 1);
            s.loadLearned();
            if (crashed < todo.size()) {
                Map<String, Object> r = s.base(todo.get(crashed), crashed);
                r.put("result", "crashed");
                r.put("why", "the server stopped while trying this block (it was skipped on resume)");
                s.append(r);
            }
        } else {
            for (String n : new String[] { "results.jsonl", "summary.json", "learned.json", "progress.json" }) {
                Files.deleteIfExists(new File(dir, n).toPath());
            }
            s = new Sweep(world, pos, todo, start);
        }
        running = s;
        MinecraftForge.EVENT_BUS.register(s);
        return "Sweeping " + (todo.size() - s.index) + " block states with data at " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
            + " (one per tick); results in " + LensFiles.relative(dir);
    }

    /** Every block state with a tile entity; per block, one state for each different tile class (at most 4). */
    @SuppressWarnings("deprecation")
    static List<IBlockState> candidates(WorldServer world) {
        List<IBlockState> out = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS.getValuesCollection()) {
            ResourceLocation id = block.getRegistryName();
            if (id == null || block == Blocks.AIR || never(id.toString())) continue;
            Set<String> seen = new LinkedHashSet<>();
            for (int meta = 0; meta < 16 && seen.size() < 16; meta++) {
                try {
                    IBlockState st = block.getStateFromMeta(meta);
                    if (block.getMetaFromState(st) != meta || !block.hasTileEntity(st)) continue;
                    TileEntity te = block.createTileEntity(world, st);
                    String cls = te == null ? "none" : te.getClass().getName();
                    if (seen.add(cls)) out.add(st);
                } catch (Throwable ignored) {
                    // a block that can't even say what it is: left out
                }
            }
        }
        return out;
    }

    private static boolean never(String name) {
        for (String n : NEVER) if (name.startsWith(n)) return true;
        for (String deny : LensConfig.screenDenylist) {
            if (deny.isEmpty()) continue;
            if (deny.endsWith(":*") ? name.startsWith(deny.substring(0, deny.length() - 1)) : name.equals(deny)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (stop || index >= todo.size()) {
            finish();
            return;
        }
        IBlockState st = todo.get(index);
        Map<String, Object> rec = base(st, index);
        try {
            LensFiles.writeJson(new File(dir, "progress.json"), rec);
        } catch (IOException ignored) {
        }
        try {
            study(st, rec);
        } catch (Throwable t) {
            rec.put("result", "error");
            rec.put("why", t.toString());
        } finally {
            try {
                clear();
            } catch (Throwable t) {
                rec.put("clearError", t.toString());
            }
        }
        append(rec);
        index++;
        if (index % 100 == 0) TurtleLens.LOGGER.info("Sweep {} of {}", index, todo.size());
    }

    private Map<String, Object> base(IBlockState st, int i) {
        Map<String, Object> rec = new LinkedHashMap<>();
        ResourceLocation id = st.getBlock().getRegistryName();
        rec.put("index", i);
        rec.put("block", id == null ? "?" : id.toString());
        rec.put("meta", st.getBlock().getMetaFromState(st));
        rec.put("mod", id == null ? "?" : id.getNamespace());
        try {
            rec.put("name", st.getBlock().getLocalizedName());
        } catch (Throwable ignored) {
        }
        return rec;
    }

    private void clear() {
        for (BlockPos p : BlockPos.getAllInBox(pos.add(-2, -2, -2), pos.add(2, 2, 2))) {
            if (!world.isAirBlock(p)) world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
        }
        for (EntityItem e : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(4))) e.setDead();
    }

    private void study(IBlockState st, Map<String, Object> rec) {
        clear();
        world.setBlockState(pos, st, 2);
        TileEntity te = world.getTileEntity(pos);
        if (te == null) {
            rec.put("result", "none");
            rec.put("why", "no tile entity after placing");
            return;
        }
        rec.put("tile", te.getClass().getName());
        // power it up so energy bars show a number
        try {
            IEnergyStorage e = te.hasCapability(CapabilityEnergy.ENERGY, null) ? te.getCapability(CapabilityEnergy.ENERGY, null) : null;
            if (e != null && e.canReceive()) rec.put("energyGiven", e.receiveEnergy(Math.max(0, e.getMaxEnergyStored()), false));
        } catch (Throwable ignored) {
        }
        Map<String, Object> view = MachineView.lookOnly(world, pos, EnumFacing.UP, "sweep");
        for (String k : new String[] { "energy", "tanks", "inventory", "numbers" }) if (view.containsKey(k)) rec.put(k, view.get(k));
        Object screen = view.get("screen");
        boolean open = screen instanceof Map && Boolean.TRUE.equals(((Map<?, ?>) screen).get("open"));
        if (view.get("numbers") instanceof Map) rec.put("numberNames", new ArrayList<>(((Map<?, ?>) view.get("numbers")).keySet()));
        if (open) {
            rec.put("result", "screen");
            @SuppressWarnings("unchecked") Map<String, Object> sc = (Map<String, Object>) screen;
            rec.put("container", sc.get("container"));
            rec.put("screenMod", sc.get("mod"));
            if (sc.get("title") != null) rec.put("title", sc.get("title"));
            rec.put("bars", sc.get("bars"));
            learn(te, rec);
        } else {
            boolean data = view.containsKey("energy") || view.containsKey("tanks") || view.containsKey("inventory");
            rec.put("result", data ? "data" : "none");
            if (screen instanceof Map) rec.put("why", ((Map<?, ?>) screen).get("why"));
        }
    }

    // ---------- working out what a screen means ----------

    private static final ItemStack[] PROBES = {
        new ItemStack(Items.COAL), new ItemStack(Blocks.IRON_ORE), new ItemStack(Blocks.COBBLESTONE), new ItemStack(Items.IRON_INGOT),
        new ItemStack(Items.REDSTONE), new ItemStack(Items.WHEAT_SEEDS), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.BUCKET),
        new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.DYE, 1, 15), new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(Items.PAPER) };
    private static final String[] PROBE_NAMES = { "coal", "ore", "cobblestone", "ingot", "redstone", "seeds", "water bucket",
        "empty bucket", "tool", "bone meal", "book", "paper" };

    private void learn(TileEntity te, Map<String, Object> rec) {
        Screen s = Screen.open(world, pos, EnumFacing.UP);
        if (s == null) return;
        Map<String, Object> entry = new LinkedHashMap<>();
        try {
            s.refresh();
            Container c = s.container;
            // slots: what each one takes
            Map<String, Object> roles = new LinkedHashMap<>();
            List<Object> slotInfo = new ArrayList<>();
            for (Slot slot : c.inventorySlots) {
                if (slot.inventory == s.player.inventory) continue;
                List<String> takes = new ArrayList<>();
                for (int i = 0; i < PROBES.length; i++) {
                    try {
                        if (slot.isItemValid(PROBES[i].copy())) takes.add(PROBE_NAMES[i]);
                    } catch (Throwable ignored) {
                    }
                }
                String cls = slot.getClass().getSimpleName();
                String role = role(cls, takes);
                roles.put(String.valueOf(slot.slotNumber), role);
                Map<String, Object> si = new LinkedHashMap<>();
                si.put("slot", slot.slotNumber);
                si.put("class", cls);
                si.put("takes", takes);
                si.put("role", role);
                slotInfo.add(si);
            }
            if (c instanceof net.minecraft.inventory.ContainerFurnace && roles.size() >= 3) {
                roles.put("0", "input");
                roles.put("1", "fuel");
                roles.put("2", "output");
            }
            rec.put("slots", slotInfo);
            if (!roles.isEmpty()) entry.put("slots", roles);
            // bars: name them from the screen's own fields, the machine's energy, or its saved numbers
            Map<Integer, Integer> props = s.listener.props;
            Map<String, Object> bars = new LinkedHashMap<>();
            Map<String, Object> how = new LinkedHashMap<>();
            List<String> fields = trackedFields(c.getClass());
            rec.put("screenFields", fields);
            List<Integer> ids = new ArrayList<>(props.keySet());
            if (c instanceof net.minecraft.inventory.ContainerFurnace) {
                String[] v = { "burnTime", "fuelTime", "cookTime", "cookTotal" };
                for (int i = 0; i < v.length; i++) {
                    bars.put(String.valueOf(i), v[i]);
                    how.put(String.valueOf(i), "a furnace screen");
                }
            } else if (!ids.isEmpty() && fields.size() == ids.size()) {
                for (int i = 0; i < ids.size(); i++) {
                    bars.put(String.valueOf(ids.get(i)), clean(fields.get(i)));
                    how.put(String.valueOf(ids.get(i)), "screen field " + fields.get(i));
                }
            }
            int stored = -1;
            try {
                IEnergyStorage e = te.hasCapability(CapabilityEnergy.ENERGY, null) ? te.getCapability(CapabilityEnergy.ENERGY, null) : null;
                if (e != null) stored = e.getEnergyStored();
            } catch (Throwable ignored) {
            }
            Map<String, Long> nbt = numbers(te);
            for (Integer id : ids) {
                int v = props.get(id);
                String key = String.valueOf(id);
                if (stored > 0 && (v == stored || v == (stored & 0xFFFF) || v == (stored >>> 16))) {
                    if (!bars.containsKey(key)) bars.put(key, v == (stored >>> 16) && v != stored ? "energyHigh" : "energy");
                    how.put(key, "equals the stored energy");
                    continue;
                }
                if (v != 0 && !bars.containsKey(key)) {
                    String match = null;
                    int hits = 0;
                    for (Map.Entry<String, Long> n : nbt.entrySet()) {
                        if (n.getValue() == v) {
                            match = n.getKey();
                            hits++;
                        }
                    }
                    if (hits == 1) {
                        bars.put(key, match);
                        how.put(key, "equals saved number " + match);
                    }
                }
            }
            if (!bars.isEmpty()) entry.put("bars", bars);
            Map<String, Object> synced = s.syncedFields();
            if (!synced.isEmpty()) {
                entry.put("fields", new ArrayList<>(synced.keySet()));
                rec.put("fields", synced);
            }
            if (!how.isEmpty()) rec.put("barsFrom", how);
            int[] prog = progressPair(bars);
            if (prog != null) entry.put("progress", prog);
        } finally {
            s.close(null);
        }
        entry.put("machine", rec.get("name"));
        entry.put("learnedFrom", rec.get("block") + ":" + rec.get("meta"));
        String key = String.valueOf(rec.get("container"));
        Map<String, Object> old = learned.get(key);
        if (old == null || size(entry) > size(old)) learned.put(key, entry);
        rec.put("learned", entry);
    }

    private static int size(Map<String, Object> e) {
        int n = 0;
        for (String k : new String[] { "bars", "slots" }) if (e.get(k) instanceof Map) n += ((Map<?, ?>) e.get(k)).size();
        return n;
    }

    static String role(String slotClass, List<String> takes) {
        String c = slotClass.toLowerCase();
        if (c.contains("output") || c.contains("result") || c.contains("furnaceoutput") || c.contains("crafting") && !c.contains("matrix")) {
            if (takes.isEmpty()) return "output";
        }
        if (c.contains("upgrade")) return "upgrade";
        if (c.contains("fuel") || takes.contains("coal") && !takes.contains("ore") && !takes.contains("cobblestone") && takes.size() <= 3) return "fuel";
        if (c.contains("battery") || c.contains("charge") || c.contains("discharge") || c.contains("energy")) return "battery";
        if (takes.isEmpty()) return c.contains("output") || c.contains("result") || c.contains("furnace") ? "output" : "output or special item";
        if ((takes.contains("water bucket") || takes.contains("empty bucket")) && !takes.contains("cobblestone")) return "fluid container";
        if (takes.size() == PROBE_NAMES.length) return c.equals("slot") || c.contains("storage") || c.contains("chest") ? "storage" : "input";
        if (takes.size() == 1 && takes.contains("tool")) return "tool";
        return "input";
    }

    /** int/short/long fields the screen keeps (its copies of the machine's numbers), in declaration order. */
    static List<String> trackedFields(Class<?> cls) {
        List<Class<?>> chain = new ArrayList<>();
        for (Class<?> k = cls; k != null && k != Container.class && k != Object.class; k = k.getSuperclass()) chain.add(0, k);
        List<String> out = new ArrayList<>();
        for (Class<?> k : chain) {
            if (k.getName().startsWith("net.minecraft.")) continue;
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Class<?> t = f.getType();
                if ((t == int.class || t == short.class || t == long.class) && !f.getName().startsWith("drag")) out.add(f.getName());
            }
        }
        return out;
    }

    /** lastCookTime -> cookTime, prevEnergy -> energy. */
    static String clean(String f) {
        String s = f;
        for (String p : new String[] { "last", "prev", "old", "cached", "client", "sync" }) {
            if (s.length() > p.length() && s.toLowerCase().startsWith(p) && Character.isUpperCase(s.charAt(p.length()))) {
                s = Character.toLowerCase(s.charAt(p.length())) + s.substring(p.length() + 1);
                break;
            }
        }
        if (s.startsWith("m_") || s.startsWith("_")) s = s.substring(s.indexOf('_') + 1);
        return s;
    }

    @Nullable
    static int[] progressPair(Map<String, Object> bars) {
        Integer cur = null, total = null;
        for (Map.Entry<String, Object> b : bars.entrySet()) {
            String n = String.valueOf(b.getValue()).toLowerCase();
            int id = Integer.parseInt(b.getKey());
            if (cur == null && (n.equals("progress") || n.contains("cooktime") || n.contains("progress") && !n.contains("max") && !n.contains("total")
                || n.equals("processtime") || n.equals("worktime"))) cur = id;
            else if (total == null && (n.contains("max") || n.contains("total") || n.contains("needed") || n.contains("required"))
                && !n.contains("energy") && !n.contains("power")) total = id;
        }
        if (cur != null && total != null) return new int[] { cur, total };
        return null;
    }

    private static Map<String, Long> numbers(TileEntity te) {
        Map<String, Long> out = new LinkedHashMap<>();
        try {
            NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
            walk(tag, "", out, 0);
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void walk(NBTTagCompound tag, String prefix, Map<String, Long> out, int depth) {
        for (String k : tag.getKeySet()) {
            if (k.equals("x") || k.equals("y") || k.equals("z")) continue;
            NBTBase b = tag.getTag(k);
            if (b instanceof NBTPrimitive) out.put(prefix + k, ((NBTPrimitive) b).getLong());
            else if (b instanceof NBTTagCompound && depth < 2) walk((NBTTagCompound) b, prefix + k + ".", out, depth + 1);
        }
    }

    // ---------- files ----------

    private void append(Map<String, Object> rec) {
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(new File(dir, "results.jsonl").toPath(),
            StandardOpenOption.CREATE, StandardOpenOption.APPEND), StandardCharsets.UTF_8)) {
            w.write(LensFiles.COMPACT.toJson(rec));
            w.write("\n");
        } catch (IOException e) {
            TurtleLens.LOGGER.warn("Sweep result not written: {}", e.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private void loadLearned() {
        File f = new File(dir, "learned.json");
        if (!f.isFile()) return;
        try {
            Map<String, Object> m = LensFiles.GSON.fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), Map.class);
            Object screens = m.get("screens");
            if (screens instanceof Map) learned.putAll((Map<String, Map<String, Object>>) screens);
        } catch (Exception ignored) {
        }
    }

    private void finish() {
        MinecraftForge.EVENT_BUS.unregister(this);
        running = null;
        try {
            clear();
        } catch (Throwable ignored) {
        }
        Map<String, Object> l = new LinkedHashMap<>();
        l.put("about", "Worked out by /lens sweep: bar names from the screen's own fields, the stored energy or the machine's saved"
            + " numbers; slot roles from which test items each slot takes. Hand fixes go in world/turtlelens/screens-guide.json.");
        l.put("screens", learned);
        try {
            LensFiles.writeJson(new File(dir, "learned.json"), l);
            LensFiles.writeJson(new File(dir, "summary.json"), Summary.build(new File(dir, "results.jsonl")));
            Files.deleteIfExists(new File(dir, "progress.json").toPath());
        } catch (IOException e) {
            TurtleLens.LOGGER.warn("Sweep files not written: {}", e.toString());
        }
        ScreenGuide.forget();
        TurtleLens.LOGGER.info("Sweep {} at {} of {}; results in world/turtlelens/sweep", stop ? "stopped" : "finished", index, todo.size());
    }

    /** Counts the results file into a summary. */
    static final class Summary {
        @SuppressWarnings("unchecked")
        static Map<String, Object> build(File results) throws IOException {
            Map<String, Integer> byResult = new TreeMap<>();
            Map<String, Map<String, Integer>> byMod = new TreeMap<>();
            Map<String, List<String>> lists = new TreeMap<>();
            int named = 0, screens = 0;
            for (String line : Files.readAllLines(results.toPath(), StandardCharsets.UTF_8)) {
                if (line.trim().isEmpty()) continue;
                Map<String, Object> r = LensFiles.GSON.fromJson(line, Map.class);
                String res = String.valueOf(r.get("result"));
                byResult.merge(res, 1, Integer::sum);
                byMod.computeIfAbsent(String.valueOf(r.get("mod")), k -> new TreeMap<>()).merge(res, 1, Integer::sum);
                lists.computeIfAbsent(res, k -> new ArrayList<>()).add(r.get("block") + ":" + ((Number) r.get("meta")).intValue() + " " + r.get("name"));
                if ("screen".equals(res)) {
                    screens++;
                    Object le = r.get("learned");
                    if (le instanceof Map && ((Map<?, ?>) le).get("bars") instanceof Map) named++;
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("byResult", byResult);
            out.put("screensWithNamedBars", named + " of " + screens);
            out.put("byMod", byMod);
            out.put("lists", lists);
            return out;
        }
    }
}
