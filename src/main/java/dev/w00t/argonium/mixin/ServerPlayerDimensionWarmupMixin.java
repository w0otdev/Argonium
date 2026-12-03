package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.W00tChunkSenderExt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDimensionWarmupMixin {
    @Shadow
    public ServerGamePacketListenerImpl connection;

    @Shadow
    public abstract ServerLevel level();

    @Inject(
            method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD")
    )
    private void w00t$boostChunkSenderOnDimensionChange(
            TeleportTransition transition,
            CallbackInfoReturnable<ServerPlayer> cir
    ) {
        if (!W00tConfig.get().serverOptimizations || transition == null || transition.newLevel() == null) {
            return;
        }
        ServerLevel current = this.level();
        if (current != null && current.dimension() != transition.newLevel().dimension()
                && this.connection != null
                && this.connection.chunkSender instanceof W00tChunkSenderExt ext) {
            ext.w00t$onDimensionChange();
            W00tStats.dimensionLoadsAccelerated.increment();
        }
    }
}
