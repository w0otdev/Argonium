package dev.w00t.argonium.client.util;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public final class RenderLightCache {
    public static final int MAX_ENTRIES = 4096;

    private static final Long2IntOpenHashMap BE_LIGHTS = new Long2IntOpenHashMap(256);
    private static final Int2IntOpenHashMap ENTITY_LIGHTS = new Int2IntOpenHashMap(256);

    private static int lastLevelIdentity = 0;
    private static long lastGameTime = Long.MIN_VALUE;

    static {
        BE_LIGHTS.defaultReturnValue(Integer.MIN_VALUE);
        ENTITY_LIGHTS.defaultReturnValue(Integer.MIN_VALUE);
    }

    private RenderLightCache() {}

    public static void syncTick(int levelIdentity, long gameTime) {
        if (levelIdentity != lastLevelIdentity || gameTime != lastGameTime) {
            BE_LIGHTS.clear();
            ENTITY_LIGHTS.clear();
            lastLevelIdentity = levelIdentity;
            lastGameTime = gameTime;
        }
    }

    public static int getBlockEntityLight(int levelId, long gameTime, long posLong) {
        syncTick(levelId, gameTime);
        return BE_LIGHTS.get(posLong);
    }

    public static void putBlockEntityLight(long posLong, int packedLight) {
        if (BE_LIGHTS.size() >= MAX_ENTRIES) {
            BE_LIGHTS.clear();
        }
        BE_LIGHTS.put(posLong, packedLight);
    }

    public static int getEntityLight(int levelId, long gameTime, int entityKey) {
        syncTick(levelId, gameTime);
        return ENTITY_LIGHTS.get(entityKey);
    }

    public static void putEntityLight(int entityKey, int packedLight) {
        if (ENTITY_LIGHTS.size() >= MAX_ENTRIES) {
            ENTITY_LIGHTS.clear();
        }
        ENTITY_LIGHTS.put(entityKey, packedLight);
    }

    public static int packEntityKey(int entityId, boolean onFire) {
        return (entityId << 1) | (onFire ? 1 : 0);
    }

    public static void clearAll() {
        BE_LIGHTS.clear();
        ENTITY_LIGHTS.clear();
        lastLevelIdentity = 0;
        lastGameTime = Long.MIN_VALUE;
    }
}
