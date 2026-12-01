package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.FogBoundsSanitizer;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.fog.FogData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.orecruncher.dsurround.processing.fog.ExtendedViewFog", remap = false)
public abstract class DSurroundExtendedFogFixMixin {
    @Inject(method = "isExtended(Lnet/minecraft/client/renderer/fog/FogData;F)Z", at = @At("HEAD"), cancellable = true)
    private static void w00t$ignoreEncodedExtendedFog(
            FogData fogData,
            float renderDistanceBlocks,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (W00tConfig.get().clientRendering
                && fogData != null
                && FogBoundsSanitizer.isEncodedOrExtreme(fogData.renderDistanceStart, fogData.renderDistanceEnd)) {
            W00tStats.fogBoundsSanitized.increment();
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "apply(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/renderer/fog/FogData;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void w00t$skipCorruptedExtendedFogApply(
            FogData current,
            FogData given,
            FogData ours,
            float viewReach,
            CallbackInfo ci
    ) {
        if (W00tConfig.get().clientRendering
                && current != null
                && (FogBoundsSanitizer.isEncodedOrExtreme(current.environmentalStart, current.environmentalEnd)
                        || FogBoundsSanitizer.isEncodedOrExtreme(current.renderDistanceStart, current.renderDistanceEnd))) {
            W00tStats.fogBoundsSanitized.increment();
            ci.cancel();
        }
    }
}
