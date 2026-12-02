package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportCameraTransition;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class TeleportPacketCameraMixin {
    @Unique
    private boolean w00t$pendingTeleport;
    @Unique
    private double w00t$startCamX;
    @Unique
    private double w00t$startCamY;
    @Unique
    private double w00t$startCamZ;
    @Unique
    private double w00t$oldPlayerX;
    @Unique
    private double w00t$oldPlayerY;
    @Unique
    private double w00t$oldPlayerZ;
    @Unique
    private float w00t$oldYaw;
    @Unique
    private float w00t$oldPitch;

    @Inject(
            method = "handleLogin(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void w00t$resetOnLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        this.w00t$pendingTeleport = false;
        TeleportCameraTransition.onWorldChange();
    }

    @Inject(
            method = "handleRespawn(Lnet/minecraft/network/protocol/game/ClientboundRespawnPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void w00t$resetOnRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
        this.w00t$pendingTeleport = false;
        TeleportCameraTransition.onWorldChange();
    }

    @Inject(
            method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
                    shift = At.Shift.BEFORE
            )
    )
    private void w00t$captureBeforePlayerTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        this.w00t$capturePreTeleportState();
    }

    @Inject(
            method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
                    shift = At.Shift.AFTER
            )
    )
    private void w00t$commitAfterPlayerTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        this.w00t$commitPostTeleportState();
    }

    @Inject(
            method = "handleTeleportEntity(Lnet/minecraft/network/protocol/game/ClientboundTeleportEntityPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;positionRider(Lnet/minecraft/world/entity/Entity;)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void w00t$captureBeforeVehicleTeleport(ClientboundTeleportEntityPacket packet, CallbackInfo ci) {
        this.w00t$capturePreTeleportState();
    }

    @Inject(
            method = "handleTeleportEntity(Lnet/minecraft/network/protocol/game/ClientboundTeleportEntityPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;setOldPosAndRot()V",
                    shift = At.Shift.AFTER
            )
    )
    private void w00t$commitAfterVehicleTeleport(ClientboundTeleportEntityPacket packet, CallbackInfo ci) {
        this.w00t$commitPostTeleportState();
    }

    @Unique
    private void w00t$capturePreTeleportState() {
        this.w00t$pendingTeleport = false;
        if (!TeleportCameraTransition.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isDeadOrDying() || mc.level == null || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized() || camera.entity() != player) {
            return;
        }
        Vec3 startCam = TeleportCameraTransition.captureStartPosition(camera.position(), System.nanoTime());
        this.w00t$startCamX = startCam.x;
        this.w00t$startCamY = startCam.y;
        this.w00t$startCamZ = startCam.z;
        this.w00t$oldPlayerX = player.getX();
        this.w00t$oldPlayerY = player.getY();
        this.w00t$oldPlayerZ = player.getZ();
        this.w00t$oldYaw = player.getYRot();
        this.w00t$oldPitch = player.getXRot();
        this.w00t$pendingTeleport = true;
    }

    @Unique
    private void w00t$commitPostTeleportState() {
        if (!this.w00t$pendingTeleport) {
            return;
        }
        this.w00t$pendingTeleport = false;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.mainCamera();
        if (camera == null || !camera.isInitialized() || camera.entity() != player) {
            return;
        }
        int renderDistance = mc.options != null ? mc.options.getEffectiveRenderDistance() : 12;
        TeleportCameraTransition.beginTeleport(
                System.identityHashCode(level),
                player.getId(),
                player.tickCount,
                camera.isInitialized(),
                this.w00t$startCamX,
                this.w00t$startCamY,
                this.w00t$startCamZ,
                this.w00t$oldPlayerX,
                this.w00t$oldPlayerY,
                this.w00t$oldPlayerZ,
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getEyeHeight(),
                this.w00t$oldYaw,
                this.w00t$oldPitch,
                player.getYRot(),
                player.getXRot(),
                renderDistance,
                System.nanoTime()
        );
    }
}
