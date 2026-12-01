package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderer.class)
public abstract class EntityLightCacheMixin {
    @WrapMethod(method = "getPackedLightCoords")
    private int w00t$cacheEntityPackedLight(Entity entity, float partialTick, Operation<Integer> original) {
        if (entity == null
                || !W00tConfig.get().isParticleLightCacheEnabled()
                || !RenderSystem.isOnRenderThread()) {
            return original.call(entity, partialTick);
        }
        Level level = entity.level();
        if (level == null) {
            return original.call(entity, partialTick);
        }
        int key = RenderLightCache.packEntityKey(entity.getId(), entity.isOnFire());
        int cached = RenderLightCache.getEntityLight(System.identityHashCode(level), level.getGameTime(), key);
        if (cached != Integer.MIN_VALUE) {
            W00tStats.entityLightCacheHits.increment();
            return cached;
        }
        int computed = original.call(entity, partialTick);
        RenderLightCache.putEntityLight(key, computed);
        return computed;
    }
}
