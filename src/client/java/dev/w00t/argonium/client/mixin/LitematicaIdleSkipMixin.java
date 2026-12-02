package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.LitematicaIdleHelper;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "fi.dy.masa.litematica.event.RenderHandler", remap = false)
public abstract class LitematicaIdleSkipMixin {
    @Inject(method = "onRenderWorldLast", at = @At("HEAD"), cancellable = true)
    private void w00t$skipIdleLitematicaWorldOverlay(CallbackInfo ci) {
        if (W00tConfig.get().clientRendering && LitematicaIdleHelper.isWorldRenderIdle(Minecraft.getInstance())) {
            W00tStats.litematicaIdleFramesSkipped.increment();
            ci.cancel();
        }
    }

    @Inject(method = "onExtractGuiOverlayPost", at = @At("HEAD"), cancellable = true)
    private void w00t$skipIdleLitematicaGuiOverlay(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (W00tConfig.get().clientRendering
                && mc != null
                && (mc.gui == null || mc.gui.screen() == null)
                && LitematicaIdleHelper.isWorldRenderIdle(mc)) {
            W00tStats.litematicaIdleFramesSkipped.increment();
            ci.cancel();
        }
    }
}
