package dev.w00t.argonium.client.util;

public final class BlockEntityRenderBudget {
    private static final RenderBudgetTracker TRACKER = new RenderBudgetTracker();

    private BlockEntityRenderBudget() {}

    public static void beginFrame() {
        TRACKER.beginFrame();
    }

    public static boolean tryAcquire(
            Object blockEntityType,
            int sectionX,
            int sectionY,
            int sectionZ,
            int maxPerCluster,
            int maxGlobal
    ) {
        return TRACKER.tryAcquire(blockEntityType, sectionX, sectionY, sectionZ, maxPerCluster, maxGlobal);
    }
}
