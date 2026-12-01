package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityLayerLodMixin<S extends LivingEntityRenderState> {
    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void w00t$cullDistantLayers(S state, CallbackInfoReturnable<Boolean> cir) {
        if (state instanceof AvatarRenderState) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isEntityRenderOptEnabled()) {
            return;
        }
        double dist = cfg.profile().layerMaxDist;
        if (state.distanceToCameraSq > dist * dist) {
            W00tStats.livingLayersCulled.increment();
            cir.setReturnValue(false);
        }
    }
}
