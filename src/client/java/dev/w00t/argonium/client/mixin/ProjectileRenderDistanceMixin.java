package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.mixin.AbstractArrowAccessor;
import dev.w00t.argonium.util.ProjectileVisibility;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class ProjectileRenderDistanceMixin {
    @Inject(method = "shouldRender(DDD)Z", at = @At("RETURN"), cancellable = true)
    private void w00t$extendProjectileRenderDistance(
            double camX,
            double camY,
            double camZ,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (cir.getReturnValueZ()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        boolean isEye = self instanceof EyeOfEnder;
        if (!(self instanceof Projectile) && !isEye) {
            return;
        }
        double dx = self.getX() - camX;
        double dy = self.getY() - camY;
        double dz = self.getZ() - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        boolean isThrowableOrWindOrEye = isEye
                || self instanceof ThrowableProjectile
                || self instanceof AbstractWindCharge;
        boolean isGroundedArrow = self instanceof AbstractArrow arrow
                && ((AbstractArrowAccessor) arrow).w00t$isInGround();
        if (ProjectileVisibility.shouldExtendProjectileRender(
                isThrowableOrWindOrEye,
                isGroundedArrow,
                self.tickCount,
                distSq
        )) {
            cir.setReturnValue(true);
        }
    }
}
