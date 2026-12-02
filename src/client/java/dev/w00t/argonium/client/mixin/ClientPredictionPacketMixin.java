package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.ClientAnchorPredictor;
import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.client.util.ClientSoundDedup;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPredictionPacketMixin {
    @Shadow
    private ClientLevel level;

    @Unique
    private boolean w00t$suppressCurrentExplosionFx;

    @WrapOperation(
            method = "handleAddEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;addEntity(Lnet/minecraft/world/entity/Entity;)V"
            )
    )
    private void w00t$reconcilePredictedEntityOnAdd(
            ClientLevel clientLevel,
            Entity entity,
            Operation<Void> original
    ) {
        if (W00tConfig.get().isClientPredictionEnabled()) {
            ClientProjectilePredictor.onServerEntityAdding(clientLevel, entity);
            ClientCushionPredictor.onServerEntityAdding(clientLevel, entity);
        }
        original.call(clientLevel, entity);
    }

    @Inject(method = "handleRemoveEntities", at = @At("TAIL"))
    private void w00t$cleanupRemovedPredictedEntities(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        if (this.level != null) {
            ClientProjectilePredictor.onServerEntitiesRemoved(this.level, packet.entityIds());
            ClientCushionPredictor.onServerEntitiesRemoved(packet.entityIds());
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void w00t$handleServerFireworkExplodeEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        if (this.level != null && packet.getEventId() == 17) {
            Entity entity = packet.getEntity(this.level);
            if (entity instanceof FireworkRocketEntity firework) {
                ClientProjectilePredictor.onServerFireworkExplode(this.level, firework.getId());
            }
        }
    }

    @Inject(
            method = "handleExplosion",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/game/ClientboundExplodePacket;center()Lnet/minecraft/world/phys/Vec3;"
            )
    )
    private void w00t$checkPredictedExplosion(ClientboundExplodePacket packet, CallbackInfo ci) {
        this.w00t$suppressCurrentExplosionFx =
                ClientAnchorPredictor.shouldSuppressExplosionSoundAndParticle(packet.center());
    }

    @WrapOperation(
            method = "handleExplosion",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
            )
    )
    private void w00t$dedupExplosionSound(
            ClientLevel clientLevel,
            double x,
            double y,
            double z,
            SoundEvent sound,
            SoundSource source,
            float volume,
            float pitch,
            boolean distanceDelay,
            Operation<Void> original
    ) {
        if (this.w00t$suppressCurrentExplosionFx) {
            W00tStats.anchorOptSaved.increment();
            return;
        }
        original.call(clientLevel, x, y, z, sound, source, volume, pitch, distanceDelay);
    }

    @WrapOperation(
            method = "handleExplosion",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            )
    )
    private void w00t$dedupOrThrottleExplosionParticle(
            ClientLevel clientLevel,
            ParticleOptions options,
            double x,
            double y,
            double z,
            double xd,
            double yd,
            double zd,
            Operation<Void> original
    ) {
        if (this.w00t$suppressCurrentExplosionFx
                || ClientAnchorPredictor.shouldThrottleBurstParticle(
                        clientLevel,
                        new net.minecraft.world.phys.Vec3(x, y, z))) {
            W00tStats.anchorOptSaved.increment();
            return;
        }
        original.call(clientLevel, options, x, y, z, xd, yd, zd);
    }

    @Inject(
            method = "handleSoundEvent",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V"
            ),
            cancellable = true
    )
    private void w00t$dedupPredictedSounds(ClientboundSoundPacket packet, CallbackInfo ci) {
        Holder<SoundEvent> holder = packet.getSound();
        if (holder == null) {
            return;
        }
        SoundEvent se = holder.value();
        if (se == SoundEvents.CUSHION_PLACE
                || se == SoundEvents.CUSHION_BREAK
                || se == SoundEvents.CROSSBOW_SHOOT) {
            if (ClientSoundDedup.shouldSuppress(
                    se.location().toString(),
                    packet.getX(),
                    packet.getY(),
                    packet.getZ(),
                    System.nanoTime())) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void w00t$clearPredictionsOnLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        ClientProjectilePredictor.clear();
        ClientCushionPredictor.clear();
        ClientAnchorPredictor.clear();
        ClientSoundDedup.clear();
    }

    @Inject(method = "handleRespawn", at = @At("HEAD"))
    private void w00t$clearPredictionsOnRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
        ClientProjectilePredictor.clear();
        ClientCushionPredictor.clear();
        ClientAnchorPredictor.clear();
        ClientSoundDedup.clear();
    }
}
