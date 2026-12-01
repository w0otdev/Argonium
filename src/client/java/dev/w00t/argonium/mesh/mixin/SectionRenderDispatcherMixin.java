/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.mixin;

import dev.w00t.argonium.mesh.ArgoniumMeshLog;
import dev.w00t.argonium.mesh.ArgoniumMeshGate;
import dev.w00t.argonium.mesh.vk.ArgoniumMeshTerrainPump;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wave-3b lifetime hook, shopping-list row 5: {@code dispose()} HEAD —
 * wholesale teardown (level change / renderer death; vanilla closes all
 * uber buffers + staging right after). Drops ArgoniumMesh's whole store and
 * queues its VkBuffers on vanilla's deferred-destroy rotation. Vanilla
 * disposes on the render thread (LevelRenderer teardown), which
 * {@code queueForDestroy} requires.
 *
 * <p>The gate check runs FIRST so {@link ArgoniumMeshTerrainPump} — a class
 * that imports LWJGL Vulkan — is never class-loaded on the OpenGL path
 * (wave-1/2 discipline).</p>
 */
@Mixin(SectionRenderDispatcher.class)
abstract class SectionRenderDispatcherMixin {

    @Unique
    private static boolean argonium_mesh$disposeHookBroken;

    @Inject(method = "dispose()V", at = @At("HEAD"))
    private void argonium_mesh$onDispose(CallbackInfo ci) {
        if (argonium_mesh$disposeHookBroken
                || ArgoniumMeshGate.state() != ArgoniumMeshGate.State.VULKAN_MESH_SHADERS) {
            return;
        }
        try {
            ArgoniumMeshTerrainPump.onDispatcherDispose();
        } catch (Throwable t) {
            argonium_mesh$disposeHookBroken = true;
            ArgoniumMeshLog.LOGGER.error(
                    "ArgoniumMesh dispose hook failed outside its own guard; disabling", t);
        }
    }
}
