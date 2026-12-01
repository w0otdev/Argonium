package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedPlayerList;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IntegratedPlayerList.class)
public abstract class IntegratedViewDistanceInitMixin {
    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/server/IntegratedPlayerList;setViewDistance(I)V"
            ),
            index = 0
    )
    private int w00t$useConfiguredViewDistance(int original) {
        if (!W00tConfig.get().clientRendering) {
            return original;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            return Math.max(2, mc.options.renderDistance().get());
        }
        return original;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void w00t$initSimulationDistance(
            IntegratedServer server,
            LayeredRegistryAccess<RegistryLayer> registries,
            PlayerDataStorage storage,
            CallbackInfo ci
    ) {
        if (!W00tConfig.get().clientRendering) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            ((PlayerList) (Object) this).setSimulationDistance(Math.max(2, mc.options.simulationDistance().get()));
        }
    }
}
