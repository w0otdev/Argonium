package dev.w00t.argonium.mesh.sodium.mixin;

import dev.w00t.argonium.client.util.TeleportFrameProbe;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sodium's per-frame terrain setup (graph search, build uploads) for {@link TeleportFrameProbe}. */
@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class FrameProbeSodiumMixin {
    @Inject(method = "setupTerrain", at = @At("HEAD"), require = 0)
    private void argonium$probeBegin(CallbackInfo ci) {
        TeleportFrameProbe.sodiumBegin();
    }

    @Inject(method = "setupTerrain", at = @At("RETURN"), require = 0)
    private void argonium$probeEnd(CallbackInfo ci) {
        TeleportFrameProbe.sodiumEnd();
    }
}
