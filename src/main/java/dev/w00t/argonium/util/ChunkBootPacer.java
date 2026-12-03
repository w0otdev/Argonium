package dev.w00t.argonium.util;

public final class ChunkBootPacer {
    public static final double INITIAL_NANOS_PER_CHUNK = 500_000.0;
    public static final double WARMUP_SPIKE_THRESHOLD_NANOS = 1_250_000.0;
    public static final float WARMUP_MIN_DESIRED_CHUNKS_PER_TICK = 12.0f;
    public static final float LOCAL_INITIAL_DESIRED_CHUNKS = 24.0f;
    public static final int LOCAL_INITIAL_MAX_UNACKED = 4;
    public static final int LOCAL_STEADY_MAX_UNACKED = 2;
    public static final int LOCAL_WARMUP_BATCH_CAP = 24;
    public static final int LOCAL_STEADY_BATCH_CAP = 4;
    public static final int LOCAL_WARMUP_BATCHES = 10;
    public static final int DIMENSION_WARMUP_BATCHES = 2;
    public static final float DIMENSION_INITIAL_DESIRED_CHUNKS = 8.0f;
    public static final int DIMENSION_INITIAL_MAX_UNACKED = 2;
    /**
     * Steady-state floor per batch on a local connection. Low enough that the
     * client's own frame-time feedback decides the rate, high enough that a
     * teleport's backlog never stalls (2/tick = 40 chunks/s minimum).
     */
    public static final int LOCAL_STEADY_MIN_BATCH = 2;

    private ChunkBootPacer() {}

    public static boolean isLocalWarmup(int batchesSent) {
        return batchesSent < LOCAL_WARMUP_BATCHES;
    }

    public static int localBatchCap(int batchesSent) {
        return isLocalWarmup(batchesSent) ? LOCAL_WARMUP_BATCH_CAP : LOCAL_STEADY_BATCH_CAP;
    }

    /**
     * Per-batch cap on a local (integrated server) connection.
     *
     * <p>During the join warmup the fixed warmup cap applies. After it, the cap follows the
     * rate the client reports in each batch ack ({@code ChunkBatchSizeCalculator}, which
     * measures how long the render thread actually spent applying chunk packets). Ignoring that
     * feedback is what made a teleport (an ender pearl, /tp, a respawn) hitch hard: the whole
     * backlog of newly visible chunks arrived at 24-40 chunk packets per tick, all applied on the
     * render thread within one frame, twenty times a second, until the backlog drained.
     *
     * <p>The steady cap is small on purpose ({@link #LOCAL_STEADY_BATCH_CAP}): a whole batch is
     * applied inside one frame, and the teleport probe measured 8-15 ms frames spent in packet
     * handling at the old cap of 40. Eight per tick still drains a pearl's backlog in about a
     * second while keeping each batch to a few milliseconds.
     */
    public static int localBatchCap(int batchesSent, float clientDesiredChunksPerTick) {
        if (isLocalWarmup(batchesSent)) {
            return LOCAL_WARMUP_BATCH_CAP;
        }
        if (Float.isNaN(clientDesiredChunksPerTick)) {
            return LOCAL_STEADY_MIN_BATCH;
        }
        int desired = (int) Math.ceil(clientDesiredChunksPerTick);
        return Math.max(LOCAL_STEADY_MIN_BATCH, Math.min(LOCAL_STEADY_BATCH_CAP, desired));
    }

    public static boolean shouldIgnoreWarmupSample(boolean warmingUp, int batchSize, long elapsedNanos) {
        if (!warmingUp || batchSize <= 0 || elapsedNanos <= 0L) {
            return false;
        }
        return ((double) elapsedNanos / batchSize) > WARMUP_SPIKE_THRESHOLD_NANOS;
    }

    public static float effectiveDesiredChunks(float rawDesired, boolean warmingUp) {
        return warmingUp ? Math.max(rawDesired, WARMUP_MIN_DESIRED_CHUNKS_PER_TICK) : rawDesired;
    }
}
