package dev.w00t.argonium.client.util;

/**
 * Pure distance & exemption helper for {@code AudioEarlyCullingMixin}.
 *
 * <p>During an ender pearl or chorus fruit teleport, {@code ClientboundPlayerPositionPacket}
 * updates {@code Minecraft.player} and {@code ClientboundSoundPacket} arrives in the same client
 * tick BEFORE {@code SoundEngine.updateSource(Camera)} refreshes the OpenAL listener transform.
 * Checking both the OpenAL listener and the player's current eye position (and exempting
 * teleport sound events) prevents teleport & landing sounds from being falsely culled.
 */
public final class AudioCullingHelper {
    private AudioCullingHelper() {}

    public static boolean isProtectedSoundPath(String soundPath) {
        if (soundPath == null) {
            return false;
        }
        return "entity.player.teleport".equals(soundPath)
                || "item.chorus_fruit.teleport".equals(soundPath)
                || "entity.ender_pearl.throw".equals(soundPath);
    }

    public static boolean shouldCullByDistance(
            double soundX,
            double soundY,
            double soundZ,
            double listenerX,
            double listenerY,
            double listenerZ,
            boolean hasPlayerPos,
            double playerX,
            double playerY,
            double playerZ,
            float range
    ) {
        double maxDistSq = (double) range * (double) range;
        double ldx = soundX - listenerX;
        double ldy = soundY - listenerY;
        double ldz = soundZ - listenerZ;
        double listenerDistSq = ldx * ldx + ldy * ldy + ldz * ldz;
        if (listenerDistSq <= maxDistSq) {
            return false;
        }
        if (hasPlayerPos) {
            double pdx = soundX - playerX;
            double pdy = soundY - playerY;
            double pdz = soundZ - playerZ;
            double playerDistSq = pdx * pdx + pdy * pdy + pdz * pdz;
            if (playerDistSq <= maxDistSq) {
                return false;
            }
        }
        return true;
    }
}
