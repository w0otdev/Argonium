package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.client.util.XaeroThrottlePolicy;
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
        if (TeleportBurstGuard.isInitialQuiet()) {
            W00tStats.worldMapFramesSkipped.increment();
            ci.cancel();
            return;
        }
        boolean unfocused = cfg.isDynamicFpsEnabled() && !mc.isWindowActive();
        int targetHz = XaeroThrottlePolicy.worldMapBackgroundHz(
                cfg.profile(),
                WorldJoinWarmup.isWarmingUp(),
                TeleportBurstGuard.isActive(),
                unfocused
        );
        long now = System.nanoTime();
        if (XaeroThrottlePolicy.shouldSkipInterval(this.w00t$lastRenderProcessNs, now, targetHz)) {
            W00tStats.worldMapFramesSkipped.increment();
            ci.cancel();
            return;
        }
        this.w00t$lastRenderProcessNs = now;
    }
}
