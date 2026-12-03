package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadTracker.class)
public abstract class DimensionLoadSpeedMixin {
    @Shadow
    @Final
    @Mutable
    private long closeDelayMs;

    @Inject(method = "<init>(J)V", at = @At("TAIL"))
    private void w00t$removeArtificialCloseDelay(long closeDelayMs, CallbackInfo ci) {
        if (W00tConfig.get().clientRendering) {
            this.closeDelayMs = 0L;
        }
    }
}
