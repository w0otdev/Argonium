package dev.w00t.argonium.client.util;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModelQuadCuller {
    private static final float EPS = 1e-4f;
    private static final float INV_EPS = 10_000.0f;
    private static final int LINEAR_THRESHOLD = 12;
    private static final AxisDir[] DIRS = AxisDir.values();
    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    public enum AxisDir {
        DOWN(1, -1),
        UP(1, 1),
        NORTH(2, -1),
        SOUTH(2, 1),
        WEST(0, -1),
        EAST(0, 1);

        public final int axis;
        public final int sign;

        AxisDir(int axis, int sign) {
            this.axis = axis;
            this.sign = sign;
        }

        public AxisDir opposite() {
            return switch (this) {
                case DOWN -> UP;
                case UP -> DOWN;
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }
    }

    public record CuboidBox(
            int index,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            boolean rotated,
            Map<AxisDir, Boolean> faceOpaque
    ) {
        public float min(int axis) {
            return switch (axis) {
                case 0 -> minX;
                case 1 -> minY;
                default -> minZ;
            };
        }

        public float max(int axis) {
            return switch (axis) {
                case 0 -> maxX;
                case 1 -> maxY;
                default -> maxZ;
            };
        }

        public float planeCoord(AxisDir dir) {
            return dir.sign < 0 ? min(dir.axis) : max(dir.axis);
        }

        public boolean hasExtentOn(int axis) {
            return (max(axis) - min(axis)) > EPS;
        }
    }

    private static final class Scratch {
        @SuppressWarnings("unchecked")
        final Int2ObjectOpenHashMap<ArrayList<CuboidBox>>[] buckets = new Int2ObjectOpenHashMap[DIRS.length];
        final ArrayList<ArrayList<CuboidBox>> listPool = new ArrayList<>(64);
        int poolUsed;

        Scratch() {
            for (int d = 0; d < DIRS.length; d++) {
                this.buckets[d] = new Int2ObjectOpenHashMap<>(32);
            }
        }

        ArrayList<CuboidBox> acquireList() {
            if (this.poolUsed < this.listPool.size()) {
                return this.listPool.get(this.poolUsed++);
            }
            ArrayList<CuboidBox> fresh = new ArrayList<>(4);
            this.listPool.add(fresh);
            this.poolUsed++;
            return fresh;
        }

        void reset() {
            for (int i = 0; i < this.poolUsed; i++) {
                this.listPool.get(i).clear();
            }
            this.poolUsed = 0;
            for (Int2ObjectOpenHashMap<ArrayList<CuboidBox>> map : this.buckets) {
                if (!map.isEmpty()) {
                    map.clear();
                }
            }
        }
    }

    private ModelQuadCuller() {}

    public static List<Map<AxisDir, Boolean>> cull(List<CuboidBox> boxes, int maxElements) {
        int n = boxes.size();
        if (n < 2 || n > maxElements) {
            return null;
        }

        if (n <= LINEAR_THRESHOLD) {
            return cullLinear(boxes, n);
        }
        return cullBucketed(boxes, n);
    }

    private static List<Map<AxisDir, Boolean>> cullLinear(List<CuboidBox> boxes, int n) {
        List<Map<AxisDir, Boolean>> result = null;
        for (int i = 0; i < n; i++) {
            CuboidBox a = boxes.get(i);
            if (a.rotated() || a.faceOpaque().isEmpty()) {
                continue;
            }
            Map<AxisDir, Boolean> kept = null;
            for (Map.Entry<AxisDir, Boolean> entry : a.faceOpaque().entrySet()) {
                AxisDir dir = entry.getKey();
                if (isDegenerate(a, dir) || isOccludedLinear(a, dir, boxes)) {
                    if (kept == null) {
                        kept = new EnumMap<>(a.faceOpaque());
                    }
                    kept.remove(dir);
                }
            }
            if (kept != null) {
                if (result == null) {
                    result = allocNullList(n);
                }
                result.set(i, kept);
            }
        }
        return result;
    }

    private static List<Map<AxisDir, Boolean>> cullBucketed(List<CuboidBox> boxes, int n) {
        Scratch scratch = null;
        try {
            for (int i = 0; i < n; i++) {
                CuboidBox b = boxes.get(i);
                if (b.rotated() || b.faceOpaque().isEmpty()) {
                    continue;
                }
                for (AxisDir dir : DIRS) {
                    if (!b.hasExtentOn(dir.axis)) {
                        continue;
                    }
                    Boolean opaque = b.faceOpaque().get(dir);
                    if (opaque == null || !opaque) {
                        continue;
                    }
                    if (scratch == null) {
                        scratch = SCRATCH.get();
                    }
                    int key = quantizePlane(b.planeCoord(dir));
                    Int2ObjectOpenHashMap<ArrayList<CuboidBox>> map = scratch.buckets[dir.ordinal()];
                    ArrayList<CuboidBox> bucket = map.get(key);
                    if (bucket == null) {
                        bucket = scratch.acquireList();
                        map.put(key, bucket);
                    }
                    bucket.add(b);
                }
            }

            List<Map<AxisDir, Boolean>> result = null;
            for (int i = 0; i < n; i++) {
                CuboidBox a = boxes.get(i);
                if (a.rotated() || a.faceOpaque().isEmpty()) {
                    continue;
                }
                Map<AxisDir, Boolean> kept = null;
                for (Map.Entry<AxisDir, Boolean> entry : a.faceOpaque().entrySet()) {
                    AxisDir dir = entry.getKey();
                    boolean degenerate = isDegenerate(a, dir);
                    boolean occluded = !degenerate && scratch != null
                            && isOccludedByBucket(a, dir, scratch.buckets[dir.opposite().ordinal()]);
                    if (degenerate || occluded) {
                        if (kept == null) {
                            kept = new EnumMap<>(a.faceOpaque());
                        }
                        kept.remove(dir);
                    }
                }
                if (kept != null) {
                    if (result == null) {
                        result = allocNullList(n);
                    }
                    result.set(i, kept);
                }
            }
            return result;
        } finally {
            if (scratch != null) {
                scratch.reset();
            }
        }
    }

    private static List<Map<AxisDir, Boolean>> allocNullList(int n) {
        List<Map<AxisDir, Boolean>> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(null);
        }
        return list;
    }

    private static int quantizePlane(float coord) {
        return Math.round(coord * INV_EPS);
    }

    private static boolean isDegenerate(CuboidBox a, AxisDir dir) {
        for (int ax = 0; ax < 3; ax++) {
            if (ax != dir.axis && !a.hasExtentOn(ax)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOccludedLinear(CuboidBox a, AxisDir dir, List<CuboidBox> boxes) {
        AxisDir opp = dir.opposite();
        float planeA = a.planeCoord(dir);
        int ax1 = (dir.axis + 1) % 3;
        int ax2 = (dir.axis + 2) % 3;
        float a1Min = a.min(ax1);
        float a1Max = a.max(ax1);
        float a2Min = a.min(ax2);
        float a2Max = a.max(ax2);

        for (int j = 0, n = boxes.size(); j < n; j++) {
            CuboidBox b = boxes.get(j);
            if (b.index() == a.index() || b.rotated() || !b.hasExtentOn(dir.axis)) {
                continue;
            }
            Boolean oppOpaque = b.faceOpaque().get(opp);
            if (oppOpaque == null || !oppOpaque) {
                continue;
            }
            if (matchesPlaneAndBounds(a1Min, a1Max, a2Min, a2Max, planeA, b, opp, ax1, ax2)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOccludedByBucket(
            CuboidBox a,
            AxisDir dir,
            Int2ObjectOpenHashMap<ArrayList<CuboidBox>> oppBucket
    ) {
        if (oppBucket.isEmpty()) {
            return false;
        }
        AxisDir opp = dir.opposite();
        float planeA = a.planeCoord(dir);
        int baseKey = quantizePlane(planeA);
        int ax1 = (dir.axis + 1) % 3;
        int ax2 = (dir.axis + 2) % 3;
        float a1Min = a.min(ax1);
        float a1Max = a.max(ax1);
        float a2Min = a.min(ax2);
        float a2Max = a.max(ax2);

        for (int dk = -1; dk <= 1; dk++) {
            ArrayList<CuboidBox> candidates = oppBucket.get(baseKey + dk);
            if (candidates == null) {
                continue;
            }
            for (int j = 0, m = candidates.size(); j < m; j++) {
                CuboidBox b = candidates.get(j);
                if (b.index() == a.index()) {
                    continue;
                }
                if (matchesPlaneAndBounds(a1Min, a1Max, a2Min, a2Max, planeA, b, opp, ax1, ax2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesPlaneAndBounds(
            float a1Min, float a1Max, float a2Min, float a2Max,
            float planeA, CuboidBox b, AxisDir opp, int ax1, int ax2
    ) {
        if (Math.abs(planeA - b.planeCoord(opp)) > EPS) {
            return false;
        }
        return b.min(ax1) <= a1Min + EPS && b.max(ax1) >= a1Max - EPS
                && b.min(ax2) <= a2Min + EPS && b.max(ax2) >= a2Max - EPS;
    }
}
