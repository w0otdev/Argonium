package dev.w00t.argonium.mesh.sodium.mixin;

import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTracker;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Paces Sodium's {@link ChunkTracker#forEachEvent} during a post-teleport burst.
 *
 * <p>One server tick (~50 ms) after an ender pearl teleport, {@code ChunkMap.move} sends
 * {@code ClientboundForgetLevelChunkPacket} for every chunk that just left view distance
 * (~80-120 chunks in a single tick). {@code ChunkTracker.forEachEvent} normally unloads all
 * of them (~2,000+ render sections) inside one frame, producing a 10-15 ms spike at +57 ms.
 *
 * <p>{@code ChunkTracker.updateMerged} already cancels opposing entries across {@code unloadQueue}
 * and {@code loadQueue}, so draining at most 8 unloads and 8 loads per frame during the burst
 * preserves all invariants while splitting that 14 ms spike across ~10-15 tiny frames (~60 ms total).
 */
@Mixin(value = ChunkTracker.class, remap = false)
public abstract class SodiumChunkTrackerPacerMixin {
    @Unique
    private static final int ARGONIUM_MAX_EVENTS_PER_FRAME = 8;

    @Shadow
    @Final
    private LongSet unloadQueue;

    @Shadow
    @Final
    private LongSet loadQueue;

    @Inject(method = "forEachEvent", at = @At("HEAD"), cancellable = true, require = 0)
    private void argonium$paceTeleportChunkEvents(
            ChunkTracker.ChunkEventHandler loadHandler,
            ChunkTracker.ChunkEventHandler unloadHandler,
            CallbackInfo ci
    ) {
        if (!W00tConfig.get().clientRendering || !TeleportBurstGuard.isActive()) {
            return;
        }
        if (this.unloadQueue.size() <= ARGONIUM_MAX_EVENTS_PER_FRAME
                && this.loadQueue.size() <= ARGONIUM_MAX_EVENTS_PER_FRAME) {
            return;
        }
        argonium$drainBounded(this.unloadQueue, unloadHandler, ARGONIUM_MAX_EVENTS_PER_FRAME);
        argonium$drainBounded(this.loadQueue, loadHandler, ARGONIUM_MAX_EVENTS_PER_FRAME);
        ci.cancel();
    }

    @Unique
    private static void argonium$drainBounded(
            LongSet queue,
            ChunkTracker.ChunkEventHandler handler,
            int limit
    ) {
        if (queue.isEmpty()) {
            return;
        }
        int drained = 0;
        LongIterator it = queue.iterator();
        while (it.hasNext() && drained < limit) {
            long packed = it.nextLong();
            it.remove();
            handler.apply(ChunkPos.getX(packed), ChunkPos.getZ(packed));
            drained++;
        }
    }
}
