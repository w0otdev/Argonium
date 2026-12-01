package dev.w00t.argonium.mixin;

import dev.w00t.argonium.util.ProjectileVisibility;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class ProjectileTrackingRangeMixin {
    @Shadow
    @Final
    private Entity entity;

    @Shadow
    @Final
    private int range;

    @Inject(method = "getEffectiveRange", at = @At("RETURN"), cancellable = true)
    private void w00t$keepProjectilesTracked(CallbackInfoReturnable<Integer> cir) {
        if (this.entity instanceof Projectile || this.entity instanceof EyeOfEnder) {
            int current = cir.getReturnValueI();
            int boosted = ProjectileVisibility.effectiveProjectileTrackingRange(current, this.range);
            if (boosted > current) {
                cir.setReturnValue(boosted);
            }
        }
    }
}
