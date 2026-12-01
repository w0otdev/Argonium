package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "xaero.map.MapProcessor", remap = false)
public abstract class XaeroWorldMapThrottleMixin {
    @Unique
    private long w00t$lastRenderProcessNs = 0L;

    @Inject(
            method = "onRenderProcess(Lnet/minecraft/client/Minecraft;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$throttleWorldMapRenderProcess(Minecraft mc, CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isMinimapPipThrottleEnabled() || mc == null || (mc.gui != null && mc.gui.screen() != null)) {
            return;
        }
        int targetHz = 20;
        if (WorldJoinWarmup.isWarmingUp() || (cfg.isDynamicFpsEnabled() && !mc.isWindowActive())) {
            targetHz = 10;
        }
        long intervalNs = 1_000_000_000L / targetHz;
        long now = System.nanoTime();
        if (this.w00t$lastRenderProcessNs != 0L && (now - this.w00t$lastRenderProcessNs) < intervalNs) {
            W00tStats.worldMapFramesSkipped.increment();
            ci.cancel();
            return;
        }
        this.w00t$lastRenderProcessNs = now;
    }
}
