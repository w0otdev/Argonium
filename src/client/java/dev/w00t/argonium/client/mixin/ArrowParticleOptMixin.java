package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ProjectileVisibility;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips or thins distant tipped-arrow potion trail particles on the client.
 */
@Mixin(Arrow.class)
public abstract class ArrowParticleOptMixin {
    @Inject(method = "makeParticle", at = @At("HEAD"), cancellable = true)
    private void w00t$cullDistantArrowParticles(int amount, CallbackInfo ci) {
        Arrow self = (Arrow) (Object) this;
        if (!self.level().isClientSide()) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isEntityRenderOptEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc != null && mc.gameRenderer != null ? mc.gameRenderer.mainCamera() : null;
        if (cam == null || !cam.isInitialized()) {
            return;
        }
        Vec3 c = cam.position();
        double distSq = self.distanceToSqr(c.x, c.y, c.z);
        if (ProjectileVisibility.shouldSkipProjectileParticle(
                distSq,
                cfg.profile().projectileParticleMaxDist,
                self.tickCount,
                TeleportBurstGuard.isActive()
        )) {
            W00tStats.projectileOptSaved.increment();
            ci.cancel();
        }
    }
}
