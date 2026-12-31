package homebrewfixes;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.*;

/** Turns each mixin on/off from config/homebrewfixes.cfg and logs every fix that gets applied. */
public class HBMixinPlugin implements IMixinConfigPlugin {
    private static final Map<String, String> KEYS = new HashMap<>();
    static {
        KEYS.put("AddonHandlerMixin", "animania.advancementsOncePerStart");
        KEYS.put("ChunkLoaderManagerMixin", "buildcraft.rebindTicketsFix");
        KEYS.put("TileQuarryIdleMixin", "buildcraft.quarryIdleRelease");
        KEYS.put("TileQuarryUnloadMixin", "buildcraft.quarryChunkUnloadCleanup");
        KEYS.put("PipeFlowFluidsFlowMixin", "buildcraft.fluidPipeFix");
        KEYS.put("PipeFlowFluidsSectionAccessor", "buildcraft.fluidPipeFix");
        KEYS.put("NetworkDispatcherLoginOrderMixin", "forge.loginOrderFix");
        KEYS.put("RuinsModMixin", "ruins.skipDisallowedDimensions");
        KEYS.put("PigtificateVillageManagerMixin", "netherex.skipEmptyVillageDataLookups");
        KEYS.put("NyxEventsMixin", "hyxcate.skipChunkLoadPacketWithoutMeteor");
        KEYS.put("SyncHandlerMixin", "simplyjetpacks.dropDeadPlayerKeyStates");
        KEYS.put("PluginEntityHooksMixin", "fluidlogged.collisionWithoutChunkCache");
        KEYS.put("QuestVerifyDependenciesMixin", "ftbquests.fastDependencyCheck");
        KEYS.put("EnderLiquidConduitNetworkStepMixin", "enderio.fluidDepositSteps");
        KEYS.put("ClientPacketWorldGuardMixin", "weaponmaster.clientPacketWorldGuard");
        KEYS.put("CoverEdgeCullMixin", "thermaldynamics.coverEdgeCulling");
        KEYS.put("TileGridCoverLightMixin", "thermaldynamics.coverLight");
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        String key = KEYS.get(simple);
        if (key == null) return false;
        boolean on = HBConfig.enabled(key);
        if (!on) HBState.LOG.info("Fix {} is turned off in homebrewfixes.cfg ({}=false)", simple, key);
        return on;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        HBState.LOG.info("Applied fix {} to {}", mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1), targetClassName);
    }
}
