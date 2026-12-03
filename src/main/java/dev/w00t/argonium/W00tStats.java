package dev.w00t.argonium;

import java.util.concurrent.atomic.LongAdder;

public final class W00tStats {
    public static final LongAdder uboPreallocated = new LongAdder();
    public static final LongAdder hudFramesReused = new LongAdder();
    public static final LongAdder minimapFramesReused = new LongAdder();
    public static final LongAdder worldMapFramesSkipped = new LongAdder();
    public static final LongAdder xaeroConfigCacheHits = new LongAdder();
    public static final LongAdder entitiesDensityCulled = new LongAdder();
    public static final LongAdder blockEntitiesCulled = new LongAdder();
    public static final LongAdder shadowsCulled = new LongAdder();
    public static final LongAdder nameTagsCulled = new LongAdder();
    public static final LongAdder livingLayersCulled = new LongAdder();
    public static final LongAdder itemMeshesReduced = new LongAdder();
    public static final LongAdder modelQuadsCulled = new LongAdder();
    public static final LongAdder fontWidthCacheHits = new LongAdder();
    public static final LongAdder particleLightCacheHits = new LongAdder();
    public static final LongAdder particlesSectionCulled = new LongAdder();
    public static final LongAdder beLightCacheHits = new LongAdder();
    public static final LongAdder entityLightCacheHits = new LongAdder();
    public static final LongAdder clientMobTicksSaved = new LongAdder();
    public static final LongAdder animateTicksSaved = new LongAdder();
    public static final LongAdder soundsEarlyCulled = new LongAdder();
    public static final LongAdder recipeCacheHits = new LongAdder();
    public static final LongAdder furnaceNegativeHits = new LongAdder();
    public static final LongAdder dropsPreMerged = new LongAdder();
    public static final LongAdder collisionsCapped = new LongAdder();
    public static final LongAdder villagerTicksSaved = new LongAdder();
    public static final LongAdder arrowChecksSkipped = new LongAdder();
    public static final LongAdder pathFailsThrottled = new LongAdder();
    public static final LongAdder fluidTicksDeferred = new LongAdder();
    public static final LongAdder fallingBlocksCapped = new LongAdder();
    public static final LongAdder pickupScansThrottled = new LongAdder();
    public static final LongAdder betterGrassAirFixed = new LongAdder();
    public static final LongAdder localChunkBatchesPaced = new LongAdder();
    public static final LongAdder chunkBatchSpikesIgnored = new LongAdder();
    public static final LongAdder fogBoundsSanitized = new LongAdder();
    public static final LongAdder pipBoundsSanitized = new LongAdder();
    public static final LongAdder minimapWritesSkipped = new LongAdder();
    public static final LongAdder xaeroBlockColorHits = new LongAdder();
    public static final LongAdder litematicaIdleFramesSkipped = new LongAdder();
    public static final LongAdder projectilePredictions = new LongAdder();
    public static final LongAdder projectileOptSaved = new LongAdder();
    public static final LongAdder cushionPredictions = new LongAdder();
    public static final LongAdder cushionOptSaved = new LongAdder();
    public static final LongAdder anchorPredictions = new LongAdder();
    public static final LongAdder anchorOptSaved = new LongAdder();
    public static final LongAdder packetDrainsPaced = new LongAdder();
    public static final LongAdder worldMapWriteBurstsCapped = new LongAdder();
    public static final LongAdder vcraftArmorSyncSkipped = new LongAdder();
    public static final LongAdder dimensionLoadsAccelerated = new LongAdder();

    private W00tStats() {}

    public static void reset() {
        uboPreallocated.reset();
        hudFramesReused.reset();
        minimapFramesReused.reset();
        worldMapFramesSkipped.reset();
        xaeroConfigCacheHits.reset();
        entitiesDensityCulled.reset();
        blockEntitiesCulled.reset();
        shadowsCulled.reset();
        nameTagsCulled.reset();
        livingLayersCulled.reset();
        itemMeshesReduced.reset();
        modelQuadsCulled.reset();
        fontWidthCacheHits.reset();
        particleLightCacheHits.reset();
        particlesSectionCulled.reset();
        beLightCacheHits.reset();
        entityLightCacheHits.reset();
        clientMobTicksSaved.reset();
        animateTicksSaved.reset();
        soundsEarlyCulled.reset();
        recipeCacheHits.reset();
        furnaceNegativeHits.reset();
        dropsPreMerged.reset();
        collisionsCapped.reset();
        villagerTicksSaved.reset();
        arrowChecksSkipped.reset();
        pathFailsThrottled.reset();
        fluidTicksDeferred.reset();
        fallingBlocksCapped.reset();
        pickupScansThrottled.reset();
        betterGrassAirFixed.reset();
        localChunkBatchesPaced.reset();
        chunkBatchSpikesIgnored.reset();
        fogBoundsSanitized.reset();
        pipBoundsSanitized.reset();
        minimapWritesSkipped.reset();
        xaeroBlockColorHits.reset();
        litematicaIdleFramesSkipped.reset();
        projectilePredictions.reset();
        projectileOptSaved.reset();
        cushionPredictions.reset();
        cushionOptSaved.reset();
        anchorPredictions.reset();
        anchorOptSaved.reset();
        packetDrainsPaced.reset();
        worldMapWriteBurstsCapped.reset();
        vcraftArmorSyncSkipped.reset();
        dimensionLoadsAccelerated.reset();
    }

    public static String formatSummary() {
        return String.format(
                "Argonium stats | UBO:%d HUD:%d Minimap:%d WMap:%d XCfg:%d EntCull:%d BECull:%d Shad:%d Tag:%d Layer:%d ItemMesh:%d Quads:%d Font:%d PartLight:%d PartSec:%d BELight:%d EntLight:%d CliMob:%d AnimTick:%d Audio:%d | "
                        + "Recipe:%d FurnNeg:%d PreMerge:%d CollCap:%d Vill:%d Arrow:%d Path:%d Fluid:%d Fall:%d Pickup:%d BGAir:%d LocalChunkPace:%d BatchSpike:%d FogFix:%d PipFix:%d MinimapW:%d XBlkCol:%d LiteSkip:%d | "
                        + "ProjPred:%d ProjOpt:%d CushPred:%d CushOpt:%d AnchPred:%d AnchOpt:%d PktPace:%d WMapCap:%d VcArmor:%d DimLoad:%d",
                uboPreallocated.sum(),
                hudFramesReused.sum(),
                minimapFramesReused.sum(),
                worldMapFramesSkipped.sum(),
                xaeroConfigCacheHits.sum(),
                entitiesDensityCulled.sum(),
                blockEntitiesCulled.sum(),
                shadowsCulled.sum(),
                nameTagsCulled.sum(),
                livingLayersCulled.sum(),
                itemMeshesReduced.sum(),
                modelQuadsCulled.sum(),
                fontWidthCacheHits.sum(),
                particleLightCacheHits.sum(),
                particlesSectionCulled.sum(),
                beLightCacheHits.sum(),
                entityLightCacheHits.sum(),
                clientMobTicksSaved.sum(),
                animateTicksSaved.sum(),
                soundsEarlyCulled.sum(),
                recipeCacheHits.sum(),
                furnaceNegativeHits.sum(),
                dropsPreMerged.sum(),
                collisionsCapped.sum(),
                villagerTicksSaved.sum(),
                arrowChecksSkipped.sum(),
                pathFailsThrottled.sum(),
                fluidTicksDeferred.sum(),
                fallingBlocksCapped.sum(),
                pickupScansThrottled.sum(),
                betterGrassAirFixed.sum(),
                localChunkBatchesPaced.sum(),
                chunkBatchSpikesIgnored.sum(),
                fogBoundsSanitized.sum(),
                pipBoundsSanitized.sum(),
                minimapWritesSkipped.sum(),
                xaeroBlockColorHits.sum(),
                litematicaIdleFramesSkipped.sum(),
                projectilePredictions.sum(),
                projectileOptSaved.sum(),
                cushionPredictions.sum(),
                cushionOptSaved.sum(),
                anchorPredictions.sum(),
                anchorOptSaved.sum(),
                packetDrainsPaced.sum(),
                worldMapWriteBurstsCapped.sum(),
                vcraftArmorSyncSkipped.sum(),
                dimensionLoadsAccelerated.sum()
        );
    }
}
