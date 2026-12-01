package dev.w00t.argonium.client.util;

public final class EntityRenderBudget {
    private static final RenderBudgetTracker TRACKER = new RenderBudgetTracker();

    private EntityRenderBudget() {}

    public static void beginFrame() {
        TRACKER.beginFrame();
    }

    public static boolean tryAcquire(
            Object entityType,
            int sectionX,
            int sectionY,
            int sectionZ,
            int maxPerCluster,
            int maxGlobal
    ) {
        return TRACKER.tryAcquire(entityType, sectionX, sectionY, sectionZ, maxPerCluster, maxGlobal);
    }
}
