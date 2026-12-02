package dev.w00t.argonium.client.util;

/**
 * Deduplicates locally-predicted client sounds against the matching server sound packet
 * using a fixed-size 16-slot ring buffer.
 */
public final class ClientSoundDedup {
    private static final int CAP = 16;
    private static final double MAX_DIST_SQ = 9.0; // 3 blocks

    private static final String[] KEYS = new String[CAP];
    private static final double[] XS = new double[CAP];
    private static final double[] YS = new double[CAP];
    private static final double[] ZS = new double[CAP];
    private static final long[] EXPIRES = new long[CAP];
    private static int cursor = 0;

    private ClientSoundDedup() {}

    public static void record(String soundKey, double x, double y, double z, long nowNs, long windowNs) {
        if (soundKey == null) {
            return;
        }
        int idx = cursor;
        cursor = (cursor + 1) % CAP;
        KEYS[idx] = soundKey;
        XS[idx] = x;
        YS[idx] = y;
        ZS[idx] = z;
        EXPIRES[idx] = nowNs + windowNs;
    }

    public static boolean shouldSuppress(String soundKey, double x, double y, double z, long nowNs) {
        if (soundKey == null) {
            return false;
        }
        for (int i = 0; i < CAP; i++) {
            String k = KEYS[i];
            if (k == null) {
                continue;
            }
            if (EXPIRES[i] <= nowNs) {
                KEYS[i] = null;
                continue;
            }
            if (!soundKey.equals(k)) {
                continue;
            }
            double dx = XS[i] - x;
            double dy = YS[i] - y;
            double dz = ZS[i] - z;
            if (dx * dx + dy * dy + dz * dz <= MAX_DIST_SQ) {
                KEYS[i] = null;
                EXPIRES[i] = 0L;
                return true;
            }
        }
        return false;
    }

    public static void clear() {
        for (int i = 0; i < CAP; i++) {
            KEYS[i] = null;
            EXPIRES[i] = 0L;
        }
        cursor = 0;
    }
}
