package homebrewfixes;

import com.google.common.util.concurrent.ListenableFuture;
import net.minecraft.network.rcon.IServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * F12. Vanilla 1.12.2 runs every RCON command on the RCON client thread, at the same time as the server thread ticks
 * the world. A command that changes blocks (fill / setblock over water) then edits the world and its pending-tick lists
 * from two threads, which crashes the server with "TickNextTick list out of synch".
 * Fix: once the server has started, the RCON listener is given a wrapper of the server whose handleRConCommand
 * hands the command to the server thread and waits for the answer (at most 30 s). Every other call goes straight
 * through. DedicatedServer is loaded long before mods, so this is done by swapping the listener's server field
 * instead of with a mixin. Connections opened after the swap use it.
 */
public final class RConMainThreadFix {
    private static final String HANDLE = "func_71252_i"; // IServer.handleRConCommand(String) (SRG)
    private static final long WAIT_S = 30L;

    private RConMainThreadFix() {}

    public static void install(MinecraftServer server) {
        if (!(server instanceof DedicatedServer)) return;
        if (!HBConfig.enabled("rcon.mainThreadCommands")) {
            HBState.LOG.info("[F12] RCON main-thread fix is turned off in homebrewfixes.cfg");
            return;
        }
        try {
            Field rf = DedicatedServer.class.getDeclaredField("field_71339_n"); // rconThread (RConThreadMain)
            rf.setAccessible(true);
            Object listener = rf.get(server);
            if (listener == null) { HBState.LOG.info("[F12] RCON is off on this server, nothing to do"); return; }
            Field sf = null;
            for (Class<?> c = listener.getClass(); c != null && sf == null; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) if (f.getType() == IServer.class) { sf = f; break; }
            if (sf == null) { HBState.LOG.warn("[F12] could not find the RCON listener's server field; fix NOT active"); return; }
            sf.setAccessible(true);
            final IServer real = (IServer) sf.get(listener);
            if (real == null || Proxy.isProxyClass(real.getClass())) return;
            final DedicatedServer ds = (DedicatedServer) server;
            InvocationHandler h = (proxy, m, args) -> {
                if (HANDLE.equals(m.getName()) && !ds.func_152345_ab()) return onServerThread(ds, real, m, args);
                try { return m.invoke(real, args); } catch (InvocationTargetException e) { throw e.getCause(); }
            };
            IServer wrapped = (IServer) Proxy.newProxyInstance(IServer.class.getClassLoader(), new Class<?>[]{IServer.class}, h);
            sf.set(listener, wrapped);
            HBState.LOG.info("[F12] RCON commands now run on the server thread ({}.{})", sf.getDeclaringClass().getSimpleName(), sf.getName());
        } catch (Throwable t) {
            HBState.LOG.warn("[F12] RCON main-thread fix NOT active: {}", t.toString());
        }
    }

    private static Object onServerThread(DedicatedServer ds, IServer real, Method m, Object[] args) {
        ListenableFuture<Object> f = ds.func_175586_a(() -> {   // callFromMainThread
            try { return m.invoke(real, args); }
            catch (InvocationTargetException e) { Throwable c = e.getCause(); if (c instanceof Exception) throw (Exception) c; throw new RuntimeException(c); }
        });
        try {
            return f.get(WAIT_S, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            return "Server busy: the command was queued but did not finish within " + WAIT_S + " s (it may still run).";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Interrupted while waiting for the server thread.";
        } catch (ExecutionException e) {
            return "Command failed on the server thread: " + e.getCause();
        }
    }
}
