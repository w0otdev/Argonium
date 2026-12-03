package dev.w00t.argonium.client.util;

import net.minecraft.client.renderer.MappableRingBuffer;

public final class DimensionPostPassState {
    private static volatile MappableRingBuffer pendingRotate;

    private DimensionPostPassState() {}

    public static void markUsed(MappableRingBuffer ubo) {
        pendingRotate = ubo;
    }

    public static void rotateIfUsed() {
        MappableRingBuffer ubo = pendingRotate;
        if (ubo != null) {
            pendingRotate = null;
            ubo.rotate();
        }
    }

    public static void clearIfMatches(MappableRingBuffer ubo) {
        if (pendingRotate == ubo) {
            pendingRotate = null;
        }
    }
}
