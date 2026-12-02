package dev.w00t.argonium.util;

/**
 * Pure geometry and survival-cache helpers for {@code Cushion} entities.
 */
public final class CushionGeometry {
    private CushionGeometry() {}

    /**
     * Returns {@code true} when an entity's bounding box lies entirely within a single
     * integer block column (X, Y, Z), allowing fast two-block survival caching.
     */
    public static boolean isSingleColumnAligned(
            double minX,
            double minY,
            double minZ,
            double maxX,
            double maxY,
            double maxZ
    ) {
        return Math.floor(minX) == Math.floor(Math.nextDown(maxX))
                && Math.floor(minZ) == Math.floor(Math.nextDown(maxZ))
                && Math.floor(minY) == Math.floor(Math.nextDown(maxY));
    }

    /**
     * Returns {@code true} when a single-column cushion can reuse its cached survival result
     * without running full {@code findBlocksIn} / {@code getBlockCollisions} scans.
     */
    public static boolean canSkipCachedSurvivalCheck(
            boolean singleColumn,
            boolean cachedSurvives,
            boolean atStateSame,
            boolean belowStateSame,
            boolean atFluidEmpty,
            boolean atIsFire,
            int checksSinceFullRefresh
    ) {
        return singleColumn
                && cachedSurvives
                && atStateSame
                && belowStateSame
                && atFluidEmpty
                && !atIsFire
                && checksSinceFullRefresh < 4;
    }
}
