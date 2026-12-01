package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MinimizedRenderSkipMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void w00t$skipWorldWhenMinimized(CallbackInfo ci) {
        if (!W00tConfig.get().isMinimizedSkipEnabled()) {
            return;
        }
        Window window = this.minecraft.getWindow();
        if (window != null && window.isIconified()) {
            ci.cancel();
        }
    }
}
