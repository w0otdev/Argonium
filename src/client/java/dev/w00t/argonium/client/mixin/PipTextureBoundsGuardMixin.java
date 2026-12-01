package dev.w00t.argonium.client.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.w00t.argonium.client.util.PipBoundsSanitizer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PictureInPictureRenderer.class, priority = 1500)
public abstract class PipTextureBoundsGuardMixin {
    @Shadow
    private GpuTexture texture;

    @Shadow
    private GpuTextureView textureView;

    @Shadow
    private GpuTexture depthTexture;

    @Shadow
    private GpuTextureView depthTextureView;

    @Inject(method = "prepare", at = @At("HEAD"), cancellable = true)
    private void w00t$guardInvalidPipBounds(
            PictureInPictureRenderState renderState,
            GuiRenderState guiRenderState,
            FeatureRenderDispatcher featureRenderDispatcher,
            int guiScale,
            CallbackInfo ci
    ) {
        if (!PipBoundsSanitizer.validateOrLog(renderState, guiScale)) {
            ci.cancel();
        }
    }

    @Inject(method = "prepareTexturesAndProjection", at = @At("HEAD"))
    private void w00t$cleanupPartialTextures(boolean needsAResize, int width, int height, CallbackInfo ci) {
        if (this.texture != null && (this.textureView == null || this.depthTexture == null || this.depthTextureView == null)) {
            this.textureView = w00t$closeQuietly(this.textureView);
            this.texture = w00t$closeQuietly(this.texture);
            this.depthTextureView = w00t$closeQuietly(this.depthTextureView);
            this.depthTexture = w00t$closeQuietly(this.depthTexture);
        }
    }

    @Unique
    private static <T extends AutoCloseable> T w00t$closeQuietly(T resource) {
        if (resource != null) {
            try {
                resource.close();
            } catch (Throwable ignored) {
                // Best-effort cleanup of partially initialized GPU handles.
            }
        }
        return null;
    }
}
