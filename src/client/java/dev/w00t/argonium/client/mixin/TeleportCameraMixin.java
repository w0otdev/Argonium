package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.TeleportCameraTransition;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class TeleportCameraMixin {
    @Shadow
    private Level level;

    @Shadow
    private Entity entity;

    @Shadow
    private Vec3 position;

    @Shadow
    @Final
    private BlockPos.MutableBlockPos blockPosition;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    private boolean isPanoramicMode;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Unique
    private final double[] w00t$camPosScratch = new double[3];

    @Unique
    private final float[] w00t$camRotScratch = new float[2];

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void w00t$applyTeleportCameraGlide(float partialTick, CallbackInfo ci) {
        if (this.entity == null || this.level == null) {
            return;
        }
        int levelId = System.identityHashCode(this.level);
        int entityId = this.entity.getId();
        TeleportCameraTransition.markCameraReady(levelId, entityId, this.entity.tickCount);

        if (TeleportCameraTransition.isActive()) {
            boolean mirrored = this.minecraft != null
                    && this.minecraft.options != null
                    && this.minecraft.options.getCameraType().isMirrored();
            double fovEffectScale = this.minecraft != null && this.minecraft.options != null
                    ? this.minecraft.options.fovEffectScale().get()
                    : 1.0;

            boolean hasRotOverride = TeleportCameraTransition.hasRotationOverride();
            if (TeleportCameraTransition.sampleFrame(
                    levelId,
                    entityId,
                    this.position.x,
                    this.position.y,
                    this.position.z,
                    this.yRot,
                    this.xRot,
                    mirrored,
                    fovEffectScale,
                    System.nanoTime(),
                    this.w00t$camPosScratch,
                    this.w00t$camRotScratch
            )) {
                if (hasRotOverride) {
                    this.setRotation(this.w00t$camRotScratch[0], this.w00t$camRotScratch[1]);
                }
                this.setPosition(this.w00t$camPosScratch[0], this.w00t$camPosScratch[1], this.w00t$camPosScratch[2]);
            }
        }
        if (W00tConfig.get().isDimensionTransitionFxEnabled() && DimensionTransitionEffect.isVisualActive()) {
            double screenEffectScale = this.minecraft != null && this.minecraft.options != null
                    ? this.minecraft.options.screenEffectScale().get()
                    : 1.0;
            float rollRad = DimensionTransitionEffect.computeCameraRollRad(System.nanoTime(), screenEffectScale);
            if (Math.abs(rollRad) > 1.0e-4f) {
                this.rotation.rotateZ(rollRad);
            }
        }
    }

    @Inject(method = "calculateFov(F)F", at = @At("RETURN"), cancellable = true)
    private void w00t$applyTeleportFovPulse(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (this.isPanoramicMode) {
            return;
        }
        float baseFov = cir.getReturnValueF();
        float updated = baseFov;
        if (TeleportCameraTransition.isActive()) {
            updated = TeleportCameraTransition.applyFovBoost(updated);
        }
        if (W00tConfig.get().isDimensionTransitionFxEnabled() && DimensionTransitionEffect.isVisualActive()) {
            double fovEffectScale = this.minecraft != null && this.minecraft.options != null
                    ? this.minecraft.options.fovEffectScale().get()
                    : 1.0;
            updated = DimensionTransitionEffect.applyFovWarp(updated, fovEffectScale, System.nanoTime());
        }
        if (updated != baseFov) {
            cir.setReturnValue(updated);
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("TAIL")
    )
    private void w00t$preventSolidBlockCullFlash(CameraRenderState state, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!TeleportCameraTransition.isActive() || this.level == null) {
            return;
        }
        if (this.level.getBlockState(this.blockPosition).isSolidRender()) {
            state.smartCull = false;
        }
    }

    @Inject(method = "reset()V", at = @At("HEAD"))
    private void w00t$resetOnCameraReset(CallbackInfo ci) {
        TeleportCameraTransition.onWorldChange();
    }
}
