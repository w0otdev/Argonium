package dev.w00t.argonium;

import dev.w00t.argonium.mesh.ArgoniumMeshBuild;
import dev.w00t.argonium.mesh.ArgoniumMeshConfig;
import dev.w00t.argonium.mesh.ArgoniumMeshSodiumVersion;
import dev.w00t.argonium.client.util.AnchorPredictionState;
import dev.w00t.argonium.client.util.AudioCullingHelper;
import dev.w00t.argonium.client.util.BlockEntityRenderBudget;
import dev.w00t.argonium.client.util.ClientSoundDedup;
import dev.w00t.argonium.client.util.CushionPredictionState;
import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.EntityRenderBudget;
import dev.w00t.argonium.client.util.FogBoundsSanitizer;
import dev.w00t.argonium.client.util.FontWidthCache;
import dev.w00t.argonium.client.util.MinimapThrottleState;
import dev.w00t.argonium.client.util.ModelQuadCuller;
import dev.w00t.argonium.client.util.ModelQuadCuller.AxisDir;
import dev.w00t.argonium.client.util.ModelQuadCuller.CuboidBox;
import dev.w00t.argonium.client.util.PacketDrainBudget;
import dev.w00t.argonium.client.util.PipBoundsSanitizer;
import dev.w00t.argonium.client.util.ProjectilePredictionState;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.TeleportCameraTransition;
import dev.w00t.argonium.client.util.TeleportFrameProbe;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.client.util.XaeroThrottlePolicy;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.config.tuner.ConfigFormatEditors;
import dev.w00t.argonium.config.tuner.ModCategory;
import dev.w00t.argonium.config.tuner.ModTweakCatalog;
import dev.w00t.argonium.config.tuner.ModTweakSpec;
import dev.w00t.argonium.util.AnchorWaterCheck;
import dev.w00t.argonium.util.ChunkBootPacer;
import dev.w00t.argonium.util.CushionGeometry;
import dev.w00t.argonium.util.ItemBurstPreMerger;
import dev.w00t.argonium.util.PathFailTracker;
import dev.w00t.argonium.util.ProjectileVisibility;
import dev.w00t.argonium.util.SpecialDatesCache;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class W00tUnitTest {
    public static void main(String[] args) throws Exception {
        testConfigAndProfileRoundTrip();
        testModelQuadCuller();
        testEntityRenderBudget();
        testBlockEntityRenderBudget();
        testFontWidthCache();
        testMinimapThrottleState();
        testSpecialDatesCache();
        testPathFailTracker();
        testItemBurstPreMerger();
        testWorldJoinWarmup();
        testCompanionConfigTuner();
        testRenderLightCache();
        testChunkBootPacer();
        testFogBoundsSanitizer();
        testProjectileVisibility();
        testAudioCullingHelper();
        testMeshShaderConfigAndSodiumVersion();
        testPipBoundsSanitizer();
        testTeleportCameraTransition();
        testTeleportBurstGuard();
        testXaeroThrottlePolicy();
        testProjectilePredictionState();
        testCushionGeometryAndPrediction();
        testAnchorPredictionAndSoundDedup();
        testPacketBudgetAndXaeroWriterCap();
        testModTweakCatalogIntegrity();
        testConfigFormatEditors();
        testExpandedModTweakSuite();
        testDimensionTransitionAndAntiStutter();
        System.out.println("[Argonium] All 29 unit test suites PASSED.");
    }

    private static void testConfigAndProfileRoundTrip() throws Exception {
        Path tmp = Files.createTempDirectory("argonium-test");
        Path cfgPath = tmp.resolve("argonium.json");
        W00tConfig cfg = new W00tConfig();
        assertTrue(cfg.profile() == W00tProfile.BALANCED, "default preset is BALANCED");
        assertTrue(cfg.setPreset("performance"), "setPreset(performance) works");
        assertTrue(cfg.profile() == W00tProfile.PERFORMANCE, "preset changed to PERFORMANCE");
        assertTrue(cfg.profile().maxGlobal == 64 && cfg.profile().hudRefreshHz == 45, "PERFORMANCE values active");
        assertTrue(cfg.profile().beMaxCluster == 20 && cfg.profile().maxFluidTicksPerChunk == 160, "v1.1.0 preset fields active");
        assertTrue(cfg.profile().itemSingleMeshDistSq == 64.0 && cfg.profile().animateTickIterations == 300, "v1.2.0 PERFORMANCE fields active");
        assertTrue(W00tProfile.BALANCED.animateTickIterations == 450 && W00tProfile.ULTRA_SAFE.animateTickIterations == 667, "v1.2.0 preset parity");
        assertTrue(W00tProfile.BALANCED.minimapRefreshHz == 30 && W00tProfile.PERFORMANCE.minimapRefreshHz == 20 && W00tProfile.ULTRA_SAFE.minimapRefreshHz == 60, "v1.3.0 minimap Hz");
        assertTrue(W00tProfile.BALANCED.clientCulledMobTickInterval == 4 && W00tProfile.PERFORMANCE.clientCulledMobTickInterval == 6 && W00tProfile.ULTRA_SAFE.clientFarMobTickInterval == 1, "v1.3.0 client mob intervals");
        assertTrue(W00tProfile.BALANCED.clientFarMobTickDistSq == 576.0 && W00tProfile.PERFORMANCE.clientFarMobTickDistSq == 324.0, "v1.3.0 client mob dist");
        assertTrue(W00tProfile.BALANCED.uboInitCap == 512 && W00tProfile.PERFORMANCE.uboInitCap == 512 && W00tProfile.ULTRA_SAFE.uboInitCap == 512, "v1.3.1 preallocated UBO cap");

        assertTrue(cfg.setCategory("audio", false), "setCategory(audio, false) works");
        assertTrue(!cfg.isAudioCullingEnabled(), "audioOptimization disabled");
        assertTrue(cfg.clientPrediction && cfg.isClientPredictionEnabled(), "clientPrediction defaults to true");
        assertTrue(cfg.setCategory("prediction", false), "setCategory(prediction, false) works");
        assertTrue(!cfg.isClientPredictionEnabled(), "clientPrediction disabled");
        assertTrue(!cfg.setCategory("nonexistent", false), "unknown category rejected");

        W00tConfig.saveToPath(cfg, cfgPath);
        String json = Files.readString(cfgPath);
        assertTrue(!json.contains("maxEntityCollisions"), "minimal config omits internal numeric constants");

        W00tConfig loaded = W00tConfig.loadFromPath(cfgPath);
        assertTrue(loaded.profile() == W00tProfile.PERFORMANCE, "preset round-trip");
        assertTrue(!loaded.audioOptimization, "audioOptimization round-trip");
        assertTrue(!loaded.clientPrediction, "clientPrediction round-trip");
        assertTrue(loaded.clientRendering && loaded.dynamicFps && loaded.serverOptimizations, "other toggles preserved");
        assertTrue(loaded.isBlockEntityRenderOptEnabled() && loaded.isFontWidthCacheEnabled(), "client sub-toggles active");
        assertTrue(loaded.isDropPreMergeEnabled() && loaded.isFluidBurstLimiterEnabled() && loaded.isPickupThrottleEnabled(),
                "server v1.1.0 toggles active");

        assertTrue(loaded.setCategory("prediction", true), "re-enable clientPrediction");
        assertTrue(loaded.cyclePreset() == W00tProfile.ULTRA_SAFE, "cyclePreset -> ULTRA_SAFE");
        assertTrue(loaded.profile().strictVanillaParity
                        && !loaded.isHudCachingEnabled()
                        && !loaded.isVillagerLobotomizerEnabled()
                        && !loaded.isEntityRenderOptEnabled()
                        && !loaded.isBlockEntityRenderOptEnabled()
                        && !loaded.isAnimateTickOptEnabled()
                        && !loaded.isClientMobTickLodEnabled()
                        && !loaded.isClientPredictionEnabled(),
                "ULTRA_SAFE disables visual/behavior-altering opts");
        assertTrue(loaded.isVulkanUboEnabled()
                        && loaded.isFontWidthCacheEnabled()
                        && loaded.isParticleLightCacheEnabled()
                        && loaded.isModelCullingEnabled()
                        && loaded.isRecipeOptEnabled(),
                "ULTRA_SAFE keeps zero-loss caches & culling enabled");
        assertTrue(loaded.cyclePreset() == W00tProfile.BALANCED, "cyclePreset wraps -> BALANCED");

        loaded.resetDefaults();
        assertTrue(loaded.profile() == W00tProfile.BALANCED && loaded.audioOptimization && loaded.clientPrediction,
                "resetDefaults restores defaults");
        assertTrue(W00tConfig.recommendedProfile(4, 2L << 30) == W00tProfile.PERFORMANCE,
                "low-core / <=3GB heap recommends PERFORMANCE");
        assertTrue(W00tConfig.recommendedProfile(16, 6L << 30) == W00tProfile.BALANCED,
                "mid/high hardware recommends BALANCED");
        Files.deleteIfExists(cfgPath);
        Files.deleteIfExists(tmp);
    }

    private static void testModelQuadCuller() {
        Map<AxisDir, Boolean> fullOpaque = new EnumMap<>(AxisDir.class);
        for (AxisDir d : AxisDir.values()) {
            fullOpaque.put(d, Boolean.TRUE);
        }
        CuboidBox a = new CuboidBox(0, 0, 0, 0, 8, 16, 16, false, fullOpaque);
        CuboidBox b = new CuboidBox(1, 8, 0, 0, 16, 16, 16, false, fullOpaque);
        List<Map<AxisDir, Boolean>> res1 = ModelQuadCuller.cull(List.of(a, b), 256);
        assertTrue(res1 != null, "adjacent opaque boxes should cull");
        assertTrue(!res1.get(0).containsKey(AxisDir.EAST), "box A EAST culled");
        assertTrue(!res1.get(1).containsKey(AxisDir.WEST), "box B WEST culled");
        assertTrue(res1.get(0).size() == 5 && res1.get(1).size() == 5, "outer faces preserved");

        CuboidBox flat = new CuboidBox(0, 0, 0, 0, 0, 16, 16, false, fullOpaque);
        CuboidBox other = new CuboidBox(1, 10, 0, 0, 16, 16, 16, false, fullOpaque);
        List<Map<AxisDir, Boolean>> res2 = ModelQuadCuller.cull(List.of(flat, other), 256);
        assertTrue(res2 != null, "zero-area faces culled");
        assertTrue(res2.get(0).containsKey(AxisDir.WEST) && res2.get(0).containsKey(AxisDir.EAST), "non-zero faces remain");
        assertTrue(!res2.get(0).containsKey(AxisDir.UP) && !res2.get(0).containsKey(AxisDir.NORTH), "zero-area faces culled");

        CuboidBox smallCover = new CuboidBox(1, 8, 0, 0, 16, 8, 16, false, fullOpaque);
        List<Map<AxisDir, Boolean>> res3 = ModelQuadCuller.cull(List.of(a, smallCover), 256);
        assertTrue(res3 != null, "smallCover WEST is covered by A EAST, but A EAST is NOT covered by smallCover");
        assertTrue(res3.get(0) == null, "box A EAST preserved because only partially covered");
        assertTrue(!res3.get(1).containsKey(AxisDir.WEST), "smallCover WEST culled because fully covered by A");

        CuboidBox rotatedB = new CuboidBox(1, 8, 0, 0, 16, 16, 16, true, fullOpaque);
        assertTrue(ModelQuadCuller.cull(List.of(a, rotatedB), 256) == null, "rotated element skipped");

        Map<AxisDir, Boolean> translucent = new EnumMap<>(AxisDir.class);
        for (AxisDir d : AxisDir.values()) {
            translucent.put(d, Boolean.FALSE);
        }
        CuboidBox glassB = new CuboidBox(1, 8, 0, 0, 16, 16, 16, false, translucent);
        List<Map<AxisDir, Boolean>> res5 = ModelQuadCuller.cull(List.of(a, glassB), 256);
        assertTrue(res5 != null && res5.get(0) == null, "non-opaque face does not occlude opaque box A");
        assertTrue(!res5.get(1).containsKey(AxisDir.WEST), "opaque box A still occludes touching face of glassB");

        CuboidBox glassA = new CuboidBox(0, 0, 0, 0, 8, 16, 16, false, translucent);
        assertTrue(ModelQuadCuller.cull(List.of(glassA, glassB), 256) == null, "two non-opaque boxes do not occlude each other");

        List<CuboidBox> g256 = buildGrid(8, 8, 4, true, fullOpaque);
        List<CuboidBox> g64 = buildGrid(4, 4, 4, false, fullOpaque);
        List<CuboidBox> g16 = buildGrid(2, 2, 4, false, fullOpaque);
        assertTrue(ModelQuadCuller.cull(g256, 256) == null, "256-box separated -> null");
        assertTrue(countSurvivingFaces(g64, 256) == 96, "64-box 4x4x4 grid -> 96 outer faces");
        assertTrue(ModelQuadCuller.cull(g256, 256) == null, "256-box separated after 64-box -> null (no pool leak)");
        assertTrue(countSurvivingFaces(g16, 256) == 40, "16-box 2x2x4 grid -> 40 outer faces");
    }

    private static int countSurvivingFaces(List<CuboidBox> boxes, int maxElements) {
        List<Map<AxisDir, Boolean>> res = ModelQuadCuller.cull(boxes, maxElements);
        int sum = 0;
        for (int i = 0; i < boxes.size(); i++) {
            Map<AxisDir, Boolean> kept = (res != null) ? res.get(i) : null;
            sum += (kept != null ? kept.size() : boxes.get(i).faceOpaque().size());
        }
        return sum;
    }

    private static List<CuboidBox> buildGrid(int nx, int ny, int nz, boolean separated, Map<AxisDir, Boolean> faces) {
        float step = separated ? 4.0f : 2.0f;
        List<CuboidBox> out = new ArrayList<>(nx * ny * nz);
        int idx = 0;
        for (int x = 0; x < nx; x++) {
            for (int y = 0; y < ny; y++) {
                for (int z = 0; z < nz; z++) {
                    float mx = x * step;
                    float my = y * step;
                    float mz = z * step;
                    out.add(new CuboidBox(idx++, mx, my, mz, mx + 2.0f, my + 2.0f, mz + 2.0f, false, faces));
                }
            }
        }
        return out;
    }

    private static void testEntityRenderBudget() {
        EntityRenderBudget.beginFrame();
        Object cow = new Object();
        Object pig = new Object();

        assertTrue(EntityRenderBudget.tryAcquire(cow, 0, 0, 0, 2, 3), "cluster 1");
        assertTrue(EntityRenderBudget.tryAcquire(cow, 0, 0, 0, 2, 3), "cluster 2");
        assertTrue(!EntityRenderBudget.tryAcquire(cow, 0, 0, 0, 2, 3), "cluster cap enforced");
        assertTrue(EntityRenderBudget.tryAcquire(cow, 1, 0, 0, 2, 3), "other cluster allowed up to global");
        assertTrue(!EntityRenderBudget.tryAcquire(cow, 1, 0, 0, 2, 3), "global cap enforced");
        assertTrue(EntityRenderBudget.tryAcquire(pig, 0, 0, 0, 2, 3), "other entity type independent");

        EntityRenderBudget.beginFrame();
        assertTrue(EntityRenderBudget.tryAcquire(cow, 0, 0, 0, 2, 3), "reset on beginFrame");
    }

    private static void testBlockEntityRenderBudget() {
        BlockEntityRenderBudget.beginFrame();
        Object chest = new Object();
        Object sign = new Object();

        assertTrue(BlockEntityRenderBudget.tryAcquire(chest, 1, 4, 2, 2, 3), "BE cluster 1");
        assertTrue(BlockEntityRenderBudget.tryAcquire(chest, 1, 4, 2, 2, 3), "BE cluster 2");
        assertTrue(!BlockEntityRenderBudget.tryAcquire(chest, 1, 4, 2, 2, 3), "BE cluster cap enforced");
        assertTrue(BlockEntityRenderBudget.tryAcquire(chest, 2, 4, 2, 2, 3), "BE other cluster up to global");
        assertTrue(!BlockEntityRenderBudget.tryAcquire(chest, 2, 4, 2, 2, 3), "BE global cap enforced");
        assertTrue(BlockEntityRenderBudget.tryAcquire(sign, 1, 4, 2, 2, 3), "BE other type independent");

        BlockEntityRenderBudget.beginFrame();
        assertTrue(BlockEntityRenderBudget.tryAcquire(chest, 1, 4, 2, 2, 3), "BE reset on beginFrame");
    }

    private static void testFontWidthCache() {
        FontWidthCache cache = new FontWidthCache();
        assertTrue(Float.isNaN(cache.get("Health: 20/20")), "miss before put");
        cache.put("Health: 20/20", 68.5f);
        assertTrue(cache.get("Health: 20/20") == 68.5f, "hit after put");

        FormattedCharSequence seqA = FormattedCharSequence.forward("RLC SMP", Style.EMPTY);
        FormattedCharSequence seqB = FormattedCharSequence.forward("RLC SMP", Style.EMPTY);
        assertTrue(Float.isNaN(cache.getSequence(seqA)), "sequence miss before put");
        cache.putSequence(seqA, 44.0f);
        assertTrue(cache.getSequence(seqA) == 44.0f, "sequence hit by identity");
        assertTrue(Float.isNaN(cache.getSequence(seqB)), "distinct sequence lambda misses");

        String tooLong = "x".repeat(FontWidthCache.MAX_LEN + 1);
        cache.put(tooLong, 999.0f);
        assertTrue(Float.isNaN(cache.get(tooLong)), "strings longer than MAX_LEN skipped");

        FontWidthCache.invalidateAll();
        assertTrue(Float.isNaN(cache.get("Health: 20/20")), "invalidateAll clears String cache");
        assertTrue(Float.isNaN(cache.getSequence(seqA)), "invalidateAll clears sequence cache");
    }

    private static void testMinimapThrottleState() {
        long t0 = 1_000_000_000L;
        MinimapThrottleState cold = new MinimapThrottleState();
        assertTrue(!cold.shouldReuseTexture(false, 256, 256, t0, 30), "missing texture forces render");

        MinimapThrottleState throttle = new MinimapThrottleState();
        assertTrue(!throttle.shouldReuseTexture(true, 256, 256, t0 + 1_000_000L, 30), "first valid baseline render");
        assertTrue(throttle.shouldReuseTexture(true, 256, 256, t0 + 10_000_000L, 30), "within 33.3ms reuses texture");
        assertTrue(!throttle.shouldReuseTexture(true, 256, 256, t0 + 40_000_000L, 30), "after interval refreshes");
        assertTrue(!throttle.shouldReuseTexture(true, 320, 320, t0 + 45_000_000L, 30), "resize forces render");
        assertTrue(throttle.shouldReuseTexture(true, 320, 320, t0 + 50_000_000L, 30), "same new size reuses");

        MinimapThrottleState.invalidateAll();
        assertTrue(!throttle.shouldReuseTexture(true, 320, 320, t0 + 51_000_000L, 30), "invalidateAll forces refresh");
    }

    private static void testSpecialDatesCache() {
        MonthDay cached = SpecialDatesCache.dayNow();
        assertTrue(cached != null && cached.equals(MonthDay.now()), "SpecialDatesCache returns today");
    }

    private static void testPathFailTracker() {
        PathFailTracker tracker = new PathFailTracker();
        long targetA = 1001L;
        long targetB = 2002L;

        assertTrue(!tracker.shouldThrottle(targetA, 100L), "not throttled initially");
        tracker.recordResult(targetA, 100L, false, 20);
        assertTrue(tracker.shouldThrottle(targetA, 105L), "throttled within cooldown");
        assertTrue(!tracker.shouldThrottle(targetB, 105L), "different target not throttled");
        assertTrue(!tracker.shouldThrottle(targetA, 120L), "allowed at cooldown expiry");

        tracker.recordResult(targetA, 120L, true, 20);
        assertTrue(!tracker.shouldThrottle(targetA, 121L), "cleared on reachable");
    }

    private static void testItemBurstPreMerger() {
        ItemBurstPreMerger<String> merger = new ItemBurstPreMerger<>();
        long chunkA = ItemBurstPreMerger.packLevelChunkKey(123, 4, -5);
        long chunkB = ItemBurstPreMerger.packLevelChunkKey(123, 5, -5);

        assertTrue(merger.candidatesFor(chunkA, 100L).isEmpty(), "empty initially");
        for (int i = 0; i < ItemBurstPreMerger.MAX_CANDIDATES_PER_CHUNK + 10; i++) {
            merger.remember(chunkA, 100L, "drop-" + i);
        }
        assertTrue(merger.candidatesFor(chunkA, 100L).size() == ItemBurstPreMerger.MAX_CANDIDATES_PER_CHUNK,
                "bounded by MAX_CANDIDATES_PER_CHUNK");
        assertTrue(merger.candidatesFor(chunkB, 100L).isEmpty(), "chunks isolated");
        assertTrue(merger.candidatesFor(chunkA, 101L).isEmpty(), "auto-clears on new gameTime");
    }

    private static void testWorldJoinWarmup() {
        WorldJoinWarmup.onWorldDisconnect();
        long t0 = 5_000_000_000L;
        assertTrue(!WorldJoinWarmup.isWarmingUp(t0), "warmup inactive initially");

        WorldJoinWarmup.onWorldJoin(t0);
        assertTrue(WorldJoinWarmup.isWarmingUp(t0), "warmup active on world join");
        assertTrue(WorldJoinWarmup.isWarmingUp(t0 + 2_000_000_000L), "warmup still active mid-window");
        assertTrue(!WorldJoinWarmup.isWarmingUp(t0 + WorldJoinWarmup.WARMUP_DURATION_NS), "warmup expires after duration");

        WorldJoinWarmup.onWorldJoin(t0);
        WorldJoinWarmup.onWorldDisconnect();
        assertTrue(!WorldJoinWarmup.isWarmingUp(t0 + 1_000_000L), "warmup cleared immediately on disconnect");

        WorldJoinWarmup.onDimensionSwitch(t0);
        assertTrue(WorldJoinWarmup.isWarmingUp(t0 + 400_000_000L), "dimension switch warmup active inside 800ms");
        assertTrue(!WorldJoinWarmup.isWarmingUp(t0 + WorldJoinWarmup.DIMENSION_WARMUP_DURATION_NS),
                "dimension switch warmup expires at 800ms");
    }

    private static void testCompanionConfigTuner() throws Exception {
        var b16 = CompanionConfigTuner.computeBudget(16, W00tProfile.BALANCED);
        assertTrue(b16.sodiumThreads() == 6 && b16.c2meParallelism() == 6, "16-thread CPU allocates 6+6 workers");
        assertTrue(b16.c2meMaxConcurrentLoads() == 24 && b16.c2meChunkSendPct() == 200 && b16.xaeroMapWritingDistance() == 6,
                "BALANCED companion thresholds");

        var b8 = CompanionConfigTuner.computeBudget(8, W00tProfile.PERFORMANCE);
        assertTrue(b8.sodiumThreads() == 3 && b8.c2meParallelism() == 2, "8-thread CPU allocates 3+2 workers");
        assertTrue(b8.c2meMaxConcurrentLoads() == 16 && b8.c2meChunkSendPct() == 200 && b8.xaeroMapWritingDistance() == 4,
                "PERFORMANCE companion thresholds");
        var b16Perf = CompanionConfigTuner.computeBudget(16, W00tProfile.PERFORMANCE);
        assertTrue(b16Perf.c2meMaxConcurrentLoads() == 32, "16-thread PERFORMANCE CPU scales C2ME loads to 32");
        assertTrue(b16.particleMaxPerSheet() == 4096 && b8.particleMaxPerSheet() == 2048
                && b8.nexoraDisableWorldScans() && b8.nexoraReduceParticleCaps(),
                "MoreCulling / ParticleCore / Nexora thresholds");

        Path dir = Files.createTempDirectory("argonium-tuner-test");
        Files.writeString(dir.resolve("sodium-options.json"), """
                {
                  "performance": {
                    "chunk_builder_threads": 0,
                    "chunk_build_defer_mode": "ONE_FRAME",
                    "use_block_face_culling": false,
                    "use_fog_occlusion": false,
                    "use_entity_culling": false,
                    "animate_only_visible_textures": false
                  }
                }
                """);
        Files.writeString(dir.resolve("c2me.toml"), """
                # header comment
                globalExecutorParallelism = "default"

                [fixes]
                \t[clientSideConfig.modifyMaxVDConfig]
                \t\tenableExtRenderDistanceProtocol = "default"

                [noTickViewDistance]
                \tmaxConcurrentChunkLoads = "default"
                \tenableExtRenderDistanceProtocol = "default"
                \tchunkSendingSpeedMultiplierPercentage = "default"
                """);
        Files.writeString(dir.resolve("modernfix-mixins.properties"), """
                # comment stays
                mixin.perf.clear_mixin_classinfo=true
                mixin.perf.deduplicate_location=false
                """);
        Files.writeString(dir.resolve("xaeroworldmap.txt"), "lighting:true\nmapWritingDistance:-1\n");
        Files.writeString(dir.resolve("xaeroplus.txt"), "[XP] Minimap FPS Limit:60.0\n[XP] Minimap FPS Limiter:false\n[XP] Fast Zip Writes:false\n");
        Files.writeString(dir.resolve("immediatelyfast.json"), """
                {
                  "enhanced_batching": false,
                  "font_atlas_resizing": false,
                  "skip_text_translucency_sorting": false,
                  "fast_text_lookup": false,
                  "avoid_redundant_framebuffer_switching": false,
                  "batch_animated_item_updates": false
                }
                """);
        Files.writeString(dir.resolve("entityculling.json"), """
                {
                  "tickCulling": false,
                  "blockEntityFrustumCulling": false,
                  "tracingDistance": 128,
                  "sleepDelay": 5
                }
                """);
        Files.writeString(dir.resolve("moreculling.toml"), """
                # MoreCulling config
                leavesCullingMode = "DEFAULT"
                leavesCullingAmount = 2
                signTextCulling = false
                rainCulling = false
                useBlockStateCulling = false
                itemFrameMapCulling = false
                useItemFrameLOD = false
                paintingCulling = false

                [modCompatibility]
                minecraft = true
                """);
        Files.writeString(dir.resolve("particle_core_config.toml"), """
                version = 1
                maxParticlesPerSheet = 16384
                particleRenderDistanceMultiplier = 1.0
                cullingBehavior = "BOUNDING_BOX"
                reduceAllChance = 0.0
                """);
        Files.writeString(dir.resolve("nexora-performance.json"), """
                {
                  "disableWorldScans": false,
                  "reduceParticleCaps": false
                }
                """);
        Files.createDirectories(dir.resolve("spark"));
        Files.writeString(dir.resolve("spark").resolve("config.json"), """
                {
                  "backgroundProfiler": true
                }
                """);

        var skipped = CompanionConfigTuner.tuneAll(dir, W00tProfile.BALANCED, 16, id -> false);
        assertTrue(skipped.modsScanned() == 0 && skipped.filesChanged() == 0 && skipped.keysChanged() == 0,
                "unloaded mods skipped completely");
        assertTrue(!Files.exists(dir.resolve("sodium-options.json.w00t.bak")), "no backup created when untouched");

        var first = CompanionConfigTuner.tuneAll(dir, W00tProfile.BALANCED, 16, id -> !"entityculling".equals(id));
        assertTrue(first.modsScanned() == 10 && first.filesChanged() == 10 && first.keysChanged() > 25,
                "10 enabled companion configs tuned");
        assertTrue(Files.readString(dir.resolve("sodium-options.json")).contains("\"chunk_builder_threads\": 6"),
                "sodium threads updated");
        String c2meAfter = Files.readString(dir.resolve("c2me.toml"));
        assertTrue(c2meAfter.contains("# header comment")
                && c2meAfter.contains("globalExecutorParallelism = 6")
                && c2meAfter.contains("enableExtRenderDistanceProtocol = false")
                && c2meAfter.contains("maxConcurrentChunkLoads = 24")
                && c2meAfter.contains("chunkSendingSpeedMultiplierPercentage = 200"),
                "c2me comments preserved & sections updated");
        String mfAfter = Files.readString(dir.resolve("modernfix-mixins.properties"));
        assertTrue(mfAfter.contains("# comment stays")
                && mfAfter.contains("mixin.perf.clear_mixin_classinfo=false")
                && mfAfter.contains("mixin.perf.deduplicate_location=true")
                && mfAfter.contains("mixin.perf.remove_biome_temperature_cache=false"),
                "modernfix updated with lithium compat rule");
        assertTrue(Files.readString(dir.resolve("xaeroworldmap.txt")).contains("mapWritingDistance:6"),
                "xaeroworldmap writing distance capped");
        String xpAfter = Files.readString(dir.resolve("xaeroplus.txt"));
        assertTrue(xpAfter.contains("[XP] Minimap FPS Limiter:true")
                && xpAfter.contains("[XP] Minimap FPS Limit:30.0")
                && xpAfter.contains("[XP] Fast Zip Writes:true"),
                "xaeroplus keys updated");
        String mcAfter = Files.readString(dir.resolve("moreculling.toml"));
        assertTrue(mcAfter.contains("# MoreCulling config")
                && mcAfter.contains("leavesCullingMode = \"DEPTH\"")
                && mcAfter.contains("leavesCullingAmount = 1")
                && mcAfter.contains("rainCulling = true"),
                "moreculling comments preserved & keys updated");
        String pcAfter = Files.readString(dir.resolve("particle_core_config.toml"));
        assertTrue(pcAfter.contains("maxParticlesPerSheet = 4096")
                && pcAfter.contains("particleRenderDistanceMultiplier = 0.7")
                && pcAfter.contains("cullingBehavior = \"AGGRESSIVE\""),
                "particle_core updated");
        assertTrue(Files.readString(dir.resolve("nexora-performance.json")).contains("\"disableWorldScans\": true"),
                "nexora world scans disabled");
        assertTrue(Files.readString(dir.resolve("entityculling.json")).contains("\"tracingDistance\": 128"),
                "entityculling skipped when mod not loaded");
        assertTrue(Files.exists(dir.resolve("sodium-options.json.w00t.bak"))
                && Files.exists(dir.resolve("c2me.toml.w00t.bak"))
                && Files.exists(dir.resolve("moreculling.toml.w00t.bak")),
                ".w00t.bak backups created");

        var second = CompanionConfigTuner.tuneAll(dir, W00tProfile.BALANCED, 16, id -> !"entityculling".equals(id));
        assertTrue(second.filesChanged() == 0 && second.keysChanged() == 0, "second tune pass is idempotent");

        var third = CompanionConfigTuner.tuneAll(dir, W00tProfile.BALANCED, 16, id -> true);
        assertTrue(third.modsScanned() == 11 && third.filesChanged() == 1 && third.keysChanged() == 4,
                "entityculling tuned cleanly when enabled");
        assertTrue(Files.readString(dir.resolve("spark").resolve("config.json")).contains("\"backgroundProfiler\": false"),
                "spark backgroundProfiler disabled");

        Path gameDir = Files.createTempDirectory("argonium-gamedir-test");
        Path subConfigDir = Files.createDirectories(gameDir.resolve("config"));
        Path optionsFile = gameDir.resolve("options.txt");
        Files.writeString(optionsFile, "mipmapLevels:0\ntextureFiltering:2\nfov:0.0\n");
        var optTuned = CompanionConfigTuner.tuneAll(subConfigDir, W00tProfile.PERFORMANCE, 16, id -> false);
        assertTrue(optTuned.modsScanned() == 1 && optTuned.filesChanged() == 1 && optTuned.keysChanged() == 1,
                "options.txt auto-tuned cleanly");
        assertTrue(Files.readString(optionsFile).contains("textureFiltering:0"), "textureFiltering set to 0 when mipmapLevels:0");
        assertTrue(Files.exists(gameDir.resolve("options.txt.w00t.bak")), "options.txt.w00t.bak created");

        Files.writeString(optionsFile, "mipmapLevels:4\ntextureFiltering:2\n");
        var optMipmap = CompanionConfigTuner.tuneAll(subConfigDir, W00tProfile.PERFORMANCE, 16, id -> false);
        assertTrue(optMipmap.filesChanged() == 0 && Files.readString(optionsFile).contains("textureFiltering:2"),
                "textureFiltering untouched when mipmapLevels > 0");

        var perfRun = CompanionConfigTuner.tuneAll(dir, W00tProfile.PERFORMANCE, 16, id -> true);
        assertTrue(perfRun.filesChanged() >= 4, "PERFORMANCE tunes stricter visual limits");
        var parityRun = CompanionConfigTuner.tuneAll(dir, W00tProfile.ULTRA_SAFE, 16, id -> true);
        assertTrue(parityRun.filesChanged() >= 4, "ULTRA_SAFE restores vanilla visual settings");
        assertTrue(Files.readString(dir.resolve("moreculling.toml")).contains("leavesCullingMode = \"DEFAULT\""),
                "ULTRA_SAFE restores DEFAULT leaves");
        String pcParity = Files.readString(dir.resolve("particle_core_config.toml"));
        assertTrue(pcParity.contains("maxParticlesPerSheet = 16384")
                        && pcParity.contains("particleRenderDistanceMultiplier = 1.0")
                        && pcParity.contains("reduceAllChance = 0.0"),
                "ULTRA_SAFE restores full vanilla particle sheet & distance");
        String nexParity = Files.readString(dir.resolve("nexora-performance.json"));
        assertTrue(nexParity.contains("\"disableWorldScans\": false")
                        && nexParity.contains("\"reduceParticleCaps\": false"),
                "ULTRA_SAFE restores full Nexora effects");
        assertTrue(Files.readString(dir.resolve("xaeroworldmap.txt")).contains("mapWritingDistance:-1"),
                "ULTRA_SAFE restores full world map writing distance");
        String c2meParity = Files.readString(dir.resolve("c2me.toml"));
        assertTrue(c2meParity.contains("maxConcurrentChunkLoads = 32")
                        && c2meParity.contains("chunkSendingSpeedMultiplierPercentage = 250"),
                "ULTRA_SAFE raises chunk throughput limits");

        Path ecWlDir = Files.createTempDirectory("argonium-ecwl-test");
        Files.writeString(ecWlDir.resolve("entityculling.json"), """
                {
                  "tickCulling": true,
                  "blockEntityFrustumCulling": true,
                  "tracingDistance": 64,
                  "sleepDelay": 10,
                  "tickCullingWhitelist": [
                    "minecraft:firework_rocket"
                  ]
                }
                """);
        var ecWl1 = CompanionConfigTuner.tuneAll(ecWlDir, W00tProfile.ULTRA_SAFE, 16, "entityculling"::equals);
        assertTrue(ecWl1.filesChanged() == 1 && ecWl1.keysChanged() > 0, "projectile tickCullingWhitelist populated");
        String ecWlJson = Files.readString(ecWlDir.resolve("entityculling.json"));
        assertTrue(ecWlJson.contains("minecraft:ender_pearl") && ecWlJson.contains("minecraft:arrow"),
                "ender_pearl and arrow added to tickCullingWhitelist");
        var ecWl2 = CompanionConfigTuner.tuneAll(ecWlDir, W00tProfile.ULTRA_SAFE, 16, "entityculling"::equals);
        assertTrue(ecWl2.filesChanged() == 0 && ecWl2.keysChanged() == 0,
                "projectile tickCullingWhitelist tuning is idempotent");
    }

    private static void testChunkBootPacer() {
        assertTrue(ChunkBootPacer.localBatchCap(0) == ChunkBootPacer.LOCAL_WARMUP_BATCH_CAP,
                "initial local batch cap uses warmup cap");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES) == ChunkBootPacer.LOCAL_STEADY_BATCH_CAP,
                "steady local batch cap increases after warmup batches");
        assertTrue(ChunkBootPacer.localBatchCap(0, 1.0f) == ChunkBootPacer.LOCAL_WARMUP_BATCH_CAP,
                "warmup ignores client rate");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES, 2.4f) == 3,
                "steady cap follows client-reported rate");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES, 6.2f) == ChunkBootPacer.LOCAL_STEADY_BATCH_CAP,
                "steady cap clamps high client rate");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES, 0.01f) == ChunkBootPacer.LOCAL_STEADY_MIN_BATCH,
                "steady cap has a floor so a teleport backlog never stalls");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES, 64f) == ChunkBootPacer.LOCAL_STEADY_BATCH_CAP,
                "steady cap is bounded");
        assertTrue(ChunkBootPacer.localBatchCap(ChunkBootPacer.LOCAL_WARMUP_BATCHES, Float.NaN) == ChunkBootPacer.LOCAL_STEADY_MIN_BATCH,
                "NaN client rate falls to the floor");
        assertTrue(!ChunkBootPacer.shouldIgnoreWarmupSample(false, 10, 50_000_000L),
                "post-warmup spike sample is accepted");
        assertTrue(!ChunkBootPacer.shouldIgnoreWarmupSample(true, 10, 10_000_000L),
                "fast warmup batch is accepted");
        assertTrue(ChunkBootPacer.shouldIgnoreWarmupSample(true, 10, 30_000_000L),
                "boot-lagged warmup sample is ignored");
        assertTrue(ChunkBootPacer.effectiveDesiredChunks(2.5f, true) == ChunkBootPacer.WARMUP_MIN_DESIRED_CHUNKS_PER_TICK,
                "warmup floors desired chunks per tick");
        assertTrue(ChunkBootPacer.effectiveDesiredChunks(2.5f, false) == 2.5f,
                "post-warmup uses raw desired chunks");
    }

    private static void testTeleportBurstGuard() {
        TeleportBurstGuard.onWorldChange();
        long t0 = 10_000_000_000L;
        assertTrue(!TeleportBurstGuard.isActive(t0), "guard starts inactive");
        TeleportBurstGuard.onTeleport(5.0, t0);
        assertTrue(!TeleportBurstGuard.isActive(t0 + 1_000_000L), "short teleport does not arm burst guard");
        TeleportBurstGuard.onTeleport(40.0, t0);
        assertTrue(TeleportBurstGuard.isActive(t0 + 100_000_000L), "pearl teleport arms burst guard");
        assertTrue(TeleportBurstGuard.isInitialQuiet(t0 + 100_000_000L), "initial quiet window active right after tp");
        assertTrue(!TeleportBurstGuard.isInitialQuiet(t0 + TeleportBurstGuard.INITIAL_QUIET_NS + 1L),
                "initial quiet window ends after 350 ms");
        assertTrue(TeleportBurstGuard.isActive(t0 + TeleportBurstGuard.INITIAL_QUIET_NS + 1L),
                "burst guard remains active after initial quiet window");
        assertTrue(!TeleportBurstGuard.isActive(t0 + TeleportBurstGuard.BURST_DURATION_NS + 1L),
                "burst guard expires cleanly");
        TeleportBurstGuard.onTeleport(50.0, t0);
        TeleportBurstGuard.onWorldChange();
        assertTrue(!TeleportBurstGuard.isActive(t0 + 1L), "world change clears burst guard");
    }

    private static void testXaeroThrottlePolicy() {
        assertTrue(XaeroThrottlePolicy.worldMapBackgroundHz(W00tProfile.PERFORMANCE, false, false, false) == 8,
                "PERFORMANCE world map Hz is 8");
        assertTrue(XaeroThrottlePolicy.worldMapBackgroundHz(W00tProfile.BALANCED, false, false, false) == 12,
                "BALANCED world map Hz is 12");
        assertTrue(XaeroThrottlePolicy.worldMapBackgroundHz(W00tProfile.ULTRA_SAFE, false, false, false) == 20,
                "ULTRA_SAFE world map Hz is 20");
        assertTrue(XaeroThrottlePolicy.worldMapBackgroundHz(W00tProfile.ULTRA_SAFE, true, false, false) == 8,
                "warmup caps world map Hz at 8");
        assertTrue(XaeroThrottlePolicy.worldMapBackgroundHz(W00tProfile.PERFORMANCE, false, true, false) == 4,
                "teleport burst caps world map Hz at 4");

        assertTrue(XaeroThrottlePolicy.minimapWriterHz(W00tProfile.PERFORMANCE, false, false, false) == 20,
                "PERFORMANCE minimap writer Hz is 20");
        assertTrue(XaeroThrottlePolicy.minimapWriterHz(W00tProfile.BALANCED, false, false, false) == 20,
                "BALANCED minimap writer Hz is 20");
        assertTrue(XaeroThrottlePolicy.minimapWriterHz(W00tProfile.ULTRA_SAFE, false, false, false) == 30,
                "ULTRA_SAFE minimap writer Hz is 30");
        assertTrue(XaeroThrottlePolicy.minimapWriterHz(W00tProfile.ULTRA_SAFE, false, false, true) == 8,
                "unfocused caps minimap writer Hz at 8");
        assertTrue(XaeroThrottlePolicy.minimapWriterHz(W00tProfile.BALANCED, false, true, false) == 4,
                "teleport burst caps minimap writer Hz at 4");

        long base = 1_000_000_000L;
        assertTrue(!XaeroThrottlePolicy.shouldSkipInterval(0L, base, 20), "first run is never skipped");
        assertTrue(XaeroThrottlePolicy.shouldSkipInterval(base, base + 10_000_000L, 20),
                "10ms interval skipped at 20Hz");
        assertTrue(!XaeroThrottlePolicy.shouldSkipInterval(base, base + 55_000_000L, 20),
                "55ms interval allowed at 20Hz");
    }

    private static void testRenderLightCache() {
        RenderLightCache.clearAll();
        long posA = 123456L;
        int ent1Calm = RenderLightCache.packEntityKey(42, false);
        int ent1Fire = RenderLightCache.packEntityKey(42, true);
        assertTrue(ent1Calm != ent1Fire, "entity key separates fire state");

        assertTrue(RenderLightCache.getBlockEntityLight(1, 100L, posA) == Integer.MIN_VALUE, "BE miss initially");
        RenderLightCache.putBlockEntityLight(posA, 0x00F000F0);
        assertTrue(RenderLightCache.getBlockEntityLight(1, 100L, posA) == 0x00F000F0, "BE hit within same tick");

        assertTrue(RenderLightCache.getEntityLight(1, 100L, ent1Calm) == Integer.MIN_VALUE, "entity miss initially");
        RenderLightCache.putEntityLight(ent1Calm, 0x00F000E0);
        assertTrue(RenderLightCache.getEntityLight(1, 100L, ent1Calm) == 0x00F000E0, "entity hit within same tick");
        assertTrue(RenderLightCache.getEntityLight(1, 100L, ent1Fire) == Integer.MIN_VALUE, "onFire key isolated");

        assertTrue(RenderLightCache.getBlockEntityLight(1, 101L, posA) == Integer.MIN_VALUE, "BE cache resets on next tick");
        assertTrue(RenderLightCache.getEntityLight(1, 101L, ent1Calm) == Integer.MIN_VALUE, "entity cache resets on next tick");

        RenderLightCache.putBlockEntityLight(posA, 0x00C000B0);
        assertTrue(RenderLightCache.getBlockEntityLight(2, 101L, posA) == Integer.MIN_VALUE, "cache resets on dimension change");

        RenderLightCache.putEntityLight(ent1Calm, 0x00A00090);
        RenderLightCache.clearAll();
        assertTrue(RenderLightCache.getEntityLight(2, 101L, ent1Calm) == Integer.MIN_VALUE, "clearAll flushes cache");
    }

    private static void testFogBoundsSanitizer() {
        float[] simpleEnv = new float[]{1.0E14f, 1.0E13f};
        assertTrue(FogBoundsSanitizer.sanitizePair(simpleEnv, false), "SimpleFog extreme env bounds sanitized");
        assertTrue(simpleEnv[0] == FogBoundsSanitizer.MAX_SAFE_DISTANCE
                && simpleEnv[1] == FogBoundsSanitizer.NO_FOG_END,
                "extreme inverted env bounds clamped safely");

        float[] simpleRd = new float[]{100_000.0f, 192.0f};
        assertTrue(FogBoundsSanitizer.sanitizePair(simpleRd, true), "SimpleFog inverted renderDistance sanitized");
        assertTrue(simpleRd[0] == 100_000.0f && simpleRd[1] == 110_000.0f,
                "inverted renderDistance end raised above start");

        float[] planarStrip = new float[]{2_097_312.0f, 2_097_312.0f};
        assertTrue(FogBoundsSanitizer.decodeSodiumExtraOffset(planarStrip[0], planarStrip[1]) == 2_097_152.0f,
                "Sodium Extra PLANAR band detected");
        assertTrue(FogBoundsSanitizer.sanitizePair(planarStrip, true), "PLANAR encoding stripped when conflicting");
        assertTrue(planarStrip[0] == 160.0f && planarStrip[1] == 168.0f,
                "stripped PLANAR start/end decoded and separated cleanly");

        float[] planarKeep = new float[]{2_097_312.0f, 2_097_312.0f};
        assertTrue(FogBoundsSanitizer.sanitizePair(planarKeep, false), "PLANAR equal bounds separated while encoded");
        assertTrue(planarKeep[0] == 2_097_312.0f && planarKeep[1] == 2_097_320.0f,
                "PLANAR band preserved when not stripping");

        float[] vanilla = new float[]{172.8f, 192.0f};
        assertTrue(!FogBoundsSanitizer.sanitizePair(vanilla, true), "valid vanilla fog untouched");
        assertTrue(vanilla[0] == 172.8f && vanilla[1] == 192.0f, "valid vanilla values unchanged");

        float[] nanPair = new float[]{Float.NaN, Float.POSITIVE_INFINITY};
        assertTrue(FogBoundsSanitizer.sanitizePair(nanPair, true), "non-finite fog sanitized");
        assertTrue(nanPair[0] == FogBoundsSanitizer.MAX_SAFE_DISTANCE
                && nanPair[1] == FogBoundsSanitizer.NO_FOG_END,
                "non-finite fog clamped to safe no-fog bounds");

        assertTrue(FogBoundsSanitizer.sanitizeEndBound(Float.NaN, 192.0f) == 192.0f, "NaN end uses fallback");
        assertTrue(FogBoundsSanitizer.sanitizeEndBound(1.0E18f, 192.0f) == FogBoundsSanitizer.MAX_SAFE_DISTANCE,
                "extreme end clamped");
        assertTrue(FogBoundsSanitizer.sanitizeEndBound(-10.0f, 192.0f) == 0.0f, "negative end clamped to 0");
    }

    private static void testProjectileVisibility() {
        assertTrue(ProjectileVisibility.effectiveProjectileTrackingRange(32, 64) == 160,
                "low entityDistanceScaling (0.5 -> 32) boosted to 160 blocks");
        assertTrue(ProjectileVisibility.effectiveProjectileTrackingRange(64, 64) == 160,
                "vanilla 64-block projectile tracking boosted to 160 blocks");
        assertTrue(ProjectileVisibility.effectiveProjectileTrackingRange(200, 128) == 200,
                "higher scaled range preserved");
        assertTrue(ProjectileVisibility.effectiveProjectileTrackingRange(96, 192) == 192,
                "higher base range preserved");

        assertTrue(!ProjectileVisibility.shouldExtendProjectileRender(true, 1, 4.0),
                "throwable close-to-camera hide preserved on tick < 2");
        assertTrue(ProjectileVisibility.shouldExtendProjectileRender(true, 2, 4.0),
                "throwable renders normally once tickCount >= 2");
        assertTrue(ProjectileVisibility.shouldExtendProjectileRender(false, 0, 4.0),
                "non-throwable projectile not hidden at close distance");
        assertTrue(ProjectileVisibility.shouldExtendProjectileRender(true, 20, 100.0 * 100.0),
                "projectile renders at 100 blocks");
        assertTrue(!ProjectileVisibility.shouldExtendProjectileRender(true, 20, 170.0 * 170.0),
                "projectile beyond 160-block render floor not forced");
        assertTrue(!ProjectileVisibility.shouldExtendProjectileRender(false, true, 25, 100.0),
                "grounded arrows are not extended to 160 blocks");
        assertTrue(ProjectileVisibility.shouldExtendProjectileRender(false, false, 25, 100.0 * 100.0),
                "flying arrows still extend render distance");
        assertTrue(!ProjectileVisibility.shouldCullGroundedArrow(40.0 * 40.0, 48.0),
                "grounded arrow within 48 blocks kept");
        assertTrue(ProjectileVisibility.shouldCullGroundedArrow(50.0 * 50.0, 48.0),
                "grounded arrow beyond 48 blocks culled");

        assertTrue(!ProjectileVisibility.shouldSkipProjectileParticle(10.0 * 10.0, 48.0, 1, false),
                "close projectile particle kept");
        assertTrue(!ProjectileVisibility.shouldSkipProjectileParticle(30.0 * 30.0, 48.0, 2, false),
                "mid-range even tick particle kept");
        assertTrue(ProjectileVisibility.shouldSkipProjectileParticle(30.0 * 30.0, 48.0, 3, false),
                "mid-range odd tick particle thinned");
        assertTrue(ProjectileVisibility.shouldSkipProjectileParticle(50.0 * 50.0, 48.0, 2, false),
                "far projectile particle culled");
        assertTrue(ProjectileVisibility.shouldSkipProjectileParticle(10.0 * 10.0, 48.0, 2, true),
                "teleport burst culls projectile particles beyond 8 blocks");
    }

    private static void testAudioCullingHelper() {
        assertTrue(AudioCullingHelper.isProtectedSoundPath("entity.player.teleport"),
                "player teleport sound protected");
        assertTrue(AudioCullingHelper.isProtectedSoundPath("item.chorus_fruit.teleport"),
                "chorus fruit teleport sound protected");
        assertTrue(!AudioCullingHelper.isProtectedSoundPath("entity.zombie.ambient"),
                "ordinary distant mob sound not exempt");

        // Post-teleport same-tick scenario: listener still at origin (0,64,0), player & sound at (48,64,0), range 16
        assertTrue(!AudioCullingHelper.shouldCullByDistance(
                        48.0, 64.0, 0.0,
                        0.0, 64.0, 0.0,
                        true, 48.0, 65.62, 0.0,
                        16.0f),
                "sound at teleport destination kept even when OpenAL listener is still at pre-teleport origin");

        // Truly distant sound far from both listener and player
        assertTrue(AudioCullingHelper.shouldCullByDistance(
                        120.0, 64.0, 0.0,
                        0.0, 64.0, 0.0,
                        true, 48.0, 65.62, 0.0,
                        16.0f),
                "sound out of range of both listener and player is culled");

        // Sound near listener (e.g. freecam / normal case)
        assertTrue(!AudioCullingHelper.shouldCullByDistance(
                        10.0, 64.0, 0.0,
                        0.0, 64.0, 0.0,
                        true, 50.0, 65.62, 0.0,
                        16.0f),
                "sound near camera listener is kept");
    }

    private static void testMeshShaderConfigAndSodiumVersion() throws Exception {
        Path tmp = Files.createTempDirectory("argonium-mesh-test");
        Path cfgPath = tmp.resolve("argonium.json");
        W00tConfig cfg = new W00tConfig();
        assertTrue(cfg.meshShaderTerrain && cfg.isMeshShaderTerrainEnabled(), "meshShaderTerrain defaults to true");

        assertTrue(cfg.setCategory("mesh", false), "setCategory(mesh, false) works");
        assertTrue(!cfg.isMeshShaderTerrainEnabled(), "meshShaderTerrain disabled");

        W00tConfig.saveToPath(cfg, cfgPath);
        W00tConfig loaded = W00tConfig.loadFromPath(cfgPath);
        assertTrue(!loaded.meshShaderTerrain && !loaded.isMeshShaderTerrainEnabled(), "meshShaderTerrain round-trip");

        assertTrue(loaded.setCategory("mesh", true), "setCategory(mesh, true) works");
        assertTrue(loaded.setPreset("ultra_safe"), "ULTRA_SAFE preset set");
        assertTrue(loaded.isMeshShaderTerrainEnabled(), "ULTRA_SAFE keeps zero-loss mesh shader terrain enabled");

        loaded.resetDefaults();
        assertTrue(loaded.meshShaderTerrain && loaded.isMeshShaderTerrainEnabled(), "resetDefaults restores meshShaderTerrain");
        Files.deleteIfExists(cfgPath);
        Files.deleteIfExists(tmp);

        assertTrue("26.3".equals(ArgoniumMeshBuild.MINECRAFT_TARGET), "ArgoniumMeshBuild target is 26.3");
        assertTrue("0.9.3+mc26.3".equals(ArgoniumMeshSodiumVersion.BUILT_AGAINST), "built against Sodium 0.9.3+mc26.3");
        assertTrue(ArgoniumMeshSodiumVersion.matches("0.9.3+mc26.3"), "Sodium 0.9.3+mc26.3 matches");
        assertTrue(ArgoniumMeshSodiumVersion.matches("0.9.2+mc26.3"), "Sodium 0.9.2+mc26.3 also matches");
        assertTrue(!ArgoniumMeshSodiumVersion.matches("0.9.4+mc26.3"), "Sodium 0.9.4+mc26.3 rejected");

        ArgoniumMeshConfig mesh = new ArgoniumMeshConfig();
        mesh.enableTerrainRendering = false;
        mesh.suppressVanillaUploads = false;
        mesh.arenaTrim = false;
        mesh.maxRenderDistance = 32;
        mesh.occlusionMode = ArgoniumMeshConfig.OcclusionMode.OFF;
        mesh.occlusionAutoMinRenderDistance = 64;
        mesh.sodiumGpuVisibility = false;
        mesh.sodiumOcclusion = false;
        mesh.sodiumRemirrorOnRefusal = false;
        mesh.smartLeavesChunks = 0;
        mesh.solidLeavesChunks = 16;
        mesh.subPixelCullChunks = 20;
        mesh.plantCullChunks = 20;
        mesh.fogMode = ArgoniumMeshConfig.FogMode.VANILLA;
        mesh.debugStats = true;
        mesh.showVulkanPrompt = false;

        assertTrue(mesh.applyAutoTune(false), "applyAutoTune updates drifted mesh config");
        assertTrue(mesh.enableTerrainRendering
                && mesh.suppressVanillaUploads
                && mesh.arenaTrim
                && mesh.maxRenderDistance == ArgoniumMeshConfig.DEFAULT_MAX_RENDER_DISTANCE
                && mesh.occlusionMode == ArgoniumMeshConfig.OcclusionMode.AUTO
                && mesh.occlusionAutoMinRenderDistance == ArgoniumMeshConfig.DEFAULT_OCCLUSION_AUTO_RD
                && mesh.sodiumGpuVisibility
                && mesh.sodiumOcclusion
                && mesh.sodiumRemirrorOnRefusal
                && mesh.smartLeavesChunks == 16
                && mesh.solidLeavesChunks == 0
                && mesh.subPixelCullChunks == 0
                && mesh.plantCullChunks == 0
                && mesh.fogMode == ArgoniumMeshConfig.FogMode.OFF
                && !mesh.debugStats, "applyAutoTune enforces optimal plug-and-play settings");
        assertTrue(!mesh.showVulkanPrompt, "applyAutoTune preserves popup dismissal flag");
        assertTrue(!mesh.applyAutoTune(false), "applyAutoTune is idempotent");
        assertTrue(mesh.applyAutoTune(true) && mesh.fogMode == ArgoniumMeshConfig.FogMode.VANILLA,
                "applyAutoTune yields fog to external fog mods");
    }

    private static void testPipBoundsSanitizer() {
        long maxAlloc = 256L * 1024L * 1024L;
        assertTrue(PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 120, 3, 1.0f, 8192, maxAlloc),
                "normal PiP extent accepted");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 10, 120, 3, 1.0f, 8192, maxAlloc),
                "zero width PiP rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 20, 3, 1.0f, 8192, maxAlloc),
                "zero height PiP rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(90, 20, 10, 120, 3, 1.0f, 8192, maxAlloc),
                "negative width PiP rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 120, 90, 20, 3, 1.0f, 8192, maxAlloc),
                "negative height PiP rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 120, 0, 1.0f, 8192, maxAlloc),
                "non-positive guiScale rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 120, -2, 1.0f, 8192, maxAlloc),
                "negative guiScale rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 120, 2, Float.NaN, 8192, maxAlloc),
                "NaN scale rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(10, 20, 90, 120, 2, Float.POSITIVE_INFINITY, 8192, maxAlloc),
                "infinite scale rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(0, 0, 1_073_741_825, 16, 2, 1.0f, 8192, maxAlloc),
                "overflowing extent rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(0, 0, 3000, 100, 4, 1.0f, 8192, maxAlloc),
                "dimension exceeding maxDimension after guiScale rejected");
        assertTrue(!PipBoundsSanitizer.isValidPipExtent(0, 0, 4096, 4096, 1, 1.0f, 8192, 16L * 1024L * 1024L),
                "allocation exceeding maxMemoryAllocationSize rejected");

        assertTrue(PipBoundsSanitizer.computeSafeMaxDimension(16384, 2560, 1440) == 5120,
                "safe max dimension clamps 16384 to 2x max framebuffer axis (5120)");
        assertTrue(PipBoundsSanitizer.computeSafeMaxDimension(4096, 2560, 1440) == 4096,
                "smaller device max dimension respected");
        assertTrue(PipBoundsSanitizer.computeSafeMaxDimension(16384, 1280, 720) == 4096,
                "minimum 4096 floor respected for small framebuffers");
        assertTrue(PipBoundsSanitizer.computeSafeMaxDimension(0, 0, 0) == PipBoundsSanitizer.DEFAULT_MAX_TEXTURE_SIZE,
                "missing device/window dimensions fall back to default max texture size");
    }

    private static void testTeleportCameraTransition() {
        TeleportCameraTransition.setEnabled(true);
        TeleportCameraTransition.onWorldChange();

        assertTrue(TeleportCameraTransition.ease(0.0) == 0.0, "ease(0) == 0");
        assertTrue(TeleportCameraTransition.ease(1.0) == 1.0, "ease(1) == 1");
        assertTrue(Math.abs(TeleportCameraTransition.ease(0.5) - 0.6875) < 1e-6, "ease(0.5) == 0.6875");
        double prev = -1.0;
        for (int i = 0; i <= 20; i++) {
            double v = TeleportCameraTransition.ease(i / 20.0);
            assertTrue(v >= prev, "ease is monotonically non-decreasing");
            prev = v;
        }
        assertTrue(TeleportCameraTransition.normalizedVelocity(0.0) == 0.0
                && TeleportCameraTransition.normalizedVelocity(1.0) == 0.0
                && Math.abs(TeleportCameraTransition.normalizedVelocity(1.0 / 3.0) - 1.0) < 1e-6,
                "normalizedVelocity peaks at t=1/3 with value 1.0");
        assertTrue(TeleportCameraTransition.computeFovBoost(1.0 / 3.0, 40.0, 0.0) == 0.0f,
                "fovEffectScale=0 disables FOV pulse");
        assertTrue(TeleportCameraTransition.computeFovBoost(1.0 / 3.0, 40.0, 1.0) > 4.0f,
                "positive FOV pulse mid-flight");

        long shortDur = TeleportCameraTransition.computeDurationNs(4.0);
        long midDur = TeleportCameraTransition.computeDurationNs(36.0);
        long longDur = TeleportCameraTransition.computeDurationNs(400.0);
        assertTrue(shortDur < midDur && midDur < longDur, "duration grows with distance");
        assertTrue(longDur == Math.round(TeleportCameraTransition.MAX_DURATION_MS * 1_000_000.0),
                "long teleport duration clamped to MAX_DURATION_MS");

        long t0 = 10_000_000_000L;
        assertTrue(!TeleportCameraTransition.beginTeleport(
                        101, 7, 10, true,
                        0, 65.62, 0,
                        0, 64, 0,
                        40, 64, 0, 1.62,
                        0f, 0f, 0f, 0f, 12, t0),
                "teleport suppressed before camera is marked ready after world change");

        TeleportCameraTransition.markCameraReady(101, 7, 1);
        assertTrue(!TeleportCameraTransition.beginTeleport(
                        101, 7, 10, true,
                        0, 65.62, 0,
                        0, 64, 0,
                        40, 64, 0, 1.62,
                        0f, 0f, 0f, 0f, 12, t0),
                "tickCount < 2 does not arm cameraReady");

        TeleportCameraTransition.markCameraReady(101, 7, 5);

        assertTrue(!TeleportCameraTransition.beginTeleport(
                        101, 7, 20, true,
                        0, 65.62, 0,
                        0, 64, 0,
                        1.2, 64, 0, 1.62,
                        0f, 0f, 0f, 0f, 12, t0),
                "small setback < 2 blocks ignored");

        assertTrue(!TeleportCameraTransition.beginTeleport(
                        101, 7, 20, true,
                        0, 65.62, 0,
                        0, 64, 0,
                        2000, 64, 0, 1.62,
                        0f, 0f, 0f, 0f, 12, t0),
                "extreme 2000-block jump beyond max glide distance skipped");

        assertTrue(TeleportCameraTransition.beginTeleport(
                        101, 7, 20, true,
                        0.0, 65.62, 0.0,
                        0.0, 64.0, 0.0,
                        36.0, 70.0, 0.0, 1.62,
                        45.0f, 10.0f, 45.0f, 10.0f, 12, t0),
                "valid 36-block teleport starts transition");
        assertTrue(TeleportCameraTransition.isActive(), "transition is active");
        assertTrue(!TeleportCameraTransition.hasRotationOverride(), "unchanged rotation keeps mouse free");

        double[] outPos = new double[3];
        float[] outRot = new float[2];
        long dur36 = TeleportCameraTransition.computeDurationNs(Math.sqrt(36.0 * 36.0 + 6.0 * 6.0));
        assertTrue(TeleportCameraTransition.sampleFrame(
                        101, 7,
                        36.0, 71.62, 0.0,
                        50.0f, 12.0f, false, 1.0,
                        t0 + dur36 / 2L, outPos, outRot),
                "midpoint frame samples active transition");
        assertTrue(Math.abs(outPos[0] - 36.0 * 0.6875) < 0.05, "midpoint X matches asymmetric ease");
        assertTrue(Math.abs(outRot[0] - 50.0f) < 1e-4f && Math.abs(outRot[1] - 12.0f) < 1e-4f,
                "live mouse look preserved during glide");
        assertTrue(TeleportCameraTransition.applyFovBoost(70.0f) > 70.0f, "FOV pulse applied mid-flight");

        Vec3 listener = TeleportCameraTransition.resolveAudioListenerPos(new Vec3(outPos[0], outPos[1], outPos[2]));
        assertTrue(Math.abs(listener.x - 36.0) < 1e-6 && Math.abs(listener.y - 71.62) < 1e-6,
                "audio listener stays anchored at destination while camera glides");

        double chainedStartX = outPos[0];
        long tChain = t0 + dur36 / 2L;
        assertTrue(TeleportCameraTransition.beginTeleport(
                        101, 7, 25, true,
                        36.0, 71.62, 0.0,
                        36.0, 70.0, 0.0,
                        36.0, 70.0, 30.0, 1.62,
                        170.0f, 0.0f, -170.0f, 20.0f, 12, tChain),
                "chained teleport starts smoothly mid-flight");
        assertTrue(TeleportCameraTransition.hasRotationOverride(), "forced rotation jump activates rotation smoothing");
        assertTrue(TeleportCameraTransition.sampleFrame(
                        101, 7,
                        36.0, 71.62, 30.0,
                        -170.0f, 20.0f, false, 1.0,
                        tChain, outPos, outRot),
                "chained teleport starts at t=0 without snapping");
        assertTrue(Math.abs(outPos[0] - chainedStartX) < 0.05,
                "chained teleport preserves previous interpolated X with zero snap");
        assertTrue(Math.abs(TeleportCameraTransition.wrapDegrees(outRot[0] - 170.0f)) < 0.05f,
                "rotation wrap takes shortest arc across +-180 boundary");

        assertTrue(!TeleportCameraTransition.sampleFrame(
                        101, 7,
                        36.0, 71.62, 30.0,
                        -170.0f, 20.0f, false, 1.0,
                        tChain + 2_000_000_000L, outPos, outRot),
                "transition completes cleanly after duration");
        assertTrue(!TeleportCameraTransition.isActive(), "inactive after completion");
        assertTrue(TeleportCameraTransition.applyFovBoost(70.0f) == 70.0f, "FOV boost returns to 0");

        assertTrue(TeleportCameraTransition.beginTeleport(
                        101, 7, 30, true,
                        0.0, 65.62, 0.0,
                        0.0, 64.0, 0.0,
                        20.0, 64.0, 0.0, 1.62,
                        0f, 0f, 0f, 0f, 12, tChain + 3_000_000_000L),
                "start transition for mismatch check");
        assertTrue(!TeleportCameraTransition.sampleFrame(
                        202, 7,
                        20.0, 65.62, 0.0,
                        0f, 0f, false, 1.0,
                        tChain + 3_050_000_000L, outPos, outRot),
                "dimension change cancels transition immediately");
        assertTrue(!TeleportCameraTransition.isActive(), "cancelled after level mismatch");

        TeleportCameraTransition.setEnabled(false);
        assertTrue(!TeleportCameraTransition.beginTeleport(
                        101, 7, 35, true,
                        0.0, 65.62, 0.0,
                        0.0, 64.0, 0.0,
                        20.0, 64.0, 0.0, 1.62,
                        0f, 0f, 0f, 0f, 12, tChain + 4_000_000_000L),
                "disabled toggle skips transitions");
        TeleportCameraTransition.setEnabled(true);
        TeleportCameraTransition.onWorldChange();
    }

    private static void testProjectilePredictionState() {
        ProjectilePredictionState state = new ProjectilePredictionState();
        int id1 = state.allocateId();
        int id2 = state.allocateId();
        assertTrue(ProjectilePredictionState.isPredictedId(id1) && ProjectilePredictionState.isPredictedId(id2),
                "predicted projectile IDs live in disjoint negative pool");
        assertTrue(id1 <= -100_000 && id1 >= -2_000_000 && id1 != id2,
                "predicted projectile IDs avoid PearlOptimizer (-1..-9999) and Cushion (-2.1M..-3M)");

        long t0 = 10_000_000_000L;
        state.register(id1, "minecraft:snowball", 0.0, 65.5, 0.0, 0.0, 0.0, 1.5, false, t0, 100L);
        ProjectilePredictionState.MatchResult throwableMatch = state.matchServerSpawn(
                501, "minecraft:snowball", 0.2, 65.5, 0.4, 1.0, 0.0, 0.0, 1.5,
                t0 + 40_000_000L, 101L
        );
        assertTrue(throwableMatch.outcome() == ProjectilePredictionState.MatchOutcome.HIDE_SERVER_KEEP_PREDICTED
                        && throwableMatch.predictedId() == id1,
                "throwable matches server entity and keeps predicted entity visible");
        assertTrue(state.shouldHideServerEntity(501), "matched server throwable hidden");

        assertTrue(state.onPredictedHit(id1, 105L), "predicted throwable hit removes predicted entry");
        assertTrue(state.shouldHideServerEntity(501),
                "server throwable stays hidden briefly after predicted hit to prevent trailing flash");

        state.register(id2, "minecraft:arrow", 0.0, 65.5, 0.0, 0.0, 0.0, 3.0, true, t0, 100L);
        ProjectilePredictionState.MatchResult lowPingArrow = state.matchServerSpawn(
                502, "minecraft:arrow", 0.1, 65.5, 0.2, 1.0, 0.0, 0.0, 3.0,
                t0 + 20_000_000L, 101L
        );
        assertTrue(lowPingArrow.outcome() == ProjectilePredictionState.MatchOutcome.SWAP_TO_SERVER_NOW
                        && lowPingArrow.predictedId() == id2,
                "persistent arrow within 2.5m swaps immediately to server entity");
        assertTrue(!state.shouldHideServerEntity(502), "swapped persistent arrow is not hidden");

        int id3 = state.allocateId();
        state.register(id3, "minecraft:arrow", 0.0, 65.5, 0.0, 0.0, 0.0, 3.0, true, t0, 100L);
        ProjectilePredictionState.MatchResult highPingArrow = state.matchServerSpawn(
                503, "minecraft:arrow", 0.1, 65.5, 0.2, 16.0, 0.0, 0.0, 3.0,
                t0 + 80_000_000L, 102L
        );
        assertTrue(highPingArrow.outcome() == ProjectilePredictionState.MatchOutcome.BIND_SHORT_HANDOFF
                        && highPingArrow.predictedId() == id3,
                "far persistent arrow binds short handoff");
        assertTrue(state.shouldHideServerEntity(503), "bound high-ping arrow hidden during handoff");
        assertTrue(state.onPredictedHit(id3, 104L), "predicted hit on persistent arrow removes prediction");
        assertTrue(!state.shouldHideServerEntity(503), "persistent server arrow unhides on predicted hit");

        int id4 = state.allocateId();
        state.register(id4, "minecraft:egg", 10.0, 65.0, 10.0, 1.0, 0.0, 0.0, false, t0, 200L);
        IntArrayList expired = new IntArrayList();
        state.collectExpired(200L + ProjectilePredictionState.UNCONFIRMED_TTL_TICKS, expired);
        assertTrue(expired.size() == 1 && expired.getInt(0) == id4, "unconfirmed prediction expires after TTL");
        assertTrue(state.activeCount() == 0, "state clean after expiry");
    }

    private static void testCushionGeometryAndPrediction() {
        assertTrue(CushionGeometry.isSingleColumnAligned(10.0, 64.0, 10.0, 11.0, 64.25, 11.0),
                "grid-aligned 1x0.25x1 cushion is single-column aligned");
        assertTrue(!CushionGeometry.isSingleColumnAligned(10.2, 64.0, 10.0, 11.2, 64.25, 11.0),
                "cushion straddling X boundary is not single-column aligned");
        assertTrue(CushionGeometry.canSkipCachedSurvivalCheck(true, true, true, true, true, false, 3),
                "cached survival check skippable when states unchanged and within refresh budget");
        assertTrue(!CushionGeometry.canSkipCachedSurvivalCheck(true, true, true, false, true, false, 1),
                "changed below block invalidates cache");
        assertTrue(!CushionGeometry.canSkipCachedSurvivalCheck(true, true, true, true, false, false, 1),
                "non-empty fluid invalidates cache");
        assertTrue(!CushionGeometry.canSkipCachedSurvivalCheck(true, true, true, true, true, false, 4),
                "periodic full refresh triggers every 4 check intervals");

        CushionPredictionState state = new CushionPredictionState();
        int predId = state.allocateId();
        assertTrue(CushionPredictionState.isPredictedId(predId), "cushion ID in -2.1M..-3M pool");
        long t0 = 20_000_000_000L;
        state.registerPlaced(predId, 5.5, 65.0, 5.5, t0, 100L);
        state.queuePendingSit(5.5, 65.0, 5.5, 0, t0 + 30_000_000L);

        assertTrue(state.matchServerSpawn(5.5, 65.0, 5.5, t0 + 60_000_000L) == predId,
                "server cushion spawn reconciles placed prediction");
        assertTrue(state.consumePendingSit(5.5, 65.0, 5.5, t0 + 60_000_000L) == 0,
                "pending sit replays on matching server cushion");
        assertTrue(state.consumePendingSit(5.5, 65.0, 5.5, t0 + 65_000_000L) == -1,
                "pending sit consumed only once");

        state.markServerBroken(777, 100L);
        assertTrue(state.isPredictedBroken(777), "broken server cushion marked hidden");
        state.collectExpired(100L + CushionPredictionState.BREAK_TTL_TICKS, t0 + 2_000_000_000L, new IntArrayList());
        assertTrue(!state.isPredictedBroken(777), "rejected cushion break rolls back after TTL");
    }

    private static void testAnchorPredictionAndSoundDedup() {
        assertTrue(AnchorWaterCheck.shouldPredictDetonation(true, false, 1, true),
                "Overworld/End charged anchor predicts detonation");
        assertTrue(!AnchorWaterCheck.shouldPredictDetonation(false, false, 4, true),
                "Nether anchor NEVER predicts detonation even when client env attribute defaults to false");
        assertTrue(!AnchorWaterCheck.shouldPredictDetonation(true, true, 4, true),
                "anchor where RESPAWN_ANCHOR_WORKS=true never predicts detonation");
        assertTrue(!AnchorWaterCheck.shouldPredictDetonation(true, false, 0, true),
                "uncharged anchor does not predict detonation");

        AnchorPredictionState anchorState = new AnchorPredictionState();
        long t0 = 30_000_000_000L;
        anchorState.recordDetonation(10.5, 64.5, 10.5, t0);
        assertTrue(anchorState.consumeMatchingServerExplosion(10.6, 64.5, 10.4, t0 + 100_000_000L),
                "matching server explosion deduplicated");
        assertTrue(!anchorState.consumeMatchingServerExplosion(10.6, 64.5, 10.4, t0 + 120_000_000L),
                "dedup slot consumed once");

        for (int i = 0; i < 4; i++) {
            assertTrue(!anchorState.shouldThrottleExplosionBurst(500L, 4),
                    "first 4 explosion bursts allowed per tick");
        }
        assertTrue(anchorState.shouldThrottleExplosionBurst(500L, 4),
                "5th explosion burst in same tick throttled");
        assertTrue(!anchorState.shouldThrottleExplosionBurst(501L, 4),
                "explosion burst budget resets on next tick");

        for (int i = 0; i < 4; i++) {
            assertTrue(anchorState.tryAcquireAnimateTick(500L, 4), "anchor ambient tick within cap");
        }
        assertTrue(!anchorState.tryAcquireAnimateTick(500L, 4), "anchor ambient tick capped per tick");

        ClientSoundDedup.clear();
        ClientSoundDedup.record("minecraft:entity.cushion.place", 10.5, 64.0, 10.5, t0, 500_000_000L);
        assertTrue(ClientSoundDedup.shouldSuppress("minecraft:entity.cushion.place", 10.8, 64.1, 10.2, t0 + 50_000_000L),
                "duplicate predicted sound suppressed within radius and window");
        assertTrue(!ClientSoundDedup.shouldSuppress("minecraft:entity.cushion.place", 10.8, 64.1, 10.2, t0 + 60_000_000L),
                "sound dedup entry consumed after single suppression");
        ClientSoundDedup.record("minecraft:entity.cushion.break", 0.0, 64.0, 0.0, t0, 100_000_000L);
        assertTrue(!ClientSoundDedup.shouldSuppress("minecraft:entity.cushion.break", 0.0, 64.0, 0.0, t0 + 200_000_000L),
                "expired sound dedup entry ignored");
    }

    private static void testPacketBudgetAndXaeroWriterCap() {
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 32, 0) == 4_000_000L,
                "PERFORMANCE packet drain base budget is 4 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.BALANCED, 32, 0) == 6_000_000L,
                "BALANCED packet drain base budget is 6 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.ULTRA_SAFE, 32, 0) == 12_000_000L,
                "ULTRA_SAFE packet drain base budget is 12 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 256, 0) == 8_000_000L,
                "backlog >= 256 escalates packet drain budget to 8 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 512, 0) == 14_000_000L,
                "backlog >= 512 escalates packet drain budget to 14 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 32, 0, true) == 3_000_000L,
                "burst mode PERFORMANCE packet drain base budget is 3 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.BALANCED, 32, 0, true) == 4_500_000L,
                "burst mode BALANCED packet drain base budget is 4.5 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.ULTRA_SAFE, 32, 0, true) == 8_000_000L,
                "burst mode ULTRA_SAFE packet drain base budget is 8 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 1536, 0, true) == 7_000_000L,
                "burst mode large backlog caps escalation at 7 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 10, 4) == 8_000_000L,
                "4 consecutive deferrals escalate packet drain budget to 8 ms");
        assertTrue(PacketDrainBudget.budgetNs(W00tProfile.PERFORMANCE, 10, 8) == 14_000_000L,
                "8 consecutive deferrals escalate packet drain budget to 14 ms");
        assertTrue(!PacketDrainBudget.shouldDefer(0, 5_000_000L, 4_000_000L),
                "packet drain never defers before processing at least 1 packet");
        assertTrue(PacketDrainBudget.shouldDefer(1, 4_000_000L, 4_000_000L),
                "packet drain defers after >= 1 packet once budget exhausted");

        assertTrue(XaeroThrottlePolicy.worldMapWriterMaxDeltaMs(W00tProfile.PERFORMANCE, false, false) == 10L,
                "PERFORMANCE writer max delta is 10 ms");
        assertTrue(XaeroThrottlePolicy.worldMapWriterMaxDeltaMs(W00tProfile.BALANCED, false, false) == 16L,
                "BALANCED writer max delta is 16 ms");
        assertTrue(XaeroThrottlePolicy.worldMapWriterMaxDeltaMs(W00tProfile.ULTRA_SAFE, false, false) == 25L,
                "ULTRA_SAFE writer max delta is 25 ms");
        assertTrue(XaeroThrottlePolicy.worldMapWriterMaxDeltaMs(W00tProfile.ULTRA_SAFE, true, false) == 6L,
                "warmup writer max delta caps to 6 ms");
        assertTrue(XaeroThrottlePolicy.clampLastWriteMs(-1L, 1_000L, 10L) == -1L,
                "uninitialized lastWrite sentinel preserved");
        assertTrue(XaeroThrottlePolicy.clampLastWriteMs(800L, 1_000L, 10L) == 990L,
                "stale lastWrite clamped to now - maxDeltaMs");
        assertTrue(XaeroThrottlePolicy.clampLastWriteMs(995L, 1_000L, 10L) == 995L,
                "recent lastWrite untouched");

        assertTrue(!TeleportFrameProbe.isEnabled(),
                "TeleportFrameProbe disabled by default without debugStats or system property");
    }

    private static void testModTweakCatalogIntegrity() {
        assertTrue(ModTweakCatalog.count() >= 120,
                "catalog supports >= 120 popular mods (got " + ModTweakCatalog.count() + ")");
        assertTrue(CompanionConfigTuner.supportedModCount() == ModTweakCatalog.count(),
                "CompanionConfigTuner.supportedModCount matches catalog");

        Set<String> seenIds = new HashSet<>();
        Map<ModCategory, Integer> counts = new EnumMap<>(ModCategory.class);
        for (ModTweakSpec spec : ModTweakCatalog.all()) {
            assertTrue(spec.id() != null && !spec.id().isBlank(), "spec id non-blank");
            assertTrue(seenIds.add(spec.id()), "unique spec id: " + spec.id());
            assertTrue(spec.modIds() != null && !spec.modIds().isEmpty(), "modIds non-empty for " + spec.id());
            assertTrue(spec.displayName() != null && !spec.displayName().isBlank(), "displayName non-blank");
            assertTrue(spec.summary() != null && !spec.summary().isBlank(), "summary non-blank");
            assertTrue(spec.category() != null && spec.action() != null, "category & action non-null");
            counts.merge(spec.category(), 1, Integer::sum);
        }
        for (ModCategory cat : ModCategory.values()) {
            int count = counts.getOrDefault(cat, 0);
            assertTrue(count >= 10, "category " + cat.key() + " has >= 10 mods (got " + count + ")");
            assertTrue(ModCategory.parse(cat.key()) == cat, "ModCategory.parse(" + cat.key() + ")");
        }
    }

    private static void testConfigFormatEditors() throws Exception {
        Path dir = Files.createTempDirectory("argonium-editors-test");

        Path jsonFile = dir.resolve("nested.json");
        Files.writeString(jsonFile, """
                {
                  "outer": {
                    "inner": {
                      "flag": false,
                      "count": 100
                    }
                  },
                  "entities": {
                    "minecraft:ender_pearl": true
                  }
                }
                """);
        var jRes = ConfigFormatEditors.editJson(jsonFile, "nested.json", root -> {
            int c = 0;
            c += ConfigFormatEditors.setPathBoolIfPresent(root, "outer.inner.flag", true);
            c += ConfigFormatEditors.setPathIntIfPresent(root, "outer.inner.count", 42);
            c += ConfigFormatEditors.setPathBoolIfPresent(root, "entities.minecraft:ender_pearl", false);
            return c;
        });
        assertTrue(jRes.filesChanged() == 1 && jRes.keysChanged() == 3, "JSON nested edits applied");
        assertTrue(Files.exists(dir.resolve("nested.json.w00t.bak")), "JSON backup created");
        var jIdem = ConfigFormatEditors.editJson(jsonFile, "nested.json", root ->
                ConfigFormatEditors.setPathBoolIfPresent(root, "outer.inner.flag", true));
        assertTrue(jIdem.filesChanged() == 0, "JSON editor is idempotent");

        Path json5File = dir.resolve("sample.json5");
        Files.writeString(json5File, """
                {
                  /* header block comment
                     spanning lines */
                  "General settings": {
                    // line comment
                    "lawfulAllList": true, // trailing comment
                    unquotedFlag: false,
                  },
                  debug: "ON",
                }
                """);
        var j5Res = ConfigFormatEditors.editJson5(json5File, "sample.json5", Map.of(
                "General settings.lawfulAllList", "false",
                "General settings.unquotedFlag", "true",
                "debug", "\"OFF\""
        ));
        assertTrue(j5Res.filesChanged() == 1 && j5Res.keysChanged() == 3, "JSON5 edits applied");
        String j5After = Files.readString(json5File);
        assertTrue(j5After.contains("/* header block comment")
                && j5After.contains("// line comment")
                && j5After.contains("\"lawfulAllList\": false, // trailing comment")
                && j5After.contains("unquotedFlag: true,")
                && j5After.contains("debug: \"OFF\","),
                "JSON5 preserves comments, trailing commas, and unquoted keys");
        var j5Idem = ConfigFormatEditors.editJson5(json5File, "sample.json5", Map.of(
                "General settings.lawfulAllList", "false",
                "General settings.unquotedFlag", "true",
                "debug", "\"OFF\""
        ));
        assertTrue(j5Idem.filesChanged() == 0, "JSON5 editor is idempotent");

        Path tomlFile = dir.resolve("sample.toml");
        Files.writeString(tomlFile, """
                # top comment
                topFlag = false
                ["Camera Shake"]
                enabled = true # inline comment
                [a.b]
                mode = "HIGH"
                """);
        var tomlRes = ConfigFormatEditors.editToml(tomlFile, "sample.toml", Map.of(
                "", Map.of("topFlag", "true"),
                "Camera Shake", Map.of("enabled", "false"),
                "a.b", Map.of("mode", "\"LOW\"")
        ));
        assertTrue(tomlRes.filesChanged() == 1 && tomlRes.keysChanged() == 3, "TOML quoted & dotted sections edited");
        String tomlAfter = Files.readString(tomlFile);
        assertTrue(tomlAfter.contains("# top comment")
                && tomlAfter.contains("topFlag = true")
                && tomlAfter.contains("enabled = false # inline comment")
                && tomlAfter.contains("mode = \"LOW\""),
                "TOML preserves comments and formatting");

        Path txtFile = dir.resolve("badopt.txt");
        Files.writeString(txtFile, "# comment\nenable_lightmap_caching: false\nlog_config: true\n");
        var txtRes = ConfigFormatEditors.editColonTxt(txtFile, "badopt.txt",
                Map.of("enable_lightmap_caching", "true", "log_config", "false"), true);
        assertTrue(txtRes.filesChanged() == 1 && txtRes.keysChanged() == 2, "Colon-TXT edits applied");
        assertTrue(Files.readString(txtFile).contains("enable_lightmap_caching: true"), "Colon-TXT spacing preserved");

        Path yamlFile = dir.resolve("sample.yml");
        Files.writeString(yamlFile, "general:\n  debug: true # keep comment\n");
        var yamlRes = ConfigFormatEditors.editYaml(yamlFile, "sample.yml", Map.of("general.debug", "false"));
        assertTrue(yamlRes.filesChanged() == 1 && Files.readString(yamlFile).contains("  debug: false # keep comment"),
                "YAML indentation & comment preserved");
    }

    private static void testExpandedModTweakSuite() throws Exception {
        Path dir = Files.createTempDirectory("argonium-expanded-tuner");

        Files.writeString(dir.resolve("sodium-extra-options.json"), """
                {
                  "particle_settings": { "rain_splash": true },
                  "render_settings": { "limit_beacon_beam_height": false },
                  "extra_settings": { "steady_debug_hud": false, "steady_debug_hud_refresh_interval": 1, "use_adaptive_sync": false }
                }
                """);
        Files.writeString(dir.resolve("DistantHorizons.toml"), """
                [client.advanced.multiThreading]
                numberOfThreads = 1
                runTimeRatio = 1.0
                [client.advanced.graphics.culling]
                disableFrustumCulling = true
                disableDirectionalCulling = true
                """);
        Files.writeString(dir.resolve("bobby.conf"), "no-block-entities=false\nunload-delay-secs=120\ntaint-fake-chunks=true\n");
        Files.writeString(dir.resolve("voxy-config.json"), """
                { "service_threads": 1, "dont_use_sodium_builder_threads": true }
                """);
        Files.writeString(dir.resolve("badoptimizations.txt"), """
                enable_lightmap_caching: false
                enable_entity_renderer_caching: false
                log_config: true
                """);
        Files.writeString(dir.resolve("scalablelux.properties"), "parallelism=-1\n");
        Files.writeString(dir.resolve("threadtweak.json"), """
                { "threadCount": { "bootstrap": 2, "main": 16 }, "threadPriority": { "game": 5, "main": 5, "io": 5, "integratedServer": 5 } }
                """);
        Files.writeString(dir.resolve("ixeris.toml"), """
                allowBusyWaitInFramerateLimiter = false
                flexibleThreading = false
                fullyBlockingMode = true
                logPollingCalls = true
                [bufferedRawInput]
                mouse = false
                """);
        Files.writeString(dir.resolve("stfu.json5"), """
                {
                  disableSplash: false,
                  disableWidgetFade: false,
                  renderThreadPriority: 5,
                  serverThreadPriority: 5,
                  ioThreadPriority: 5
                }
                """);
        Files.createDirectories(dir.resolve("asyncparticles"));
        Files.writeString(dir.resolve("asyncparticles").resolve("asyncparticles.json"), """
                {
                  "particle": { "particleLimit": 16384, "cleanupStrategy": "NONE", "particleLightCache": false },
                  "tick": { "tickWeatherAsync": false },
                  "rendering": { "gpuAcceleration": false }
                }
                """);
        Files.createDirectories(dir.resolve("particlerain"));
        Files.writeString(dir.resolve("particlerain").resolve("config.json"), """
                { "perf": { "particleAmount": 2000, "particleDistance": 24, "surfaceRange": 120 } }
                """);
        Files.writeString(dir.resolve("lambdynlights.toml"), """
                mode = "fancy"
                chunk_rebuild_scheduler = "immediate"
                [adaptive_ticking]
                slow = 2
                slower = 4
                background_sleep = false
                """);
        Files.writeString(dir.resolve("betterclouds-v1.json"), """
                { "usePersistentBuffers": false, "useFrustumCulling": false, "chunkSize": 32, "samplingScale": 1.0 }
                """);
        Files.createDirectories(dir.resolve("sound_physics_remastered"));
        Files.writeString(dir.resolve("sound_physics_remastered").resolve("soundphysics.properties"),
                "evaluate_ambient_sounds=true\nenvironment_evaluation_ray_count=32\nmax_occlusion_rays=16\n");
        Files.writeString(dir.resolve("SoundPhysicsPerfected.json5"), """
                {
                  raysCast: 200,
                  debug: "ON",
                  disableFXOnUI: false
                }
                """);
        Files.createDirectories(dir.resolve("dsurround"));
        Files.writeString(dir.resolve("dsurround").resolve("dsurround.json"), """
                {
                  "soundSystem": { "enableSoundPruning": false, "cullInterval": 20 },
                  "enhancedSounds": { "reverbRays": 32, "reverbRayTraceDistance": 128 },
                  "soundOptions": { "logStacktraceWhenDiscarding": true }
                }
                """);
        Files.createDirectories(dir.resolve("presencefootsteps"));
        Files.writeString(dir.resolve("presencefootsteps").resolve("userconfig.json"), """
                {
                  "debug": {
                    "visualiser": true
                  },
                  "performance": {
                    "maxSteppingEntities": 50
                  }
                }
                """);
        Files.writeString(dir.resolve("xaerominimap.txt"), "debugEntityIcons:true\nradarHideInvisibleEntities:false\n");
        Files.writeString(dir.resolve("modmenu.json"), "{ \"update_checker\": true, \"button_update_badge\": true }\n");
        Files.writeString(dir.resolve("betterf3.json"), "{ \"general\": { \"animations\": true, \"always_show_profiler\": true } }\n");
        Files.writeString(dir.resolve("vmp.properties"), "use_async_logging=false\nshow_async_loading_messages=true\n");
        Files.writeString(dir.resolve("immersive_optimization.json"), """
                { "enableEntities": false, "stressedThreshold": 60, "entities": { "minecraft:ender_pearl": true }, "blockEntities": { "*": true } }
                """);
        Files.writeString(dir.resolve("lazy-ai.json"), """
                { "AIOptimizationType": "Static", "DistanceScaling": "Low", "EnableVanillaMobTicking": true }
                """);
        Files.writeString(dir.resolve("skinlayers.json"), "{ \"renderDistanceLOD\": 16, \"fastRender\": false }\n");
        Files.writeString(dir.resolve("waveycapes.json"), "{ \"capeStyle\": \"SMOOTH\", \"capeMovement\": \"BASIC_SIMULATION_3D\" }\n");
        Files.writeString(dir.resolve("easymagic-client.toml"), "render_enchanting_table_contents = \"FLOATING\"\n");
        Files.createDirectories(dir.resolve("bettercombat"));
        Files.writeString(dir.resolve("bettercombat").resolve("client.json5"), """
                {
                  "isDebugOBBEnabled": true,
                  "isShowingWeaponTrails": true
                }
                """);
        Files.writeString(dir.resolve("flow.config.json"), "{ \"disableBgBlur\": false, \"disableCrossInventoryAnimations\": false }\n");
        Files.writeString(dir.resolve("notloaded.json"), "{ \"flag\": false }\n");

        Set<String> loaded = Set.of(
                "sodium-extra", "distanthorizons", "bobby", "voxy",
                "badoptimizations", "scalablelux", "threadtweak", "ixeris", "stfu",
                "asyncparticles", "particlerain", "lambdynlights", "betterclouds",
                "sound_physics_remastered", "soundphysicsperfected", "dsurround", "presencefootsteps",
                "xaerominimap", "modmenu", "betterf3", "vmp", "immersive_optimization", "lazy-ai",
                "skinlayers3d", "waveycapes", "easymagic", "bettercombat", "flow"
        );

        var perfReport = CompanionConfigTuner.tuneAll(dir, W00tProfile.PERFORMANCE, 16, loaded::contains);
        assertTrue(perfReport.modsScanned() == 28 && perfReport.filesChanged() == 28 && perfReport.keysChanged() > 50,
                "all 28 expanded companion configs tuned on PERFORMANCE (got " + perfReport.filesChanged() + " files, " + perfReport.keysChanged() + " keys)");
        assertTrue(Files.readString(dir.resolve("DistantHorizons.toml")).contains("numberOfThreads = 4"),
                "Distant Horizons threads scaled for 16-thread CPU");
        assertTrue(Files.readString(dir.resolve("scalablelux.properties")).contains("parallelism=4"),
                "ScalableLux threads coordinated to 4");
        assertTrue(Files.readString(dir.resolve("lambdynlights.toml")).contains("mode = \"fastest\""),
                "LambDynamicLights set to fastest in PERFORMANCE");
        assertTrue(Files.readString(dir.resolve("waveycapes.json")).contains("\"capeStyle\": \"BLOCKY\""),
                "WaveyCapes set to BLOCKY in PERFORMANCE");
        assertTrue(Files.readString(dir.resolve("easymagic-client.toml")).contains("\"NONE\""),
                "EasyMagic set to NONE in PERFORMANCE");
        assertTrue(Files.readString(dir.resolve("bettercombat").resolve("client.json5")).contains("\"isDebugOBBEnabled\": false"),
                "BetterCombat debug OBB disabled");
        String ioAfter = Files.readString(dir.resolve("immersive_optimization.json"));
        assertTrue(ioAfter.contains("\"minecraft:ender_pearl\": false"),
                "Immersive Optimization ender_pearl excluded for prediction parity");
        assertTrue(ioAfter.contains("\"minecraft:chest\": false")
                        && ioAfter.contains("\"minecraft:trapped_chest\": false")
                        && ioAfter.contains("\"minecraft:ender_chest\": false")
                        && ioAfter.contains("\"minecraft:shulker_box\": false"),
                "Immersive Optimization animated chest/shulker block entities unthrottled");
        assertTrue(Files.readString(dir.resolve("notloaded.json")).contains("\"flag\": false")
                && !Files.exists(dir.resolve("notloaded.json.w00t.bak")),
                "unloaded mod untouched");

        var perfIdem = CompanionConfigTuner.tuneAll(dir, W00tProfile.PERFORMANCE, 16, loaded::contains);
        assertTrue(perfIdem.filesChanged() == 0 && perfIdem.keysChanged() == 0,
                "expanded mod tuning is 100% idempotent");

        var safeReport = CompanionConfigTuner.tuneAll(dir, W00tProfile.ULTRA_SAFE, 16, loaded::contains);
        assertTrue(safeReport.filesChanged() >= 15,
                "ULTRA_SAFE restores visual/particle/animation settings across companion mods");
        assertTrue(Files.readString(dir.resolve("lambdynlights.toml")).contains("mode = \"fancy\""),
                "ULTRA_SAFE restores fancy LambDynamicLights");
        assertTrue(Files.readString(dir.resolve("waveycapes.json")).contains("\"capeStyle\": \"SMOOTH\""),
                "ULTRA_SAFE restores SMOOTH WaveyCapes");
        assertTrue(Files.readString(dir.resolve("easymagic-client.toml")).contains("\"FLOATING\""),
                "ULTRA_SAFE restores FLOATING EasyMagic");
        assertTrue(Files.readString(dir.resolve("badoptimizations.txt")).contains("enable_lightmap_caching: true"),
                "ULTRA_SAFE keeps lossless BadOptimizations caches enabled");

        Path sodiumDir = Files.createTempDirectory("argonium-sodium-defer-test");
        Path sodiumOpts = sodiumDir.resolve("sodium-options.json");
        String sodiumTemplate = """
                {
                  "performance": {
                    "chunk_builder_threads": 2,
                    "chunk_build_defer_mode": "ONE_FRAME"
                  }
                }
                """;
        Files.writeString(sodiumOpts, sodiumTemplate);
        CompanionConfigTuner.tuneAll(sodiumDir, W00tProfile.PERFORMANCE, 16, Set.of("sodium", "obe")::contains);
        assertTrue(Files.readString(sodiumOpts).contains("\"chunk_build_defer_mode\": \"ZERO_FRAMES\""),
                "Sodium defer mode uses ZERO_FRAMES when OBE is present");

        Files.writeString(sodiumOpts, sodiumTemplate);
        CompanionConfigTuner.tuneAll(sodiumDir, W00tProfile.BALANCED, 16, Set.of("sodium", "enhancedblockentities")::contains);
        assertTrue(Files.readString(sodiumOpts).contains("\"chunk_build_defer_mode\": \"ZERO_FRAMES\""),
                "Sodium defer mode uses ZERO_FRAMES when EBE is present");

        Files.writeString(sodiumOpts, sodiumTemplate);
        CompanionConfigTuner.tuneAll(sodiumDir, W00tProfile.PERFORMANCE, 16, Set.of("sodium")::contains);
        assertTrue(Files.readString(sodiumOpts).contains("\"chunk_build_defer_mode\": \"ALWAYS\""),
                "Sodium defer mode uses ALWAYS when no baked-BE mod is loaded");

        Files.writeString(sodiumOpts, sodiumTemplate);
        CompanionConfigTuner.tuneAll(sodiumDir, W00tProfile.ULTRA_SAFE, 16, Set.of("sodium")::contains);
        assertTrue(Files.readString(sodiumOpts).contains("\"chunk_build_defer_mode\": \"ZERO_FRAMES\""),
                "Sodium defer mode uses ZERO_FRAMES under ULTRA_SAFE");
    }

    private static void testDimensionTransitionAndAntiStutter() {
        DimensionTransitionEffect.onWorldDisconnect();
        DimensionTransitionEffect.setEnabled(true);

        assertTrue(DimensionTransitionEffect.Theme.fromDimensionId("minecraft:overworld") == DimensionTransitionEffect.Theme.OVERWORLD,
                "overworld theme resolved");
        assertTrue(DimensionTransitionEffect.Theme.fromDimensionId("minecraft:the_nether") == DimensionTransitionEffect.Theme.NETHER,
                "nether theme resolved");
        assertTrue(DimensionTransitionEffect.Theme.fromDimensionId("minecraft:the_end") == DimensionTransitionEffect.Theme.END,
                "end theme resolved");
        assertTrue(DimensionTransitionEffect.Theme.fromDimensionId("aether:the_aether") == DimensionTransitionEffect.Theme.CUSTOM,
                "modded dimension resolves CUSTOM theme");
        assertTrue(DimensionTransitionEffect.Theme.parse("nether") == DimensionTransitionEffect.Theme.NETHER,
                "Theme.parse works");

        long t0 = 50_000_000_000L;
        DimensionTransitionEffect.onDimensionChange("minecraft:overworld", "minecraft:the_nether", t0);
        assertTrue(DimensionTransitionEffect.isPendingArrival(t0 + 100_000_000L), "pending arrival active while loading");
        assertTrue(DimensionTransitionEffect.currentTheme() == DimensionTransitionEffect.Theme.NETHER, "theme switched to NETHER");
        assertTrue(!DimensionTransitionEffect.isVisualActive(t0 + 100_000_000L), "visual waits until loading screen closes");

        assertTrue(DimensionTransitionEffect.onLoadingScreenClosed(t0 + 300_000_000L), "closing loading screen activates arrival");
        assertTrue(!DimensionTransitionEffect.isPendingArrival(t0 + 300_000_000L), "pending cleared on close");
        assertTrue(DimensionTransitionEffect.isVisualActive(t0 + 300_000_000L), "visual active after close");
        assertTrue(!DimensionTransitionEffect.onLoadingScreenClosed(t0 + 301_000_000L), "second close is a no-op");

        float pStart = DimensionTransitionEffect.progress(t0 + 300_000_000L);
        assertTrue(pStart == 0.0f, "progress starts at 0");
        assertTrue(DimensionTransitionEffect.flashAlpha(0.0f) > 0.7f, "flash peaks at start");
        assertTrue(DimensionTransitionEffect.flashAlpha(0.4f) == 0.0f, "flash finishes before half duration");
        assertTrue(DimensionTransitionEffect.vignetteAlpha(0.0f) > 0.9f && DimensionTransitionEffect.vignetteAlpha(0.95f) > 0.0f,
                "vignette decays across arrival");
        assertTrue(DimensionTransitionEffect.vortexAlpha(0.08f) > DimensionTransitionEffect.vortexAlpha(0.75f),
                "vortex peaks early then fades");
        assertTrue(DimensionTransitionEffect.veilAlpha(0.0f) > 0.7f && DimensionTransitionEffect.veilAlpha(0.70f) == 0.0f,
                "veil fades smoothly");
        assertTrue((DimensionTransitionEffect.additiveRgb(1.0f, 1.0f, 0.5f, 0.25f) & 0xFF000000) == 0xFF000000,
                "additiveRgb preserves opaque alpha for additive blending");

        long arriveNs = t0 + 300_000_000L;
        float fovStart = DimensionTransitionEffect.applyFovWarp(90.0f, 1.0, arriveNs);
        assertTrue(Math.abs(fovStart - (90.0f + DimensionTransitionEffect.Theme.NETHER.maxFovDeg)) < 0.01f,
                "NETHER FOV warp adds +24 deg at t=0");
        float fovUndershoot = DimensionTransitionEffect.applyFovWarp(90.0f, 1.0,
                arriveNs + Math.round(DimensionTransitionEffect.Theme.NETHER.fovDurationNs * 0.78));
        assertTrue(fovUndershoot < 90.0f && fovUndershoot >= 86.5f,
                "elastic FOV shockwave gently undershoots before settling");
        float fovClamped = DimensionTransitionEffect.applyFovWarp(130.0f, 1.0, arriveNs);
        assertTrue(fovClamped <= DimensionTransitionEffect.MAX_TOTAL_FOV_DEG, "FOV warp clamped at max total FOV");
        assertTrue(DimensionTransitionEffect.applyFovWarp(90.0f, 0.0, arriveNs) == 90.0f,
                "fovEffectScale=0 disables FOV warp");

        float rollStart = DimensionTransitionEffect.computeCameraRollRad(arriveNs, 1.0);
        assertTrue(Math.abs(rollStart) > 0.04f, "camera roll active at arrival");
        assertTrue(DimensionTransitionEffect.computeCameraRollRad(arriveNs, 0.0) == 0.0f,
                "screenEffectScale=0 disables camera roll");
        assertTrue(DimensionTransitionEffect.computeCameraRollRad(arriveNs + DimensionTransitionEffect.ROLL_DURATION_NS, 1.0) == 0.0f,
                "camera roll expires after ROLL_DURATION_NS");

        assertTrue(DimensionTransitionEffect.consumeParticleBurstWave(arriveNs) == 0,
                "particle wave 1 waits past initial chunk arrival frame");
        assertTrue(DimensionTransitionEffect.consumeParticleBurstWave(arriveNs + DimensionTransitionEffect.PARTICLE_WAVE1_DELAY_NS) == 1,
                "particle wave 1 fires after initial delay");
        assertTrue(DimensionTransitionEffect.consumeParticleBurstWave(arriveNs + 150_000_000L) == 0,
                "particle wave 2 waits for delay");
        assertTrue(DimensionTransitionEffect.consumeParticleBurstWave(arriveNs + DimensionTransitionEffect.PARTICLE_WAVE2_DELAY_NS) == 2,
                "particle wave 2 fires after delay");
        assertTrue(DimensionTransitionEffect.consumeParticleBurstWave(arriveNs + 400_000_000L) == 0,
                "no extra particle waves after wave 2");

        assertTrue(!DimensionTransitionEffect.isVisualActive(arriveNs + DimensionTransitionEffect.Theme.NETHER.durationNs),
                "visual expires after NETHER duration");

        DimensionTransitionEffect.onDimensionChange("minecraft:the_nether", "minecraft:the_end", t0);
        assertTrue(DimensionTransitionEffect.consumePendingArrival(t0 + 10_000_000L),
                "HUD fallback consumes pending arrival when loading screen was skipped");
        assertTrue(DimensionTransitionEffect.isVisualActive(t0 + 10_000_000L), "HUD fallback activates END arrival");

        DimensionTransitionEffect.setEnabled(false);
        DimensionTransitionEffect.onDimensionChange("minecraft:overworld", "minecraft:the_nether", t0);
        assertTrue(DimensionTransitionEffect.onLoadingScreenClosed(t0 + 5_000_000L),
                "burst guard arrival signal still fires when visuals disabled");
        assertTrue(!DimensionTransitionEffect.isVisualActive(t0 + 5_000_000L),
                "visual remains off when dimfx disabled");
        DimensionTransitionEffect.setEnabled(true);

        DimensionTransitionEffect.triggerPreview(DimensionTransitionEffect.Theme.END, t0);
        assertTrue(DimensionTransitionEffect.isVisualActive(t0 + 50_000_000L), "preview activates effect");
        DimensionTransitionEffect.onWorldDisconnect();
        assertTrue(!DimensionTransitionEffect.isVisualActive(t0 + 50_000_000L) && !DimensionTransitionEffect.isPendingArrival(t0),
                "disconnect clears transition state");

        TeleportBurstGuard.onWorldChange();
        TeleportBurstGuard.onDimensionArrival(t0);
        assertTrue(TeleportBurstGuard.isActive(t0 + 3_500_000_000L), "dimension arrival burst guard lasts 4.0s");
        assertTrue(!TeleportBurstGuard.isActive(t0 + TeleportBurstGuard.DIMENSION_BURST_DURATION_NS + 1L),
                "dimension arrival burst guard expires cleanly");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Test failed: " + msg);
        }
    }
}
