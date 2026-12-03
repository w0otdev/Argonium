package dev.w00t.argonium.client.util;

/**
 * Tracks a short post-teleport burst window on the client so heavy background
 * work (Sodium chunk uploads, translucent sort blocking, Xaero map redraws,
 * ambient particle ticks) spreads smoothly across frames instead of piling up
 * into a 20–50 ms hitch right when an ender pearl lands.
 */
public final class TeleportBurstGuard {
    public static final double MIN_TELEPORT_DISTANCE = 12.0;
    public static final long BURST_DURATION_NS = 1_500_000_000L;
    public static final long DIMENSION_BURST_DURATION_NS = 4_000_000_000L;
    public static final long INITIAL_QUIET_NS = 800_000_000L;

    private static volatile long burstStartNs;
    private static volatile long burstUntilNs;

    private TeleportBurstGuard() {}

    public static void onTeleport(double distance) {
        onTeleport(distance, System.nanoTime());
    }

    public static void onTeleport(double distance, long nowNs) {
        if (!(distance >= MIN_TELEPORT_DISTANCE)) {
            return;
        }
        burstStartNs = nowNs;
        burstUntilNs = nowNs + BURST_DURATION_NS;
    }

    public static void onDimensionArrival() {
        onDimensionArrival(System.nanoTime());
    }

    public static void onDimensionArrival(long nowNs) {
        burstStartNs = nowNs;
        burstUntilNs = nowNs + DIMENSION_BURST_DURATION_NS;
    }

    public static void onWorldChange() {
        burstStartNs = 0L;
        burstUntilNs = 0L;
    }

    public static boolean isActive() {
        return isActive(System.nanoTime());
    }

    public static boolean isActive(long nowNs) {
        long until = burstUntilNs;
        return until != 0L && (until - nowNs) > 0L;
    }

    public static boolean isInitialQuiet() {
        return isInitialQuiet(System.nanoTime());
    }

    public static boolean isInitialQuiet(long nowNs) {
        long start = burstStartNs;
        long until = burstUntilNs;
        if (until == 0L || (until - nowNs) <= 0L) {
            return false;
        }
        long elapsed = nowNs - start;
        return elapsed >= 0L && elapsed < INITIAL_QUIET_NS;
    }
}
