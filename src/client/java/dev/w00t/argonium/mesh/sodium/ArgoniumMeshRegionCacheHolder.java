/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.sodium;

/**
 * What ArgoniumMesh adds to Sodium's {@code RenderRegion}: a mutation epoch
 * and a slot for the per-region run cache.
 *
 * <h2>Why the cache lives on the region</h2>
 * <p>D-021's cache is keyed by region and dies with the region. Keeping it
 * anywhere else would need ArgoniumMesh's own region-id table with its own
 * lifetime rules (the design's §3.3 machinery, built for the GPU mirror
 * that stage 1 does not need); a field on the region gets the same
 * lifetime for free, because {@code RenderRegion.delete()} is hooked and
 * nulls it, and a deleted region is never listed again.
 *
 * <h2>Why an epoch, not a dirty flag</h2>
 * <p>Two passes read the cache each frame. A flag cleared by the first
 * reader would hand the second a stale entry; a counter that only ever
 * rises lets each pass's entry remember the epoch it was built at and
 * compare. Every hook increments it (see {@code RenderRegionMixin});
 * nothing ever resets it.
 *
 * <p>Implemented by {@code RenderRegionMixin} and read through a cast in
 * {@code ArgoniumMeshSodiumDrawList}. The names carry the {@code argonium_mesh$}
 * prefix so they cannot collide with anything Sodium adds later.
 */
public interface ArgoniumMeshRegionCacheHolder {

    /** The region's mutation epoch: bumped at every hooked record write. */
    int argonium_mesh$epoch();

    /** Called by a hook that lives outside the region's own mixin (H1). */
    void argonium_mesh$bumpEpoch();

    /** The cache built against this region, or null before the first miss. */
    ArgoniumMeshRegionRunCache argonium_mesh$runCache();

    void argonium_mesh$setRunCache(ArgoniumMeshRegionRunCache cache);

    /**
     * Stage 2 (D-023): ArgoniumMesh's own dense region id in the GPU record
     * mirror, -1 until the region is first mirrored and again after
     * {@code delete()}. Not Sodium's {@code getId()}, which can be -1 for
     * a region with geometry (contract section 1.2).
     */
    int argonium_mesh$mid();

    void argonium_mesh$setMid(int mid);

    /** Dedup flag for the mirror's dirty list: true while queued and not yet committed. */
    boolean argonium_mesh$dirtyQueued();

    void argonium_mesh$setDirtyQueued(boolean value);
}
