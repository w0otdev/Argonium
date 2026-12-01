package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.DynamicGpuData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DynamicGpuData.class)
public abstract class VulkanUboPreallocMixin {
    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/DynamicGpuDataStorageMapped;<init>(Ljava/lang/String;III)V",
                    ordinal = 0
            ),
            index = 3
    )
    private int w00t$preallocateDynamicTransformsUbo(int initialCapacity) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isVulkanUboEnabled()) {
            return initialCapacity;
        }
        W00tStats.uboPreallocated.increment();
        return Math.max(initialCapacity, cfg.profile().uboInitCap);
    }
}
