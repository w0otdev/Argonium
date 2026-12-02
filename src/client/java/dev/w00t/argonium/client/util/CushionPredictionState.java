package dev.w00t.argonium.client.util;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pure state machine tracking client-predicted {@code Cushion} placements, breaks, and
 * pending sit interactions until the authoritative server state arrives.
 */
public final class CushionPredictionState {
    public static final int ID_START = -2_100_000;
    public static final int ID_MIN = -3_000_000;

    public static final long PLACE_MATCH_WINDOW_NS = 1_500_000_000L;
    public static final double PLACE_MATCH_DIST_SQ = 1.44; // 1.2 blocks
    public static final int PLACE_TTL_TICKS = 20;
    public static final int BREAK_TTL_TICKS = 20;
    public static final long SIT_QUEUE_WINDOW_NS = 600_000_000L;
    public static final double SIT_MATCH_DIST_SQ = 1.44;

    public static final class PlacedEntry {
        public final int predictedId;
        public final double x;
        public final double y;
        public final double z;
        public final long spawnNs;
        public final long expireTick;

        PlacedEntry(int predictedId, double x, double y, double z, long spawnNs, long expireTick) {
            this.predictedId = predictedId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.spawnNs = spawnNs;
            this.expireTick = expireTick;
        }
    }

    public static final class PendingSit {
        public final double x;
        public final double y;
        public final double z;
        public final int handOrdinal;
        public final long expireNs;

        PendingSit(double x, double y, double z, int handOrdinal, long expireNs) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.handOrdinal = handOrdinal;
            this.expireNs = expireNs;
        }
    }

    private int nextId = ID_START;
    private final Int2ObjectOpenHashMap<PlacedEntry> placed = new Int2ObjectOpenHashMap<>();
    private final Int2LongOpenHashMap brokenServerUntilTick = new Int2LongOpenHashMap();
    private final List<PendingSit> pendingSits = new ArrayList<>(4);

    public CushionPredictionState() {
        this.brokenServerUntilTick.defaultReturnValue(Long.MIN_VALUE);
    }

    public int allocateId() {
        int id = this.nextId;
        this.nextId = (id <= ID_MIN) ? ID_START : (id - 1);
        return id;
    }

    public static boolean isPredictedId(int id) {
        return id <= ID_START && id >= ID_MIN;
    }

    public void registerPlaced(int predictedId, double x, double y, double z, long nowNs, long currentTick) {
        this.placed.put(predictedId, new PlacedEntry(predictedId, x, y, z, nowNs, currentTick + PLACE_TTL_TICKS));
    }

    public void unregisterPlaced(int predictedId) {
        this.placed.remove(predictedId);
    }

    public int matchServerSpawn(double x, double y, double z, long nowNs) {
        if (this.placed.isEmpty()) {
            return 0;
        }
        PlacedEntry best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (PlacedEntry e : this.placed.values()) {
            long ageNs = nowNs - e.spawnNs;
            if (ageNs < 0L || ageNs > PLACE_MATCH_WINDOW_NS) {
                continue;
            }
            double dx = e.x - x;
            double dy = e.y - y;
            double dz = e.z - z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 <= PLACE_MATCH_DIST_SQ && d2 < bestDistSq) {
                bestDistSq = d2;
                best = e;
            }
        }
        if (best != null) {
            this.placed.remove(best.predictedId);
            return best.predictedId;
        }
        return 0;
    }

    public void markServerBroken(int serverId, long currentTick) {
        if (serverId > 0) {
            this.brokenServerUntilTick.put(serverId, currentTick + BREAK_TTL_TICKS);
        }
    }

    public boolean isPredictedBroken(int serverId) {
        return this.brokenServerUntilTick.containsKey(serverId);
    }

    public void onServerRemoved(int serverId) {
        this.brokenServerUntilTick.remove(serverId);
    }

    public void queuePendingSit(double x, double y, double z, int handOrdinal, long nowNs) {
        this.pendingSits.add(new PendingSit(x, y, z, handOrdinal, nowNs + SIT_QUEUE_WINDOW_NS));
    }

    public int consumePendingSit(double x, double y, double z, long nowNs) {
        Iterator<PendingSit> it = this.pendingSits.iterator();
        while (it.hasNext()) {
            PendingSit s = it.next();
            if (s.expireNs <= nowNs) {
                it.remove();
                continue;
            }
            double dx = s.x - x;
            double dy = s.y - y;
            double dz = s.z - z;
            if (dx * dx + dy * dy + dz * dz <= SIT_MATCH_DIST_SQ) {
                it.remove();
                return s.handOrdinal;
            }
        }
        return -1;
    }

    public void collectExpired(long currentTick, long nowNs, IntList outPlacedToRemove) {
        if (!this.placed.isEmpty()) {
            ObjectIterator<Int2ObjectMap.Entry<PlacedEntry>> it = this.placed.int2ObjectEntrySet().iterator();
            while (it.hasNext()) {
                PlacedEntry e = it.next().getValue();
                if (currentTick >= e.expireTick) {
                    it.remove();
                    if (outPlacedToRemove != null) {
                        outPlacedToRemove.add(e.predictedId);
                    }
                }
            }
        }
        if (!this.brokenServerUntilTick.isEmpty()) {
            ObjectIterator<Int2LongMap.Entry> it = this.brokenServerUntilTick.int2LongEntrySet().iterator();
            while (it.hasNext()) {
                if (currentTick >= it.next().getLongValue()) {
                    it.remove();
                }
            }
        }
        if (!this.pendingSits.isEmpty()) {
            this.pendingSits.removeIf(s -> s.expireNs <= nowNs);
        }
    }

    public void clear() {
        this.placed.clear();
        this.brokenServerUntilTick.clear();
        this.pendingSits.clear();
        this.nextId = ID_START;
    }
}
