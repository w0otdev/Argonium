package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.client.util.XaeroThrottlePolicy;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "xaero.map.MapWriter", remap = false)
public abstract class XaeroWorldMapWriterBudgetMixin {
    @Shadow
    private long lastWrite;

    @Shadow
    public long writeFreeSinceLastWrite;

    @Inject(
            method = "onRender(Lxaero/map/biome/BiomeColorCalculator;Lxaero/map/region/OverlayManager;)V",
            at = @At("HEAD")
    )
    private void w00t$capMapWriterDelta(CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.isMinimapPipThrottleEnabled() || mc == null || (mc.gui != null && mc.gui.screen() != null)) {
            return;
        }
        long maxDeltaMs = XaeroThrottlePolicy.worldMapWriterMaxDeltaMs(
                cfg.profile(),
                WorldJoinWarmup.isWarmingUp(),
                TeleportBurstGuard.isActive()
        );
        long nowMs = System.currentTimeMillis();
        long clamped = XaeroThrottlePolicy.clampLastWriteMs(this.lastWrite, nowMs, maxDeltaMs);
        if (clamped != this.lastWrite) {
            this.lastWrite = clamped;
            W00tStats.worldMapWriteBurstsCapped.increment();
        }
        if (this.writeFreeSinceLastWrite > maxDeltaMs) {
            this.writeFreeSinceLastWrite = maxDeltaMs;
        }
    }
}
