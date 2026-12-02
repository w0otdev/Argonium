package dev.w00t.argonium.config.tuner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class ModTweakCatalog {
    private static final List<ModTweakSpec> ALL;
    private static final Map<String, ModTweakSpec> BY_ID;

    static {
        List<ModTweakSpec> combined = new ArrayList<>(144);
        combined.addAll(EngineAndRenderTweaks.specs());
        combined.addAll(CpuAndMemoryTweaks.specs());
        combined.addAll(ParticlesAndWeatherTweaks.specs());
        combined.addAll(VisualsAndAudioTweaks.specs());
        combined.addAll(HudWorldAndQolTweaks.specs());
        ALL = Collections.unmodifiableList(combined);

        Map<String, ModTweakSpec> byId = new LinkedHashMap<>(combined.size());
        for (ModTweakSpec spec : combined) {
            ModTweakSpec prev = byId.put(spec.id(), spec);
            if (prev != null) {
                throw new IllegalStateException("Duplicate ModTweakSpec id: " + spec.id());
            }
        }
        BY_ID = Collections.unmodifiableMap(byId);
    }

    private ModTweakCatalog() {}

    public static List<ModTweakSpec> all() {
        return ALL;
    }

    public static int count() {
        return ALL.size();
    }

    public static ModTweakSpec byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<ModTweakSpec> byCategory(ModCategory category) {
        if (category == null) {
            return ALL;
        }
        List<ModTweakSpec> out = new ArrayList<>();
        for (ModTweakSpec spec : ALL) {
            if (spec.category() == category) {
                out.add(spec);
            }
        }
        return List.copyOf(out);
    }

    public static List<ModTweakSpec> loadedSpecs(Predicate<String> isModLoaded) {
        if (isModLoaded == null) {
            return List.of();
        }
        List<ModTweakSpec> out = new ArrayList<>();
        for (ModTweakSpec spec : ALL) {
            if (spec.isLoaded(isModLoaded)) {
                out.add(spec);
            }
        }
        return List.copyOf(out);
    }

    public static String formatModListSummary(Predicate<String> isModLoaded, ModCategory filterOrNull) {
        List<ModTweakSpec> subset = byCategory(filterOrNull);
        List<ModTweakSpec> loaded = new ArrayList<>();
        for (ModTweakSpec spec : subset) {
            if (spec.isLoaded(isModLoaded)) {
                loaded.add(spec);
            }
        }

        StringBuilder sb = new StringBuilder();
        if (filterOrNull == null) {
            sb.append("[Argonium] Companion Mod Tuner supports ").append(ALL.size())
                    .append(" popular mods across ").append(ModCategory.values().length).append(" categories");
            sb.append(" (detected ").append(loaded.size()).append(" in this pack):\n");
            for (ModCategory cat : ModCategory.values()) {
                List<ModTweakSpec> catAll = byCategory(cat);
                int catLoaded = 0;
                for (ModTweakSpec spec : catAll) {
                    if (spec.isLoaded(isModLoaded)) {
                        catLoaded++;
                    }
                }
                sb.append(" - ").append(cat.displayName()).append(" (").append(cat.key()).append("): ")
                        .append(catLoaded).append("/").append(catAll.size()).append(" active\n");
            }
            if (!loaded.isEmpty()) {
                sb.append("Active: ");
                for (int i = 0; i < loaded.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(loaded.get(i).displayName());
                }
            }
        } else {
            sb.append("[Argonium] ").append(filterOrNull.displayName())
                    .append(" (").append(loaded.size()).append("/").append(subset.size()).append(" active):\n");
            for (ModTweakSpec spec : subset) {
                boolean active = spec.isLoaded(isModLoaded);
                sb.append(active ? " [ON] " : " [--] ")
                        .append(spec.displayName())
                        .append(" - ").append(spec.summary()).append('\n');
            }
        }
        return sb.toString().stripTrailing();
    }
}
