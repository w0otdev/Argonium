package dev.w00t.argonium;

import dev.w00t.argonium.config.tuner.ModTweakCatalog;
import dev.w00t.argonium.config.tuner.ModTweakSpec;
import net.fabricmc.loader.api.FabricLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class W00tCompat {
    private static final Set<String> CORE_BADGE_MOD_IDS = Set.of(
            "lithium",
            "entityculling",
            "immediatelyfast",
            "xaerominimap",
            "bettergrass",
            "my_totem_doll",
            "immersive_optimization",
            "explosionoverhaul",
            "sodium"
    );
    private static final String BETTERGRASS_SPRITE_CALC = "dev/ultimatchamp/bettergrass/util/SpriteCalculator.class";
    private static final String XAERO_MINIMAP_PIP = "xaero/hud/minimap/render/MinimapPipRenderer.class";
    private static final String XAERO_DYNAMIC_BUFFER = "xaero/lib/client/graphics/DynamicImmediateGpuBuffer.class";
    private static final String XAERO_WORLDMAP_PROCESSOR = "xaero/map/MapProcessor.class";
    private static final String XAERO_CLIENT_CONFIG_MGR = "xaero/lib/client/config/ClientConfigManager.class";
    private static final String SODIUM_WORLD_RENDERER = "net/caffeinemc/mods/sodium/client/render/SodiumWorldRenderer.class";
    private static final String DSURROUND_EXTENDED_VIEW_FOG = "org/orecruncher/dsurround/processing/fog/ExtendedViewFog.class";
    private static final String XAERO_MINIMAP_WRITER = "xaero/common/minimap/write/MinimapWriter.class";
    private static final String XAERO_BLOCK_COLOR_UTILS = "xaero/lib/client/level/block/BlockTextureColorUtils.class";
    private static final String LITEMATICA_RENDER_HANDLER = "fi/dy/masa/litematica/event/RenderHandler.class";
    private static final String XAERO_WORLDMAP_WRITER = "xaero/map/MapWriter.class";
    private static final String VCRAFT_ARMOR_HUD = "com/vcraft/reborn/client/hud/overlay/ArmorHudRenderer.class";

    private W00tCompat() {}

    public static boolean isLoaded(String modId) {
        try {
            return FabricLoader.getInstance().isModLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasEntityCulling() {
        return isLoaded("entityculling");
    }

    public static boolean hasBetterGrassify() {
        if (!isLoaded("bettergrass")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(BETTERGRASS_SPRITE_CALC) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasSpatialGui() {
        return isLoaded("spatial_gui");
    }

    public static boolean hasXaeroMinimap() {
        return isLoaded("xaerominimap");
    }

    public static boolean hasXaeroMinimapPip() {
        if (!hasXaeroMinimap()) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_MINIMAP_PIP) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroDynamicBuffer() {
        if (!isLoaded("xaerolib")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_DYNAMIC_BUFFER) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroWorldMapProcessor() {
        if (!isLoaded("xaeroworldmap")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_WORLDMAP_PROCESSOR) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroClientConfigManager() {
        if (!isLoaded("xaerolib")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_CLIENT_CONFIG_MGR) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroMinimapWriter() {
        if (!hasXaeroMinimap()) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_MINIMAP_WRITER) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroBlockColorUtils() {
        if (!isLoaded("xaerolib")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_BLOCK_COLOR_UTILS) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasLitematicaRenderHandler() {
        if (!isLoaded("litematica")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(LITEMATICA_RENDER_HANDLER) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasXaeroWorldMapWriter() {
        if (!isLoaded("xaeroworldmap")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(XAERO_WORLDMAP_WRITER) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasVcraftArmorHud() {
        if (!isLoaded("vcraft-reborn")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(VCRAFT_ARMOR_HUD) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasSodium() {
        return isLoaded("sodium");
    }

    public static boolean hasExternalMeshMod() {
        return isLoaded("meshelium");
    }

    public static boolean hasSodiumWorldRenderer() {
        if (!isLoaded("sodium")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(SODIUM_WORLD_RENDERER) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasImmediatelyFast() {
        return isLoaded("immediatelyfast");
    }

    public static boolean hasMyTotemDoll() {
        return isLoaded("my_totem_doll");
    }

    public static boolean hasLithium() {
        return isLoaded("lithium");
    }

    public static boolean hasAudioThrottle() {
        return isLoaded("audiothrottle");
    }

    public static boolean hasImmersiveOptimization() {
        return isLoaded("immersive_optimization");
    }

    public static boolean hasPearlOptimizer() {
        return isLoaded("pearloptimizer") || isLoaded("pearloptimizer_bundle");
    }

    public static boolean hasExplosionOverhaul() {
        return isLoaded("explosionoverhaul");
    }

    public static boolean hasSnappyBlocks() {
        return isLoaded("snappy_blocks");
    }

    public static boolean hasDSurroundExtendedViewFog() {
        if (!isLoaded("dsurround")) {
            return false;
        }
        try {
            ClassLoader cl = W00tCompat.class.getClassLoader();
            return cl != null && cl.getResource(DSURROUND_EXTENDED_VIEW_FOG) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasFogModConflict() {
        return isLoaded("simplefog") || isLoaded("dsurround");
    }

    public static String formatCompatBadge() {
        List<String> linked = new ArrayList<>();
        if (hasLithium()) linked.add("Lithium");
        if (hasEntityCulling()) linked.add("EntityCulling");
        if (hasImmediatelyFast()) linked.add("ImmediatelyFast");
        if (hasSpatialGui()) linked.add("SpatialGUI");
        if (hasXaeroMinimap()) linked.add("Xaero");
        if (hasAudioThrottle()) linked.add("AudioThrottle");
        if (hasBetterGrassify()) linked.add("BetterGrassifyFix");
        if (hasMyTotemDoll()) linked.add("MyTotemDoll");
        if (hasImmersiveOptimization()) linked.add("ImmersiveOpt");
        if (hasPearlOptimizer()) linked.add("PearlOptimizer");
        if (hasExplosionOverhaul()) linked.add("ExplosionOverhaul");
        if (dev.w00t.argonium.config.W00tConfig.get().isMeshShaderTerrainEnabled() && !hasExternalMeshMod()) {
            linked.add(hasSodium() ? "MeshShader+Sodium" : "MeshShader");
        }
        int extraTuned = 0;
        for (ModTweakSpec spec : ModTweakCatalog.loadedSpecs(W00tCompat::isLoaded)) {
            if (!CORE_BADGE_MOD_IDS.contains(spec.id())) {
                extraTuned++;
            }
        }
        if (extraTuned > 0) {
            linked.add(linked.isEmpty() ? "Tuned: " + extraTuned + " mods" : "+" + extraTuned + " tuned mods");
        }
        return linked.isEmpty() ? "Standalone" : "Compat: " + String.join(", ", linked);
    }
}
