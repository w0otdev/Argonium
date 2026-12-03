package dev.w00t.argonium.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.w00t.argonium.W00tMod;
import dev.w00t.argonium.client.util.DimensionPostPassState;
import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class DimensionPostEffectMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private RenderTarget mainRenderTarget;

    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    @Unique
    private static final Identifier ARGONIUM_RIFT_POST_ID =
            Identifier.fromNamespaceAndPath("argonium", "dimension_rift");

    @Unique
    private boolean w00t$riftPostFailed;

    @Inject(method = "applyPostEffects()V", at = @At("TAIL"))
    private void w00t$applyDimensionRiftShader(CallbackInfo ci) {
        if (this.w00t$riftPostFailed
                || !W00tConfig.get().isDimensionTransitionFxEnabled()
                || !DimensionTransitionEffect.isVisualActive()) {
            return;
        }
        PostChain chain = this.minecraft.getShaderManager()
                .getPostChain(ARGONIUM_RIFT_POST_ID, LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) {
            try {
                chain.process(this.mainRenderTarget, this.resourcePool);
                DimensionPostPassState.rotateIfUsed();
            } catch (Throwable t) {
                this.w00t$riftPostFailed = true;
                W00tMod.LOGGER.warn("[Argonium] Dimension rift post-effect failed; disabling shader pass", t);
            }
        }
    }
}
