/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.mixin;

import dev.w00t.argonium.mesh.ArgoniumMeshCpuStages;
import dev.w00t.argonium.mesh.vk.SodiumTerrainDrawer;

import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2026-08-18 attribution wave (instrumentation ONLY — no behaviour change,
 * ever): brackets {@code VulkanCommandEncoder.submit()} (javap-verified
 * {@code public void submit()}), whose tail is
 * {@code awaitSubmitCompletion(currentSubmitIndex - 2, 5s)} — the
 * 2-submits-in-flight timeline-semaphore throttle where a GPU-paced CPU
 * parks (frame-path doc). The frame-gap analysis concluded the static
 * bench's "unattributed" half is mostly THIS wait; the bracket turns that
 * inference into a measured series. A Vulkan-backend class, so this mixin
 * never applies on the GL path (the class never loads there);
 * {@code ArgoniumMeshCpuStages} is pure JDK either way.
 *
 * <p>2026-09-05: the RETURN hook also resets
 * {@link SodiumTerrainDrawer#onEncoderSubmit() the Sodium run table's
 * per-submit advance counter}. Still no change to vanilla's behaviour —
 * the counter only decides whether ArgoniumMesh records a pass or hands it
 * to Sodium. It is reset at RETURN, after the wait for the previous
 * submit, because that is the moment the ring's oldest slots become
 * provably free.
 */
@Mixin(VulkanCommandEncoder.class)
abstract class VulkanCommandEncoderMixin {

    @Unique
    private static long argonium_mesh$submitT0;

    @Inject(method = "submit()V", at = @At("HEAD"))
    private void argonium_mesh$submitHead(CallbackInfo ci) {
        if (ArgoniumMeshCpuStages.ARMED) {
            argonium_mesh$submitT0 = System.nanoTime();
        }
    }

    @Inject(method = "submit()V", at = @At("RETURN"))
    private void argonium_mesh$submitReturn(CallbackInfo ci) {
        SodiumTerrainDrawer.onEncoderSubmit();
        if (ArgoniumMeshCpuStages.ARMED && argonium_mesh$submitT0 != 0) {
            ArgoniumMeshCpuStages.record(ArgoniumMeshCpuStages.STAGE_ENCODER_SUBMIT,
                    System.nanoTime() - argonium_mesh$submitT0);
            argonium_mesh$submitT0 = 0;
        }
    }
}
