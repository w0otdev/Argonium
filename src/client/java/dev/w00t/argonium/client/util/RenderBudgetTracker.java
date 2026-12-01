package dev.w00t.argonium.client.util;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

public final class RenderBudgetTracker {
    private final Reference2IntOpenHashMap<Object> globalCounts = new Reference2IntOpenHashMap<>();
    private final Long2IntOpenHashMap clusterCounts = new Long2IntOpenHashMap();

    public RenderBudgetTracker() {
        this.globalCounts.defaultReturnValue(0);
        this.clusterCounts.defaultReturnValue(0);
    }

    public void beginFrame() {
        this.globalCounts.clear();
        this.clusterCounts.clear();
    }

    public boolean tryAcquire(
            Object type,
            int sectionX,
            int sectionY,
            int sectionZ,
            int maxPerCluster,
            int maxGlobal
    ) {
        int g = this.globalCounts.getInt(type);
        if (g >= maxGlobal) {
            return false;
        }
        long clusterKey = packClusterKey(type, sectionX, sectionY, sectionZ);
        int c = this.clusterCounts.get(clusterKey);
        if (c >= maxPerCluster) {
            return false;
        }
        this.globalCounts.put(type, g + 1);
        this.clusterCounts.put(clusterKey, c + 1);
        return true;
    }

    private static long packClusterKey(Object type, int sx, int sy, int sz) {
        long typeHash = System.identityHashCode(type) * 0x9E3779B97F4A7C15L;
        long pos = (((long) (sx & 0x3FFFFF)) << 42)
                | (((long) (sz & 0x3FFFFF)) << 20)
                | (sy & 0xFFFFFL);
        return typeHash ^ pos;
    }
}
