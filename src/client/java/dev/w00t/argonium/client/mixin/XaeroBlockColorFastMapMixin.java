package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.lib.client.level.block.BlockTextureColorUtils;

@Mixin(value = BlockTextureColorUtils.class, remap = false)
public abstract class XaeroBlockColorFastMapMixin {
    @Shadow
    private boolean clearCachedColors;

    @Shadow
    private BlockState lastBlockStateForTextureColor;

    @Shadow
    private int lastBlockStateForTextureColorResult;

    @Unique
    private final Reference2IntOpenHashMap<BlockState> w00t$fastBlockColors = w00t$createMap();

    @Unique
    private static Reference2IntOpenHashMap<BlockState> w00t$createMap() {
        Reference2IntOpenHashMap<BlockState> map = new Reference2IntOpenHashMap<>(256);
        map.defaultReturnValue(Integer.MIN_VALUE);
        return map;
    }

    @Inject(method = "requestCachedColoursClear()V", at = @At("TAIL"))
    private void w00t$clearFastBlockColors(CallbackInfo ci) {
        this.w00t$fastBlockColors.clear();
    }

    @Inject(
            method = "getBlockTextureColor(Lnet/minecraft/world/level/block/state/BlockState;ZLnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/core/Registry;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$fastLookupBlockColor(
            BlockState state,
            boolean convert,
            ClientLevel level,
            Registry<Block> blocks,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (this.clearCachedColors) {
            this.w00t$fastBlockColors.clear();
            return;
        }
        if (state == null || !W00tConfig.get().clientRendering) {
            return;
        }
        if (state == this.lastBlockStateForTextureColor) {
            return;
        }
        int cached = this.w00t$fastBlockColors.getInt(state);
        if (cached != Integer.MIN_VALUE) {
            this.lastBlockStateForTextureColor = state;
            this.lastBlockStateForTextureColorResult = cached;
            W00tStats.xaeroBlockColorHits.increment();
            cir.setReturnValue(cached);
        }
    }

    @Inject(
            method = "getBlockTextureColor(Lnet/minecraft/world/level/block/state/BlockState;ZLnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/core/Registry;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN")
    )
    private void w00t$storeFastBlockColor(
            BlockState state,
            boolean convert,
            ClientLevel level,
            Registry<Block> blocks,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (state != null && !this.clearCachedColors && W00tConfig.get().clientRendering) {
            int result = cir.getReturnValueI();
            if (result != Integer.MIN_VALUE) {
                this.w00t$fastBlockColors.put(state, result);
            }
        }
    }
}
