package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class GroundedArrowOptMixin extends Projectile {
    @Shadow
    protected int inGroundTime;

    @Shadow
    public int shakeTime;

    @Shadow
    protected abstract boolean isInGround();

    @Shadow
    public abstract boolean isNoPhysics();

    @Shadow
    protected abstract void tickDespawn();

    protected GroundedArrowOptMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleGroundedArrowCheck(CallbackInfo ci) {
        if (this.getId() < 0) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        int interval = cfg.profile().arrowInterval;
        if (!cfg.isArrowOptEnabled() || interval <= 1) {
            return;
        }
        if (this.isInGround()
                && !this.isNoPhysics()
                && this.inGroundTime > 20
                && this.shakeTime <= 0
                && !this.isOnFire()
                && (this.inGroundTime % interval) != 0) {
            if (!this.level().isClientSide()) {
                this.tickDespawn();
            }
            this.inGroundTime++;
            W00tStats.arrowChecksSkipped.increment();
            ci.cancel();
        }
    }
}
