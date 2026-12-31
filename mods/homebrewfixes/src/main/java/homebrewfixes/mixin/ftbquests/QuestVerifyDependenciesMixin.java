package homebrewfixes.mixin.ftbquests;

import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestObject;
import homebrewfixes.HBState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

/**
 * F12. FTB Quests 1202.9.0.15 Quest.verifyDependencies (run for every quest when the book loads, and when a
 * dependency is edited) looks for loops by following EVERY dependency path with no memory. A well-linked book has
 * billions of paths (the 2026-12-24 quest book: 5.7 billion), which freezes the server on start. This does the same
 * check as a plain graph search that visits each quest once: it still calls removeInvalidDependencies on every quest
 * it reaches, and when it finds a loop it lets the original method run, so the original error message and repair
 * happen exactly as before. With no loop the answer (true) is the same as the original's.
 */
@Mixin(value = Quest.class, remap = false)
public abstract class QuestVerifyDependenciesMixin {

    @Shadow @Final public Set<QuestObject> dependencies;
    @Shadow private void removeInvalidDependencies() {}

    @Unique private static long homebrewfixes$fast;
    @Unique private static boolean homebrewfixes$warned;

    @Unique
    private void homebrewfixes$clean() { removeInvalidDependencies(); }

    @Inject(method = "verifyDependencies(Z)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void homebrewfixes$verifyOnce(boolean autofix, CallbackInfoReturnable<Boolean> cir) {
        Quest self = (Quest) (Object) this;
        try {
            Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            Deque<QuestObject> todo = new ArrayDeque<>();
            homebrewfixes$clean();
            seen.add(self);
            todo.addAll(dependencies);
            while (!todo.isEmpty()) {
                QuestObject o = todo.pop();
                if (o == self) return;              // loop: the original method reports and repairs it
                if (!seen.add(o)) continue;
                if (o instanceof Quest) {
                    QuestVerifyDependenciesMixin q = (QuestVerifyDependenciesMixin) (Object) o;
                    q.homebrewfixes$clean();
                    todo.addAll(q.dependencies);
                } else if (o instanceof Chapter) {
                    todo.addAll(((Chapter) o).quests);
                }
            }
            homebrewfixes$fast++;
            cir.setReturnValue(true);
        } catch (Throwable t) {
            if (!homebrewfixes$warned) {
                homebrewfixes$warned = true;
                HBState.LOG.warn("[F12] fast dependency check failed ({}), using FTB Quests' own check", t.toString());
            }
        }
    }
}
