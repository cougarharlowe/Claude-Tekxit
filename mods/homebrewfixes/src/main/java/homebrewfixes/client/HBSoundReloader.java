package homebrewfixes.client;

import homebrewfixes.HBConfig;
import homebrewfixes.HBState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALCdevice;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.IntBuffer;

/**
 * Minecraft (LWJGL 2 + Paulscode) keeps the OpenAL device it opened at launch. When that device goes away
 * (Bluetooth headphones die) sound stays dead until a restart. This restarts only the sound system
 * (SoundManager.reloadSoundSystem, the same thing F3+T does for sound, without reloading resources):
 *  - on the "Reload sound" key, and
 *  - automatically (client.autoReloadSound) when OpenAL Soft reports the device disconnected (ALC_EXT_disconnect,
 *    ALC_CONNECTED = 0) or the first entry of the output device list (= Windows' default device) changes.
 * Everything runs on the client thread, on ClientTickEvent. Never loaded on a dedicated server.
 */
@SideOnly(Side.CLIENT)
public class HBSoundReloader {
    private static final int ALC_CONNECTED = 0x313;              // ALC_EXT_disconnect, not in LWJGL 2's constants
    private static final long POLL_MS = 2000;                    // device check interval
    private static final long MIN_RELOAD_GAP_MS = 5000;          // debounce for automatic reloads
    private static final long KEY_GAP_MS = 1000;                 // the key may be used a bit more often
    private static final long SILENT_RETRY_MS = 15000;           // sound system up but without OpenAL (no device): retry
    private static final long SILENT_RETRY_SLOW_MS = 60000;      // ... after 20 failed tries
    private static final long SLOW_PROBE_NS = 10_000_000L;       // a device-list probe slower than 10 ms backs off

    private final KeyBinding key;
    private final boolean auto;
    private final IntBuffer intBuf = BufferUtils.createIntBuffer(16);

    private Field sndManagerField;   // SoundHandler.sndManager  (field_147694_f)
    private Field loadedField;       // SoundManager.loaded      (field_148617_f)
    private boolean reflectionFailed;

    private long lastPoll, lastReload, lastListProbe;
    private long listProbeIntervalMs = POLL_MS;
    private ALCdevice checkedDevice;  // device the extension check below belongs to
    private boolean hasDisconnectExt;
    private String baselineDefault;   // first entry of ALC_ALL_DEVICES_SPECIFIER when the current device was opened
    private int silentRetries, silentPolls, pollErrors;
    private long notLoadedSince;      // 0 = loaded
    private boolean slowProbeLogged, autoDisabledByError;

    public HBSoundReloader() {
        auto = HBConfig.enabled("client.autoReloadSound");
        int code = Keyboard.getKeyIndex(HBConfig.getString("client.reloadSoundKey").toUpperCase());
        key = new KeyBinding("key.homebrewfixes.reloadsound", code, "key.categories.homebrewfixes");
        registerKey(key);
        HBState.LOG.info("Sound reload: key '{}' (default {}), auto-reload on device change {}",
            "key.homebrewfixes.reloadsound", Keyboard.getKeyName(code), auto ? "ON" : "OFF");
    }

    /** ClientRegistry in the Forge jar is compiled against obfuscated names, so call it reflectively (FML remaps at runtime). */
    private static void registerKey(KeyBinding kb) {
        try {
            Class<?> reg = Class.forName("net.minecraftforge.fml.client.registry.ClientRegistry");
            reg.getMethod("registerKeyBinding", KeyBinding.class).invoke(null, kb);
            try { // Forge-added: only while playing, not in GUIs/chat
                Class<?> ctxIface = Class.forName("net.minecraftforge.client.settings.IKeyConflictContext");
                Class<?> ctx = Class.forName("net.minecraftforge.client.settings.KeyConflictContext");
                Object inGame = ctx.getField("IN_GAME").get(null);
                KeyBinding.class.getMethod("setKeyConflictContext", ctxIface).invoke(kb, inGame);
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            HBState.LOG.warn("Sound reload: could not register the key ({})", t.toString());
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long now = System.currentTimeMillis();
        if (key.func_151468_f()) {                                   // KeyBinding.isPressed
            while (key.func_151468_f()) { /* drain repeats */ }
            if (now - lastReload >= KEY_GAP_MS) reload("key pressed", true, now);
        }
        if (!auto || autoDisabledByError || now - lastPoll < POLL_MS) return;
        lastPoll = now;
        try {
            poll(now);
            pollErrors = 0;
        } catch (Throwable t) {
            // a single OpenAL error while a device is going away is possible; three in a row means something is off.
            // Never let the watcher spam or break the game; the key keeps working.
            if (++pollErrors >= 3) {
                autoDisabledByError = true;
                HBState.LOG.warn("Sound reload: device check failed 3 times, automatic reload turned off for this session", t);
            } else {
                HBState.LOG.warn("Sound reload: device check failed ({})", t.toString());
            }
        }
    }

    private void poll(long now) {
        SoundManager sm = soundManager();
        if (sm == null) return;
        if (!isLoaded(sm)) {                                // starting up / reloading: don't touch OpenAL now
            if (notLoadedSince == 0) notLoadedSince = now;
            // Minecraft's loader thread can die (exception in Paulscode) and leave "loaded" false for good; then
            // nothing ever restarts sound. Only when no loader thread is alive is a new start safe.
            long gap = silentRetries >= 20 ? SILENT_RETRY_SLOW_MS : SILENT_RETRY_MS;
            if (now - notLoadedSince >= gap && now - lastReload >= gap && !loaderThreadAlive()) {
                silentRetries++;
                notLoadedSince = now;
                HBState.LOG.info("Sound reload: sound system failed to start, starting it again (try {})", silentRetries);
                startAgain(sm, now);
            }
            return;
        }
        notLoadedSince = 0;
        if (!AL.isCreated()) {
            // Paulscode fell back to silence (no usable device when it started): try again now and then.
            // Seen on two polls in a row first, so a sound system that is still opening its device is left alone.
            if (++silentPolls < 2) return;
            long gap = silentRetries >= 20 ? SILENT_RETRY_SLOW_MS : SILENT_RETRY_MS;
            if (now - lastReload >= gap) {
                silentRetries++;
                reload("sound system has no OpenAL device (try " + silentRetries + ")", false, now);
            }
            return;
        }
        silentRetries = 0;
        silentPolls = 0;
        ALCdevice dev = AL.getDevice();
        if (dev == null || !dev.isValid()) return;
        if (dev != checkedDevice) {                         // new device (first poll or after a reload)
            checkedDevice = dev;
            hasDisconnectExt = ALC10.alcIsExtensionPresent(dev, "ALC_EXT_disconnect");
            baselineDefault = null;
            HBState.LOG.info("Sound reload: watching output '{}' (ALC_EXT_disconnect {})",
                ALC10.alcGetString(dev, ALC10.ALC_DEVICE_SPECIFIER), hasDisconnectExt ? "yes" : "no");
        }
        String reason = null;
        if (hasDisconnectExt) {
            intBuf.clear();
            ALC10.alcGetInteger(dev, ALC_CONNECTED, intBuf);
            if (intBuf.get(0) == 0) reason = "output device disconnected";
        }
        if (reason == null && now - lastListProbe >= listProbeIntervalMs) {
            lastListProbe = now;
            long t0 = System.nanoTime();
            // with a null device OpenAL Soft re-enumerates every call; LWJGL returns the first entry = default output
            String def = ALC10.alcGetString(null, ALC11.ALC_ALL_DEVICES_SPECIFIER);
            long took = System.nanoTime() - t0;
            if (took > SLOW_PROBE_NS && listProbeIntervalMs < 30000) {
                listProbeIntervalMs = Math.min(30000, listProbeIntervalMs * 2);
                if (!slowProbeLogged) {
                    slowProbeLogged = true;
                    HBState.LOG.info("Sound reload: device list probe took {} ms, checking the default device every {} s",
                        took / 1_000_000, listProbeIntervalMs / 1000);
                }
            }
            if (def != null && !def.isEmpty()) {
                if (baselineDefault == null) baselineDefault = def;
                else if (!def.equals(baselineDefault)) reason = "default output changed: '" + baselineDefault + "' -> '" + def + "'";
            }
        }
        if (reason != null && now - lastReload >= MIN_RELOAD_GAP_MS) reload(reason, false, now);
    }

    private void reload(String why, boolean byKey, long now) {
        Minecraft mc = Minecraft.func_71410_x();
        SoundManager sm = soundManager();
        lastReload = now;
        if (sm == null) {
            chat(mc, TextFormatting.RED + "Sound system not available");
            return;
        }
        if (!isLoaded(sm)) {
            // reloading while the starter thread runs would start a second sound system
            if (loaderThreadAlive()) {
                if (byKey) chat(mc, TextFormatting.YELLOW + "Sound system is still starting, try again in a few seconds");
            } else {
                HBState.LOG.info("Sound reload: sound system was not running, starting it ({})", why);
                startAgain(sm, now);
                if (byKey) chat(mc, "Sound system started again");
            }
            return;
        }
        HBState.LOG.info("Sound reload: reloading the sound system ({})", why);
        try {
            sm.func_148596_a();                                       // SoundManager.reloadSoundSystem
            checkedDevice = null;
            baselineDefault = null;
            lastListProbe = 0;
            chat(mc, "Sound system reloaded" + (byKey ? "" : " (" + why + ")"));
        } catch (Throwable t) {
            HBState.LOG.warn("Sound reload failed", t);
            chat(mc, TextFormatting.RED + "Sound reload failed: " + t);
        }
    }

    /** "loaded" is false and no loader runs: reloadSoundSystem's unload step is a no-op then, its load step starts one. */
    private void startAgain(SoundManager sm, long now) {
        lastReload = now;
        try {
            sm.func_148596_a();
        } catch (Throwable t) {
            HBState.LOG.warn("Sound reload: start failed ({})", t.toString());
        }
    }

    private static boolean loaderThreadAlive() {
        ThreadGroup g = Thread.currentThread().getThreadGroup();
        while (g.getParent() != null) g = g.getParent();
        Thread[] all = new Thread[g.activeCount() + 32];
        int n = g.enumerate(all, true);
        for (int i = 0; i < n; i++) {
            if (all[i] != null && "Sound Library Loader".equals(all[i].getName()) && all[i].isAlive()) return true;
        }
        return false;
    }

    private static void chat(Minecraft mc, String msg) {
        try {
            if (mc != null && mc.field_71439_g != null && mc.field_71456_v != null)   // player, ingameGUI
                mc.field_71456_v.func_146158_b().func_146227_a(new TextComponentString("[Homebrew] " + msg));
        } catch (Throwable ignored) {
        }
    }

    private SoundManager soundManager() {
        if (reflectionFailed) return null;
        try {
            if (sndManagerField == null) {
                sndManagerField = SoundHandler.class.getDeclaredField("field_147694_f");
                sndManagerField.setAccessible(true);
                loadedField = SoundManager.class.getDeclaredField("field_148617_f");
                loadedField.setAccessible(true);
            }
            SoundHandler sh = Minecraft.func_71410_x().func_147118_V();   // getSoundHandler
            return sh == null ? null : (SoundManager) sndManagerField.get(sh);
        } catch (Throwable t) {
            reflectionFailed = true;
            HBState.LOG.warn("Sound reload: SoundHandler/SoundManager fields not found ({}); sound reload disabled", t.toString());
            return null;
        }
    }

    private boolean isLoaded(SoundManager sm) {
        try {
            return loadedField.getBoolean(sm);
        } catch (Throwable t) {
            return false;
        }
    }
}
