/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Optional;

/**
 * The Vulkan render pass behind the {@code RenderPass} a command encoder
 * hands out, and - on 26.3 - the wrapper state
 * {@code dev.w00t.argonium.mesh.vk.MainPassSuspension} needs to end vanilla's
 * main pass around ArgoniumMesh's own passes and reopen it.
 *
 * <p>Minecraft 26.3: {@code RenderPass} is an interface and the object
 * behind it is {@code com.mojang.renderpearl.frontend.FrontendRenderPass},
 * whose {@code backend} field IS the {@code VulkanRenderPass}. 26.2's
 * {@code RenderPass} was a class with the same field, and the 26.2 overlay
 * of this accessor has only the getter.
 *
 * <p>Every field named here was read off the 26.3 bytecode
 * ({@code docs/unreleased/MC26.3-RECON.md}): {@code backend} (final, hence
 * {@code @Mutable} on the setter), {@code isClosed}, {@code
 * pushedDebugGroups}, {@code colorAttachments}, {@code hasDepthAttachment},
 * {@code renderArea}.
 */
@Mixin(FrontendRenderPass.class)
public interface RenderPassAccessor {

    @Accessor("backend")
    RenderPassBackend argonium_mesh$backend();

    @Accessor("backend")
    @Mutable
    void argonium_mesh$setBackend(RenderPassBackend backend);

    @Accessor("isClosed")
    void argonium_mesh$setClosed(boolean closed);

    @Accessor("pushedDebugGroups")
    int argonium_mesh$pushedDebugGroups();

    @Accessor("colorAttachments")
    List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> argonium_mesh$colorAttachments();

    @Accessor("hasDepthAttachment")
    boolean argonium_mesh$hasDepthAttachment();

    @Accessor("renderArea")
    RenderPass.RenderArea argonium_mesh$renderArea();
}
