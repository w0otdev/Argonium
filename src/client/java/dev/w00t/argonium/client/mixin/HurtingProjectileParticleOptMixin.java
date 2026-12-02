package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ProjectileVisibility;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Thins/culls distant smoke and bubble trail particles spawned by fireballs, wither skulls,
 * and wind charges.
 */
@Mixin(AbstractHurtingProjectile.class)
public abstract class HurtingProjectileParticleOptMixin {
    @Inject(method = "createParticleTrail", at = @At("HEAD"), cancellable = true)
    private void w00t$cullDistantTrail(CallbackInfo ci) {
        AbstractHurtingProjectile self = (AbstractHurtingProjectile) (Object) this;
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

    @WrapOperation(
            method = "applyInertia",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            )
    )
    private void w00t$cullDistantWaterBubbles(
            Level level,
            ParticleOptions options,
            double x,
            double y,
            double z,
            double xd,
            double yd,
            double zd,
            Operation<Void> original
    ) {
        if (level.isClientSide()) {
            W00tConfig cfg = W00tConfig.get();
            if (cfg.isEntityRenderOptEnabled()) {
                Minecraft mc = Minecraft.getInstance();
                Camera cam = mc != null && mc.gameRenderer != null ? mc.gameRenderer.mainCamera() : null;
                if (cam != null && cam.isInitialized()) {
                    Vec3 c = cam.position();
                    double dx = x - c.x;
                    double dy = y - c.y;
                    double dz = z - c.z;
                    double distSq = dx * dx + dy * dy + dz * dz;
                    AbstractHurtingProjectile self = (AbstractHurtingProjectile) (Object) this;
                    if (ProjectileVisibility.shouldSkipProjectileParticle(
                            distSq,
                            cfg.profile().projectileParticleMaxDist,
                            self.tickCount,
                            TeleportBurstGuard.isActive()
                    )) {
                        W00tStats.projectileOptSaved.increment();
                        return;
                    }
                }
            }
        }
        original.call(level, options, x, y, z, xd, yd, zd);
    }
}
