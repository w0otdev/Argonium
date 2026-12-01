package dev.w00t.argonium.client.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.DeviceLimits;
import com.mojang.renderpearl.api.device.GpuDevice;
import dev.w00t.argonium.W00tMod;
import dev.w00t.argonium.W00tStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Validates Picture-in-Picture (PiP) texture extents before RenderPearl/Vulkan image allocation.
 */
public final class PipBoundsSanitizer {
    public static final int DEFAULT_MAX_TEXTURE_SIZE = 8192;
    public static final long MAX_PIP_PAIR_BYTES = 256L * 1024L * 1024L;
    private static final long BYTES_PER_PIXEL_PAIR = 8L;
    private static final int MAX_DIAGNOSTIC_LOGS = 10;
    private static final AtomicInteger LOG_COUNT = new AtomicInteger();

    private PipBoundsSanitizer() {}

    /**
     * Computes a safe maximum PiP texture dimension clamped by device limits and framebuffer size.
     */
    public static int computeSafeMaxDimension(int deviceMaxTextureSize, int framebufferWidth, int framebufferHeight) {
        int limit = deviceMaxTextureSize > 0 ? deviceMaxTextureSize : DEFAULT_MAX_TEXTURE_SIZE;
        if (framebufferWidth > 0 && framebufferHeight > 0) {
            long fbCap = Math.max(4096L, (long) Math.max(framebufferWidth, framebufferHeight) * 2L);
            limit = (int) Math.min((long) limit, fbCap);
        }
        return Math.max(1, limit);
    }

    /**
     * Checks whether the PiP bounds, guiScale, and scale produce a valid, allocatable texture size.
     */
    public static boolean isValidPipExtent(
            int x0,
            int y0,
            int x1,
            int y1,
            int guiScale,
            float scale,
            int maxDimension,
            long maxMemoryAllocationSize
    ) {
        if (guiScale <= 0 || !Float.isFinite(scale) || maxDimension <= 0) {
            return false;
        }
        long rawW = (long) x1 - (long) x0;
        long rawH = (long) y1 - (long) y0;
        if (rawW <= 0L || rawH <= 0L || rawW > maxDimension || rawH > maxDimension) {
            return false;
        }
        long texW = rawW * (long) guiScale;
        long texH = rawH * (long) guiScale;
        if (texW <= 0L || texH <= 0L || texW > maxDimension || texH > maxDimension) {
            return false;
        }
        long maxBytes = maxMemoryAllocationSize > 0L
                ? Math.min(maxMemoryAllocationSize, MAX_PIP_PAIR_BYTES)
                : MAX_PIP_PAIR_BYTES;
        long pixels = texW * texH;
        if (pixels <= 0L || pixels > maxBytes / BYTES_PER_PIXEL_PAIR) {
            return false;
        }
        return true;
    }

    /**
     * Validates a runtime PiP render state against GPU device limits and logs bounded diagnostics on rejection.
     */
    public static boolean validateOrLog(PictureInPictureRenderState state, int guiScale) {
        if (state == null) {
            W00tStats.pipBoundsSanitized.increment();
            return false;
        }

        int deviceMax = DEFAULT_MAX_TEXTURE_SIZE;
        long maxAlloc = MAX_PIP_PAIR_BYTES;
        try {
            GpuDevice device = RenderSystem.getDevice();
            if (device != null && device.getDeviceInfo() != null && device.getDeviceInfo().limits() != null) {
                DeviceLimits limits = device.getDeviceInfo().limits();
                int colorMax = limits.maxTextureSizeForFormat(GpuFormat.RGBA8_UNORM);
                int depthMax = limits.maxTextureSizeForFormat(GpuFormat.D32_FLOAT);
                int formatMax = Math.min(colorMax, depthMax);
                deviceMax = formatMax > 0 ? formatMax : limits.maxTextureSize();
                maxAlloc = limits.maxMemoryAllocationSize();
            }
        } catch (Throwable ignored) {
            // Fall back to safe defaults if called outside an active render device context.
        }

        int fbW = 0;
        int fbH = 0;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getWindow() != null) {
                fbW = mc.getWindow().getWidth();
                fbH = mc.getWindow().getHeight();
            }
        } catch (Throwable ignored) {
            // Ignore when window state is unavailable.
        }

        int safeMaxDim = computeSafeMaxDimension(deviceMax, fbW, fbH);
        if (isValidPipExtent(state.x0(), state.y0(), state.x1(), state.y1(), guiScale, state.scale(), safeMaxDim, maxAlloc)) {
            return true;
        }

        W00tStats.pipBoundsSanitized.increment();
        if (LOG_COUNT.incrementAndGet() <= MAX_DIAGNOSTIC_LOGS) {
            W00tMod.LOGGER.warn(
                    "[Argonium] Skipped PiP '{}' with invalid texture bounds ({},{}..{},{} @ guiScale={}, scale={}, maxDim={}) to prevent Vulkan image creation crash.",
                    state.getClass().getName(),
                    state.x0(),
                    state.y0(),
                    state.x1(),
                    state.y1(),
                    guiScale,
                    state.scale(),
                    safeMaxDim
            );
        }
        return false;
    }
}
