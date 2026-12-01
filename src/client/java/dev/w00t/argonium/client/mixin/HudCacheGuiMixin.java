package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.client.util.W00tGuiRenderStateExt;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HudCacheGuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    public Hud hud;

    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    @Shadow
    private Screen screen;

    @Shadow
    private Overlay overlay;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void w00t$maybeReuseCachedHud(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean isPaused, CallbackInfo ci) {
        HudCacheState.skipNextReset = false;
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isHudCachingEnabled()) {
            HudCacheState.preserveAfterRender = false;
            HudCacheState.reusingCachedFrame = false;
            return;
        }
        boolean prepared = ((W00tGuiRenderStateExt) this.guiRenderState).w00t$isPrepared();
        if (HudCacheState.shouldSkipExtract(
                this.minecraft,
                this.screen != null,
                this.overlay != null,
                this.hud.isHidden(),
                prepared,
                cfg.profile().hudRefreshHz
        )) {
            W00tStats.hudFramesReused.increment();
            ci.cancel();
        }
    }
}
