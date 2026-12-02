package dev.w00t.argonium.client.util;

import dev.w00t.argonium.config.W00tProfile;

public final class XaeroThrottlePolicy {
    private XaeroThrottlePolicy() {}

    public static int worldMapBackgroundHz(W00tProfile profile, boolean warmingUp, boolean teleportActive, boolean unfocused) {
        if (teleportActive) {
            return 4;
        }
        W00tProfile effective = profile != null ? profile : W00tProfile.BALANCED;
        int base = switch (effective) {
            case PERFORMANCE -> 8;
            case ULTRA_SAFE -> 20;
            case BALANCED -> 12;
        };
        if (warmingUp || unfocused) {
            return Math.min(base, 8);
        }
        return base;
    }

    public static int minimapWriterHz(W00tProfile profile, boolean warmingUp, boolean teleportActive, boolean unfocused) {
        if (teleportActive) {
            return 4;
        }
        W00tProfile effective = profile != null ? profile : W00tProfile.BALANCED;
        int base = Math.min(effective.minimapRefreshHz, effective.strictVanillaParity ? 30 : 20);
        if (warmingUp || unfocused) {
            return Math.min(base, 8);
        }
        return Math.max(1, base);
    }

    public static boolean shouldSkipInterval(long lastNs, long nowNs, int targetHz) {
        long intervalNs = 1_000_000_000L / Math.max(1, targetHz);
        return lastNs != 0L && (nowNs - lastNs) < intervalNs;
    }

    public static long worldMapWriterMaxDeltaMs(W00tProfile profile, boolean warmingUp, boolean teleportActive) {
        if (teleportActive || warmingUp) {
            return 6L;
        }
        W00tProfile effective = profile != null ? profile : W00tProfile.BALANCED;
        return switch (effective) {
            case PERFORMANCE -> 10L;
            case BALANCED -> 16L;
            case ULTRA_SAFE -> 25L;
        };
    }

    public static long clampLastWriteMs(long lastWrite, long nowMs, long maxDeltaMs) {
        if (lastWrite == -1L || maxDeltaMs <= 0L) {
            return lastWrite;
        }
        long floor = nowMs - maxDeltaMs;
        return lastWrite < floor ? floor : lastWrite;
    }
}
