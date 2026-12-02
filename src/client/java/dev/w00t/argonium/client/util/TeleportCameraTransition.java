package dev.w00t.argonium.client.util;

import net.minecraft.world.phys.Vec3;

public final class TeleportCameraTransition {
    public static final double MIN_TELEPORT_DISTANCE = 2.0;
    public static final double MIN_TELEPORT_DISTANCE_SQ = MIN_TELEPORT_DISTANCE * MIN_TELEPORT_DISTANCE;
    public static final double MIN_MAX_GLIDE_DISTANCE = 192.0;
    public static final double MAX_GLIDE_DISTANCE = 512.0;

    public static final double MIN_DURATION_MS = 190.0;
    public static final double MAX_DURATION_MS = 520.0;
    public static final double BASE_DURATION_MS = 150.0;
    public static final double SQRT_DISTANCE_MS = 32.0;

    public static final float ROTATION_EPSILON_DEG = 0.5f;
    public static final float MAX_FOV_BOOST_DEG = 9.0f;
    public static final float MAX_TOTAL_FOV_DEG = 135.0f;

    private static final double NS_PER_MS = 1_000_000.0;

    private static volatile boolean enabled = true;

    private static boolean active;
    private static boolean cameraReady;
    private static int readyLevelIdentity;
    private static int readyEntityId;

    private static int expectedLevelIdentity;
    private static int expectedEntityId;

    private static long startNs;
    private static long durationNs;
    private static double travelDistance;

    private static double startX;
    private static double startY;
    private static double startZ;

    private static double currentX;
    private static double currentY;
    private static double currentZ;

    private static boolean hasTargetPos;
    private static double targetX;
    private static double targetY;
    private static double targetZ;

    private static float yawOffsetDeg;
    private static float pitchOffsetDeg;
    private static float currentYawOffsetDeg;
    private static float currentPitchOffsetDeg;
    private static float lastFovBoostDeg;

    private TeleportCameraTransition() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            cancel();
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static void cancel() {
        active = false;
        hasTargetPos = false;
        yawOffsetDeg = 0.0f;
        pitchOffsetDeg = 0.0f;
        currentYawOffsetDeg = 0.0f;
        currentPitchOffsetDeg = 0.0f;
        lastFovBoostDeg = 0.0f;
    }

    public static void onWorldChange() {
        cancel();
        cameraReady = false;
        readyLevelIdentity = 0;
        readyEntityId = 0;
    }

    public static void markCameraReady(int levelIdentity, int entityId, int entityTickCount) {
        if (entityTickCount >= 2) {
            cameraReady = true;
            readyLevelIdentity = levelIdentity;
            readyEntityId = entityId;
        }
    }

    public static double ease(double t) {
        if (t <= 0.0) {
            return 0.0;
        }
        if (t >= 1.0) {
            return 1.0;
        }
        double u = 1.0 - t;
        return 1.0 - (u * u * u) * (1.0 + 3.0 * t);
    }

    public static double normalizedVelocity(double t) {
        if (t <= 0.0 || t >= 1.0) {
            return 0.0;
        }
        double u = 1.0 - t;
        return 6.75 * t * u * u;
    }

    public static long computeDurationNs(double distance) {
        if (!Double.isFinite(distance) || distance <= 0.0) {
            return Math.round(MIN_DURATION_MS * NS_PER_MS);
        }
        double ms = BASE_DURATION_MS + SQRT_DISTANCE_MS * Math.sqrt(distance);
        if (ms < MIN_DURATION_MS) {
            ms = MIN_DURATION_MS;
        } else if (ms > MAX_DURATION_MS) {
            ms = MAX_DURATION_MS;
        }
        return Math.round(ms * NS_PER_MS);
    }

    public static double computeMaxGlideDistance(int renderDistanceChunks) {
        double rdBlocks = Math.max(2, renderDistanceChunks) * 16.0;
        double limit = rdBlocks * 1.5;
        if (limit < MIN_MAX_GLIDE_DISTANCE) {
            return MIN_MAX_GLIDE_DISTANCE;
        }
        return Math.min(limit, MAX_GLIDE_DISTANCE);
    }

    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0f;
        if (wrapped >= 180.0f) {
            wrapped -= 360.0f;
        }
        if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }

    public static float computeFovBoost(double progress, double distance, double fovEffectScale) {
        if (!Double.isFinite(distance) || !Double.isFinite(fovEffectScale) || fovEffectScale <= 0.0) {
            return 0.0f;
        }
        double scale = Math.min(1.0, fovEffectScale);
        double vel = normalizedVelocity(progress);
        if (vel <= 0.0) {
            return 0.0f;
        }
        double maxBoost = Math.sqrt(Math.max(0.0, distance)) * 0.9;
        if (maxBoost < 1.5) {
            maxBoost = 1.5;
        } else if (maxBoost > MAX_FOV_BOOST_DEG) {
            maxBoost = MAX_FOV_BOOST_DEG;
        }
        return (float) (vel * maxBoost * scale);
    }

    public static Vec3 captureStartPosition(Vec3 fallbackCameraPos, long nowNs) {
        if (active) {
            advanceCurrentSample(nowNs);
            return new Vec3(currentX, currentY, currentZ);
        }
        return fallbackCameraPos;
    }

    public static boolean beginTeleport(
            int levelIdentity,
            int entityId,
            int playerTickCount,
            boolean cameraInitialized,
            double startCamX,
            double startCamY,
            double startCamZ,
            double oldPlayerX,
            double oldPlayerY,
            double oldPlayerZ,
            double newPlayerX,
            double newPlayerY,
            double newPlayerZ,
            double newEyeOffsetY,
            float oldYawDeg,
            float oldPitchDeg,
            float newYawDeg,
            float newPitchDeg,
            int renderDistanceChunks,
            long nowNs
    ) {
        if (!enabled
                || !cameraInitialized
                || !cameraReady
                || playerTickCount < 2
                || levelIdentity != readyLevelIdentity
                || entityId != readyEntityId) {
            cancel();
            return false;
        }
        if (!isFiniteVec(startCamX, startCamY, startCamZ)
                || !isFiniteVec(oldPlayerX, oldPlayerY, oldPlayerZ)
                || !isFiniteVec(newPlayerX, newPlayerY, newPlayerZ)) {
            cancel();
            return false;
        }

        double pdx = newPlayerX - oldPlayerX;
        double pdy = newPlayerY - oldPlayerY;
        double pdz = newPlayerZ - oldPlayerZ;
        double playerDistSq = pdx * pdx + pdy * pdy + pdz * pdz;
        if (playerDistSq < MIN_TELEPORT_DISTANCE_SQ) {
            return false;
        }

        double maxDist = computeMaxGlideDistance(renderDistanceChunks);
        if (playerDistSq > maxDist * maxDist) {
            cancel();
            return false;
        }

        float carriedYaw = 0.0f;
        float carriedPitch = 0.0f;
        double originX = startCamX;
        double originY = startCamY;
        double originZ = startCamZ;
        if (active && expectedLevelIdentity == levelIdentity && expectedEntityId == entityId) {
            advanceCurrentSample(nowNs);
            originX = currentX;
            originY = currentY;
            originZ = currentZ;
            carriedYaw = currentYawOffsetDeg;
            carriedPitch = currentPitchOffsetDeg;
        }

        double estTargetX = newPlayerX;
        double estTargetY = newPlayerY + newEyeOffsetY;
        double estTargetZ = newPlayerZ;

        double cdx = estTargetX - originX;
        double cdy = estTargetY - originY;
        double cdz = estTargetZ - originZ;
        double visualDist = Math.sqrt(cdx * cdx + cdy * cdy + cdz * cdz);
        if (!Double.isFinite(visualDist) || visualDist < MIN_TELEPORT_DISTANCE || visualDist > maxDist) {
            cancel();
            return false;
        }

        float rawYawDelta = wrapDegrees(oldYawDeg - newYawDeg);
        float rawPitchDelta = oldPitchDeg - newPitchDeg;
        float combinedYaw = wrapDegrees(carriedYaw + (Math.abs(rawYawDelta) > ROTATION_EPSILON_DEG ? rawYawDelta : 0.0f));
        float combinedPitch = carriedPitch + (Math.abs(rawPitchDelta) > ROTATION_EPSILON_DEG ? rawPitchDelta : 0.0f);
        if (Math.abs(combinedYaw) <= ROTATION_EPSILON_DEG) {
            combinedYaw = 0.0f;
        }
        if (Math.abs(combinedPitch) <= ROTATION_EPSILON_DEG) {
            combinedPitch = 0.0f;
        }

        expectedLevelIdentity = levelIdentity;
        expectedEntityId = entityId;
        startNs = nowNs;
        durationNs = computeDurationNs(visualDist);
        travelDistance = visualDist;

        startX = originX;
        startY = originY;
        startZ = originZ;

        currentX = originX;
        currentY = originY;
        currentZ = originZ;

        targetX = estTargetX;
        targetY = estTargetY;
        targetZ = estTargetZ;
        hasTargetPos = true;

        yawOffsetDeg = combinedYaw;
        pitchOffsetDeg = combinedPitch;
        currentYawOffsetDeg = combinedYaw;
        currentPitchOffsetDeg = combinedPitch;
        lastFovBoostDeg = 0.0f;
        active = true;
        return true;
    }

    public static boolean sampleFrame(
            int levelIdentity,
            int entityId,
            double liveTargetX,
            double liveTargetY,
            double liveTargetZ,
            float liveTargetYaw,
            float liveTargetPitch,
            boolean mirroredThirdPerson,
            double fovEffectScale,
            long nowNs,
            double[] outPos,
            float[] outRot
    ) {
        if (!active) {
            lastFovBoostDeg = 0.0f;
            return false;
        }
        if (!enabled || levelIdentity != expectedLevelIdentity || entityId != expectedEntityId) {
            cancel();
            return false;
        }
        if (!isFiniteVec(liveTargetX, liveTargetY, liveTargetZ)) {
            cancel();
            return false;
        }

        targetX = liveTargetX;
        targetY = liveTargetY;
        targetZ = liveTargetZ;
        hasTargetPos = true;

        long elapsedNs = nowNs - startNs;
        if (elapsedNs >= durationNs) {
            cancel();
            return false;
        }
        double t = elapsedNs <= 0L ? 0.0 : (double) elapsedNs / (double) durationNs;
        double eased = ease(t);
        double remaining = 1.0 - eased;

        double x = startX + (liveTargetX - startX) * eased;
        double y = startY + (liveTargetY - startY) * eased;
        double z = startZ + (liveTargetZ - startZ) * eased;

        currentX = x;
        currentY = y;
        currentZ = z;

        float remYaw = (float) (yawOffsetDeg * remaining);
        float remPitch = (float) (pitchOffsetDeg * remaining);
        currentYawOffsetDeg = remYaw;
        currentPitchOffsetDeg = remPitch;

        outPos[0] = x;
        outPos[1] = y;
        outPos[2] = z;

        float finalYaw = liveTargetYaw + remYaw;
        float pitchDelta = mirroredThirdPerson ? -remPitch : remPitch;
        float finalPitch = liveTargetPitch + pitchDelta;
        if (finalPitch > 90.0f) {
            finalPitch = 90.0f;
        } else if (finalPitch < -90.0f) {
            finalPitch = -90.0f;
        }
        outRot[0] = finalYaw;
        outRot[1] = finalPitch;

        lastFovBoostDeg = computeFovBoost(t, travelDistance, fovEffectScale);
        return true;
    }

    public static boolean hasRotationOverride() {
        return active && (yawOffsetDeg != 0.0f || pitchOffsetDeg != 0.0f);
    }

    public static float applyFovBoost(float baseFov) {
        if (!active || lastFovBoostDeg <= 0.0f || !Float.isFinite(baseFov)) {
            return baseFov;
        }
        float maxAllowed = Math.max(baseFov, MAX_TOTAL_FOV_DEG);
        return Math.min(maxAllowed, baseFov + lastFovBoostDeg);
    }

    public static Vec3 resolveAudioListenerPos(Vec3 cameraPos) {
        if (active && hasTargetPos) {
            return new Vec3(targetX, targetY, targetZ);
        }
        return cameraPos;
    }

    private static void advanceCurrentSample(long nowNs) {
        if (!active || !hasTargetPos) {
            return;
        }
        long elapsedNs = nowNs - startNs;
        double t = elapsedNs <= 0L ? 0.0 : Math.min(1.0, (double) elapsedNs / (double) durationNs);
        double eased = ease(t);
        double remaining = 1.0 - eased;
        currentX = startX + (targetX - startX) * eased;
        currentY = startY + (targetY - startY) * eased;
        currentZ = startZ + (targetZ - startZ) * eased;
        currentYawOffsetDeg = (float) (yawOffsetDeg * remaining);
        currentPitchOffsetDeg = (float) (pitchOffsetDeg * remaining);
    }

    private static boolean isFiniteVec(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }
}
