package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.TeleportFrameProbe;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame boundaries, client tick and swapchain acquire for {@link TeleportFrameProbe}. */
@Mixin(Minecraft.class)
public abstract class FrameProbeMinecraftMixin {
    @Inject(method = "renderFrame(Z)V", at = @At("HEAD"), require = 0)
    private void w00t$frameStart(CallbackInfo ci) {
        TeleportFrameProbe.frameStart();
    }

    @Inject(method = "renderFrame(Z)V", at = @At("RETURN"), require = 0)
    private void w00t$frameEnd(CallbackInfo ci) {
        TeleportFrameProbe.frameEnd();
    }

    @Inject(method = "tick()V", at = @At("HEAD"), require = 0)
    private void w00t$tickBegin(CallbackInfo ci) {
        TeleportFrameProbe.tickBegin();
    }

    @Inject(method = "tick()V", at = @At("RETURN"), require = 0)
    private void w00t$tickEnd(CallbackInfo ci) {
        TeleportFrameProbe.tickEnd();
    }

    @Inject(method = "renderFrame(Z)V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/device/GpuSurface;acquireNextTexture()V"), require = 0)
    private void w00t$acquireBegin(CallbackInfo ci) {
        TeleportFrameProbe.acquireBegin();
    }

    @Inject(method = "renderFrame(Z)V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/device/GpuSurface;acquireNextTexture()V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$acquireEnd(CallbackInfo ci) {
        TeleportFrameProbe.acquireEnd();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V"), require = 0)
    private void w00t$packetsBegin(CallbackInfo ci) {
        TeleportFrameProbe.packetsBegin();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$packetsEnd(CallbackInfo ci) {
        TeleportFrameProbe.packetsEnd();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;runAllTasks()V"), require = 0)
    private void w00t$tasksBegin(CallbackInfo ci) {
        TeleportFrameProbe.tasksBegin();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;runAllTasks()V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$tasksEnd(CallbackInfo ci) {
        TeleportFrameProbe.tasksEnd();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;tick()V"), require = 0)
    private void w00t$tickOuterBegin(CallbackInfo ci) {
        TeleportFrameProbe.tickOuterBegin();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;tick()V",
            shift = At.Shift.AFTER), require = 0)
    private void w00t$tickOuterEnd(CallbackInfo ci) {
        TeleportFrameProbe.tickOuterEnd();
    }
}
