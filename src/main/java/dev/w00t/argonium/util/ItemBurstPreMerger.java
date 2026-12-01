package dev.w00t.argonium.util;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ItemBurstPreMerger<T> {
    public static final int MAX_CANDIDATES_PER_CHUNK = 32;

    private final Long2ObjectOpenHashMap<ArrayList<T>> byChunk = new Long2ObjectOpenHashMap<>();
    private long lastGameTime = Long.MIN_VALUE;

    public List<T> candidatesFor(long levelChunkKey, long gameTime) {
        if (gameTime != this.lastGameTime) {
            this.lastGameTime = gameTime;
            this.byChunk.clear();
            return Collections.emptyList();
        }
        ArrayList<T> list = this.byChunk.get(levelChunkKey);
        return list != null ? list : Collections.emptyList();
    }

    public void remember(long levelChunkKey, long gameTime, T candidate) {
        if (gameTime != this.lastGameTime) {
            this.lastGameTime = gameTime;
            this.byChunk.clear();
        }
        ArrayList<T> list = this.byChunk.get(levelChunkKey);
        if (list == null) {
            list = new ArrayList<>(8);
            this.byChunk.put(levelChunkKey, list);
        }
        if (list.size() < MAX_CANDIDATES_PER_CHUNK) {
            list.add(candidate);
        }
    }

    public void clear() {
        this.byChunk.clear();
        this.lastGameTime = Long.MIN_VALUE;
    }

    public static long packLevelChunkKey(int levelIdentity, int chunkX, int chunkZ) {
        long chunkPacked = (((long) chunkX) & 0xFFFFFFFFL) | ((((long) chunkZ) & 0xFFFFFFFFL) << 32);
        return chunkPacked ^ ((long) levelIdentity * 0x9E3779B97F4A7C15L);
    }
}
