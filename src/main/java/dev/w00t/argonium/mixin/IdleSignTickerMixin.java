package dev.w00t.argonium.mixin;

import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(SignBlock.class)
public abstract class IdleSignTickerMixin {
    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void w00t$disableIdleSignTick(
            Level level,
            BlockState state,
            BlockEntityType<T> type,
            CallbackInfoReturnable<BlockEntityTicker<T>> cir
    ) {
        if (W00tConfig.get().isIdleSignOptEnabled()) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "otherPlayerIsEditingSign", at = @At("HEAD"), cancellable = true)
    private void w00t$clearStaleEditorOnInteract(Player player, SignBlockEntity sign, CallbackInfoReturnable<Boolean> cir) {
        if (!W00tConfig.get().isIdleSignOptEnabled()) {
            return;
        }
        UUID editorId = sign.getPlayerWhoMayEdit();
        if (editorId == null || editorId.equals(player.getUUID())) {
            return;
        }
        Level level = player.level();
        Player editor = level.getPlayerByUUID(editorId);
        BlockPos pos = sign.getBlockPos();
        if (editor == null || editor.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            sign.setAllowedPlayerEditor(null);
            cir.setReturnValue(false);
        }
    }
}
