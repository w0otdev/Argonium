package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderState.class)
public abstract class BlockEntityLightCacheMixin {
    @WrapOperation(
            method = "extractBase",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/LightCoordsUtil;getLightCoords(Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/core/BlockPos;)I"
            )
    )
    private static int w00t$cacheBlockEntityLight(
            BlockAndLightGetter getter,
            BlockPos pos,
            Operation<Integer> original
    ) {
        if (!W00tConfig.get().isParticleLightCacheEnabled()
                || !RenderSystem.isOnRenderThread()
                || !(getter instanceof Level level)
                || pos == null) {
            return original.call(getter, pos);
        }
        long posLong = pos.asLong();
        int cached = RenderLightCache.getBlockEntityLight(System.identityHashCode(level), level.getGameTime(), posLong);
        if (cached != Integer.MIN_VALUE) {
            W00tStats.beLightCacheHits.increment();
            return cached;
        }
        int computed = original.call(getter, pos);
        RenderLightCache.putBlockEntityLight(posLong, computed);
        return computed;
    }
}
