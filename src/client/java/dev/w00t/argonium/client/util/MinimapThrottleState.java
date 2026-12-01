package dev.w00t.argonium.client.util;

public final class MinimapThrottleState {
    private static volatile int resetGen = 1;

    private int localGen = resetGen;
    private long lastRenderNs;
    private int lastWidth;
    private int lastHeight;

    public static void invalidateAll() {
        resetGen++;
    }

    public boolean shouldReuseTexture(
            boolean hasValidTexture,
            int width,
            int height,
            long nowNs,
            int targetHz
    ) {
        int gen = resetGen;
        if (this.localGen != gen) {
            this.localGen = gen;
            this.lastRenderNs = 0L;
        }
        if (!hasValidTexture || width <= 0 || height <= 0 || width != this.lastWidth || height != this.lastHeight) {
            this.lastWidth = width;
            this.lastHeight = height;
            this.lastRenderNs = nowNs;
            return false;
        }
        long intervalNs = 1_000_000_000L / Math.max(5, targetHz);
        if (this.lastRenderNs != 0L && (nowNs - this.lastRenderNs) < intervalNs) {
            return true;
        }
        this.lastRenderNs = nowNs;
        return false;
    }
}
