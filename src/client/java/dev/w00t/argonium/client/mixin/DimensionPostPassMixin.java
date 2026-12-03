package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.w00t.argonium.client.util.DimensionPostPassState;
import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(PostPass.class)
public abstract class DimensionPostPassMixin {
    @Shadow
    @Final
    private Map<String, GpuBuffer> customUniforms;

    @Unique
    private MappableRingBuffer w00t$riftUbo;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void w00t$initRiftUniformBuffer(CallbackInfo ci) {
        if (this.customUniforms.containsKey("RiftConfig")) {
            GpuBuffer prev = this.customUniforms.remove("RiftConfig");
            if (prev != null) {
                prev.close();
            }
            this.w00t$riftUbo = new MappableRingBuffer(
                    () -> "Argonium RiftConfig",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE,
                    16
            );
            this.customUniforms.put("RiftConfig", this.w00t$riftUbo.currentBuffer());
        }
    }

    @Inject(method = "addToFrame", at = @At("HEAD"))
    private void w00t$updateRiftUniforms(
            FrameGraphBuilder frameGraph,
            Map<Identifier, ResourceHandle<RenderTarget>> targets,
            GpuBufferSlice orthoMatrix,
            CallbackInfo ci
    ) {
        if (this.w00t$riftUbo == null) {
            return;
        }
        long now = System.nanoTime();
        float progress = DimensionTransitionEffect.progress(now);
        float themeId = (float) DimensionTransitionEffect.currentTheme().ordinal();
        Minecraft mc = Minecraft.getInstance();
        double scale = mc != null && mc.options != null ? mc.options.screenEffectScale().get() : 1.0;
        float intensity = progress >= 0.0f ? (float) Math.clamp(scale, 0.25, 1.0) : 0.0f;
        float timeSec = DimensionTransitionEffect.activeElapsedSec(now);

        GpuBuffer buf = this.w00t$riftUbo.currentBuffer();
        try (GpuBufferSlice.MappedView view = buf.map(false, true)) {
            Std140Builder.intoBuffer(view.data()).putVec4(
                    progress < 0.0f ? 1.0f : progress,
                    themeId,
                    intensity,
                    timeSec
            );
        }
        this.customUniforms.put("RiftConfig", buf);
        DimensionPostPassState.markUsed(this.w00t$riftUbo);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void w00t$closeRiftUniformBuffer(CallbackInfo ci) {
        if (this.w00t$riftUbo != null) {
            this.customUniforms.remove("RiftConfig");
            DimensionPostPassState.clearIfMatches(this.w00t$riftUbo);
            this.w00t$riftUbo.close();
            this.w00t$riftUbo = null;
        }
    }
}
