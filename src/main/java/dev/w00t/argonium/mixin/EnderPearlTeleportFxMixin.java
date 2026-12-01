package dev.w00t.argonium.mixin;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guarantees vanilla ender pearl portal burst particles reach the teleported player even when
 * the server detects impact before the client or the pearl lands from beyond tracking range.
 */
@Mixin(ThrownEnderpearl.class)
public abstract class EnderPearlTeleportFxMixin {
    @Inject(
            method = "playSound(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("TAIL")
    )
    private void w00t$broadcastTeleportParticles(Level level, Vec3 pos, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.PORTAL,
                    true,
                    false,
                    pos.x,
                    pos.y + 1.0,
                    pos.z,
                    32,
                    0.25,
                    0.7,
                    0.25,
                    0.35
            );
        }
    }
}
