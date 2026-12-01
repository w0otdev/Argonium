package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.particle.SingleQuadParticle;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SingleQuadParticle.class)
public abstract class ParticleQuadScratchMixin {
    @Unique
    private static final Quaternionf W00T_SCRATCH_QUAT = new Quaternionf();

    @Redirect(method = "extract", at = @At(value = "NEW", target = "()Lorg/joml/Quaternionf;"))
    private Quaternionf w00t$reuseParticleExtractQuaternion() {
        if (W00tConfig.get().clientRendering && RenderSystem.isOnRenderThread()) {
            return W00T_SCRATCH_QUAT.identity();
        }
        return new Quaternionf();
    }
}
