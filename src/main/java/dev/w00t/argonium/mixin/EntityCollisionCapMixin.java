package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class EntityCollisionCapMixin {
    @Unique
    private boolean w00t$inPushEntities = false;

    @Unique
    private int w00t$pushCount = 0;

    @Inject(method = "pushEntities", at = @At("HEAD"))
    private void w00t$beginPushEntities(CallbackInfo ci) {
        this.w00t$inPushEntities = true;
        this.w00t$pushCount = 0;
    }

    @Inject(method = "pushEntities", at = @At("RETURN"))
    private void w00t$endPushEntities(CallbackInfo ci) {
        this.w00t$inPushEntities = false;
    }

    @Inject(method = "doPush", at = @At("HEAD"), cancellable = true)
    private void w00t$capDoPush(Entity other, CallbackInfo ci) {
        if (!this.w00t$inPushEntities) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isCollisionCapEnabled()) {
            return;
        }
        if (this.w00t$pushCount >= cfg.profile().maxCollisions) {
            W00tStats.collisionsCapped.increment();
            ci.cancel();
            return;
        }
        this.w00t$pushCount++;
    }
}
