package dev.w00t.argonium.client.util;

import dev.w00t.argonium.W00tCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class HudCacheState {
    public static boolean reusingCachedFrame = false;
    public static boolean preserveAfterRender = false;
    public static boolean skipNextReset = false;

    private static long lastExtractNs = 0L;
    private static long lastFingerprint = Long.MIN_VALUE;
    private static int lastLevelIdentity = 0;

    private HudCacheState() {}

    public static void invalidate() {
        reusingCachedFrame = false;
        preserveAfterRender = false;
        skipNextReset = false;
        lastExtractNs = 0L;
        lastFingerprint = Long.MIN_VALUE;
        lastLevelIdentity = 0;
        MinimapThrottleState.invalidateAll();
    }

    public static boolean shouldSkipExtract(
            Minecraft mc,
            boolean hasScreen,
            boolean hasOverlay,
            boolean hudHidden,
            boolean statePrepared,
            int refreshHz
    ) {
        if (hasScreen || hasOverlay || hudHidden || mc.level == null || mc.player == null) {
            preserveAfterRender = false;
            reusingCachedFrame = false;
            return false;
        }
        int levelId = System.identityHashCode(mc.level);
        if (levelId != lastLevelIdentity) {
            lastLevelIdentity = levelId;
            invalidate();
            lastLevelIdentity = levelId;
            preserveAfterRender = true;
            lastExtractNs = System.nanoTime();
            lastFingerprint = computeFingerprint(mc, mc.player);
            return false;
        }
        if (mc.debugEntries != null && mc.debugEntries.isOverlayVisible()) {
            preserveAfterRender = false;
            reusingCachedFrame = false;
            return false;
        }

        LocalPlayer player = mc.player;
        if (player.hurtTime > 0
                || player.portalEffectIntensity > 0.0f
                || player.isScoping()
                || player.isSleeping()
                || player.getRemainingFireTicks() > 0) {
            preserveAfterRender = false;
            reusingCachedFrame = false;
            return false;
        }

        long now = System.nanoTime();
        long intervalNs = 1_000_000_000L / Math.max(10, refreshHz);
        long fp = computeFingerprint(mc, player);

        preserveAfterRender = true;
        if (statePrepared && fp == lastFingerprint && (now - lastExtractNs) < intervalNs) {
            reusingCachedFrame = true;
            return true;
        }

        lastFingerprint = fp;
        lastExtractNs = now;
        reusingCachedFrame = false;
        return false;
    }

    private static long computeFingerprint(Minecraft mc, LocalPlayer player) {
        long h = 0x9E3779B97F4A7C15L;
        var win = mc.getWindow();
        h = mix(h, win.getGuiScaledWidth());
        h = mix(h, win.getGuiScaledHeight());
        h = mix(h, win.getGuiScale());
        h = mix(h, mc.gameMode != null ? mc.gameMode.getPlayerMode().ordinal() : 0);

        Inventory inv = player.getInventory();
        h = mix(h, inv.getSelectedSlot());
        h = mix(h, Float.floatToRawIntBits(player.getHealth()));
        h = mix(h, Float.floatToRawIntBits(player.getAbsorptionAmount()));
        h = mix(h, player.getFoodData().getFoodLevel());
        h = mix(h, player.getAirSupply());
        h = mix(h, player.getArmorValue());
        h = mix(h, player.experienceLevel);
        h = mix(h, Math.round(player.experienceProgress * 64.0f));
        h = mix(h, player.getActiveEffectsMap().size());
        h = mix(h, player.isUnderWater() ? 1 : 0);
        h = mix(h, player.getVehicle() != null ? player.getVehicle().getId() : 0);

        for (int i = 0; i < 9; i++) {
            h = mixItem(h, inv.getItem(i));
        }
        h = mixItem(h, player.getOffhandItem());
        return h;
    }

    private static long mixItem(long h, ItemStack stack) {
        if (stack.isEmpty()) {
            return mix(h, 0);
        }
        h = mix(h, System.identityHashCode(stack.getItem()));
        h = mix(h, stack.getCount());
        h = mix(h, stack.getDamageValue());
        h = mix(h, stack.getPopTime());
        return h;
    }

    private static long mix(long h, long v) {
        h ^= v;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 31);
    }
}
