package dev.w00t.argonium.client.util;

import java.util.Locale;

public final class DimensionTransitionEffect {
    public enum Theme {
        OVERWORLD(1_200_000_000L, 750_000_000L, 20.0f, -2.0f, 2.2f, 0x38B6FF, 0xFFE8A3, 0x0B2B4C, 0xE0F7FF),
        NETHER(1_350_000_000L, 900_000_000L, 24.0f, -3.0f, 3.2f, 0xFF4D1A, 0xB224EF, 0x2E060C, 0xFFB347),
        END(1_450_000_000L, 950_000_000L, 28.0f, -3.5f, -3.5f, 0x8A3FFC, 0x22E5E0, 0x090314, 0xE9D5FF),
        CUSTOM(1_350_000_000L, 880_000_000L, 24.0f, -2.8f, 3.0f, 0x4F46E5, 0x38BDF8, 0x0A1030, 0xC7D2FE);

        public final long durationNs;
        public final long fovDurationNs;
        public final float maxFovDeg;
        public final float fovUndershootDeg;
        public final float rollDeg;
        public final int primaryRgb;
        public final int secondaryRgb;
        public final int edgeRgb;
        public final int sparkRgb;

        Theme(
                long durationNs,
                long fovDurationNs,
                float maxFovDeg,
                float fovUndershootDeg,
                float rollDeg,
                int primaryRgb,
                int secondaryRgb,
                int edgeRgb,
                int sparkRgb
        ) {
            this.durationNs = durationNs;
            this.fovDurationNs = fovDurationNs;
            this.maxFovDeg = maxFovDeg;
            this.fovUndershootDeg = fovUndershootDeg;
            this.rollDeg = rollDeg;
            this.primaryRgb = primaryRgb;
            this.secondaryRgb = secondaryRgb;
            this.edgeRgb = edgeRgb;
            this.sparkRgb = sparkRgb;
        }

        public static Theme fromDimensionId(String dimId) {
            if (dimId == null || dimId.isBlank()) {
                return CUSTOM;
            }
            String norm = dimId.trim().toLowerCase(Locale.ROOT);
            if (norm.contains("the_nether") || norm.endsWith(":nether") || "nether".equals(norm)) {
                return NETHER;
            }
            if (norm.contains("the_end") || norm.endsWith(":end") || "end".equals(norm)) {
                return END;
            }
            if (norm.contains("overworld")) {
                return OVERWORLD;
            }
            return CUSTOM;
        }

        public static Theme parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String norm = raw.trim().toLowerCase(Locale.ROOT);
            return switch (norm) {
                case "overworld" -> OVERWORLD;
                case "nether", "the_nether" -> NETHER;
                case "end", "the_end" -> END;
                case "custom" -> CUSTOM;
                default -> null;
            };
        }
    }

    public static final long ARRIVAL_DURATION_NS = 1_350_000_000L;
    public static final long FOV_WARP_DURATION_NS = 900_000_000L;
    public static final long ROLL_DURATION_NS = 700_000_000L;
    public static final long PARTICLE_WAVE1_DELAY_NS = 80_000_000L;
    public static final long PARTICLE_WAVE2_DELAY_NS = 260_000_000L;
    public static final long PENDING_TIMEOUT_NS = 30_000_000_000L;
    public static final float MAX_FOV_WARP_DEG = 28.0f;
    public static final float MAX_TOTAL_FOV_DEG = 135.0f;
    public static final float MIN_TOTAL_FOV_DEG = 30.0f;

    private static volatile boolean enabled = true;
    private static volatile boolean pendingArrival;
    private static volatile long pendingSinceNs;
    private static volatile boolean active;
    private static volatile long activeStartNs;
    private static volatile int particleWavesFired;
    private static volatile Theme currentTheme = Theme.OVERWORLD;

    private DimensionTransitionEffect() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            active = false;
            particleWavesFired = 0;
        }
    }

    public static Theme currentTheme() {
        return currentTheme;
    }

    public static boolean isPendingArrival() {
        return isPendingArrival(System.nanoTime());
    }

    public static boolean isPendingArrival(long nowNs) {
        if (!pendingArrival) {
            return false;
        }
        long elapsed = nowNs - pendingSinceNs;
        if (elapsed < 0L || elapsed >= PENDING_TIMEOUT_NS) {
            pendingArrival = false;
            return false;
        }
        return true;
    }

    public static void onDimensionChange(String fromDimId, String toDimId) {
        onDimensionChange(fromDimId, toDimId, System.nanoTime());
    }

    public static void onDimensionChange(String fromDimId, String toDimId, long nowNs) {
        currentTheme = Theme.fromDimensionId(toDimId);
        pendingArrival = true;
        pendingSinceNs = nowNs;
        active = false;
        particleWavesFired = 0;
    }

    public static boolean onLoadingScreenClosed() {
        return onLoadingScreenClosed(System.nanoTime());
    }

    public static boolean onLoadingScreenClosed(long nowNs) {
        if (!isPendingArrival(nowNs)) {
            return false;
        }
        pendingArrival = false;
        activeStartNs = nowNs;
        particleWavesFired = 0;
        active = enabled;
        return true;
    }

    public static boolean consumePendingArrival(long nowNs) {
        return onLoadingScreenClosed(nowNs);
    }

    public static void triggerPreview(Theme theme) {
        triggerPreview(theme, System.nanoTime());
    }

    public static void triggerPreview(Theme theme, long nowNs) {
        currentTheme = theme != null ? theme : Theme.CUSTOM;
        pendingArrival = false;
        activeStartNs = nowNs;
        particleWavesFired = 0;
        active = true;
    }

    public static void onWorldDisconnect() {
        pendingArrival = false;
        active = false;
        particleWavesFired = 0;
    }

    public static boolean isVisualActive() {
        return isVisualActive(System.nanoTime());
    }

    public static boolean isVisualActive(long nowNs) {
        if (!enabled || !active) {
            return false;
        }
        long elapsed = nowNs - activeStartNs;
        long dur = currentTheme.durationNs;
        if (elapsed < 0L || elapsed >= dur) {
            active = false;
            return false;
        }
        return true;
    }

    public static int consumeParticleBurstWave(long nowNs) {
        if (!isVisualActive(nowNs)) {
            return 0;
        }
        long elapsed = nowNs - activeStartNs;
        if (particleWavesFired == 0 && elapsed >= PARTICLE_WAVE1_DELAY_NS) {
            particleWavesFired = 1;
            return 1;
        }
        if (particleWavesFired == 1 && elapsed >= PARTICLE_WAVE2_DELAY_NS) {
            particleWavesFired = 2;
            return 2;
        }
        return 0;
    }

    public static float progress(long nowNs) {
        if (!isVisualActive(nowNs)) {
            return -1.0f;
        }
        long elapsed = nowNs - activeStartNs;
        return (float) ((double) elapsed / (double) currentTheme.durationNs);
    }

    public static float activeElapsedSec(long nowNs) {
        if (!isVisualActive(nowNs)) {
            return 0.0f;
        }
        long elapsed = nowNs - activeStartNs;
        return elapsed <= 0L ? 0.0f : (float) (elapsed * 1.0e-9);
    }

    public static float flashAlpha(float t) {
        if (t < 0.0f || t >= 0.35f) {
            return 0.0f;
        }
        float u = 1.0f - (t / 0.35f);
        return 0.78f * u * u;
    }

    public static float vignetteAlpha(float t) {
        if (t < 0.0f || t >= 1.0f) {
            return 0.0f;
        }
        float u = 1.0f - t;
        return 0.95f * u * u;
    }

    public static float vortexAlpha(float t) {
        if (t < 0.0f || t >= 0.92f) {
            return 0.0f;
        }
        if (t < 0.08f) {
            return 0.85f * (t / 0.08f);
        }
        float u = 1.0f - ((t - 0.08f) / 0.84f);
        return 0.85f * u * u;
    }

    public static float ringAlpha(float t) {
        return vortexAlpha(t);
    }

    public static float veilAlpha(float t) {
        if (t < 0.0f || t >= 0.62f) {
            return 0.0f;
        }
        float u = 1.0f - (t / 0.62f);
        return 0.78f * u * u;
    }

    public static float computeFovWarp(long nowNs, double fovEffectScale) {
        if (!isVisualActive(nowNs) || !Double.isFinite(fovEffectScale) || fovEffectScale <= 0.0) {
            return 0.0f;
        }
        Theme theme = currentTheme;
        long elapsed = nowNs - activeStartNs;
        if (elapsed < 0L || elapsed >= theme.fovDurationNs) {
            return 0.0f;
        }
        double scale = Math.min(1.0, fovEffectScale);
        double u = (double) elapsed / (double) theme.fovDurationNs;
        double deg;
        if (u < 0.58) {
            double p = 1.0 - (u / 0.58);
            deg = theme.maxFovDeg * Math.pow(p, 2.4);
        } else {
            double phase = (u - 0.58) / 0.42;
            deg = theme.fovUndershootDeg * Math.sin(phase * Math.PI);
        }
        return (float) (deg * scale);
    }

    public static float applyFovWarp(float baseFov, double fovEffectScale, long nowNs) {
        if (!Float.isFinite(baseFov)) {
            return baseFov;
        }
        float warp = computeFovWarp(nowNs, fovEffectScale);
        if (warp == 0.0f) {
            return baseFov;
        }
        float maxAllowed = Math.max(baseFov, MAX_TOTAL_FOV_DEG);
        float minAllowed = Math.min(baseFov, MIN_TOTAL_FOV_DEG);
        return Math.clamp(baseFov + warp, minAllowed, maxAllowed);
    }

    public static float computeCameraRollRad(long nowNs, double screenEffectScale) {
        if (!isVisualActive(nowNs) || !Double.isFinite(screenEffectScale) || screenEffectScale <= 0.0) {
            return 0.0f;
        }
        long elapsed = nowNs - activeStartNs;
        if (elapsed < 0L || elapsed >= ROLL_DURATION_NS) {
            return 0.0f;
        }
        double scale = Math.min(1.0, screenEffectScale);
        double u = (double) elapsed / (double) ROLL_DURATION_NS;
        double env = (1.0 - u) * (1.0 - u);
        double deg = currentTheme.rollDeg * scale * env * Math.cos(u * Math.PI * 1.5);
        return (float) Math.toRadians(deg);
    }

    public static int argb(float alpha, int rgb24) {
        if (alpha <= 0.0f || !Float.isFinite(alpha)) {
            return 0;
        }
        float clamped = Math.min(1.0f, alpha);
        int a = Math.round(clamped * 255.0f) & 0xFF;
        return (a << 24) | (rgb24 & 0x00FFFFFF);
    }

    public static int additiveRgb(float strength, float r, float g, float b) {
        if (strength <= 0.0f || !Float.isFinite(strength)) {
            return 0xFF000000;
        }
        int ri = Math.clamp(Math.round(r * strength * 255.0f), 0, 255);
        int gi = Math.clamp(Math.round(g * strength * 255.0f), 0, 255);
        int bi = Math.clamp(Math.round(b * strength * 255.0f), 0, 255);
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }
}
