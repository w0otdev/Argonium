package dev.w00t.argonium;

import com.sun.management.ThreadMXBean;
import dev.w00t.argonium.client.util.BlockEntityRenderBudget;
import dev.w00t.argonium.client.util.EntityRenderBudget;
import dev.w00t.argonium.client.util.FontWidthCache;
import dev.w00t.argonium.client.util.MinimapThrottleState;
import dev.w00t.argonium.client.util.ModelQuadCuller;
import dev.w00t.argonium.client.util.ModelQuadCuller.AxisDir;
import dev.w00t.argonium.client.util.ModelQuadCuller.CuboidBox;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.util.ItemBurstPreMerger;
import dev.w00t.argonium.util.PathFailTracker;
import dev.w00t.argonium.util.SpecialDatesCache;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public final class W00tBenchmark {
    private static final int WARMUP_ROUNDS = 5;
    private static final int MEASURE_ROUNDS = 10;

    private static volatile long BLACKHOLE;

    private static final ThreadMXBean THREAD_MX = resolveThreadMxBean();
    private static final boolean ALLOC_SUPPORTED = initAllocTracking(THREAD_MX);

    private W00tBenchmark() {}

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.ROOT);
        printEnvironmentHeader();

        W00tConfig.setInstanceForTest(new W00tConfig());

        benchSpecialDatesCache();
        benchPathFailTracker();
        benchEntityRenderBudget();
        benchBlockEntityRenderBudget();
        benchModelQuadCuller();
        benchFontWidthCache();
        benchMinimapThrottleState();
        benchItemBurstPreMerger();
        benchConfigAndStatsOverhead();

        System.out.println();
        System.out.println("ALL BENCHMARK SUITES COMPLETED (BLACKHOLE=" + BLACKHOLE + ")");
    }

    private static void printEnvironmentHeader() {
        Runtime rt = Runtime.getRuntime();
        String gcs = ManagementFactory.getGarbageCollectorMXBeans().stream()
                .map(GarbageCollectorMXBean::getName)
                .collect(Collectors.joining(", "));
        System.out.println("================================================================================");
        System.out.println("Argonium JVM Microbenchmark Suite");
        System.out.printf("Java: %s (%s) | OS: %s %s (%s)%n",
                System.getProperty("java.version"),
                System.getProperty("java.vm.name"),
                System.getProperty("os.name"),
                System.getProperty("os.version"),
                System.getProperty("os.arch"));
        System.out.printf("CPU cores: %d | Max heap: %.0f MiB | GC: %s | Alloc tracking: %s%n",
                rt.availableProcessors(),
                rt.maxMemory() / (1024.0 * 1024.0),
                gcs,
                ALLOC_SUPPORTED ? "enabled" : "unavailable");
        System.out.printf("Protocol: %d warmup rounds, %d measured rounds per case%n",
                WARMUP_ROUNDS, MEASURE_ROUNDS);
        System.out.println("================================================================================");
    }

    private static void benchSpecialDatesCache() {
        printSection("1. SpecialDatesCache.dayNow() vs Vanilla MonthDay.now()");
        final int ops = 200_000;

        Stats vanilla = measure(ops, () -> {
            long acc = 0L;
            for (int i = 0; i < ops; i++) {
                MonthDay md = MonthDay.now();
                acc += md.getDayOfMonth();
            }
            BLACKHOLE ^= acc;
        });

        BLACKHOLE ^= SpecialDatesCache.dayNow().getMonthValue();
        Stats cached = measure(ops, () -> {
            long acc = 0L;
            for (int i = 0; i < ops; i++) {
                MonthDay md = SpecialDatesCache.dayNow();
                acc += md.getDayOfMonth();
            }
            BLACKHOLE ^= acc;
        });

        printComparison("SpecialDates (200k calls/round)", vanilla, cached, "op");
    }

    private static void benchPathFailTracker() {
        printSection("2. PathFailTracker (Fast-Path Overhead & Stuck-Mob Backoff)");
        final int ops = 500_000;
        final PathFailTracker cleanTracker = new PathFailTracker();
        final long[] positions = new long[1024];
        for (int i = 0; i < positions.length; i++) {
            positions[i] = ((long) i << 26) | (i * 17L);
        }

        Stats fastPath = measure(ops, () -> {
            long acc = 0L;
            for (int i = 0; i < ops; i++) {
                if (cleanTracker.shouldThrottle(positions[i & 1023], i)) {
                    acc++;
                }
            }
            BLACKHOLE ^= acc;
        });
        printSingle("Fast-path shouldThrottle (no failure, 500k ops)", fastPath, "op");

        for (W00tProfile profile : new W00tProfile[]{W00tProfile.BALANCED, W00tProfile.PERFORMANCE}) {
            final int cooldown = profile.pathCooldown;
            final int totalTicks = 2_000;
            final long targetPos = 0x1234_5678_9ABCL;
            final int[] counts = new int[2];

            Stats sim = measure(totalTicks, () -> {
                PathFailTracker tracker = new PathFailTracker();
                int executed = 0;
                int throttled = 0;
                for (int t = 0; t < totalTicks; t++) {
                    if (tracker.shouldThrottle(targetPos, t)) {
                        throttled++;
                    } else {
                        executed++;
                        tracker.recordResult(targetPos, t, false, cooldown);
                    }
                }
                counts[0] = executed;
                counts[1] = throttled;
                BLACKHOLE ^= (executed * 31L + throttled);
            });
            double skipPct = (counts[1] * 100.0) / totalTicks;
            System.out.printf("  %-52s | median=%7.2f us/2k ticks (%.2f ns/tick) | B/tick=%.1f | executed=%d, throttled=%d (%.1f%% skipped, cooldown=%d)%n",
                    "Stuck-mob 2k ticks [" + profile.name() + "]",
                    sim.medianRoundNs() / 1_000.0,
                    sim.medianNsPerOp(),
                    sim.medianBytesPerOp(),
                    counts[0],
                    counts[1],
                    skipPct,
                    cooldown);
        }
    }

    private static void benchEntityRenderBudget() {
        printSection("3. EntityRenderBudget (1,000 frames/round across Workloads x Presets)");

        record Workload(String name, int entityCount, int sectionCount, int typeCount) {}
        Workload[] workloads = {
                new Workload("Normal (80 ent, 16 sec, 12 types)", 80, 16, 12),
                new Workload("Dense Farm (500 ent, 2 sec, 2 types)", 500, 2, 2),
                new Workload("Extreme Farm (2000 ent, 8 sec, 4 types)", 2000, 8, 4)
        };
        W00tProfile[] presets = {W00tProfile.BALANCED, W00tProfile.PERFORMANCE, W00tProfile.ULTRA_SAFE};
        final int framesPerRound = 1_000;

        for (Workload w : workloads) {
            Object[] types = new Object[w.typeCount()];
            for (int i = 0; i < types.length; i++) {
                types[i] = new Object();
            }
            Object[] entTypes = new Object[w.entityCount()];
            int[] sx = new int[w.entityCount()];
            int[] sy = new int[w.entityCount()];
            int[] sz = new int[w.entityCount()];
            for (int i = 0; i < w.entityCount(); i++) {
                entTypes[i] = types[i % w.typeCount()];
                int sec = i % w.sectionCount();
                sx[i] = (sec & 3) - 1;
                sy[i] = (sec >> 2) & 3;
                sz[i] = (sec >> 4) & 3;
            }

            for (W00tProfile p : presets) {
                final int maxC = p.maxCluster;
                final int maxG = p.maxGlobal;
                final int[] lastCounts = new int[2];

                Stats frameStats = measure(framesPerRound, () -> {
                    int kept = 0;
                    int culled = 0;
                    for (int f = 0; f < framesPerRound; f++) {
                        EntityRenderBudget.beginFrame();
                        for (int e = 0; e < entTypes.length; e++) {
                            if (EntityRenderBudget.tryAcquire(entTypes[e], sx[e], sy[e], sz[e], maxC, maxG)) {
                                kept++;
                            } else {
                                culled++;
                            }
                        }
                    }
                    lastCounts[0] = kept / framesPerRound;
                    lastCounts[1] = culled / framesPerRound;
                    BLACKHOLE ^= (kept * 17L + culled);
                });

                double culledPct = (lastCounts[1] * 100.0) / w.entityCount();
                double nsPerEntity = frameStats.medianNsPerOp() / w.entityCount();
                System.out.printf("  %-38s [%-11s] | med=%7.2f us/frame | p95=%7.2f us | %.2f ns/ent | B/frame=%5.1f | kept=%4d, culled=%4d (%5.1f%%)%n",
                        w.name(),
                        p.name(),
                        frameStats.medianNsPerOp() / 1_000.0,
                        frameStats.p95NsPerOp() / 1_000.0,
                        nsPerEntity,
                        frameStats.medianBytesPerOp(),
                        lastCounts[0],
                        lastCounts[1],
                        culledPct);
            }
        }
    }

    private static void benchBlockEntityRenderBudget() {
        printSection("4. BlockEntityRenderBudget (Storage Rooms & Mega-Bases, 1,000 frames/round)");

        record BeWorkload(String name, int beCount, int sectionCount, int typeCount) {}
        BeWorkload[] workloads = {
                new BeWorkload("Storage Room (200 chests, 2 sec, 2 types)", 200, 2, 2),
                new BeWorkload("Mega-Base (500 BEs, 8 sec, 4 types)", 500, 8, 4)
        };
        W00tProfile[] presets = {W00tProfile.BALANCED, W00tProfile.PERFORMANCE, W00tProfile.ULTRA_SAFE};
        final int framesPerRound = 1_000;

        for (BeWorkload w : workloads) {
            Object[] types = new Object[w.typeCount()];
            for (int i = 0; i < types.length; i++) {
                types[i] = new Object();
            }
            Object[] beTypes = new Object[w.beCount()];
            int[] sx = new int[w.beCount()];
            int[] sy = new int[w.beCount()];
            int[] sz = new int[w.beCount()];
            for (int i = 0; i < w.beCount(); i++) {
                beTypes[i] = types[i % w.typeCount()];
                int sec = i % w.sectionCount();
                sx[i] = sec & 3;
                sy[i] = 4;
                sz[i] = (sec >> 2) & 3;
            }

            for (W00tProfile p : presets) {
                final int maxC = p.beMaxCluster;
                final int maxG = p.beMaxGlobal;
                final int[] lastCounts = new int[2];

                Stats frameStats = measure(framesPerRound, () -> {
                    int kept = 0;
                    int culled = 0;
                    for (int f = 0; f < framesPerRound; f++) {
                        BlockEntityRenderBudget.beginFrame();
                        for (int i = 0; i < beTypes.length; i++) {
                            if (BlockEntityRenderBudget.tryAcquire(beTypes[i], sx[i], sy[i], sz[i], maxC, maxG)) {
                                kept++;
                            } else {
                                culled++;
                            }
                        }
                    }
                    lastCounts[0] = kept / framesPerRound;
                    lastCounts[1] = culled / framesPerRound;
                    BLACKHOLE ^= (kept * 23L + culled);
                });

                double culledPct = (lastCounts[1] * 100.0) / w.beCount();
                double nsPerBe = frameStats.medianNsPerOp() / w.beCount();
                System.out.printf("  %-41s [%-11s] | med=%6.2f us/frame | p95=%6.2f us | %.2f ns/BE | B/frame=%4.1f | kept=%3d, culled=%3d (%5.1f%%)%n",
                        w.name(),
                        p.name(),
                        frameStats.medianNsPerOp() / 1_000.0,
                        frameStats.p95NsPerOp() / 1_000.0,
                        nsPerBe,
                        frameStats.medianBytesPerOp(),
                        lastCounts[0],
                        lastCounts[1],
                        culledPct);
            }
        }
    }

    private static void benchModelQuadCuller() {
        printSection("5. ModelQuadCuller (Plane-Bucketed O(N) Hidden-Face & Early-Exit Culling)");
        final int maxElements = W00tProfile.BALANCED.modelCullMaxElements;

        List<CuboidBox> boxes2 = buildGridBoxes(2, 1, 1, false, false);
        List<CuboidBox> boxes16 = buildGridBoxes(2, 2, 4, false, false);
        List<CuboidBox> boxes64 = buildGridBoxes(4, 4, 4, false, false);
        List<CuboidBox> boxes256Worst = buildGridBoxes(8, 8, 4, true, false);
        List<CuboidBox> boxes257 = buildGridBoxes(257, 1, 1, true, false);
        List<CuboidBox> boxes64Rot = buildGridBoxes(4, 4, 4, false, true);

        runModelCase("2-box touching (linear fast-path)", boxes2, maxElements, 50_000);
        runModelCase("16-box dense 2x2x4 grid", boxes16, maxElements, 10_000);
        runModelCase("64-box dense 4x4x4 voxel cube", boxes64, maxElements, 4_000);
        runModelCase("256-box separated (worst-case 0 culled)", boxes256Worst, maxElements, 2_000);
        runModelCase("257-box early-exit (> maxElements=256)", boxes257, maxElements, 100_000);
        runModelCase("64-box all-rotated early-exit", boxes64Rot, maxElements, 50_000);
    }

    private static void runModelCase(String label, List<CuboidBox> boxes, int maxElements, int opsPerRound) {
        int totalFacesIn = 0;
        for (CuboidBox b : boxes) {
            totalFacesIn += b.faceOpaque().size();
        }
        List<Map<AxisDir, Boolean>> sample = ModelQuadCuller.cull(boxes, maxElements);
        int totalFacesOut = 0;
        if (sample == null) {
            totalFacesOut = totalFacesIn;
        } else {
            for (int i = 0; i < boxes.size(); i++) {
                Map<AxisDir, Boolean> kept = sample.get(i);
                totalFacesOut += (kept != null ? kept.size() : boxes.get(i).faceOpaque().size());
            }
        }
        int culled = totalFacesIn - totalFacesOut;
        double culledPct = totalFacesIn == 0 ? 0.0 : (culled * 100.0) / totalFacesIn;

        Stats s = measure(opsPerRound, () -> {
            long acc = 0L;
            for (int i = 0; i < opsPerRound; i++) {
                List<Map<AxisDir, Boolean>> res = ModelQuadCuller.cull(boxes, maxElements);
                acc += (res == null ? 1L : res.size());
            }
            BLACKHOLE ^= acc;
        });

        System.out.printf("  %-48s | med=%7.3f us/model | p95=%7.3f us | B/model=%7.1f | faces %4d -> %4d (-%5.1f%%)%n",
                label,
                s.medianNsPerOp() / 1_000.0,
                s.p95NsPerOp() / 1_000.0,
                s.medianBytesPerOp(),
                totalFacesIn,
                totalFacesOut,
                culledPct);
    }

    private static List<CuboidBox> buildGridBoxes(int nx, int ny, int nz, boolean separated, boolean rotated) {
        Map<AxisDir, Boolean> fullOpaque = new EnumMap<>(AxisDir.class);
        for (AxisDir d : AxisDir.values()) {
            fullOpaque.put(d, Boolean.TRUE);
        }
        float step = separated ? 4.0f : 2.0f;
        float size = 2.0f;
        List<CuboidBox> list = new ArrayList<>(nx * ny * nz);
        int index = 0;
        for (int x = 0; x < nx; x++) {
            for (int y = 0; y < ny; y++) {
                for (int z = 0; z < nz; z++) {
                    float minX = x * step;
                    float minY = y * step;
                    float minZ = z * step;
                    list.add(new CuboidBox(
                            index++,
                            minX, minY, minZ,
                            minX + size, minY + size, minZ + size,
                            rotated,
                            fullOpaque
                    ));
                }
            }
        }
        return list;
    }

    private static void benchFontWidthCache() {
        printSection("6. FontWidthCache (String & FormattedCharSequence) vs Uncached Scan");
        final int poolSize = 64;
        final String[] strings = new String[poolSize];
        final FormattedCharSequence[] sequences = new FormattedCharSequence[poolSize];
        for (int i = 0; i < poolSize; i++) {
            strings[i] = "§aFPS: " + (60 + i) + " | §7XYZ: " + (i * 12) + ", 64, " + (-i * 7);
            sequences[i] = FormattedCharSequence.forward(strings[i], Style.EMPTY);
        }
        final int ops = 200_000;

        Stats uncached = measure(ops, () -> {
            double acc = 0.0;
            for (int i = 0; i < ops; i++) {
                acc += simulateUncachedWidthScan(strings[i & 63]);
            }
            BLACKHOLE ^= Double.doubleToRawLongBits(acc);
        });

        FontWidthCache cache = new FontWidthCache();
        for (int i = 0; i < poolSize; i++) {
            float w = simulateUncachedWidthScan(strings[i]);
            cache.put(strings[i], w);
            cache.putSequence(sequences[i], w);
        }

        Stats cached = measure(ops, () -> {
            double acc = 0.0;
            for (int i = 0; i < ops; i++) {
                String s = strings[i & 63];
                float w = cache.get(s);
                if (Float.isNaN(w)) {
                    w = simulateUncachedWidthScan(s);
                    cache.put(s, w);
                }
                acc += w;
            }
            BLACKHOLE ^= Double.doubleToRawLongBits(acc);
        });

        printComparison("String pool (64 HUD/tooltip strings, 200k ops)", uncached, cached, "op");

        final float[] sinkFloat = new float[1];
        Stats seqUncached = measure(ops, () -> {
            double acc = 0.0;
            for (int i = 0; i < ops; i++) {
                sinkFloat[0] = 0.0f;
                sequences[i & 63].accept((idx, style, codePoint) -> {
                    sinkFloat[0] += (codePoint == 'i' || codePoint == 'l' || codePoint == ':') ? 3.0f : 6.0f;
                    return true;
                });
                acc += sinkFloat[0];
            }
            BLACKHOLE ^= Double.doubleToRawLongBits(acc);
        });

        Stats seqCached = measure(ops, () -> {
            double acc = 0.0;
            for (int i = 0; i < ops; i++) {
                FormattedCharSequence seq = sequences[i & 63];
                float w = cache.getSequence(seq);
                if (Float.isNaN(w)) {
                    sinkFloat[0] = 0.0f;
                    seq.accept((idx, style, codePoint) -> {
                        sinkFloat[0] += (codePoint == 'i' || codePoint == 'l' || codePoint == ':') ? 3.0f : 6.0f;
                        return true;
                    });
                    w = sinkFloat[0];
                    cache.putSequence(seq, w);
                }
                acc += w;
            }
            BLACKHOLE ^= Double.doubleToRawLongBits(acc);
        });

        printComparison("FormattedCharSequence pool (64 cached components, 200k ops)", seqUncached, seqCached, "op");
    }

    private static void benchMinimapThrottleState() {
        printSection("7. MinimapThrottleState (180 FPS over 10s = 1,800 frames/round)");
        final int frames = 1_800;
        final long frameStepNs = 1_000_000_000L / 180L;

        for (W00tProfile p : new W00tProfile[]{W00tProfile.BALANCED, W00tProfile.PERFORMANCE}) {
            final int hz = p.minimapRefreshHz;
            final int[] counts = new int[2];
            Stats s = measure(frames, () -> {
                MinimapThrottleState state = new MinimapThrottleState();
                int rendered = 0;
                int reused = 0;
                long now = 1_000_000_000L;
                for (int f = 0; f < frames; f++) {
                    if (state.shouldReuseTexture(true, 256, 256, now, hz)) {
                        reused++;
                    } else {
                        rendered++;
                    }
                    now += frameStepNs;
                }
                counts[0] = rendered;
                counts[1] = reused;
                BLACKHOLE ^= (rendered * 31L + reused);
            });
            double skipPct = (counts[1] * 100.0) / frames;
            System.out.printf("  %-44s [%2dHz] | med=%5.2f ns/frame | B/frame=%4.1f | rendered=%3d, reused=%4d (%5.1f%% FBO skipped)%n",
                    "180 FPS Minimap PiP [" + p.name() + "]",
                    hz,
                    s.medianNsPerOp(),
                    s.medianBytesPerOp(),
                    counts[0],
                    counts[1],
                    skipPct);
        }
    }

    private static float simulateUncachedWidthScan(String text) {
        float w = 0.0f;
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < len) {
                i++;
                continue;
            }
            w += (c == 'i' || c == 'l' || c == ':') ? 3.0f : 6.0f;
        }
        return w;
    }

    private static void benchItemBurstPreMerger() {
        printSection("7. ItemBurstPreMerger (64-drop VeinMiner / Explosion Burst Simulation)");
        final int dropsPerBurst = 64;
        final int burstsPerRound = 1_000;
        final int[] itemCounts = new int[4];
        final ItemBurstPreMerger<int[]> merger = new ItemBurstPreMerger<>();
        final long chunkKey = ItemBurstPreMerger.packLevelChunkKey(42, 10, -10);

        Stats burstStats = measure(burstsPerRound, () -> {
            int survivedTotal = 0;
            int mergedTotal = 0;
            for (int b = 0; b < burstsPerRound; b++) {
                long tick = b + 1L;
                for (int d = 0; d < dropsPerBurst; d++) {
                    int type = d & 3;
                    List<int[]> candidates = merger.candidatesFor(chunkKey, tick);
                    boolean absorbed = false;
                    for (int i = 0, n = candidates.size(); i < n; i++) {
                        int[] ex = candidates.get(i);
                        if (ex[0] == type && ex[1] < 64) {
                            ex[1]++;
                            mergedTotal++;
                            absorbed = true;
                            break;
                        }
                    }
                    if (!absorbed) {
                        int[] fresh = new int[]{type, 1};
                        merger.remember(chunkKey, tick, fresh);
                        survivedTotal++;
                    }
                }
            }
            itemCounts[0] = survivedTotal / burstsPerRound;
            itemCounts[1] = mergedTotal / burstsPerRound;
            BLACKHOLE ^= (survivedTotal * 31L + mergedTotal);
        });

        double reductionPct = (itemCounts[1] * 100.0) / dropsPerBurst;
        System.out.printf("  %-52s | med=%6.2f us/burst (%.2f ns/drop) | spawned=%d -> merged=%d (-%4.1f%% entities)%n",
                "64-drop burst (4 stackable types, 1k bursts/round)",
                burstStats.medianNsPerOp() / 1_000.0,
                burstStats.medianNsPerOp() / dropsPerBurst,
                dropsPerBurst,
                itemCounts[1],
                reductionPct);
    }

    private static void benchConfigAndStatsOverhead() throws Exception {
        printSection("8. W00tConfig + W00tStats Hot-Path Instrumentation Overhead");
        final int singleOps = 1_000_000;

        W00tStats.reset();
        Stats single = measure(singleOps, () -> {
            long checks = 0L;
            for (int i = 0; i < singleOps; i++) {
                if (W00tConfig.get().isEntityRenderOptEnabled()) {
                    W00tStats.entitiesDensityCulled.increment();
                    checks++;
                }
            }
            BLACKHOLE ^= checks;
        });
        printSingle("Single-thread config+LongAdder.increment() (1M ops)", single, "op");

        final int threads = 4;
        final int perThreadOps = 500_000;
        final int totalOps = threads * perThreadOps;
        double[] roundTimesNs = new double[WARMUP_ROUNDS + MEASURE_ROUNDS];

        for (int r = 0; r < roundTimesNs.length; r++) {
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(threads);
            AtomicLong sink = new AtomicLong();

            for (int t = 0; t < threads; t++) {
                Thread worker = new Thread(() -> {
                    ready.countDown();
                    try {
                        start.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    long acc = 0L;
                    for (int i = 0; i < perThreadOps; i++) {
                        if (W00tConfig.get().isEntityRenderOptEnabled()) {
                            W00tStats.entitiesDensityCulled.increment();
                            acc++;
                        }
                    }
                    sink.addAndGet(acc);
                    done.countDown();
                }, "w00t-bench-" + t);
                worker.start();
            }
            ready.await();
            long t0 = System.nanoTime();
            start.countDown();
            done.await();
            long t1 = System.nanoTime();
            BLACKHOLE ^= sink.get();
            roundTimesNs[r] = (t1 - t0);
        }

        double[] measured = Arrays.copyOfRange(roundTimesNs, WARMUP_ROUNDS, roundTimesNs.length);
        Arrays.sort(measured);
        double medRoundNs = medianSorted(measured);
        double medNsPerOp = medRoundNs / totalOps;
        double p95NsPerOp = percentileSorted(measured, 0.95) / totalOps;
        double mopsPerSec = (totalOps * 1_000.0) / medRoundNs;

        System.out.printf("  %-52s | med=%6.3f ns/op | p95=%6.3f ns/op | throughput=%7.2f M ops/s%n",
                "4-thread contended LongAdder + Config (2M ops)",
                medNsPerOp,
                p95NsPerOp,
                mopsPerSec);
    }

    private static void printSection(String title) {
        System.out.println();
        System.out.println("--- " + title + " ---");
    }

    private static void printComparison(String label, Stats baseline, Stats optimized, String unit) {
        double speedup = baseline.medianNsPerOp() / Math.max(0.001, optimized.medianNsPerOp());
        double baseMops = 1_000.0 / Math.max(0.001, baseline.medianNsPerOp());
        double optMops = 1_000.0 / Math.max(0.001, optimized.medianNsPerOp());
        System.out.printf("  %s%n", label);
        System.out.printf("    Baseline : med=%8.2f ns/%s | mean=%8.2f | p95=%8.2f | %7.2f M ops/s | B/%s=%6.1f%n",
                baseline.medianNsPerOp(), unit, baseline.meanNsPerOp(), baseline.p95NsPerOp(), baseMops, unit, baseline.medianBytesPerOp());
        System.out.printf("    Argonium : med=%8.2f ns/%s | mean=%8.2f | p95=%8.2f | %7.2f M ops/s | B/%s=%6.1f | Speedup: %.2fx%n",
                optimized.medianNsPerOp(), unit, optimized.meanNsPerOp(), optimized.p95NsPerOp(), optMops, unit, optimized.medianBytesPerOp(), speedup);
    }

    private static void printSingle(String label, Stats stats, String unit) {
        double mops = 1_000.0 / Math.max(0.001, stats.medianNsPerOp());
        System.out.printf("  %-52s | med=%7.2f ns/%s | mean=%7.2f | p95=%7.2f | %6.2f M ops/s | B/%s=%.1f%n",
                label, stats.medianNsPerOp(), unit, stats.meanNsPerOp(), stats.p95NsPerOp(), mops, unit, stats.medianBytesPerOp());
    }

    private static Stats measure(int opsPerRound, Runnable body) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            body.run();
        }

        double[] nsPerOp = new double[MEASURE_ROUNDS];
        double[] roundNs = new double[MEASURE_ROUNDS];
        double[] bytesPerOp = new double[MEASURE_ROUNDS];

        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long b0 = currentAllocatedBytes();
            long t0 = System.nanoTime();
            body.run();
            long t1 = System.nanoTime();
            long b1 = currentAllocatedBytes();

            long elapsed = Math.max(1L, t1 - t0);
            long allocated = Math.max(0L, b1 - b0);
            roundNs[i] = elapsed;
            nsPerOp[i] = elapsed / (double) opsPerRound;
            bytesPerOp[i] = ALLOC_SUPPORTED ? (allocated / (double) opsPerRound) : 0.0;
        }

        return Stats.from(roundNs, nsPerOp, bytesPerOp);
    }

    private record Stats(
            double medianRoundNs,
            double medianNsPerOp,
            double meanNsPerOp,
            double p95NsPerOp,
            double medianBytesPerOp
    ) {
        static Stats from(double[] roundNs, double[] nsPerOp, double[] bytesPerOp) {
            double[] rSorted = roundNs.clone();
            double[] oSorted = nsPerOp.clone();
            double[] bSorted = bytesPerOp.clone();
            Arrays.sort(rSorted);
            Arrays.sort(oSorted);
            Arrays.sort(bSorted);
            double sum = 0.0;
            for (double v : oSorted) {
                sum += v;
            }
            return new Stats(
                    medianSorted(rSorted),
                    medianSorted(oSorted),
                    sum / oSorted.length,
                    percentileSorted(oSorted, 0.95),
                    medianSorted(bSorted)
            );
        }
    }

    private static double medianSorted(double[] sorted) {
        int n = sorted.length;
        if ((n & 1) == 1) {
            return sorted[n / 2];
        }
        return (sorted[n / 2 - 1] + sorted[n / 2]) * 0.5;
    }

    private static double percentileSorted(double[] sorted, double p) {
        int idx = (int) Math.ceil(p * sorted.length) - 1;
        idx = Math.max(0, Math.min(sorted.length - 1, idx));
        return sorted[idx];
    }

    private static ThreadMXBean resolveThreadMxBean() {
        var bean = ManagementFactory.getThreadMXBean();
        if (bean instanceof ThreadMXBean sunBean) {
            return sunBean;
        }
        return null;
    }

    private static boolean initAllocTracking(ThreadMXBean bean) {
        if (bean == null || !bean.isThreadAllocatedMemorySupported()) {
            return false;
        }
        try {
            if (!bean.isThreadAllocatedMemoryEnabled()) {
                bean.setThreadAllocatedMemoryEnabled(true);
            }
            return bean.isThreadAllocatedMemoryEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static long currentAllocatedBytes() {
        if (!ALLOC_SUPPORTED || THREAD_MX == null) {
            return 0L;
        }
        long bytes = THREAD_MX.getCurrentThreadAllocatedBytes();
        return bytes >= 0L ? bytes : 0L;
    }
}
