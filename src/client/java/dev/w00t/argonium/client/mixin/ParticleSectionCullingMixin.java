package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(QuadParticleGroup.class)
public abstract class ParticleSectionCullingMixin {
    @WrapWithCondition(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/particle/SingleQuadParticle;extract(Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;Lnet/minecraft/client/Camera;F)V"
            )
    )
    private boolean w00t$cullOccludedParticleSection(
            SingleQuadParticle particle,
            QuadParticleRenderState state,
            Camera camera,
            float partialTick
    ) {
        if (!W00tConfig.get().clientRendering) {
            return true;
        }
        SodiumWorldRenderer swr = SodiumWorldRenderer.instanceNullable();
        if (swr == null) {
            return true;
        }
        ParticlePosAccessor pos = (ParticlePosAccessor) particle;
        double x = pos.w00t$getX();
        double y = pos.w00t$getY();
        double z = pos.w00t$getZ();
        if (!swr.isBoxVisible(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5)) {
            W00tStats.particlesSectionCulled.increment();
            return false;
        }
        return true;
    }
}
