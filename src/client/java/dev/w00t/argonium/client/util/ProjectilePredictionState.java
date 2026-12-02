package dev.w00t.argonium.client.util;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

/**
 * Pure state machine tracking client-predicted projectiles and their reconciliation against
 * authoritative server entity spawns, hits, and removals.
 */
public final class ProjectilePredictionState {
    public static final int ID_START = -100_000;
    public static final int ID_MIN = -2_000_000;

    public static final long MATCH_WINDOW_NS = 1_500_000_000L;
    public static final double MAX_MATCH_DIST_SQ = 64.0;
    public static final double PERSISTENT_SWAP_DIST_SQ = 6.25;

    public static final int UNCONFIRMED_TTL_TICKS = 16;
    public static final int PERSISTENT_HANDOFF_TICKS = 10;
    public static final int CONFIRMED_THROWABLE_TTL_TICKS = 200;
    public static final int POST_HIT_HIDE_TICKS = 25;

    public enum MatchOutcome {
        NONE,
        HIDE_SERVER_KEEP_PREDICTED,
        SWAP_TO_SERVER_NOW,
        BIND_SHORT_HANDOFF
    }

    public record MatchResult(MatchOutcome outcome, int predictedId) {
        public static final MatchResult NO_MATCH = new MatchResult(MatchOutcome.NONE, 0);
    }

    public static final class Entry {
        public final int predictedId;
        public final String typeKey;
        public final double spawnX;
        public final double spawnY;
        public final double spawnZ;
        public final double dirX;
        public final double dirY;
        public final double dirZ;
        public final boolean persistent;
        public final long spawnNs;
        public long expireTick;
        public int boundServerId;

        Entry(
                int predictedId,
                String typeKey,
                double spawnX,
                double spawnY,
                double spawnZ,
                double dirX,
                double dirY,
                double dirZ,
                boolean persistent,
                long spawnNs,
                long expireTick
        ) {
            this.predictedId = predictedId;
            this.typeKey = typeKey;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.spawnZ = spawnZ;
            this.dirX = dirX;
            this.dirY = dirY;
            this.dirZ = dirZ;
            this.persistent = persistent;
            this.spawnNs = spawnNs;
            this.expireTick = expireTick;
        }
    }

    private int nextId = ID_START;
    private final Int2ObjectOpenHashMap<Entry> entries = new Int2ObjectOpenHashMap<>();
    private final Int2IntOpenHashMap serverToPredicted = new Int2IntOpenHashMap();
    private final Int2LongOpenHashMap hiddenServerUntilTick = new Int2LongOpenHashMap();

    public ProjectilePredictionState() {
        this.serverToPredicted.defaultReturnValue(0);
        this.hiddenServerUntilTick.defaultReturnValue(Long.MIN_VALUE);
    }

    public int allocateId() {
        int id = this.nextId;
        this.nextId = (id <= ID_MIN) ? ID_START : (id - 1);
        return id;
    }

    public static boolean isPredictedId(int id) {
        return id <= ID_START && id >= ID_MIN;
    }

    public void register(
            int predictedId,
            String typeKey,
            double x,
            double y,
            double z,
            double dirX,
            double dirY,
            double dirZ,
            boolean persistent,
            long nowNs,
            long currentTick
    ) {
        double lenSq = dirX * dirX + dirY * dirY + dirZ * dirZ;
        double nx = 0.0;
        double ny = 0.0;
        double nz = 0.0;
        if (lenSq > 1.0E-9) {
            double inv = 1.0 / Math.sqrt(lenSq);
            nx = dirX * inv;
            ny = dirY * inv;
            nz = dirZ * inv;
        }
        Entry e = new Entry(
                predictedId,
                typeKey,
                x,
                y,
                z,
                nx,
                ny,
                nz,
                persistent,
                nowNs,
                currentTick + UNCONFIRMED_TTL_TICKS
        );
        this.entries.put(predictedId, e);
    }

    public IntList activePredictedIds() {
        IntArrayList ids = new IntArrayList(this.entries.size());
        for (Int2ObjectMap.Entry<Entry> entry : this.entries.int2ObjectEntrySet()) {
            ids.add(entry.getIntKey());
        }
        return ids;
    }

    public IntList boundServerIds() {
        IntArrayList ids = new IntArrayList(this.serverToPredicted.size());
        for (Int2IntMap.Entry entry : this.serverToPredicted.int2IntEntrySet()) {
            ids.add(entry.getIntKey());
        }
        return ids;
    }

    public MatchResult matchServerSpawn(
            int serverId,
            String typeKey,
            double x,
            double y,
            double z,
            double curPredDistSq,
            double vx,
            double vy,
            double vz,
            long nowNs,
            long currentTick
    ) {
        if (typeKey == null || this.entries.isEmpty()) {
            return MatchResult.NO_MATCH;
        }
        Entry best = null;
        double bestSpawnDistSq = Double.MAX_VALUE;
        long oldestSpawnNs = Long.MAX_VALUE;

        double vLenSq = vx * vx + vy * vy + vz * vz;
        double invV = vLenSq >= 0.04 ? (1.0 / Math.sqrt(vLenSq)) : 0.0;

        for (Entry e : this.entries.values()) {
            if (e.boundServerId != 0 || !typeKey.equals(e.typeKey)) {
                continue;
            }
            long ageNs = nowNs - e.spawnNs;
            if (ageNs < 0L || ageNs > MATCH_WINDOW_NS) {
                continue;
            }
            double dx = e.spawnX - x;
            double dy = e.spawnY - y;
            double dz = e.spawnZ - z;
            double spawnDistSq = dx * dx + dy * dy + dz * dz;
            if (spawnDistSq > MAX_MATCH_DIST_SQ) {
                continue;
            }
            if (invV > 0.0 && (e.dirX != 0.0 || e.dirY != 0.0 || e.dirZ != 0.0)) {
                double dot = (vx * invV) * e.dirX + (vy * invV) * e.dirY + (vz * invV) * e.dirZ;
                if (dot < 0.30) {
                    continue;
                }
            }
            if (e.spawnNs < oldestSpawnNs || (e.spawnNs == oldestSpawnNs && spawnDistSq < bestSpawnDistSq)) {
                oldestSpawnNs = e.spawnNs;
                bestSpawnDistSq = spawnDistSq;
                best = e;
            }
        }

        if (best == null) {
            return MatchResult.NO_MATCH;
        }

        if (!best.persistent) {
            best.boundServerId = serverId;
            best.expireTick = currentTick + CONFIRMED_THROWABLE_TTL_TICKS;
            this.serverToPredicted.put(serverId, best.predictedId);
            this.hiddenServerUntilTick.put(serverId, currentTick + CONFIRMED_THROWABLE_TTL_TICKS);
            return new MatchResult(MatchOutcome.HIDE_SERVER_KEEP_PREDICTED, best.predictedId);
        }

        if (curPredDistSq <= PERSISTENT_SWAP_DIST_SQ) {
            this.entries.remove(best.predictedId);
            return new MatchResult(MatchOutcome.SWAP_TO_SERVER_NOW, best.predictedId);
        }

        best.boundServerId = serverId;
        best.expireTick = currentTick + PERSISTENT_HANDOFF_TICKS;
        this.serverToPredicted.put(serverId, best.predictedId);
        this.hiddenServerUntilTick.put(serverId, currentTick + PERSISTENT_HANDOFF_TICKS);
        return new MatchResult(MatchOutcome.BIND_SHORT_HANDOFF, best.predictedId);
    }

    public boolean shouldHideServerEntity(int serverId) {
        return this.hiddenServerUntilTick.containsKey(serverId);
    }

    public boolean onPredictedHit(int predictedId, long currentTick) {
        Entry e = this.entries.remove(predictedId);
        if (e == null) {
            return false;
        }
        if (e.boundServerId != 0) {
            this.serverToPredicted.remove(e.boundServerId);
            if (!e.persistent) {
                this.hiddenServerUntilTick.put(e.boundServerId, currentTick + POST_HIT_HIDE_TICKS);
            } else {
                this.hiddenServerUntilTick.remove(e.boundServerId);
            }
        }
        return true;
    }

    public int onServerEntityRemoved(int serverId) {
        this.hiddenServerUntilTick.remove(serverId);
        int predId = this.serverToPredicted.remove(serverId);
        if (predId != 0) {
            this.entries.remove(predId);
        }
        return predId;
    }

    public int releasePersistentForServer(int serverId) {
        this.hiddenServerUntilTick.remove(serverId);
        int predId = this.serverToPredicted.remove(serverId);
        if (predId != 0) {
            this.entries.remove(predId);
        }
        return predId;
    }

    public void collectExpired(long currentTick, IntList outPredictedToRemove) {
        if (!this.entries.isEmpty()) {
            ObjectIterator<Int2ObjectMap.Entry<Entry>> it = this.entries.int2ObjectEntrySet().iterator();
            while (it.hasNext()) {
                Int2ObjectMap.Entry<Entry> mapEntry = it.next();
                Entry e = mapEntry.getValue();
                if (currentTick >= e.expireTick) {
                    int predId = e.predictedId;
                    if (e.boundServerId != 0) {
                        this.serverToPredicted.remove(e.boundServerId);
                        this.hiddenServerUntilTick.remove(e.boundServerId);
                    }
                    it.remove();
                    if (outPredictedToRemove != null) {
                        outPredictedToRemove.add(predId);
                    }
                }
            }
        }
        if (!this.hiddenServerUntilTick.isEmpty()) {
            ObjectIterator<Int2LongMap.Entry> it = this.hiddenServerUntilTick.int2LongEntrySet().iterator();
            while (it.hasNext()) {
                Int2LongMap.Entry mapEntry = it.next();
                if (currentTick >= mapEntry.getLongValue()) {
                    int serverId = mapEntry.getIntKey();
                    this.serverToPredicted.remove(serverId);
                    it.remove();
                }
            }
        }
    }

    public int activeCount() {
        return this.entries.size();
    }

    public void clear() {
        this.entries.clear();
        this.serverToPredicted.clear();
        this.hiddenServerUntilTick.clear();
        this.nextId = ID_START;
    }
}
