package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.DimensionTransitionRenderer;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class DimensionTransitionOverlayMixin {
    @Inject(
            method = "extractCameraOverlays(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("TAIL")
    )
    private void w00t$renderDimensionArrivalEffect(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {
        long now = System.nanoTime();
        if (DimensionTransitionEffect.consumePendingArrival(now)) {
            TeleportBurstGuard.onDimensionArrival(now);
        }
        if (W00tConfig.get().isDimensionTransitionFxEnabled()
                && DimensionTransitionEffect.isVisualActive(now)) {
            int wave = DimensionTransitionEffect.consumeParticleBurstWave(now);
            if (wave > 0) {
                DimensionTransitionRenderer.spawnArrivalParticles(Minecraft.getInstance(), wave);
            }
        }
    }
}
