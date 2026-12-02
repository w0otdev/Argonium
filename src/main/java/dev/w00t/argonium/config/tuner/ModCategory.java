package dev.w00t.argonium.config.tuner;

public enum ModCategory {
    ENGINE_AND_RENDER("engine", "Engine & Rendering"),
    CPU_AND_MEMORY("cpu", "CPU, Threading & Memory"),
    PARTICLES_AND_WEATHER("particles", "Particles & Weather"),
    LIGHTING_AND_SKY("visuals", "Lighting, Sky & Visuals"),
    AUDIO_AND_AMBIENCE("audio", "Audio & Ambience"),
    MAPS_AND_HUD("hud", "Maps, HUD & UI"),
    WORLD_AND_SERVER("world", "World, Server & AI"),
    ANIMATION_AND_QOL("qol", "Animations & QoL");

    private final String key;
    private final String displayName;

    ModCategory(String key, String displayName) {
        this.key = key;
        this.displayName = displayName;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public static ModCategory parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String norm = raw.trim().toLowerCase(java.util.Locale.ROOT);
        for (ModCategory c : values()) {
            if (c.key.equals(norm) || c.name().equalsIgnoreCase(norm)) {
                return c;
            }
        }
        return null;
    }
}
