package dev.w00t.argonium.util;

public final class ChunkBootPacer {
    public static final double INITIAL_NANOS_PER_CHUNK = 500_000.0;
    public static final double WARMUP_SPIKE_THRESHOLD_NANOS = 1_250_000.0;
    public static final float WARMUP_MIN_DESIRED_CHUNKS_PER_TICK = 12.0f;
    public static final float LOCAL_INITIAL_DESIRED_CHUNKS = 24.0f;
    public static final int LOCAL_INITIAL_MAX_UNACKED = 4;
    public static final int LOCAL_WARMUP_BATCH_CAP = 24;
    public static final int LOCAL_STEADY_BATCH_CAP = 40;
    public static final int LOCAL_WARMUP_BATCHES = 10;

    private ChunkBootPacer() {}

    public static int localBatchCap(int batchesSent) {
        return batchesSent < LOCAL_WARMUP_BATCHES ? LOCAL_WARMUP_BATCH_CAP : LOCAL_STEADY_BATCH_CAP;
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
