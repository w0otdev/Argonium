package dev.w00t.argonium.config;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tMod;
import dev.w00t.argonium.config.tuner.ConfigFormatEditors;
import dev.w00t.argonium.config.tuner.ModTweakCatalog;
import dev.w00t.argonium.config.tuner.ModTweakSpec;
import dev.w00t.argonium.config.tuner.TuneContext;
import dev.w00t.argonium.config.tuner.TuneOutcome;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public final class CompanionConfigTuner {
    private static volatile TuneReport lastReport = new TuneReport(0, 0, 0, List.of());

    public record HardwareBudget(
            int logicalProcessors,
            int sodiumThreads,
            int c2meParallelism,
            int c2meMaxConcurrentLoads,
            int c2meChunkSendPct,
            int xaeroMapWritingDistance,
            float xaeroMinimapFpsLimit,
            int entityCullingTracingDistance,
            int entityCullingSleepDelay,
            String moreCullingLeavesMode,
            int moreCullingLeavesAmount,
            int particleMaxPerSheet,
            double particleDistMultiplier,
            double particleReduceAllChance,
            boolean nexoraDisableWorldScans,
            boolean nexoraReduceParticleCaps
    ) {}

    public record TuneReport(
            int modsScanned,
            int filesChanged,
            int keysChanged,
            List<String> details
    ) {
        public String formatShort() {
            if (filesChanged == 0) {
                return "All " + modsScanned + " companion configs already optimal";
            }
            String fileSummary;
            if (details.size() <= 8) {
                fileSummary = String.join(", ", details);
            } else {
                fileSummary = String.join(", ", details.subList(0, 8))
                        + ", +" + (details.size() - 8) + " more";
            }
            return "Auto-tuned " + filesChanged + " files (" + keysChanged + " keys): " + fileSummary;
        }
    }

    private CompanionConfigTuner() {}

    public static HardwareBudget computeBudget(int logicalProcessors, W00tProfile preset) {
        W00tProfile effective = preset != null ? preset : W00tProfile.BALANCED;
        int logical = Math.max(2, logicalProcessors);
        int physical = Math.max(2, logical / 2);
        int sodiumThreads = Math.clamp((physical * 3) / 4, 2, 8);
        int c2meParallelism = Math.clamp(physical - 2, 2, 8);
        int c2mePerfLoads = Math.clamp(physical * 4, 16, 32);

        return switch (effective) {
            case PERFORMANCE -> new HardwareBudget(
                    logical, sodiumThreads, c2meParallelism,
                    c2mePerfLoads, 200, 4, 20.0f, 48, 15,
                    "\"DEPTH\"", 1, 2048, 0.55, 0.25, true, true
            );
            case ULTRA_SAFE -> new HardwareBudget(
                    logical, sodiumThreads, c2meParallelism,
                    32, 250, -1, 60.0f, 64, 10,
                    "\"DEFAULT\"", 2, 16384, 1.0, 0.0, false, false
            );
            case BALANCED -> new HardwareBudget(
                    logical, sodiumThreads, c2meParallelism,
                    24, 200, 6, 30.0f, 64, 10,
                    "\"DEPTH\"", 1, 4096, 0.7, 0.0, true, false
            );
        };
    }

    public static int supportedModCount() {
        return ModTweakCatalog.count();
    }

    public static List<ModTweakSpec> supportedMods() {
        return ModTweakCatalog.all();
    }

    public static List<ModTweakSpec> detectedMods() {
        return ModTweakCatalog.loadedSpecs(W00tCompat::isLoaded);
    }

    public static TuneReport getLastReport() {
        return lastReport;
    }

    public static TuneReport runAutoTune(W00tConfig config) {
        if (config == null || !config.isAutoTuneModConfigsEnabled()) {
            TuneReport skipped = new TuneReport(0, 0, 0, List.of("disabled"));
            lastReport = skipped;
            return skipped;
        }
        return runAutoTuneNow(config);
    }

    public static TuneReport runAutoTuneNow(W00tConfig config) {
        W00tProfile preset = config != null ? config.profile() : W00tProfile.BALANCED;
        Path configDir;
        try {
            configDir = FabricLoader.getInstance().getConfigDir();
        } catch (Throwable ignored) {
            TuneReport empty = new TuneReport(0, 0, 0, List.of());
            lastReport = empty;
            return empty;
        }
        TuneReport report = tuneAll(
                configDir,
                preset,
                Runtime.getRuntime().availableProcessors(),
                W00tCompat::isLoaded
        );
        lastReport = report;
        W00tMod.LOGGER.info("[Argonium] Companion auto-tuner ({}, {} mods supported): {}",
                preset.name(), ModTweakCatalog.count(), report.formatShort());
        return report;
    }

    public static TuneReport tuneAll(
            Path configDir,
            W00tProfile preset,
            int logicalProcessors,
            Predicate<String> isModLoaded
    ) {
        Objects.requireNonNull(configDir, "configDir");
        Objects.requireNonNull(isModLoaded, "isModLoaded");

        W00tProfile effectivePreset = preset != null ? preset : W00tProfile.BALANCED;
        HardwareBudget budget = computeBudget(logicalProcessors, effectivePreset);
        TuneContext ctx = new TuneContext(effectivePreset, budget, logicalProcessors, isModLoaded);

        int modsScanned = 0;
        int filesChanged = 0;
        int keysChanged = 0;
        List<String> details = new ArrayList<>();

        for (ModTweakSpec spec : ModTweakCatalog.all()) {
            if (!spec.isLoaded(isModLoaded)) {
                continue;
            }
            TuneOutcome outcome = spec.action().tune(configDir, ctx);
            if (outcome.configFound()) {
                modsScanned++;
            }
            if (outcome.filesChanged() > 0) {
                filesChanged += outcome.filesChanged();
                keysChanged += outcome.keysChanged();
                details.addAll(outcome.changedFiles());
            }
        }

        Path gameDir = configDir.getParent();
        if (gameDir != null) {
            Path optionsPath = gameDir.resolve("options.txt");
            if (Files.isRegularFile(optionsPath)) {
                modsScanned++;
                TuneOutcome optOutcome = tuneVanillaOptions(optionsPath);
                if (optOutcome.filesChanged() > 0) {
                    filesChanged += optOutcome.filesChanged();
                    keysChanged += optOutcome.keysChanged();
                    details.addAll(optOutcome.changedFiles());
                }
            }
        }

        return new TuneReport(modsScanned, filesChanged, keysChanged, List.copyOf(details));
    }

    private static TuneOutcome tuneVanillaOptions(Path path) {
        return ConfigFormatEditors.editLines(path, "options.txt", (input, output) -> {
            boolean mipmapZero = false;
            for (String line : input) {
                if ("mipmapLevels:0".equals(line.trim())) {
                    mipmapZero = true;
                    break;
                }
            }
            if (!mipmapZero) {
                return 0;
            }
            int changed = 0;
            for (String line : input) {
                String trimmed = line.trim();
                if (trimmed.startsWith("textureFiltering:")) {
                    String current = trimmed.substring("textureFiltering:".length()).trim();
                    if (!"0".equals(current)) {
                        output.add("textureFiltering:0");
                        changed++;
                        continue;
                    }
                }
                output.add(line);
            }
            return changed;
        });
    }
}
