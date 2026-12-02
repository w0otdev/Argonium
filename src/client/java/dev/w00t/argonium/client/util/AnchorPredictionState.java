package dev.w00t.argonium.client.util;

/**
 * Pure state machine tracking client-predicted respawn anchor detonations (for explosion FX
 * deduplication) and per-tick ambient/explosion particle throttling.
 */
public final class AnchorPredictionState {
    public static final int CAP = 8;
    public static final long MATCH_WINDOW_NS = 800_000_000L;
    public static final double MATCH_DIST_SQ = 2.25; // 1.5 blocks

    private final double[] cx = new double[CAP];
    private final double[] cy = new double[CAP];
    private final double[] cz = new double[CAP];
    private final long[] expires = new long[CAP];
    private int cursor = 0;

    private long lastBurstTick = Long.MIN_VALUE;
    private int burstCountThisTick = 0;

    private long lastAmbientTick = Long.MIN_VALUE;
    private int ambientCountThisTick = 0;

    public void recordDetonation(double x, double y, double z, long nowNs) {
        int idx = this.cursor;
        this.cursor = (this.cursor + 1) % CAP;
        this.cx[idx] = x;
        this.cy[idx] = y;
        this.cz[idx] = z;
        this.expires[idx] = nowNs + MATCH_WINDOW_NS;
    }

    public boolean consumeMatchingServerExplosion(double x, double y, double z, long nowNs) {
        for (int i = 0; i < CAP; i++) {
            long exp = this.expires[i];
            if (exp == 0L) {
                continue;
            }
            if (exp <= nowNs) {
                this.expires[i] = 0L;
                continue;
            }
            double dx = this.cx[i] - x;
            double dy = this.cy[i] - y;
            double dz = this.cz[i] - z;
            if (dx * dx + dy * dy + dz * dz <= MATCH_DIST_SQ) {
                this.expires[i] = 0L;
                return true;
            }
        }
        return false;
    }

    public boolean shouldThrottleExplosionBurst(long gameTime, int maxPerTick) {
        if (gameTime != this.lastBurstTick) {
            this.lastBurstTick = gameTime;
            this.burstCountThisTick = 0;
        }
        this.burstCountThisTick++;
        return this.burstCountThisTick > maxPerTick;
    }

    public boolean tryAcquireAnimateTick(long gameTime, int cap) {
        if (gameTime != this.lastAmbientTick) {
            this.lastAmbientTick = gameTime;
            this.ambientCountThisTick = 0;
        }
        if (this.ambientCountThisTick >= cap) {
            return false;
        }
        this.ambientCountThisTick++;
        return true;
    }

    public void clear() {
        for (int i = 0; i < CAP; i++) {
            this.expires[i] = 0L;
        }
        this.cursor = 0;
        this.lastBurstTick = Long.MIN_VALUE;
        this.burstCountThisTick = 0;
        this.lastAmbientTick = Long.MIN_VALUE;
        this.ambientCountThisTick = 0;
    }
}
