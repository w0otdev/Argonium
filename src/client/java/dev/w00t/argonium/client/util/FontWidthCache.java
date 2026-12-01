package dev.w00t.argonium.client.util;

import net.minecraft.util.FormattedCharSequence;

import java.util.Arrays;

public final class FontWidthCache {
    public static final int MAX_LEN = 128;
    private static final int SIZE = 512;
    private static final int MASK = SIZE - 1;

    private static volatile int globalGen = 1;

    private final String[] keys = new String[SIZE];
    private final float[] widths = new float[SIZE];
    private final FormattedCharSequence[] seqKeys = new FormattedCharSequence[SIZE];
    private final float[] seqWidths = new float[SIZE];
    private int localGen = globalGen;
    private Thread ownerThread;

    public static void invalidateAll() {
        globalGen++;
    }

    public float get(String text) {
        if (text == null || text.isEmpty() || text.length() > MAX_LEN || !checkThreadAndGen()) {
            return Float.NaN;
        }
        int slot = mix(text.hashCode()) & MASK;
        String k = this.keys[slot];
        if (k != null && (k == text || k.equals(text))) {
            return this.widths[slot];
        }
        return Float.NaN;
    }

    public void put(String text, float width) {
        if (text == null || text.isEmpty() || text.length() > MAX_LEN || !checkThreadAndGen()) {
            return;
        }
        int slot = mix(text.hashCode()) & MASK;
        this.keys[slot] = text;
        this.widths[slot] = width;
    }

    public float getSequence(FormattedCharSequence seq) {
        if (seq == null || !checkThreadAndGen()) {
            return Float.NaN;
        }
        int slot = mix(System.identityHashCode(seq)) & MASK;
        if (this.seqKeys[slot] == seq) {
            return this.seqWidths[slot];
        }
        return Float.NaN;
    }

    public void putSequence(FormattedCharSequence seq, float width) {
        if (seq == null || !checkThreadAndGen()) {
            return;
        }
        int slot = mix(System.identityHashCode(seq)) & MASK;
        this.seqKeys[slot] = seq;
        this.seqWidths[slot] = width;
    }

    private boolean checkThreadAndGen() {
        Thread cur = Thread.currentThread();
        Thread owner = this.ownerThread;
        if (owner == null) {
            this.ownerThread = cur;
        } else if (owner != cur) {
            return false;
        }
        int g = globalGen;
        if (this.localGen != g) {
            Arrays.fill(this.keys, null);
            Arrays.fill(this.seqKeys, null);
            this.localGen = g;
        }
        return true;
    }

    private static int mix(int h) {
        h ^= (h >>> 16);
        h *= 0x85EBCA6B;
        return h ^ (h >>> 13);
    }
}
