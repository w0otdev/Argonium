package dev.w00t.argonium.client.util;

import dev.w00t.argonium.W00tMod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Diagnostic: per-frame time breakdown around teleports, written to the log.
 *
 * <p>Every frame records where the render thread spent its time (client tick,
 * world extract, Sodium terrain setup, render submission, ArgoniumMesh terrain
 * draw, swapchain acquire, frame limiter) plus the GPU pass times ArgoniumMesh
 * reads back. When the player is teleported more than {@link #MIN_DISTANCE}
 * blocks, the frames from just before to {@link #WINDOW_NS} after are compared
 * against the second before the teleport, and the worst ones are logged with
 * their breakdown. Render thread only; costs a few {@code nanoTime} calls a frame.
 */
public final class TeleportFrameProbe {
    private static final double MIN_DISTANCE = 8.0;
    private static final long WINDOW_NS = 3_000_000_000L;
    private static final long BASELINE_NS = 1_000_000_000L;
    private static final long COOLDOWN_NS = 5_000_000_000L;
    private static final int WORST_ROWS = 16;
    public static final String PROPERTY = "argonium.teleportProbe";
    private static final Boolean EXPLICIT_ENABLED = parseExplicit();

    private static final int CAP = 4096;
    private static final int F_START = 0;      // frame start, ns
    private static final int F_INTERVAL = 1;   // this frame start -> next frame start
    private static final int F_TICK = 2;
    private static final int F_EXTRACT = 3;
    private static final int F_SODIUM = 4;     // inside extract
    private static final int F_RENDER = 5;
    private static final int F_MESH = 6;       // inside render
    private static final int F_ACQUIRE = 7;
    private static final int F_LIMIT = 8;
    private static final int F_GPU_A = 9;      // GPU, ~3 frames late
    private static final int F_GPU_B = 10;
    private static final int F_GPU_RASTER = 11;
    private static final int F_GPU_TRANS = 12;
    private static final int F_PACKETS = 13;   // queued network packets
    private static final int F_TASKS = 14;     // main-thread task queue (chunk loads etc.)
    private static final int F_TICK_OUTER = 15; // tick incl. anything wrapping it (e.g. waiting on the server)
    private static final int F_LEVEL_EXTRACT = 16;
    private static final int F_GUI_EXTRACT = 17;
    private static final int FIELDS = 18;

    private static final long[] ring = new long[CAP * FIELDS];
    private static long frames;            // frames started
    private static boolean inFrame;

    private static long tickStart, extractStart, sodiumStart, renderStart, meshStart, acquireStart, limitStart;
    private static long packetsStart, tasksStart, tickOuterStart, levelExtractStart, guiExtractStart;
    private static int meshDepth;

    private static long teleportNs;        // 0 = no pending report
    private static long teleportFrame;
    private static double teleportDistance;
    private static long lastReportNs;

    private TeleportFrameProbe() {}

    private static Boolean parseExplicit() {
        String p = System.getProperty(PROPERTY);
        return p != null ? Boolean.valueOf(p) : null;
    }

    public static boolean isEnabled() {
        if (EXPLICIT_ENABLED != null) {
            return EXPLICIT_ENABLED;
        }
        try {
            return dev.w00t.argonium.mesh.ArgoniumMeshConfig.debugStatsEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int slot(long frame) {
        return (int) (frame % CAP) * FIELDS;
    }

    // ------------------------------------------------------------------
    // Frame boundaries
    // ------------------------------------------------------------------

    public static void frameStart() {
        if (!isEnabled()) {
            return;
        }
        long now = System.nanoTime();
        if (frames > 0) {
            int prev = slot(frames - 1);
            ring[prev + F_INTERVAL] = now - ring[prev + F_START];
        }
        int s = slot(frames);
        Arrays.fill(ring, s, s + FIELDS, 0L);
        ring[s + F_START] = now;
        frames++;
        inFrame = true;
        maybeReport(now);
    }

    public static void frameEnd() {
        if (!isEnabled() || !inFrame) {
            return;
        }
        int s = slot(frames - 1);
        try {
            long[] gpu = dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.lastPassNanosSnapshot();
            ring[s + F_GPU_A] = Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_OPAQUE_A]);
            ring[s + F_GPU_B] = Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_PHASE_B]);
            ring[s + F_GPU_RASTER] = Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_REGION_RASTER])
                    + Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_SECTION_RASTER])
                    + Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_DOWNSAMPLE]);
            ring[s + F_GPU_TRANS] = Math.max(0, gpu[dev.w00t.argonium.mesh.vk.ArgoniumMeshGpuTimers.PASS_TRANSLUCENT]);
        } catch (Throwable ignored) {
            // GPU timers absent: CPU columns still tell most of the story.
        }
    }

    private static void add(int field, long ns) {
        if (frames > 0 && ns > 0) {
            ring[slot(frames - 1) + field] += ns;
        }
    }

    // ------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------

    public static void tickBegin() { if (isEnabled()) tickStart = System.nanoTime(); }
    public static void tickEnd() { if (isEnabled()) add(F_TICK, System.nanoTime() - tickStart); }
    public static void extractBegin() { if (isEnabled()) extractStart = System.nanoTime(); }
    public static void extractEnd() { if (isEnabled()) add(F_EXTRACT, System.nanoTime() - extractStart); }
    public static void sodiumBegin() { if (isEnabled()) sodiumStart = System.nanoTime(); }
    public static void sodiumEnd() { if (isEnabled()) add(F_SODIUM, System.nanoTime() - sodiumStart); }
    public static void renderBegin() { if (isEnabled()) renderStart = System.nanoTime(); }
    public static void renderEnd() { if (isEnabled()) add(F_RENDER, System.nanoTime() - renderStart); }
    public static void acquireBegin() { if (isEnabled()) acquireStart = System.nanoTime(); }
    public static void acquireEnd() { if (isEnabled()) add(F_ACQUIRE, System.nanoTime() - acquireStart); }
    public static void limitBegin() { if (isEnabled()) limitStart = System.nanoTime(); }
    public static void limitEnd() { if (isEnabled()) add(F_LIMIT, System.nanoTime() - limitStart); }
    public static void packetsBegin() { if (isEnabled()) packetsStart = System.nanoTime(); }
    public static void packetsEnd() { if (isEnabled()) add(F_PACKETS, System.nanoTime() - packetsStart); }
    public static void tasksBegin() { if (isEnabled()) tasksStart = System.nanoTime(); }
    public static void tasksEnd() { if (isEnabled()) add(F_TASKS, System.nanoTime() - tasksStart); }
    public static void tickOuterBegin() { if (isEnabled()) tickOuterStart = System.nanoTime(); }
    public static void tickOuterEnd() { if (isEnabled()) add(F_TICK_OUTER, System.nanoTime() - tickOuterStart); }
    public static void levelExtractBegin() { if (isEnabled()) levelExtractStart = System.nanoTime(); }
    public static void levelExtractEnd() { if (isEnabled()) add(F_LEVEL_EXTRACT, System.nanoTime() - levelExtractStart); }
    public static void guiExtractBegin() { if (isEnabled()) guiExtractStart = System.nanoTime(); }
    public static void guiExtractEnd() { if (isEnabled()) add(F_GUI_EXTRACT, System.nanoTime() - guiExtractStart); }

    public static void meshBegin() {
        if (!isEnabled()) {
            return;
        }
        if (meshDepth++ == 0) {
            meshStart = System.nanoTime();
        }
    }

    public static void meshEnd() {
        if (!isEnabled()) {
            return;
        }
        if (--meshDepth == 0) {
            add(F_MESH, System.nanoTime() - meshStart);
        } else if (meshDepth < 0) {
            meshDepth = 0;
        }
    }

    // ------------------------------------------------------------------
    // Teleports and the report
    // ------------------------------------------------------------------

    public static void onTeleport(double distance) {
        if (!isEnabled() || !(distance >= MIN_DISTANCE) || frames == 0) {
            return;
        }
        long now = System.nanoTime();
        if (teleportNs != 0 || now - lastReportNs < COOLDOWN_NS) {
            return;
        }
        teleportNs = now;
        teleportFrame = frames - 1;
        teleportDistance = distance;
    }

    private static void maybeReport(long now) {
        if (teleportNs == 0 || now - teleportNs < WINDOW_NS) {
            return;
        }
        try {
            report(now);
        } catch (Throwable t) {
            W00tMod.LOGGER.warn("[Argonium/TeleportProbe] report failed", t);
        } finally {
            teleportNs = 0;
            lastReportNs = now;
        }
    }

    private static void report(long now) {
        long last = frames - 2; // last frame whose interval is complete
        long first = Math.max(frames - CAP + 1, 0);
        long tpStart = ring[slot(teleportFrame) + F_START];

        // Baseline: the second before the teleport.
        List<Long> base = new ArrayList<>();
        long[] baseSum = new long[FIELDS];
        for (long f = teleportFrame - 1; f >= first; f--) {
            int s = slot(f);
            if (tpStart - ring[s + F_START] > BASELINE_NS) {
                break;
            }
            base.add(ring[s + F_INTERVAL]);
            for (int i = 1; i < FIELDS; i++) {
                baseSum[i] += ring[s + i];
            }
        }
        if (base.isEmpty()) {
            return;
        }
        long[] baseArr = base.stream().mapToLong(Long::longValue).sorted().toArray();
        long median = baseArr[baseArr.length / 2];

        // Window: from the teleport frame to now.
        List<Long> window = new ArrayList<>();
        long[] winSum = new long[FIELDS];
        long worst = 0;
        int slow = 0;
        for (long f = teleportFrame; f <= last; f++) {
            int s = slot(f);
            long iv = ring[s + F_INTERVAL];
            window.add(f);
            for (int i = 1; i < FIELDS; i++) {
                winSum[i] += ring[s + i];
            }
            worst = Math.max(worst, iv);
            if (iv > median * 2) {
                slow++;
            }
        }
        if (window.isEmpty()) {
            return;
        }
        double baseFps = 1e9 * base.size() / Math.max(1, baseSum[F_INTERVAL]);
        double winFps = 1e9 * window.size() / Math.max(1, winSum[F_INTERVAL]);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT,
                "[Argonium/TeleportProbe] teleport of %.1f blocks: FPS %.0f before -> %.0f in the %.1f s after; "
                        + "median frame %.2f ms before, worst after %.2f ms; %d of %d frames over 2x median.%n",
                teleportDistance, baseFps, winFps, WINDOW_NS / 1e9, median / 1e6, worst / 1e6, slow, window.size()));
        sb.append("  per-frame average ms (before | after):");
        String[] names = {null, "frame", "tick", "extract", "sodiumSetup", "render", "argoniumDraw",
                "acquire", "limiter", "gpuOpaqueA", "gpuPhaseB", "gpuRaster", "gpuTransl",
                "packets", "tasks", "tickOuter", "levelExtract", "guiExtract"};
        for (int i = 1; i < FIELDS; i++) {
            sb.append(String.format(Locale.ROOT, " %s %.2f|%.2f", names[i],
                    baseSum[i] / 1e6 / base.size(), winSum[i] / 1e6 / window.size()));
        }
        sb.append(System.lineSeparator());

        // Worst frames, shown in time order.
        window.sort((a, b) -> Long.compare(ring[slot(b) + F_INTERVAL], ring[slot(a) + F_INTERVAL]));
        List<Long> top = new ArrayList<>(window.subList(0, Math.min(WORST_ROWS, window.size())));
        top.sort(Long::compare);
        sb.append("  worst frames: +ms frame | packets tasks tickOuter(tick) | extract = level(sodium) + gui | render(argonium) acquire limiter other | gpu A/B/raster")
                .append(System.lineSeparator());
        for (long f : top) {
            int s = slot(f);
            long iv = ring[s + F_INTERVAL];
            long tickPart = Math.max(ring[s + F_TICK], ring[s + F_TICK_OUTER]);
            long known = ring[s + F_PACKETS] + ring[s + F_TASKS] + tickPart + ring[s + F_EXTRACT]
                    + ring[s + F_RENDER] + ring[s + F_ACQUIRE] + ring[s + F_LIMIT];
            sb.append(String.format(Locale.ROOT,
                    "  +%5.0f %6.2f | %5.2f %5.2f %5.2f(%5.2f) | %5.2f = %5.2f(%5.2f) + %5.2f | %5.2f(%5.2f) %5.2f %5.2f %5.2f | %.2f/%.2f/%.2f%n",
                    (ring[s + F_START] - tpStart) / 1e6, iv / 1e6,
                    ring[s + F_PACKETS] / 1e6, ring[s + F_TASKS] / 1e6,
                    ring[s + F_TICK_OUTER] / 1e6, ring[s + F_TICK] / 1e6,
                    ring[s + F_EXTRACT] / 1e6, ring[s + F_LEVEL_EXTRACT] / 1e6, ring[s + F_SODIUM] / 1e6,
                    ring[s + F_GUI_EXTRACT] / 1e6,
                    ring[s + F_RENDER] / 1e6, ring[s + F_MESH] / 1e6,
                    ring[s + F_ACQUIRE] / 1e6, ring[s + F_LIMIT] / 1e6, Math.max(0, iv - known) / 1e6,
                    ring[s + F_GPU_A] / 1e6, ring[s + F_GPU_B] / 1e6, ring[s + F_GPU_RASTER] / 1e6));
        }
        W00tMod.LOGGER.info(sb.toString().stripTrailing());
    }
}
