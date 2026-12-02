package dev.w00t.argonium.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public final class CompanionConfigTuner {
    private static final Gson PRETTY_GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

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
            return "Auto-tuned " + filesChanged + " files (" + keysChanged + " keys): " + String.join(", ", details);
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
        W00tMod.LOGGER.info("[Argonium] Companion auto-tuner ({}): {}", preset.name(), report.formatShort());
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

        HardwareBudget budget = computeBudget(logicalProcessors, preset);
        int modsScanned = 0;
        int filesChanged = 0;
        int keysChanged = 0;
        List<String> details = new ArrayList<>();

        if (isModLoaded.test("sodium")) {
            modsScanned++;
            int changed = tuneSodiumOptions(configDir.resolve("sodium-options.json"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("sodium-options.json");
            }
        }

        if (isModLoaded.test("c2me")) {
            modsScanned++;
            int changed = tuneC2meConfig(configDir.resolve("c2me.toml"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("c2me.toml");
            }
        }

        if (isModLoaded.test("modernfix")) {
            modsScanned++;
            int changed = tuneModernFix(configDir.resolve("modernfix-mixins.properties"), isModLoaded.test("lithium"));
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("modernfix-mixins.properties");
            }
        }

        if (isModLoaded.test("xaeroworldmap")) {
            modsScanned++;
            int changed = tuneXaeroWorldMap(configDir.resolve("xaeroworldmap.txt"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("xaeroworldmap.txt");
            }
        }

        if (isModLoaded.test("xaeroplus")) {
            modsScanned++;
            int changed = tuneXaeroPlus(configDir.resolve("xaeroplus.txt"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("xaeroplus.txt");
            }
        }

        if (isModLoaded.test("immediatelyfast")) {
            modsScanned++;
            int changed = tuneImmediatelyFast(configDir.resolve("immediatelyfast.json"));
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("immediatelyfast.json");
            }
        }

        if (isModLoaded.test("entityculling")) {
            modsScanned++;
            int changed = tuneEntityCulling(configDir.resolve("entityculling.json"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("entityculling.json");
            }
        }

        if (isModLoaded.test("moreculling")) {
            modsScanned++;
            int changed = tuneMoreCulling(configDir.resolve("moreculling.toml"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("moreculling.toml");
            }
        }

        if (isModLoaded.test("particle_core")) {
            modsScanned++;
            int changed = tuneParticleCore(configDir.resolve("particle_core_config.toml"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("particle_core_config.toml");
            }
        }

        if (isModLoaded.test("vcraft-reborn")) {
            modsScanned++;
            int changed = tuneNexora(configDir.resolve("nexora-performance.json"), budget);
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("nexora-performance.json");
            }
        }

        if (isModLoaded.test("spark")) {
            modsScanned++;
            int changed = tuneSparkConfig(configDir.resolve("spark").resolve("config.json"));
            if (changed > 0) {
                filesChanged++;
                keysChanged += changed;
                details.add("spark/config.json");
            }
        }

        Path gameDir = configDir.getParent();
        if (gameDir != null) {
            Path optionsPath = gameDir.resolve("options.txt");
            if (Files.isRegularFile(optionsPath)) {
                modsScanned++;
                int changed = tuneVanillaOptions(optionsPath);
                if (changed > 0) {
                    filesChanged++;
                    keysChanged += changed;
                    details.add("options.txt");
                }
            }
        }

        return new TuneReport(modsScanned, filesChanged, keysChanged, List.copyOf(details));
    }

    private static int tuneSodiumOptions(Path path, HardwareBudget budget) {
        JsonObject root = readJsonObject(path);
        if (root == null) {
            return 0;
        }
        JsonElement perfElem = root.get("performance");
        if (perfElem == null || !perfElem.isJsonObject()) {
            return 0;
        }
        JsonObject perf = perfElem.getAsJsonObject();
        int changed = 0;
        changed += setIntIfPresentOrAdd(perf, "chunk_builder_threads", budget.sodiumThreads());
        changed += setStringIfPresentOrAdd(perf, "chunk_build_defer_mode", "ALWAYS");
        changed += setBooleanIfPresent(perf, "use_block_face_culling", true);
        changed += setBooleanIfPresent(perf, "use_fog_occlusion", true);
        changed += setBooleanIfPresent(perf, "use_entity_culling", true);
        changed += setBooleanIfPresent(perf, "animate_only_visible_textures", true);

        if (changed > 0 && writeJsonObject(path, root)) {
            return changed;
        }
        return 0;
    }

    private static int tuneImmediatelyFast(Path path) {
        JsonObject root = readJsonObject(path);
        if (root == null) {
            return 0;
        }
        int changed = 0;
        changed += setBooleanIfPresent(root, "enhanced_batching", true);
        changed += setBooleanIfPresent(root, "font_atlas_resizing", true);
        changed += setBooleanIfPresent(root, "skip_text_translucency_sorting", true);
        changed += setBooleanIfPresent(root, "fast_text_lookup", true);
        changed += setBooleanIfPresent(root, "avoid_redundant_framebuffer_switching", true);
        changed += setBooleanIfPresent(root, "batch_animated_item_updates", true);

        if (changed > 0 && writeJsonObject(path, root)) {
            return changed;
        }
        return 0;
    }

    private static final List<String> ENTITY_CULLING_PROJECTILE_WHITELIST = List.of(
            "minecraft:ender_pearl",
            "minecraft:arrow",
            "minecraft:spectral_arrow",
            "minecraft:trident",
            "minecraft:snowball",
            "minecraft:egg",
            "minecraft:wind_charge",
            "minecraft:breeze_wind_charge",
            "minecraft:splash_potion",
            "minecraft:lingering_potion",
            "minecraft:experience_bottle",
            "minecraft:fireball",
            "minecraft:small_fireball",
            "minecraft:eye_of_ender"
    );

    private static int tuneEntityCulling(Path path, HardwareBudget budget) {
        JsonObject root = readJsonObject(path);
        if (root == null) {
            return 0;
        }
        int changed = 0;
        changed += setBooleanIfPresent(root, "tickCulling", true);
        changed += setBooleanIfPresent(root, "blockEntityFrustumCulling", true);
        changed += setIntIfPresent(root, "tracingDistance", budget.entityCullingTracingDistance());
        changed += setIntIfPresent(root, "sleepDelay", budget.entityCullingSleepDelay());
        changed += ensureStringArrayContains(root, "tickCullingWhitelist", ENTITY_CULLING_PROJECTILE_WHITELIST);

        if (changed > 0 && writeJsonObject(path, root)) {
            return changed;
        }
        return 0;
    }

    private static int tuneMoreCulling(Path path, HardwareBudget budget) {
        Map<String, String> desired = Map.of(
                "leavesCullingMode", budget.moreCullingLeavesMode(),
                "leavesCullingAmount", String.valueOf(budget.moreCullingLeavesAmount()),
                "signTextCulling", "true",
                "rainCulling", "true",
                "useBlockStateCulling", "true",
                "itemFrameMapCulling", "true",
                "useItemFrameLOD", "true",
                "paintingCulling", "true"
        );
        return tuneTopLevelToml(path, desired);
    }

    private static int tuneParticleCore(Path path, HardwareBudget budget) {
        Map<String, String> desired = Map.of(
                "maxParticlesPerSheet", String.valueOf(budget.particleMaxPerSheet()),
                "particleRenderDistanceMultiplier", Double.toString(budget.particleDistMultiplier()),
                "cullingBehavior", "\"AGGRESSIVE\"",
                "reduceAllChance", Double.toString(budget.particleReduceAllChance())
        );
        return tuneTopLevelToml(path, desired);
    }

    private static int tuneNexora(Path path, HardwareBudget budget) {
        JsonObject root = readJsonObject(path);
        if (root == null) {
            return 0;
        }
        int changed = 0;
        changed += setBooleanIfPresent(root, "disableWorldScans", budget.nexoraDisableWorldScans());
        changed += setBooleanIfPresent(root, "reduceParticleCaps", budget.nexoraReduceParticleCaps());
        if (changed > 0 && writeJsonObject(path, root)) {
            return changed;
        }
        return 0;
    }

    private static int tuneSparkConfig(Path path) {
        JsonObject root = readJsonObject(path);
        if (root == null) {
            return 0;
        }
        int changed = setBooleanIfPresent(root, "backgroundProfiler", false);
        if (changed > 0 && writeJsonObject(path, root)) {
            return changed;
        }
        return 0;
    }

    private static int tuneVanillaOptions(Path path) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        boolean mipmapZero = false;
        for (int i = 0; i < limit; i++) {
            if ("mipmapLevels:0".equals(lines[i].trim())) {
                mipmapZero = true;
                break;
            }
        }
        if (!mipmapZero) {
            return 0;
        }

        int changed = 0;
        List<String> out = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("textureFiltering:")) {
                String current = trimmed.substring("textureFiltering:".length()).trim();
                if (!"0".equals(current)) {
                    out.add("textureFiltering:0");
                    changed++;
                    continue;
                }
            }
            out.add(line);
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static int tuneTopLevelToml(Path path, Map<String, String> desired) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        String currentSection = "";
        int changed = 0;
        List<String> out = new ArrayList<>(limit);

        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                out.add(line);
                continue;
            }
            if (trimmed.startsWith("[") && trimmed.endsWith("]") && !trimmed.contains("=")) {
                currentSection = trimmed.substring(1, trimmed.length() - 1).trim();
                out.add(line);
                continue;
            }
            int eqIdx = line.indexOf('=');
            if (!currentSection.isEmpty() || eqIdx < 0) {
                out.add(line);
                continue;
            }
            String key = line.substring(0, eqIdx).trim();
            String targetVal = desired.get(key);
            if (targetVal == null) {
                out.add(line);
                continue;
            }
            String right = line.substring(eqIdx + 1);
            String currentVal = extractTomlValue(right);
            if (targetVal.equals(currentVal)) {
                out.add(line);
                continue;
            }
            String indent = leadingWhitespace(line);
            String inlineComment = extractTomlInlineComment(right);
            out.add(indent + key + " = " + targetVal + (inlineComment.isEmpty() ? "" : " " + inlineComment));
            changed++;
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static int tuneC2meConfig(Path path, HardwareBudget budget) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        String currentSection = "";
        int changed = 0;
        List<String> out = new ArrayList<>(limit);

        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            String trimmed = line.trim();

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                out.add(line);
                continue;
            }
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                currentSection = trimmed.substring(1, trimmed.length() - 1).trim();
                out.add(line);
                continue;
            }

            int eqIdx = line.indexOf('=');
            if (eqIdx < 0) {
                out.add(line);
                continue;
            }

            String left = line.substring(0, eqIdx);
            String key = left.trim();
            String desired = desiredC2meValue(currentSection, key, budget);
            if (desired == null) {
                out.add(line);
                continue;
            }

            String right = line.substring(eqIdx + 1);
            String currentVal = extractTomlValue(right);
            if (desired.equals(currentVal)) {
                out.add(line);
                continue;
            }

            String indent = leadingWhitespace(line);
            String inlineComment = extractTomlInlineComment(right);
            String updated = indent + key + " = " + desired + (inlineComment.isEmpty() ? "" : " " + inlineComment);
            out.add(updated);
            changed++;
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static String desiredC2meValue(String section, String key, HardwareBudget budget) {
        if (section.isEmpty() && "globalExecutorParallelism".equals(key)) {
            return String.valueOf(budget.c2meParallelism());
        }
        if (("clientSideConfig.modifyMaxVDConfig".equals(section)
                || "fixes.clientSideConfig.modifyMaxVDConfig".equals(section))
                && "enableExtRenderDistanceProtocol".equals(key)) {
            return "false";
        }
        if ("noTickViewDistance".equals(section)) {
            return switch (key) {
                case "maxConcurrentChunkLoads" -> String.valueOf(budget.c2meMaxConcurrentLoads());
                case "enableExtRenderDistanceProtocol" -> "false";
                case "chunkSendingSpeedMultiplierPercentage" -> String.valueOf(budget.c2meChunkSendPct());
                default -> null;
            };
        }
        return null;
    }

    private static int tuneModernFix(Path path, boolean hasLithium) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        Map<String, String> desired = new LinkedHashMap<>();
        desired.put("mixin.perf.clear_mixin_classinfo", "false");
        desired.put("mixin.perf.deduplicate_location", "true");
        if (hasLithium) {
            desired.put("mixin.perf.remove_biome_temperature_cache", "false");
        }

        Map<String, Boolean> seen = new LinkedHashMap<>();
        int changed = 0;
        List<String> out = new ArrayList<>(limit + desired.size());

        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                out.add(line);
                continue;
            }
            int eqIdx = trimmed.indexOf('=');
            if (eqIdx <= 0) {
                out.add(line);
                continue;
            }
            String key = trimmed.substring(0, eqIdx).trim();
            String val = trimmed.substring(eqIdx + 1).trim();
            String target = desired.get(key);
            if (target != null) {
                seen.put(key, Boolean.TRUE);
                if (!target.equals(val)) {
                    out.add(key + "=" + target);
                    changed++;
                    continue;
                }
            }
            out.add(line);
        }

        for (Map.Entry<String, String> entry : desired.entrySet()) {
            if (!seen.containsKey(entry.getKey())) {
                out.add(entry.getKey() + "=" + entry.getValue());
                changed++;
            }
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static int tuneXaeroWorldMap(Path path, HardwareBudget budget) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        int changed = 0;
        List<String> out = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            if (line.startsWith("mapWritingDistance:")) {
                String rawVal = line.substring("mapWritingDistance:".length()).trim();
                try {
                    int current = Integer.parseInt(rawVal);
                    int target = budget.xaeroMapWritingDistance();
                    if (target < 0) {
                        if (current >= 0) {
                            out.add("mapWritingDistance:-1");
                            changed++;
                            continue;
                        }
                    } else if (current < 0 || current > target) {
                        out.add("mapWritingDistance:" + target);
                        changed++;
                        continue;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            out.add(line);
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static int tuneXaeroPlus(Path path, HardwareBudget budget) {
        if (!Files.isRegularFile(path)) {
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return 0;
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        Map<String, String> desired = Map.of(
                "[XP] Minimap FPS Limiter:", "true",
                "[XP] Minimap FPS Limit:", String.format(Locale.ROOT, "%.1f", budget.xaeroMinimapFpsLimit()),
                "[XP] Fast Zip Writes:", "true"
        );

        int changed = 0;
        List<String> out = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            String line = lines[i];
            String replacement = null;
            for (Map.Entry<String, String> entry : desired.entrySet()) {
                String prefix = entry.getKey();
                if (line.startsWith(prefix)) {
                    String currentVal = line.substring(prefix.length()).trim();
                    if (!entry.getValue().equals(currentVal)) {
                        replacement = prefix + entry.getValue();
                    }
                    break;
                }
            }
            if (replacement != null) {
                out.add(replacement);
                changed++;
            } else {
                out.add(line);
            }
        }

        if (changed > 0 && writeLinesWithBackup(path, out, lineSep, trailingNewline)) {
            return changed;
        }
        return 0;
    }

    private static JsonObject readJsonObject(Path path) {
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        } catch (Exception e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to parse JSON config {}", path, e);
            return null;
        }
    }

    private static boolean writeJsonObject(Path path, JsonObject obj) {
        try {
            ensureBackup(path);
            Files.writeString(path, PRETTY_GSON.toJson(obj) + "\n", StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to write JSON config {}", path, e);
            return false;
        }
    }

    private static boolean writeLinesWithBackup(Path path, List<String> lines, String lineSep, boolean trailingNewline) {
        try {
            ensureBackup(path);
            String joined = String.join(lineSep, lines) + (trailingNewline ? lineSep : "");
            Files.writeString(path, joined, StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to write config {}", path, e);
            return false;
        }
    }

    private static void ensureBackup(Path path) throws IOException {
        Path bak = path.resolveSibling(path.getFileName().toString() + ".w00t.bak");
        if (!Files.exists(bak) && Files.exists(path)) {
            Files.copy(path, bak, StandardCopyOption.COPY_ATTRIBUTES);
        }
    }

    private static int setBooleanIfPresent(JsonObject obj, String key, boolean desired) {
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isBoolean()) {
            return 0;
        }
        if (cur.getAsBoolean() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    private static int setIntIfPresent(JsonObject obj, String key, int desired) {
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isNumber()) {
            return 0;
        }
        if (cur.getAsInt() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    private static int setIntIfPresentOrAdd(JsonObject obj, String key, int desired) {
        JsonElement cur = obj.get(key);
        if (cur != null && cur.isJsonPrimitive() && cur.getAsJsonPrimitive().isNumber() && cur.getAsInt() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    private static int setStringIfPresentOrAdd(JsonObject obj, String key, String desired) {
        JsonElement cur = obj.get(key);
        if (cur != null && cur.isJsonPrimitive() && cur.getAsJsonPrimitive().isString()
                && desired.equals(cur.getAsString())) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    private static int ensureStringArrayContains(JsonObject obj, String key, List<String> required) {
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonArray()) {
            return 0;
        }
        JsonArray arr = cur.getAsJsonArray();
        int added = 0;
        for (String entry : required) {
            boolean found = false;
            for (JsonElement elem : arr) {
                if (elem.isJsonPrimitive() && elem.getAsJsonPrimitive().isString()
                        && entry.equals(elem.getAsString())) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                arr.add(entry);
                added++;
            }
        }
        return added;
    }

    private static String leadingWhitespace(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }

    private static String extractTomlValue(String rightSide) {
        int commentIdx = rightSide.indexOf('#');
        String valuePart = commentIdx >= 0 ? rightSide.substring(0, commentIdx) : rightSide;
        return valuePart.trim();
    }

    private static String extractTomlInlineComment(String rightSide) {
        int commentIdx = rightSide.indexOf('#');
        return commentIdx >= 0 ? rightSide.substring(commentIdx).trim() : "";
    }
}
