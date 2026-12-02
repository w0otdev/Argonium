package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ChunkBootPacer;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Mixin(PlayerChunkSender.class)
public abstract class LocalChunkSendPacerMixin {
    @Shadow
    @Final
    private LongSet pendingChunks;

    @Shadow
    @Final
    private boolean memoryConnection;

    @Shadow
    private float desiredChunksPerTick;

    @Shadow
    private int maxUnacknowledgedBatches;

    @Unique
    private int w00t$batchesSent = 0;

    /** Last rate the client asked for in a batch ack (vanilla-clamped), before any floor. */
    @Unique
    private float w00t$clientDesired = ChunkBootPacer.LOCAL_INITIAL_DESIRED_CHUNKS;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void w00t$initLocalPacer(boolean memoryConnection, CallbackInfo ci) {
        if (W00tConfig.get().serverOptimizations && this.memoryConnection) {
            this.desiredChunksPerTick = Math.max(this.desiredChunksPerTick, ChunkBootPacer.LOCAL_INITIAL_DESIRED_CHUNKS);
            this.maxUnacknowledgedBatches = Math.max(this.maxUnacknowledgedBatches, ChunkBootPacer.LOCAL_INITIAL_MAX_UNACKED);
        }
    }

    @Inject(method = "onChunkBatchReceivedByClient", at = @At("TAIL"))
    private void w00t$keepLocalFloor(float desiredChunksPerTick, CallbackInfo ci) {
        if (W00tConfig.get().serverOptimizations && this.memoryConnection) {
            this.w00t$clientDesired = this.desiredChunksPerTick;
            // Floor only during the join warmup. Afterwards the client's measured rate is
            // authoritative: flooring it forever is what turned every teleport backlog into a
            // flood of chunk packets applied on the render thread.
            if (ChunkBootPacer.isLocalWarmup(this.w00t$batchesSent)) {
                this.desiredChunksPerTick = Math.max(this.desiredChunksPerTick, ChunkBootPacer.LOCAL_INITIAL_DESIRED_CHUNKS);
            } else {
                // Vanilla resets maxUnacknowledgedBatches to 10 on every ack, which lets the
                // integrated server pile multiple batches into a single client frame during a
                // teleport hiccup. On a local memory connection 2 in-flight batches keep latency
                // zero without stacking packets into 9+ ms frames.
                this.maxUnacknowledgedBatches = Math.min(
                        this.maxUnacknowledgedBatches,
                        ChunkBootPacer.LOCAL_STEADY_MAX_UNACKED
                );
            }
        }
    }

    @Inject(method = "collectChunksToSend", at = @At("HEAD"), cancellable = true)
    private void w00t$paceLocalChunkBatch(
            ChunkMap chunkMap,
            ChunkPos playerPos,
            CallbackInfoReturnable<List<LevelChunk>> cir
    ) {
        if (!W00tConfig.get().serverOptimizations || !this.memoryConnection) {
            return;
        }
        int cap = ChunkBootPacer.localBatchCap(this.w00t$batchesSent, this.w00t$clientDesired);
        if (this.pendingChunks.size() <= cap) {
            this.w00t$batchesSent++;
            return;
        }
        List<LevelChunk> ready = new ArrayList<>(this.pendingChunks.size());
        LongIterator it = this.pendingChunks.iterator();
        while (it.hasNext()) {
            LevelChunk chunk = chunkMap.getChunkToSend(it.nextLong());
            if (chunk != null) {
                ready.add(chunk);
            }
        }
        if (ready.isEmpty()) {
            cir.setReturnValue(List.of());
            return;
        }
        ready.sort(Comparator.comparingInt(c -> playerPos.distanceSquared(c.getPos())));
        List<LevelChunk> selected = ready.size() > cap
                ? new ArrayList<>(ready.subList(0, cap))
                : ready;
        for (int i = 0, n = selected.size(); i < n; i++) {
            this.pendingChunks.remove(selected.get(i).getPos().pack());
        }
        this.w00t$batchesSent++;
        W00tStats.localChunkBatchesPaced.increment();
        cir.setReturnValue(selected);
    }
}
