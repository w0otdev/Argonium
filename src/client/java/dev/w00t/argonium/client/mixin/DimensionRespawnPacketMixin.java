package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.ClientAnchorPredictor;
import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.client.util.ClientSoundDedup;
import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.W00tChunkBatchExt;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DimensionRespawnPacketMixin {
    @Shadow
    @Final
    private ChunkBatchSizeCalculator chunkBatchSizeCalculator;

    @Inject(
            method = "handleRespawn(Lnet/minecraft/network/protocol/game/ClientboundRespawnPacket;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void w00t$accelerateAndPrepareDimensionTransition(ClientboundRespawnPacket packet, CallbackInfo ci) {
        if (!W00tConfig.get().clientRendering) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc != null ? mc.player : null;
        ResourceKey<Level> newDim = packet.commonPlayerSpawnInfo().dimension();
        ResourceKey<Level> oldDim = player != null && player.level() != null ? player.level().dimension() : null;

        WorldJoinWarmup.onDimensionSwitch();
        if (this.chunkBatchSizeCalculator instanceof W00tChunkBatchExt ext) {
            ext.w00t$resetForDimensionChange();
        }
        TeleportBurstGuard.onDimensionArrival();
        RenderLightCache.clearAll();
        HudCacheState.invalidate();
        ClientProjectilePredictor.clear();
        ClientCushionPredictor.clear();
        ClientAnchorPredictor.clear();
        ClientSoundDedup.clear();

        if (oldDim != null && newDim != null && oldDim != newDim) {
            DimensionTransitionEffect.onDimensionChange(
                    oldDim.identifier().toString(),
                    newDim.identifier().toString()
            );
            W00tStats.dimensionLoadsAccelerated.increment();
        }
    }
}
