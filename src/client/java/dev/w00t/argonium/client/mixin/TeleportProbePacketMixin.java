package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.TeleportFrameProbe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds {@link TeleportFrameProbe}: how far a server teleport moved the local player. */
@Mixin(ClientPacketListener.class)
public abstract class TeleportProbePacketMixin {
    @Unique
    private double w00t$probeX;
    @Unique
    private double w00t$probeY;
    @Unique
    private double w00t$probeZ;
    @Unique
    private boolean w00t$probeArmed;

    @Inject(
            method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
                    shift = At.Shift.BEFORE
            ),
            require = 0
    )
    private void w00t$probeBefore(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        this.w00t$probeArmed = player != null;
        if (player != null) {
            this.w00t$probeX = player.getX();
            this.w00t$probeY = player.getY();
            this.w00t$probeZ = player.getZ();
        }
    }

    @Inject(
            method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void w00t$probeAfter(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!this.w00t$probeArmed || player == null) {
            return;
        }
        this.w00t$probeArmed = false;
        double dx = player.getX() - this.w00t$probeX;
        double dy = player.getY() - this.w00t$probeY;
        double dz = player.getZ() - this.w00t$probeZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (player.tickCount >= 2) {
            TeleportBurstGuard.onTeleport(dist);
        }
        TeleportFrameProbe.onTeleport(dist);
    }
}
