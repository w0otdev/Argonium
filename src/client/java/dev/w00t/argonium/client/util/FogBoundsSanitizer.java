package dev.w00t.argonium.client.util;

public final class FogBoundsSanitizer {
    public static final float MAX_SAFE_DISTANCE = 1_000_000.0f;
    public static final float NO_FOG_END = 1_100_000.0f;
    public static final float SODIUM_EXTRA_BAND_STEP = 1_048_576.0f;
    public static final float SODIUM_EXTRA_BAND_HALF = 262_144.0f;

    private FogBoundsSanitizer() {}

    public static float decodeSodiumExtraOffset(float start, float end) {
        if (!Float.isFinite(start) || !Float.isFinite(end)) {
            return 0.0f;
        }
        for (int k = 1; k <= 3; k++) {
            float offset = k * SODIUM_EXTRA_BAND_STEP;
            if (Math.abs(start - offset) < SODIUM_EXTRA_BAND_HALF
                    && Math.abs(end - offset) < SODIUM_EXTRA_BAND_HALF) {
                return offset;
            }
        }
        return 0.0f;
    }

    public static boolean isEncodedOrExtreme(float start, float end) {
        return decodeSodiumExtraOffset(start, end) > 0.0f
                || !Float.isFinite(start)
                || !Float.isFinite(end)
                || start >= 10_000.0f
                || end >= 10_000.0f;
    }

    public static boolean sanitizePair(float[] startEnd, boolean stripShapeEncoding) {
        float origS = startEnd[0];
        float origE = startEnd[1];
        float offset = decodeSodiumExtraOffset(origS, origE);
        float s = offset > 0.0f ? origS - offset : origS;
        float e = offset > 0.0f ? origE - offset : origE;

        if (!Float.isFinite(s) || !Float.isFinite(e) || s > MAX_SAFE_DISTANCE || e > MAX_SAFE_DISTANCE) {
            s = MAX_SAFE_DISTANCE;
            e = NO_FOG_END;
            offset = 0.0f;
        } else if (s >= e) {
            if (s >= 10_000.0f) {
                e = Math.max(s + 1_000.0f, s * 1.1f);
            } else {
                e = s + Math.max(8.0f, Math.abs(s) * 0.05f);
            }
        }

        if (offset > 0.0f && !stripShapeEncoding) {
            s += offset;
            e += offset;
        }

        startEnd[0] = s;
        startEnd[1] = e;
        return s != origS || e != origE;
    }

    public static float sanitizeEndBound(float value, float fallback) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        if (value > MAX_SAFE_DISTANCE) {
            return MAX_SAFE_DISTANCE;
        }
        if (value < 0.0f) {
            return 0.0f;
        }
        return value;
    }
}
