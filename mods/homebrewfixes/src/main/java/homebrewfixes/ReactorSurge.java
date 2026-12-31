package homebrewfixes;

import com.brandon3055.draconicevolution.blocks.reactor.tileentity.TileReactorCore;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * F15 (2026-12-27). Rare, manageable containment surges for running Draconic reactors.
 * Checked once a second. A surge: 30 s warning to players within 128 blocks, then 20 s in which the shield loses an extra
 * 1.5% of its maximum per second (30% total), never below 15%. At least 1 hour of running between surges, 3 hours on average.
 */
public final class ReactorSurge {
    private static final Logger LOG = LogManager.getLogger("homebrewfixes");
    private static final int WARN_S = 30, SURGE_S = 20;
    private static final double DRAIN_PER_S = 0.015, FLOOR = 0.15;
    private static final int MIN_GAP_S = 3600;

    private static final class State { int runS; int sinceLast = MIN_GAP_S / 2; int phase; int left; }
    private final Map<TileReactorCore, State> states = new WeakHashMap<>();
    private final Random rnd = new Random();
    private int tick;

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++tick % 20 != 0) return;
        double perS = 1.0 / (Math.max(1, HBConfig.getInt("draconic.surgeHours")) * 3600.0);
        for (WorldServer w : DimensionManager.getWorlds()) {
            List<TileReactorCore> cores = new ArrayList<>();
            for (TileEntity te : w.field_147482_g) if (te instanceof TileReactorCore && !te.func_145837_r()) cores.add((TileReactorCore) te);
            for (TileReactorCore c : cores) {
                try { step(w, c, perS); } catch (Throwable t) { LOG.warn("[F15] {}", t.toString()); }
            }
        }
    }

    private void step(World w, TileReactorCore c, double perS) {
        State s = states.computeIfAbsent(c, k -> new State());
        boolean running = c.reactorState.value == TileReactorCore.ReactorState.RUNNING;
        BlockPos p = c.func_174877_v();
        if (!running) {
            if (s.phase != 0) { tell(w, p, TextFormatting.GREEN + "[Reactor] Shut down: the containment surge has passed."); s.phase = 0; }
            return;
        }
        s.runS++; s.sinceLast++;
        if (s.phase == 0) {
            if (s.sinceLast >= MIN_GAP_S && rnd.nextDouble() < perS) {
                s.phase = 1; s.left = WARN_S;
                LOG.info("[F15] containment surge warning at {} {} {} (dim {})", p.func_177958_n(), p.func_177956_o(), p.func_177952_p(), w.field_73011_w.getDimension());
                tell(w, p, TextFormatting.GOLD + "[Reactor] Containment instability at " + p.func_177958_n() + " " + p.func_177956_o() + " " + p.func_177952_p()
                        + ": field surge in " + WARN_S + " s. Raise the injector input or lower the output.");
            }
            return;
        }
        if (s.phase == 1) {
            if (--s.left <= 0) {
                s.phase = 2; s.left = SURGE_S;
                tell(w, p, TextFormatting.RED + "[Reactor] Containment surge! The shield is draining for " + SURGE_S + " s.");
            }
            return;
        }
        double max = c.maxShieldCharge.value, cur = c.shieldCharge.value;
        double drain = Math.min(max * DRAIN_PER_S, Math.max(0, cur - max * FLOOR));
        if (drain > 0) c.shieldCharge.value = cur - drain;
        if (--s.left <= 0) {
            s.phase = 0; s.sinceLast = 0;
            LOG.info("[F15] containment surge ended at {} {} {}, shield {}%", p.func_177958_n(), p.func_177956_o(), p.func_177952_p(), max > 0 ? Math.round(100 * c.shieldCharge.value / max) : 0);
            tell(w, p, TextFormatting.GREEN + "[Reactor] Surge over. Shield at " + (max > 0 ? Math.round(100 * c.shieldCharge.value / max) : 0) + "%.");
        }
    }

    private static void tell(World w, BlockPos p, String msg) {
        for (EntityPlayer pl : w.field_73010_i) {
            if (pl.func_174818_b(p) < 128 * 128) pl.func_145747_a(new TextComponentString(msg));
        }
    }
}
