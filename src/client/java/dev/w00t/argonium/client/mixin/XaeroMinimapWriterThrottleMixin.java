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
import xaero.common.minimap.write.MinimapWriter;

@Mixin(value = MinimapWriter.class, remap = false)
public abstract class XaeroMinimapWriterThrottleMixin {
    @Unique
    private long w00t$lastWriteNs = 0L;

    @Inject(method = "onRender()V", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleMinimapWriter(CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isMinimapPipThrottleEnabled()) {
            return;
        }
        if (TeleportBurstGuard.isInitialQuiet()) {
            W00tStats.minimapWritesSkipped.increment();
            ci.cancel();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean unfocused = cfg.isDynamicFpsEnabled() && mc != null && !mc.isWindowActive();
        int targetHz = XaeroThrottlePolicy.minimapWriterHz(
                cfg.profile(),
                WorldJoinWarmup.isWarmingUp(),
                TeleportBurstGuard.isActive(),
                unfocused
        );
        long now = System.nanoTime();
        if (XaeroThrottlePolicy.shouldSkipInterval(this.w00t$lastWriteNs, now, targetHz)) {
            W00tStats.minimapWritesSkipped.increment();
            ci.cancel();
            return;
        }
        this.w00t$lastWriteNs = now;
    }
}
