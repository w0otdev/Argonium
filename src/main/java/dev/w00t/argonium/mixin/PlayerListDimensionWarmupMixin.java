package dev.w00t.argonium.mixin;

import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.W00tChunkSenderExt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class PlayerListDimensionWarmupMixin {
    @Inject(
            method = "respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD")
    )
    private void w00t$boostChunkSenderOnRespawn(
            ServerPlayer player,
            boolean keepInventory,
            Entity.RemovalReason reason,
            CallbackInfoReturnable<ServerPlayer> cir
    ) {
        if (W00tConfig.get().serverOptimizations
                && player != null
                && player.connection != null
                && player.connection.chunkSender instanceof W00tChunkSenderExt ext) {
            ext.w00t$onDimensionChange();
        }
    }
}
