package dev.w00t.argonium.client.util;

public final class WorldJoinWarmup {
    public static final long WARMUP_DURATION_NS = 4_000_000_000L;

    private static volatile long warmupUntilNs;

    private WorldJoinWarmup() {}

    public static void onWorldJoin() {
        onWorldJoin(System.nanoTime());
    }

    public static void onWorldJoin(long nowNs) {
        warmupUntilNs = nowNs + WARMUP_DURATION_NS;
    }

    public static void onWorldDisconnect() {
        warmupUntilNs = 0L;
    }

    public static boolean isWarmingUp() {
        return isWarmingUp(System.nanoTime());
    }

    public static boolean isWarmingUp(long nowNs) {
        long until = warmupUntilNs;
        return until != 0L && (until - nowNs) > 0L;
    }
}
