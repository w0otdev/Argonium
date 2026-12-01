package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Particle.class)
public abstract class ParticleLightCacheMixin {
    @Shadow
    protected double x;

    @Shadow
    protected double y;

    @Shadow
    protected double z;

    @Shadow
    protected int age;

    @Unique
    private long w00t$lastLightPos = Long.MIN_VALUE;

    @Unique
    private int w00t$lastLightAge = Integer.MIN_VALUE;

    @Unique
    private int w00t$cachedLight;

    @Unique
    private boolean w00t$hasCachedLight;

    @WrapMethod(method = "getLightCoords")
    private int w00t$cacheParticleLight(float partialTick, Operation<Integer> original) {
        if (!W00tConfig.get().isParticleLightCacheEnabled()) {
            return original.call(partialTick);
        }
        long packed = BlockPos.asLong(Mth.floor(this.x), Mth.floor(this.y), Mth.floor(this.z));
        if (this.w00t$hasCachedLight
                && packed == this.w00t$lastLightPos
                && this.age >= this.w00t$lastLightAge
                && (this.age - this.w00t$lastLightAge) < 2) {
            W00tStats.particleLightCacheHits.increment();
            return this.w00t$cachedLight;
        }
        int light = original.call(partialTick);
        this.w00t$cachedLight = light;
        this.w00t$lastLightPos = packed;
        this.w00t$lastLightAge = this.age;
        this.w00t$hasCachedLight = true;
        return light;
    }
}
