package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.audio.Listener;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.AudioCullingHelper;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class AudioEarlyCullingMixin {
    @Shadow
    @Final
    private Listener listener;

    @Shadow
    protected abstract float calculateVolume(SoundInstance soundInstance);

    @Inject(
            method = "play",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/ChannelAccess;createHandle(Lcom/mojang/blaze3d/audio/Library$Pool;)Ljava/util/concurrent/CompletableFuture;"
            ),
            cancellable = true
    )
    private void w00t$earlyCullInaudibleSound(SoundInstance soundInstance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isAudioCullingEnabled() || soundInstance == null) {
            return;
        }
        if (soundInstance.isRelative()
                || soundInstance.isLooping()
                || soundInstance.getAttenuation() != SoundInstance.Attenuation.LINEAR) {
            return;
        }
        Sound sound = soundInstance.getSound();
        if (sound == null) {
            return;
        }
        Identifier soundId = soundInstance.getIdentifier();
        if (soundId != null && AudioCullingHelper.isProtectedSoundPath(soundId.getPath())) {
            return;
        }
        float effectiveVol = this.calculateVolume(soundInstance);
        if (effectiveVol <= cfg.profile().audioMinVol && !soundInstance.canStartSilent()) {
            W00tStats.soundsEarlyCulled.increment();
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
            return;
        }
        float range = Math.max(effectiveVol, 1.0f) * sound.getAttenuationDistance();
        Vec3 listenerPos = this.listener.getTransform().position();
        LocalPlayer player = Minecraft.getInstance().player;
        boolean hasPlayer = player != null;
        Vec3 playerEye = hasPlayer ? player.getEyePosition() : Vec3.ZERO;
        if (AudioCullingHelper.shouldCullByDistance(
                soundInstance.getX(),
                soundInstance.getY(),
                soundInstance.getZ(),
                listenerPos.x,
                listenerPos.y,
                listenerPos.z,
                hasPlayer,
                playerEye.x,
                playerEye.y,
                playerEye.z,
                range
        )) {
            W00tStats.soundsEarlyCulled.increment();
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
}
