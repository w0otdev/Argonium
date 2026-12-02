package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
public abstract class PredictedProjectileHitMixin {
    @Inject(method = "onHit", at = @At("TAIL"))
    private void w00t$handlePredictedProjectileHit(HitResult hitResult, CallbackInfo ci) {
        Projectile self = (Projectile) (Object) this;
        if (self.level().isClientSide() && ClientProjectilePredictor.isPredictedId(self.getId())) {
            ClientProjectilePredictor.onPredictedProjectileHit(self);
        }
    }
}
