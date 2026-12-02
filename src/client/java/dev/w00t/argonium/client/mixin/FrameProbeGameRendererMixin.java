package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportFrameProbe;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** World extract and render submission time for {@link TeleportFrameProbe}. */
@Mixin(GameRenderer.class)
public abstract class FrameProbeGameRendererMixin {
    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"), require = 0)
    private void w00t$extractBegin(CallbackInfo ci) {
        TeleportFrameProbe.extractBegin();
    }

    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"), require = 0)
    private void w00t$extractEnd(CallbackInfo ci) {
        TeleportFrameProbe.extractEnd();
    }

    @Inject(method = "render()V", at = @At("HEAD"), require = 0)
    private void w00t$renderBegin(CallbackInfo ci) {
        TeleportFrameProbe.renderBegin();
    }

    @Inject(method = "render()V", at = @At("RETURN"), require = 0)
    private void w00t$renderEnd(CallbackInfo ci) {
        TeleportFrameProbe.renderEnd();
    }

    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extract(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V"),
            require = 0)
    private void w00t$levelBegin(CallbackInfo ci) {
        TeleportFrameProbe.levelExtractBegin();
    }

    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extract(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$levelEnd(CallbackInfo ci) {
        TeleportFrameProbe.levelExtractEnd();
    }

    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V"),
            require = 0)
    private void w00t$guiBegin(CallbackInfo ci) {
        TeleportFrameProbe.guiExtractBegin();
    }

    @Inject(method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$guiEnd(CallbackInfo ci) {
        TeleportFrameProbe.guiExtractEnd();
    }
}
