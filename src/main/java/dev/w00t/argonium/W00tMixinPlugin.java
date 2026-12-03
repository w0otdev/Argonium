package dev.w00t.argonium;

import dev.w00t.argonium.config.W00tConfig;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class W00tMixinPlugin implements IMixinConfigPlugin {
    private static final Map<String, Predicate<W00tConfig>> MIXIN_GUARDS = Map.ofEntries(
            Map.entry("VulkanUboPreallocMixin", c -> c.clientRendering),
            Map.entry("DynamicFpsTrackerMixin", c -> c.dynamicFps),
            Map.entry("MinimizedRenderSkipMixin", c -> c.dynamicFps),
            Map.entry("HudCacheStateMixin", c -> true),
            Map.entry("HudCacheGuiMixin", c -> true),
            Map.entry("HudCacheRendererMixin", c -> true),
            Map.entry("EntityRenderDispatcherMixin", c -> c.clientRendering),
            Map.entry("EntityRendererLodMixin", c -> c.clientRendering),
            Map.entry("LivingEntityLayerLodMixin", c -> c.clientRendering),
            Map.entry("ItemMeshLodMixin", c -> c.clientRendering),
            Map.entry("BlockEntityRenderDispatcherMixin", c -> c.clientRendering),
            Map.entry("ClientMobTickLodMixin", c -> c.clientRendering),
            Map.entry("ParticleLightCacheMixin", c -> c.clientRendering),
            Map.entry("ParticleQuadScratchMixin", c -> c.clientRendering),
            Map.entry("ParticlePosAccessor", c -> c.clientRendering && W00tCompat.hasSodiumWorldRenderer()),
            Map.entry("ParticleSectionCullingMixin", c -> c.clientRendering && W00tCompat.hasSodiumWorldRenderer()),
            Map.entry("BlockEntityLightCacheMixin", c -> c.clientRendering),
            Map.entry("EntityLightCacheMixin", c -> c.clientRendering),
            Map.entry("FontWidthCacheMixin", c -> c.clientRendering),
            Map.entry("XaeroMinimapPipThrottleMixin", c -> c.clientRendering && W00tCompat.hasXaeroMinimapPip()),
            Map.entry("XaeroMinimapWriterThrottleMixin", c -> c.clientRendering && W00tCompat.hasXaeroMinimapWriter()),
            Map.entry("XaeroWorldMapThrottleMixin", c -> c.clientRendering && W00tCompat.hasXaeroWorldMapProcessor()),
            Map.entry("XaeroWorldMapWriterBudgetMixin", c -> c.clientRendering && W00tCompat.hasXaeroWorldMapWriter()),
            Map.entry("XaeroConfigCacheMixin", c -> c.clientRendering && W00tCompat.hasXaeroClientConfigManager()),
            Map.entry("XaeroBlockColorFastMapMixin", c -> c.clientRendering && W00tCompat.hasXaeroBlockColorUtils()),
            Map.entry("XaeroImmediateBufferPreallocMixin", c -> c.clientRendering && W00tCompat.hasXaeroDynamicBuffer()),
            Map.entry("LitematicaIdleSkipMixin", c -> c.clientRendering && W00tCompat.hasLitematicaRenderHandler()),
            Map.entry("VcraftArmorHudCacheMixin", c -> c.clientRendering && W00tCompat.hasVcraftArmorHud()),
            Map.entry("PacketProcessorBudgetMixin", c -> c.clientRendering),
            Map.entry("IntegratedViewDistanceInitMixin", c -> c.clientRendering),
            Map.entry("IntegratedServerInitMixin", c -> c.clientRendering),
            Map.entry("ChunkBatchWarmupMixin", c -> c.clientRendering),
            Map.entry("AnimateTickThrottleMixin", c -> c.clientRendering),
            Map.entry("ModelHiddenFaceCullingMixin", c -> c.clientRendering),
            Map.entry("AudioEarlyCullingMixin", c -> c.audioOptimization),
            Map.entry("BetterGrassifyAirSpriteFixMixin", c -> c.clientRendering && W00tCompat.hasBetterGrassify()),
            Map.entry("FogRendererSanitizerMixin", c -> c.clientRendering),
            Map.entry("DSurroundExtendedFogFixMixin", c -> c.clientRendering && W00tCompat.hasDSurroundExtendedViewFog()),
            Map.entry("PipTextureBoundsGuardMixin", c -> true),
            Map.entry("PipGuiRendererGuardMixin", c -> true),
            Map.entry("CraftingMenuRecipeCacheMixin", c -> c.serverOptimizations),
            Map.entry("InventoryMenuRecipeCacheMixin", c -> c.serverOptimizations),
            Map.entry("CrafterRecipeCacheSizeMixin", c -> c.serverOptimizations),
            Map.entry("FurnaceNegativeRecipeCacheMixin", c -> c.serverOptimizations),
            Map.entry("ItemEntityAccessor", c -> c.serverOptimizations),
            Map.entry("ItemEntityOptMixin", c -> c.serverOptimizations),
            Map.entry("DropPreMergeMixin", c -> c.serverOptimizations),
            Map.entry("GroundedArrowOptMixin", c -> c.serverOptimizations),
            Map.entry("EntityCollisionCapMixin", c -> c.serverOptimizations),
            Map.entry("VillagerLobotomizerMixin", c -> c.serverOptimizations),
            Map.entry("PathFailBackoffMixin", c -> c.serverOptimizations),
            Map.entry("SpecialDatesCacheMixin", c -> c.serverOptimizations),
            Map.entry("IdleSignTickerMixin", c -> c.serverOptimizations),
            Map.entry("FallingBlockBurstLimiterMixin", c -> c.serverOptimizations),
            Map.entry("FluidTickBurstLimiterMixin", c -> c.serverOptimizations),
            Map.entry("LocalChunkSendPacerMixin", c -> c.serverOptimizations),
            Map.entry("ServerPlayerDimensionWarmupMixin", c -> c.serverOptimizations),
            Map.entry("PlayerListDimensionWarmupMixin", c -> c.serverOptimizations),
            Map.entry("DimensionLoadSpeedMixin", c -> c.clientRendering),
            Map.entry("DimensionLoadingScreenMixin", c -> c.clientRendering),
            Map.entry("DimensionRespawnPacketMixin", c -> c.clientRendering),
            Map.entry("DimensionTransitionOverlayMixin", c -> c.clientRendering),
            Map.entry("DimensionPostPassMixin", c -> c.clientRendering),
            Map.entry("DimensionPostEffectMixin", c -> c.clientRendering),
            Map.entry("AbstractArrowAccessor", c -> true),
            Map.entry("ProjectileOwnerCheckOptMixin", c -> c.serverOptimizations),
            Map.entry("CushionOptMixin", c -> c.serverOptimizations),
            Map.entry("RespawnAnchorOptMixin", c -> c.serverOptimizations),
            Map.entry("CushionRendererOptMixin", c -> c.clientRendering),
            Map.entry("ArrowParticleOptMixin", c -> c.clientRendering),
            Map.entry("AbstractArrowParticleOptMixin", c -> c.clientRendering),
            Map.entry("FireworkParticleOptMixin", c -> c.clientRendering),
            Map.entry("HurtingProjectileParticleOptMixin", c -> c.clientRendering),
            Map.entry("ThrowableItemPredictMixin", c -> c.clientPrediction),
            Map.entry("BowPredictMixin", c -> c.clientPrediction),
            Map.entry("CrossbowPredictMixin", c -> c.clientPrediction),
            Map.entry("TridentPredictMixin", c -> c.clientPrediction),
            Map.entry("FireworkPredictMixin", c -> c.clientPrediction),
            Map.entry("PredictedProjectileHitMixin", c -> c.clientPrediction),
            Map.entry("CushionItemPredictMixin", c -> c.clientPrediction),
            Map.entry("CushionPickableMixin", c -> c.clientPrediction),
            Map.entry("MultiPlayerGameModePredictMixin", c -> c.clientPrediction),
            Map.entry("RespawnAnchorClientMixin", c -> c.clientRendering || c.clientPrediction),
            Map.entry("ClientPredictionPacketMixin", c -> c.clientRendering || c.clientPrediction),
            Map.entry("ClientPredictionTickMixin", c -> c.clientPrediction)
    );

    @Override
    public void onLoad(String mixinPackage) {
        W00tConfig.get();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        int lastDot = mixinClassName.lastIndexOf('.');
        String simpleName = lastDot >= 0 ? mixinClassName.substring(lastDot + 1) : mixinClassName;
        Predicate<W00tConfig> guard = MIXIN_GUARDS.get(simpleName);
        if (guard == null) {
            return true;
        }
        return guard.test(W00tConfig.get());
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
