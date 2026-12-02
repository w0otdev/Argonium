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
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Thins/culls distant spark trail particles spawned by {@link FireworkRocketEntity}.
 */
@Mixin(FireworkRocketEntity.class)
public abstract class FireworkParticleOptMixin {
    @WrapOperation(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            )
    )
    private void w00t$cullDistantFireworkTrailParticles(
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
                    FireworkRocketEntity self = (FireworkRocketEntity) (Object) this;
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
