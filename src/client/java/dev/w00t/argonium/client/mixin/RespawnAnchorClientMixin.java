package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientAnchorPredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RespawnAnchorBlock.class)
public abstract class RespawnAnchorClientMixin {
    @Inject(method = "useWithoutItem", at = @At("RETURN"))
    private void w00t$predictAnchorDetonation(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (cir.getReturnValue() != InteractionResult.CONSUME) {
            return;
        }
        if (!level.isClientSide() || !(level instanceof ClientLevel clientLevel)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || player != mc.player || !W00tConfig.get().isClientPredictionEnabled()) {
            return;
        }
        ClientAnchorPredictor.tryPredictDetonate(clientLevel, (LocalPlayer) player, pos, state);
    }

    @Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleAnchorAnimateTick(
            BlockState state,
            Level level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (level instanceof ClientLevel clientLevel
                && W00tConfig.get().isAnimateTickOptEnabled()
                && !ClientAnchorPredictor.shouldAllowAnimateTick(clientLevel, pos)) {
            ci.cancel();
        }
    }
}
