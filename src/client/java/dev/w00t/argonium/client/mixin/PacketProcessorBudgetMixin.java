package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.PacketDrainBudget;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

@Mixin(PacketProcessor.class)
public abstract class PacketProcessorBudgetMixin {
    @Shadow
    private Queue<?> packetsToBeHandled;

    @Unique
    private boolean w00t$inDrain;

    @Unique
    private boolean w00t$budgetActive;

    @Unique
    private long w00t$drainStartNs;

    @Unique
    private long w00t$budgetNs;

    @Unique
    private int w00t$handledThisFrame;

    @Unique
    private int w00t$consecutiveDeferrals;

    @Inject(method = "processQueuedPackets()V", at = @At("HEAD"))
    private void w00t$beginPacedDrain(CallbackInfo ci) {
        if (this.w00t$inDrain) {
            this.w00t$budgetActive = false;
            return;
        }
        this.w00t$inDrain = true;
        this.w00t$handledThisFrame = 0;

        W00tConfig cfg = W00tConfig.get();
        Minecraft mc = Minecraft.getInstance();
        boolean eligible = cfg.clientRendering
                && mc != null
                && mc.packetProcessor() == (Object) this
                && mc.level != null
                && mc.player != null
                && (mc.gui == null || mc.gui.screen() == null);
        this.w00t$budgetActive = eligible;
        if (eligible) {
            this.w00t$drainStartNs = System.nanoTime();
            this.w00t$budgetNs = PacketDrainBudget.budgetNs(
                    cfg.profile(),
                    this.packetsToBeHandled.size(),
                    this.w00t$consecutiveDeferrals,
                    TeleportBurstGuard.isActive()
            );
        } else {
            this.w00t$consecutiveDeferrals = 0;
        }
    }

    @Redirect(
            method = "processQueuedPackets()V",
            at = @At(value = "INVOKE", target = "Ljava/util/Queue;isEmpty()Z")
    )
    private boolean w00t$pacedIsEmpty(Queue<?> queue) {
        if (queue.isEmpty()) {
            this.w00t$consecutiveDeferrals = 0;
            return true;
        }
        if (!this.w00t$budgetActive) {
            return false;
        }
        if (this.w00t$handledThisFrame > 0 && PacketDrainBudget.shouldDefer(
                this.w00t$handledThisFrame,
                System.nanoTime() - this.w00t$drainStartNs,
                this.w00t$budgetNs
        )) {
            this.w00t$consecutiveDeferrals++;
            W00tStats.packetDrainsPaced.increment();
            return true;
        }
        this.w00t$handledThisFrame++;
        return false;
    }

    @Inject(method = "processQueuedPackets()V", at = @At("RETURN"))
    private void w00t$endPacedDrain(CallbackInfo ci) {
        this.w00t$budgetActive = false;
        this.w00t$inDrain = false;
    }
}
