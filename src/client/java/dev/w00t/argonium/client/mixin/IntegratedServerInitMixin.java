package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerInitMixin {
    @Shadow
    private int previousSimulationDistance;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "initServer", at = @At("TAIL"))
    private void w00t$syncInitialSimulationDistance(CallbackInfoReturnable<Boolean> cir) {
        if (W00tConfig.get().clientRendering && this.minecraft != null && this.minecraft.options != null) {
            this.previousSimulationDistance = Math.max(2, this.minecraft.options.simulationDistance().get());
        }
    }
}
