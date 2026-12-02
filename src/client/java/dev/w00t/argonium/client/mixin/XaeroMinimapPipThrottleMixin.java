package dev.w00t.argonium.client.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.MinimapThrottleState;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.core.IPictureInPictureRenderer;
import xaero.hud.minimap.render.MinimapPipRenderState;
import xaero.hud.minimap.render.MinimapPipRenderer;

@Mixin(value = MinimapPipRenderer.class, remap = false)
public abstract class XaeroMinimapPipThrottleMixin<T extends MinimapPipRenderState>
        extends PictureInPictureRenderer<T> {
    @Unique
    private final MinimapThrottleState w00t$throttle = new MinimapThrottleState();

    protected XaeroMinimapPipThrottleMixin() {
        super();
    }

    @Inject(
            method = "prepare(Lxaero/hud/minimap/render/MinimapPipRenderState;Lnet/minecraft/client/renderer/state/gui/GuiRenderState;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$throttleMinimapPipRender(
            T state,
            GuiRenderState guiRenderState,
            FeatureRenderDispatcher featureRenderDispatcher,
            int guiScale,
            CallbackInfo ci
    ) {
        if (state == null || state.prepared) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isMinimapPipThrottleEnabled()) {
            return;
        }

        int width = (state.x1() - state.x0()) * guiScale;
        int height = (state.y1() - state.y0()) * guiScale;
        IPictureInPictureRenderer pip = (IPictureInPictureRenderer) this;
        GpuTexture tex = pip.xaero_mm_getTexture();
        boolean hasValid = tex != null
                && pip.xaero_mm_getTextureView() != null
                && tex.getWidth(0) == width
                && tex.getHeight(0) == height;

        int targetHz = cfg.profile().minimapRefreshHz;
        if (WorldJoinWarmup.isWarmingUp() || TeleportBurstGuard.isActive()) {
            targetHz = Math.min(targetHz, 5);
        }
        Minecraft mc = Minecraft.getInstance();
        if (cfg.isDynamicFpsEnabled() && mc != null && !mc.isWindowActive()) {
            targetHz = Math.min(targetHz, 10);
        }

        if (this.w00t$throttle.shouldReuseTexture(hasValid, width, height, System.nanoTime(), targetHz)) {
            state.prepared = true;
            this.blitTexture(state, guiRenderState);
            W00tStats.minimapFramesReused.increment();
            ci.cancel();
        }
    }
}
