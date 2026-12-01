package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.PipBoundsSanitizer;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuiRenderer.class, priority = 1500)
public abstract class PipGuiRendererGuardMixin {
    @Inject(
            method = "preparePictureInPictureState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/render/pip/PictureInPictureRenderer;prepare(Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;Lnet/minecraft/client/renderer/state/gui/GuiRenderState;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;I)V"
            ),
            cancellable = true
    )
    private <T extends PictureInPictureRenderState> void w00t$guardPipPrepareState(
            T renderState,
            int guiScale,
            CallbackInfo ci
    ) {
        if (!PipBoundsSanitizer.validateOrLog(renderState, guiScale)) {
            ci.cancel();
        }
    }
}
