package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.client.util.W00tGuiRenderStateExt;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class HudCacheRendererMixin {
    @Shadow
    @Final
    private GuiRenderState renderState;

    @Inject(method = "preparePictureInPicture", at = @At("HEAD"), cancellable = true)
    private void w00t$skipPrepPip(CallbackInfo ci) {
        if (((W00tGuiRenderStateExt) this.renderState).w00t$isPrepared()) {
            ci.cancel();
        }
    }

    @Inject(method = "prepareItemElements", at = @At("HEAD"), cancellable = true)
    private void w00t$skipPrepItems(CallbackInfo ci) {
        if (((W00tGuiRenderStateExt) this.renderState).w00t$isPrepared()) {
            ci.cancel();
        }
    }

    @Inject(method = "prepareText", at = @At("HEAD"), cancellable = true)
    private void w00t$skipPrepText(CallbackInfo ci) {
        if (((W00tGuiRenderStateExt) this.renderState).w00t$isPrepared()) {
            ci.cancel();
        }
    }

    @Inject(method = "prepare", at = @At("TAIL"))
    private void w00t$markPrepared(CallbackInfo ci) {
        W00tGuiRenderStateExt ext = (W00tGuiRenderStateExt) this.renderState;
        if (ext.w00t$hasPip() || ext.w00t$hasDynamicItem()) {
            HudCacheState.preserveAfterRender = false;
            ext.w00t$setPrepared(false);
            return;
        }
        if (HudCacheState.preserveAfterRender) {
            ext.w00t$setPrepared(true);
        }
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;reset()V"
            )
    )
    private void w00t$flagSkipResetOnCachedHud(CallbackInfo ci) {
        HudCacheState.skipNextReset = HudCacheState.preserveAfterRender;
    }

    @Inject(method = "clearUnusedOversizedItemRenderers", at = @At("HEAD"), cancellable = true)
    private void w00t$preserveOversizedItemsOnCachedFrame(CallbackInfo ci) {
        if (HudCacheState.preserveAfterRender) {
            ci.cancel();
        }
    }

    @Inject(method = "endFrame", at = @At("HEAD"), cancellable = true)
    private void w00t$preserveItemAtlasOnCachedFrame(CallbackInfo ci) {
        boolean preserve = HudCacheState.preserveAfterRender || HudCacheState.reusingCachedFrame;
        HudCacheState.reusingCachedFrame = false;
        if (preserve) {
            ci.cancel();
        }
    }
}
