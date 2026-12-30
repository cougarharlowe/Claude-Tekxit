package tekxit.projectbench.client;

import org.squiddev.cobalt.Constants;
import org.squiddev.cobalt.LuaState;
import org.squiddev.cobalt.LuaTable;
import org.squiddev.cobalt.LuaThread;
import org.squiddev.cobalt.compiler.LoadState;
import org.squiddev.cobalt.function.LuaFunction;
import org.squiddev.cobalt.lib.BaseLib;
import org.squiddev.cobalt.lib.MathLib;
import org.squiddev.cobalt.lib.StringLib;
import org.squiddev.cobalt.lib.TableLib;

import java.io.InputStream;

/** Run the bundled scripts with CC:Tweaked's own Lua runtime, using local fake peripherals. */
final class DepotChecks {
    private static LuaFunction load(LuaState state, LuaTable env, String file) throws Exception {
        try (InputStream in = DepotChecks.class.getResourceAsStream(file)) {
            if (in == null) throw new AssertionError("Missing " + file);
            return LoadState.load(state, in, file, env);
        }
    }

    static void run() throws Exception {
        java.util.concurrent.ExecutorService coroutines = java.util.concurrent.Executors.newCachedThreadPool();
        try {
            runScripts(LuaState.builder().coroutineExecutor(coroutines).build());
        } finally {
            coroutines.shutdownNow();
        }
    }

    private static void runScripts(LuaState state) throws Exception {
        LuaTable env = new LuaTable();
        state.setupThread(env);
        new BaseLib().add(state, env);
        new MathLib().add(state, env);
        new StringLib().add(state, env);
        new TableLib().add(state, env);
        for (String name : new String[]{"depot", "planserver", "board"}) {
            env.rawset(name, load(state, env, "/assets/projectbench/lua/" + name + ".lua"));
        }
        LuaThread.run(new LuaThread(state, load(state, env, "/depotChecks.lua"), env), Constants.NONE);
    }
}
