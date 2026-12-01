package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.FogBoundsSanitizer;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FogRenderer.class, priority = 1500)
public abstract class FogRendererSanitizerMixin {
    @Unique
    private final float[] w00t$fogScratch = new float[2];

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void w00t$sanitizeFogData(
            Camera camera,
            int renderDistanceChunks,
            DeltaTracker deltaTracker,
            float darkenWorldAmount,
            ClientLevel level,
            CallbackInfoReturnable<FogData> cir
    ) {
        if (!W00tConfig.get().clientRendering) {
            return;
        }
        FogData data = cir.getReturnValue();
        if (data == null) {
            return;
        }
        boolean stripShape = W00tCompat.hasFogModConflict();
        boolean changed = false;

        this.w00t$fogScratch[0] = data.environmentalStart;
        this.w00t$fogScratch[1] = data.environmentalEnd;
        if (FogBoundsSanitizer.sanitizePair(this.w00t$fogScratch, false)) {
            data.environmentalStart = this.w00t$fogScratch[0];
            data.environmentalEnd = this.w00t$fogScratch[1];
            changed = true;
        }

        this.w00t$fogScratch[0] = data.renderDistanceStart;
        this.w00t$fogScratch[1] = data.renderDistanceEnd;
        if (FogBoundsSanitizer.sanitizePair(this.w00t$fogScratch, stripShape)) {
            data.renderDistanceStart = this.w00t$fogScratch[0];
            data.renderDistanceEnd = this.w00t$fogScratch[1];
            changed = true;
        }

        float fallbackEnd = Math.max(16.0f, renderDistanceChunks * 16.0f);
        float cleanSky = FogBoundsSanitizer.sanitizeEndBound(data.skyEnd, fallbackEnd);
        if (cleanSky != data.skyEnd) {
            data.skyEnd = cleanSky;
            changed = true;
        }
        float cleanCloud = FogBoundsSanitizer.sanitizeEndBound(data.cloudEnd, fallbackEnd);
        if (cleanCloud != data.cloudEnd) {
            data.cloudEnd = cleanCloud;
            changed = true;
        }

        if (changed) {
            W00tStats.fogBoundsSanitized.increment();
        }
    }
}
