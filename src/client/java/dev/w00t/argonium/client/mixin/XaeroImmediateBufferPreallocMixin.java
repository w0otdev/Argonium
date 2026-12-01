package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.config.W00tConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "xaero.lib.client.graphics.DynamicImmediateGpuBuffer", remap = false)
public abstract class XaeroImmediateBufferPreallocMixin {
    private static final long MIN_INITIAL_BYTES = 16384L;

    @ModifyArg(
            method = "<init>(II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lxaero/lib/client/graphics/DynamicImmediateGpuBuffer;ensureBufferSize(J)V"
            ),
            index = 0
    )
    private long w00t$preallocateXaeroImmediateBuffer(long initialSize) {
        if (!W00tConfig.get().isVulkanUboEnabled()) {
            return initialSize;
        }
        return Math.max(initialSize, MIN_INITIAL_BYTES);
    }
}
