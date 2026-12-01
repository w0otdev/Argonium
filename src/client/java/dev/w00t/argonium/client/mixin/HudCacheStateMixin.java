package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.client.util.W00tGuiRenderStateExt;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;

@Mixin(GuiRenderState.class)
public abstract class HudCacheStateMixin implements W00tGuiRenderStateExt {
    @Unique
    private boolean w00t$prepared = false;

    @Unique
    private boolean w00t$hasPip = false;

    @Override
    public boolean w00t$isPrepared() {
        return this.w00t$prepared;
    }

    @Override
    public void w00t$setPrepared(boolean prepared) {
        this.w00t$prepared = prepared;
    }

    @Override
    public boolean w00t$hasPip() {
        return this.w00t$hasPip;
    }

    @Override
    public void w00t$setHasPip(boolean hasPip) {
        this.w00t$hasPip = hasPip;
    }

    @Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
    private void w00t$markHasPip(PictureInPictureRenderState state, CallbackInfo ci) {
        if (state != null && !state.getClass().getName().startsWith("xaero.")) {
            this.w00t$hasPip = true;
        }
    }

    @Inject(method = "reset", at = @At("HEAD"), cancellable = true)
    private void w00t$maybeSkipReset(CallbackInfo ci) {
        if (HudCacheState.skipNextReset) {
            HudCacheState.skipNextReset = false;
            ci.cancel();
            return;
        }
        this.w00t$prepared = false;
        this.w00t$hasPip = false;
    }

    @Inject(method = "sortElements", at = @At("HEAD"), cancellable = true)
    private void w00t$skipSortWhenPrepared(Comparator<GuiElementRenderState> comparator, CallbackInfo ci) {
        if (this.w00t$prepared) {
            ci.cancel();
        }
    }
}
