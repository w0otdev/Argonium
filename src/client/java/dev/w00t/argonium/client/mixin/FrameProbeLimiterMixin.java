package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportFrameProbe;
import net.minecraft.client.FramerateLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame-limiter sleep for {@link TeleportFrameProbe}. */
@Mixin(FramerateLimiter.class)
public abstract class FrameProbeLimiterMixin {
    @Inject(method = "limitDisplayFPS(I)V", at = @At("HEAD"), require = 0)
    private static void w00t$limitBegin(CallbackInfo ci) {
        TeleportFrameProbe.limitBegin();
    }

    @Inject(method = "limitDisplayFPS(I)V", at = @At("RETURN"), require = 0)
    private static void w00t$limitEnd(CallbackInfo ci) {
        TeleportFrameProbe.limitEnd();
    }
}
