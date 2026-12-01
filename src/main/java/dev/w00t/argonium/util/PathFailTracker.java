package dev.w00t.argonium.util;

public final class PathFailTracker {
    private long failedBlockPos = Long.MIN_VALUE;
    private long cooldownUntilTick = 0L;

    public boolean shouldThrottle(long packedTargetPos, long gameTime) {
        return failedBlockPos != Long.MIN_VALUE
                && failedBlockPos == packedTargetPos
                && gameTime < cooldownUntilTick;
    }

    public void recordResult(long packedTargetPos, long gameTime, boolean reachable, int cooldownTicks) {
        if (reachable) {
            failedBlockPos = Long.MIN_VALUE;
            cooldownUntilTick = 0L;
        } else {
            failedBlockPos = packedTargetPos;
            cooldownUntilTick = gameTime + Math.max(1, cooldownTicks);
        }
    }

    public void reset() {
        failedBlockPos = Long.MIN_VALUE;
        cooldownUntilTick = 0L;
    }
}
