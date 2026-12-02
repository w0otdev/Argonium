package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModePredictMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void w00t$handlePredictedAttackHead(Player player, Entity target, CallbackInfo ci) {
        if (target == null) {
            return;
        }
        int id = target.getId();
        if (ClientCushionPredictor.isPredictedId(id)) {
            if (target instanceof Cushion cushion
                    && this.minecraft != null
                    && this.minecraft.level != null
                    && player == this.minecraft.player) {
                ClientCushionPredictor.predictBreak(this.minecraft.level, (LocalPlayer) player, cushion);
            }
            ci.cancel();
            return;
        }
        if (ClientProjectilePredictor.isPredictedId(id)) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("TAIL"))
    private void w00t$predictCushionBreakTail(Player player, Entity target, CallbackInfo ci) {
        if (target instanceof Cushion cushion
                && !ClientCushionPredictor.isPredictedId(cushion.getId())
                && this.minecraft != null
                && this.minecraft.level != null
                && player == this.minecraft.player
                && W00tConfig.get().isClientPredictionEnabled()) {
            ClientCushionPredictor.predictBreak(this.minecraft.level, (LocalPlayer) player, cushion);
        }
    }

    @Inject(
            method = "interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$handlePredictedInteract(
            Player player,
            Entity target,
            EntityHitResult hitResult,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (target == null) {
            return;
        }
        int id = target.getId();
        if (ClientCushionPredictor.isPredictedId(id)) {
            if (target instanceof Cushion cushion) {
                ClientCushionPredictor.onInteractPredictedCushion(cushion, hand);
            }
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        if (ClientProjectilePredictor.isPredictedId(id)) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
