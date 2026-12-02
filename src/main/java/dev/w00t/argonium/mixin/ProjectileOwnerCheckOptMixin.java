package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Eliminates Stream/Predicate/AABB allocations inside {@code Projectile.checkLeftOwner}
 * in the common case where the owner is absent or has no passengers/vehicle.
 */
@Mixin(Projectile.class)
public abstract class ProjectileOwnerCheckOptMixin {
    @Shadow
    private boolean leftOwner;

    @Shadow
    private boolean leftOwnerChecked;

    @Shadow
    public abstract Entity getOwner();

    @Inject(method = "checkLeftOwner", at = @At("HEAD"), cancellable = true)
    private void w00t$fastCheckLeftOwner(CallbackInfo ci) {
        if (!W00tConfig.get().serverOptimizations) {
            return;
        }
        if (this.leftOwner || this.leftOwnerChecked) {
            ci.cancel();
            return;
        }
        Entity owner = this.getOwner();
        if (owner == null) {
            this.leftOwner = true;
            this.leftOwnerChecked = true;
            W00tStats.projectileOptSaved.increment();
            ci.cancel();
            return;
        }
        if (!owner.isPassenger() && !owner.isVehicle()) {
            boolean outside;
            if (!EntitySelector.CAN_BE_PICKED.test(owner)) {
                outside = true;
            } else {
                Projectile self = (Projectile) (Object) this;
                AABB bb = self.getBoundingBox();
                Vec3 dm = self.getDeltaMovement();
                double minX = bb.minX + Math.min(0.0, dm.x) - 1.0;
                double minY = bb.minY + Math.min(0.0, dm.y) - 1.0;
                double minZ = bb.minZ + Math.min(0.0, dm.z) - 1.0;
                double maxX = bb.maxX + Math.max(0.0, dm.x) + 1.0;
                double maxY = bb.maxY + Math.max(0.0, dm.y) + 1.0;
                double maxZ = bb.maxZ + Math.max(0.0, dm.z) + 1.0;
                AABB ob = owner.getBoundingBox();
                outside = !(ob.minX < maxX && ob.maxX > minX
                        && ob.minY < maxY && ob.maxY > minY
                        && ob.minZ < maxZ && ob.maxZ > minZ);
            }
            this.leftOwner = outside;
            this.leftOwnerChecked = true;
            W00tStats.projectileOptSaved.increment();
            ci.cancel();
        }
    }
}
