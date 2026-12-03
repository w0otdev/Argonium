package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.DimensionTransitionRenderer;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class DimensionLoadingScreenMixin {
    @Shadow
    private LevelLoadTracker loadTracker;

    @Shadow
    public abstract void onClose();

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$closeImmediatelyWhenReady(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (W00tConfig.get().clientRendering && this.loadTracker != null) {
            this.loadTracker.tickClientLoad();
            if (this.loadTracker.isLevelReady()) {
                this.onClose();
                ci.cancel();
            }
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("TAIL")
    )
    private void w00t$renderLoadingGlow(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (W00tConfig.get().isDimensionTransitionFxEnabled()
                && DimensionTransitionEffect.isEnabled()
                && DimensionTransitionEffect.isPendingArrival()) {
            DimensionTransitionRenderer.renderLoadingScreenGlow(graphics, System.nanoTime());
        }
    }

    @Inject(method = "onClose()V", at = @At("TAIL"))
    private void w00t$triggerArrivalBurstAndFx(CallbackInfo ci) {
        if (DimensionTransitionEffect.onLoadingScreenClosed(System.nanoTime())) {
            TeleportBurstGuard.onDimensionArrival();
        }
    }
}
