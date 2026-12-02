package dev.w00t.argonium.util;

/**
 * Shared visibility and server-tracking floor constants for projectiles.
 *
 * <p>Vanilla assigns {@code clientTrackingRange = 4} chunks (64 blocks) to most projectiles,
 * and {@code IntegratedServer.getScaledTrackingDistance} further multiplies that by
 * {@code options.entityDistanceScaling} (e.g. 0.5 -> 32 blocks), causing arrows, tridents,
 * snowballs, fireworks, and ender pearls to disappear mid-flight and miss client-side impact
 * effects.
 */
public final class ProjectileVisibility {
    public static final int MIN_PROJECTILE_TRACKING_BLOCKS = 160;
    public static final double MIN_PROJECTILE_RENDER_DIST = 160.0;
    public static final double MIN_PROJECTILE_RENDER_DIST_SQ =
            MIN_PROJECTILE_RENDER_DIST * MIN_PROJECTILE_RENDER_DIST;
    public static final double THROWABLE_CLOSE_HIDE_DIST_SQ = 12.25;

    private ProjectileVisibility() {}

    /**
     * Computes the effective server tracking range in blocks for a projectile so low
     * {@code entityDistanceScaling} values cannot untrack projectiles mid-flight.
     */
    public static int effectiveProjectileTrackingRange(int scaledRange, int baseRange) {
        int floor = Math.max(baseRange, MIN_PROJECTILE_TRACKING_BLOCKS);
        return Math.max(scaledRange, floor);
    }

    /**
     * Returns whether a projectile that failed vanilla's distance check should still render
     * on the client.
     */
    public static boolean shouldExtendProjectileRender(
            boolean isThrowableOrEye,
            int tickCount,
            double distSq
    ) {
        if (isThrowableOrEye && tickCount < 2 && distSq < THROWABLE_CLOSE_HIDE_DIST_SQ) {
            return false;
        }
        return distSq < MIN_PROJECTILE_RENDER_DIST_SQ;
    }

    /**
     * Extended check that avoids forcing grounded arrows (stuck in blocks) to 160-block visibility.
     */
    public static boolean shouldExtendProjectileRender(
            boolean isThrowableOrWindOrEye,
            boolean isGroundedArrow,
            int tickCount,
            double distSq
    ) {
        if (isGroundedArrow) {
            return false;
        }
        return shouldExtendProjectileRender(isThrowableOrWindOrEye, tickCount, distSq);
    }

    /**
     * Returns whether a grounded arrow is beyond the profile's grounded arrow render distance cap.
     */
    public static boolean shouldCullGroundedArrow(double distSq, double maxDist) {
        return distSq > maxDist * maxDist;
    }

    /**
     * Returns whether a projectile trail particle at {@code distSq} should be skipped based on
     * distance, half-distance thinning, and active teleport burst guards.
     */
    public static boolean shouldSkipProjectileParticle(
            double distSq,
            double maxDist,
            int tickCount,
            boolean burstActive
    ) {
        if (burstActive && distSq > 64.0) {
            return true;
        }
        if (distSq > maxDist * maxDist) {
            return true;
        }
        double half = maxDist * 0.5;
        return distSq > half * half && (tickCount & 1) != 0;
    }
}
