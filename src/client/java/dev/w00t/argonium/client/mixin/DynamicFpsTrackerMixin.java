package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import com.mojang.blaze3d.platform.Window;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public abstract class DynamicFpsTrackerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private int framerateLimit;

    @Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true)
    private void w00t$applyDynamicFps(CallbackInfoReturnable<Integer> cir) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isDynamicFpsEnabled()) {
            return;
        }
        Window window = this.minecraft.getWindow();
        if (window == null) {
            return;
        }
        W00tProfile p = cfg.profile();
        if (window.isIconified()) {
            cir.setReturnValue(Math.max(1, p.minimizedFps));
            return;
        }
        if (!window.isFocused()) {
            int cap = Math.max(1, p.unfocusedFps);
            cir.setReturnValue(this.framerateLimit > 0 ? Math.min(this.framerateLimit, cap) : cap);
        }
    }
}
