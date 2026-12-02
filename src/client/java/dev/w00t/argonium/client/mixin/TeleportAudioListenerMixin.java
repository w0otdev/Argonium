package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportCameraTransition;
import net.minecraft.client.Camera;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SoundEngine.class)
public abstract class TeleportAudioListenerMixin {
    @Redirect(
            method = "updateSource(Lnet/minecraft/client/Camera;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;position()Lnet/minecraft/world/phys/Vec3;"
            )
    )
    private Vec3 w00t$anchorListenerDuringTeleportGlide(Camera camera) {
        return TeleportCameraTransition.resolveAudioListenerPos(camera.position());
    }
}
