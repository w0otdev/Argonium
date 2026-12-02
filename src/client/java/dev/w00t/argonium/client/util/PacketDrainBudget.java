package dev.w00t.argonium.client.util;

import dev.w00t.argonium.config.W00tProfile;

public final class PacketDrainBudget {
    private PacketDrainBudget() {}

    public static long budgetNs(W00tProfile profile, int queuedSize, int consecutiveDeferrals) {
        W00tProfile effective = profile != null ? profile : W00tProfile.BALANCED;
        long base = switch (effective) {
            case PERFORMANCE -> 4_000_000L;
            case BALANCED -> 6_000_000L;
            case ULTRA_SAFE -> 12_000_000L;
        };
        if (queuedSize >= 512 || consecutiveDeferrals >= 8) {
            return Math.max(base, 14_000_000L);
        }
        if (queuedSize >= 256 || consecutiveDeferrals >= 4) {
            return Math.max(base, 8_000_000L);
        }
        return base;
    }

    public static boolean shouldDefer(int handledCount, long elapsedNs, long budgetNs) {
        return handledCount >= 1 && elapsedNs >= budgetNs;
    }
}
