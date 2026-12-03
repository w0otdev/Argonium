package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.W00tChunkBatchExt;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ChunkBootPacer;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkBatchSizeCalculator.class)
public abstract class ChunkBatchWarmupMixin implements W00tChunkBatchExt {
    @Shadow
    private double aggregatedNanosPerChunk;

    @Shadow
    private volatile long chunkBatchStartTime;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void w00t$initFastBaseline(CallbackInfo ci) {
        if (W00tConfig.get().clientRendering) {
            this.aggregatedNanosPerChunk = ChunkBootPacer.INITIAL_NANOS_PER_CHUNK;
        }
    }

    @Override
    public void w00t$resetForDimensionChange() {
        this.aggregatedNanosPerChunk = ChunkBootPacer.INITIAL_NANOS_PER_CHUNK;
    }

    @Inject(method = "onBatchFinished", at = @At("HEAD"), cancellable = true)
    private void w00t$ignoreBootSpikeSample(int batchSize, CallbackInfo ci) {
        if (W00tConfig.get().clientRendering
                && ChunkBootPacer.shouldIgnoreWarmupSample(
                        WorldJoinWarmup.isWarmingUp(),
                        batchSize,
                        Util.getNanos() - this.chunkBatchStartTime
                )) {
            W00tStats.chunkBatchSpikesIgnored.increment();
            ci.cancel();
        }
    }

    @Inject(method = "getDesiredChunksPerTick", at = @At("RETURN"), cancellable = true)
    private void w00t$floorDesiredChunksDuringWarmup(CallbackInfoReturnable<Float> cir) {
        if (!W00tConfig.get().clientRendering) {
            return;
        }
        float raw = cir.getReturnValueF();
        float adjusted = ChunkBootPacer.effectiveDesiredChunks(raw, WorldJoinWarmup.isWarmingUp());
        if (adjusted != raw) {
            cir.setReturnValue(adjusted);
        }
    }
}
