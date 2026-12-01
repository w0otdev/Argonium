package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class FallingBlockBurstLimiterMixin {
    @Unique
    private static long w00t$lastGameTime = Long.MIN_VALUE;

    @Unique
    private static final Long2IntOpenHashMap w00t$CHUNK_SPAWNS = new Long2IntOpenHashMap();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void w00t$staggerFallingCascade(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isFallingBlockLimiterEnabled()) {
            return;
        }
        long now = level.getGameTime();
        if (now != w00t$lastGameTime) {
            w00t$lastGameTime = now;
            w00t$CHUNK_SPAWNS.clear();
        }
        long chunkPacked = (((long) (pos.getX() >> 4)) & 0xFFFFFFFFL)
                | ((((long) (pos.getZ() >> 4)) & 0xFFFFFFFFL) << 32);
        long chunkKey = chunkPacked ^ ((long) System.identityHashCode(level) * 0x9E3779B97F4A7C15L);
        int count = w00t$CHUNK_SPAWNS.get(chunkKey);
        if (count >= cfg.profile().maxFallingPerChunk) {
            level.scheduleTick(pos, state.getBlock(), 2 + random.nextInt(4));
            W00tStats.fallingBlocksCapped.increment();
            ci.cancel();
            return;
        }
        w00t$CHUNK_SPAWNS.put(chunkKey, count + 1);
    }
}
