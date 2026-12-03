package dev.w00t.argonium.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class W00tConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("argonium");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile W00tConfig instance;

    public W00tProfile preset = W00tProfile.BALANCED;
    public boolean clientRendering = true;
    public boolean meshShaderTerrain = true;
    public boolean dynamicFps = true;
    public boolean audioOptimization = true;
    public boolean serverOptimizations = true;
    public boolean clientPrediction = true;
    public boolean autoTuneModConfigs = true;

    public record CategoryOption(
            String key,
            String label,
            String tooltip,
            Function<W00tConfig, Boolean> getter,
            BiConsumer<W00tConfig, Boolean> setter
    ) {}

    public static final List<CategoryOption> CATEGORIES = List.of(
            new CategoryOption(
                    "client",
                    "Client & Render",
                    "Vulkan UBO, HUD/minimap/font/particle light caches, Entity/BE/Item LOD, client mob & ambient tick throttle, 3D model culling",
                    c -> c.clientRendering,
                    (c, v) -> c.clientRendering = v
            ),
            new CategoryOption(
                    "mesh",
                    "Vulkan Mesh Shaders",
                    "VK_EXT_mesh_shader terrain rendering + GPU Visibility & Occlusion Culling (works with Sodium 0.9.2/0.9.3; requires Vulkan + restart)",
                    c -> c.meshShaderTerrain,
                    (c, v) -> c.meshShaderTerrain = v
            ),
            new CategoryOption(
                    "fps",
                    "Dynamic FPS",
                    "Throttle FPS when unfocused or minimized and skip world rendering when minimized",
                    c -> c.dynamicFps,
                    (c, v) -> c.dynamicFps = v
            ),
            new CategoryOption(
                    "audio",
                    "Audio Early Culling",
                    "Drop out-of-range or effectively silent sounds before OpenAL channel allocation",
                    c -> c.audioOptimization,
                    (c, v) -> c.audioOptimization = v
            ),
            new CategoryOption(
                    "server",
                    "Server & Tick",
                    "Recipe/furnace/crafter cache, drop pre-merge, fluid/falling burst smoother, pickup & villager throttle, collision/arrow/sign opt",
                    c -> c.serverOptimizations,
                    (c, v) -> c.serverOptimizations = v
            ),
            new CategoryOption(
                    "prediction",
                    "Low-Latency Prediction",
                    "Instant client-side prediction for projectiles, cushions, and respawn anchors on multiplayer servers",
                    c -> c.clientPrediction,
                    (c, v) -> c.clientPrediction = v
            ),
            new CategoryOption(
                    "autotune",
                    "Auto-Tune Mod Configs",
                    "Auto-tune 135+ popular mods (Sodium, C2ME, ModernFix, Iris, Distant Horizons, BadOptimizations, Xaero, Particle Core, Sound Physics, VMP & more) at preLaunch",
                    c -> c.autoTuneModConfigs,
                    (c, v) -> c.autoTuneModConfigs = v
            )
    );

    public static W00tProfile recommendedProfile(int logicalProcessors, long maxHeapBytes) {
        if (logicalProcessors <= 6 || (maxHeapBytes > 0 && maxHeapBytes <= 3L * 1024L * 1024L * 1024L)) {
            return W00tProfile.PERFORMANCE;
        }
        return W00tProfile.BALANCED;
    }

    public W00tProfile profile() {
        return this.preset != null ? this.preset : W00tProfile.BALANCED;
    }

    public boolean isVulkanUboEnabled() {
        return clientRendering;
    }

    public boolean isMeshShaderTerrainEnabled() {
        return meshShaderTerrain;
    }

    public boolean isDynamicFpsEnabled() {
        return dynamicFps;
    }

    public boolean isMinimizedSkipEnabled() {
        return dynamicFps && profile().skipMinimizedWorld;
    }

    public boolean isHudCachingEnabled() {
        return clientRendering && profile().hudCache;
    }

    public boolean isEntityRenderOptEnabled() {
        return clientRendering && !profile().strictVanillaParity;
    }

    public boolean isBlockEntityRenderOptEnabled() {
        return clientRendering && !profile().strictVanillaParity;
    }

    public boolean isFontWidthCacheEnabled() {
        return clientRendering;
    }

    public boolean isAnimateTickOptEnabled() {
        return clientRendering && !profile().strictVanillaParity;
    }

    public boolean isParticleLightCacheEnabled() {
        return clientRendering;
    }

    public boolean isMinimapPipThrottleEnabled() {
        return clientRendering;
    }

    public boolean isClientMobTickLodEnabled() {
        return clientRendering && !profile().strictVanillaParity;
    }

    public boolean isModelCullingEnabled() {
        return clientRendering;
    }

    public boolean isAudioCullingEnabled() {
        return audioOptimization;
    }

    public boolean isBetterGrassFixEnabled() {
        return clientRendering;
    }

    public boolean isDimensionTransitionFxEnabled() {
        return clientRendering && !profile().strictVanillaParity;
    }

    public boolean isRecipeOptEnabled() {
        return serverOptimizations;
    }

    public boolean isItemOptEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isDropPreMergeEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isPickupThrottleEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isArrowOptEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isCollisionCapEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isVillagerLobotomizerEnabled() {
        return serverOptimizations && profile().villagerLobotomizer;
    }

    public boolean isPathBackoffEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isSpecialDatesCacheEnabled() {
        return serverOptimizations;
    }

    public boolean isIdleSignOptEnabled() {
        return serverOptimizations;
    }

    public boolean isFallingBlockLimiterEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isFluidBurstLimiterEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isClientPredictionEnabled() {
        return clientPrediction && !profile().strictVanillaParity;
    }

    public boolean isProjectileOptEnabled() {
        return serverOptimizations && !profile().strictVanillaParity;
    }

    public boolean isCushionOptEnabled() {
        return serverOptimizations;
    }

    public boolean isRespawnAnchorOptEnabled() {
        return serverOptimizations;
    }

    public boolean isAutoTuneModConfigsEnabled() {
        return autoTuneModConfigs;
    }

    public W00tProfile cyclePreset() {
        this.preset = profile().next();
        save();
        triggerAutoTuneIfRuntime();
        return this.preset;
    }

    public boolean setPreset(String raw) {
        W00tProfile parsed = W00tProfile.parse(raw);
        if (parsed == null) {
            return false;
        }
        this.preset = parsed;
        save();
        triggerAutoTuneIfRuntime();
        return true;
    }

    public boolean setCategory(String key, boolean value) {
        for (CategoryOption opt : CATEGORIES) {
            if (opt.key().equalsIgnoreCase(key)) {
                opt.setter().accept(this, value);
                save();
                if ("autotune".equalsIgnoreCase(opt.key()) && value) {
                    triggerAutoTuneIfRuntime();
                }
                return true;
            }
        }
        return false;
    }

    public void resetDefaults() {
        this.preset = W00tProfile.BALANCED;
        this.clientRendering = true;
        this.meshShaderTerrain = true;
        this.dynamicFps = true;
        this.audioOptimization = true;
        this.serverOptimizations = true;
        this.clientPrediction = true;
        this.autoTuneModConfigs = true;
        save();
        triggerAutoTuneIfRuntime();
    }

    private void triggerAutoTuneIfRuntime() {
        if (!this.autoTuneModConfigs || resolveDefaultPath() == null) {
            return;
        }
        try {
            CompanionConfigTuner.runAutoTune(this);
        } catch (Throwable ignored) {
        }
    }

    public void sanitize() {
        if (this.preset == null) {
            this.preset = W00tProfile.BALANCED;
        }
    }

    public static W00tConfig get() {
        W00tConfig current = instance;
        if (current == null) {
            synchronized (W00tConfig.class) {
                current = instance;
                if (current == null) {
                    current = loadDefault();
                    instance = current;
                }
            }
        }
        return current;
    }

    public static synchronized W00tConfig reload() {
        W00tConfig loaded = loadDefault();
        instance = loaded;
        return loaded;
    }

    public static void setInstanceForTest(W00tConfig cfg) {
        instance = cfg;
    }

    private static Path resolveDefaultPath() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("argonium.json");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static W00tConfig loadDefault() {
        Path path = resolveDefaultPath();
        if (path == null) {
            return new W00tConfig();
        }
        return loadFromPath(path);
    }

    public static W00tConfig loadFromPath(Path path) {
        W00tConfig config = new W00tConfig();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                W00tConfig parsed = GSON.fromJson(reader, W00tConfig.class);
                if (parsed != null) {
                    config = parsed;
                }
            } catch (Exception e) {
                LOGGER.warn("[Argonium] Failed to read config at {}, using defaults", path, e);
            }
        } else {
            config.preset = recommendedProfile(
                    Runtime.getRuntime().availableProcessors(),
                    Runtime.getRuntime().maxMemory());
        }
        config.sanitize();
        saveToPath(config, path);
        return config;
    }

    public void save() {
        sanitize();
        Path path = resolveDefaultPath();
        if (path != null) {
            saveToPath(this, path);
        }
    }

    public static void saveToPath(W00tConfig config, Path path) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("[Argonium] Failed to save config to {}", path, e);
        }
    }
}
