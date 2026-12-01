package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ItemBurstPreMerger;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class FluidTickBurstLimiterMixin {
    @Unique
    private static long w00t$lastFluidTick = Long.MIN_VALUE;

    @Unique
    private static final Long2IntOpenHashMap w00t$FLUID_COUNTS = new Long2IntOpenHashMap();

    @Inject(method = "tickFluid", at = @At("HEAD"), cancellable = true)
    private void w00t$staggerFluidBurst(BlockPos pos, Fluid fluid, CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isFluidBurstLimiterEnabled()) {
            return;
        }
        ServerLevel self = (ServerLevel) (Object) this;
        long now = self.getGameTime();
        if (now != w00t$lastFluidTick) {
            w00t$lastFluidTick = now;
            w00t$FLUID_COUNTS.clear();
        }
        long chunkKey = ItemBurstPreMerger.packLevelChunkKey(
                System.identityHashCode(self),
                pos.getX() >> 4,
                pos.getZ() >> 4
        );
        int count = w00t$FLUID_COUNTS.get(chunkKey);
        if (count >= cfg.profile().maxFluidTicksPerChunk) {
            FluidState fs = self.getBlockState(pos).getFluidState();
            if (fs.is(fluid)) {
                self.scheduleTick(pos, fluid, 1);
            }
            W00tStats.fluidTicksDeferred.increment();
            ci.cancel();
            return;
        }
        w00t$FLUID_COUNTS.put(chunkKey, count + 1);
    }
}
