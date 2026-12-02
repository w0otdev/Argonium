package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientPredictionTickMixin {
    @Inject(method = "tickEntities", at = @At("TAIL"))
    private void w00t$tickPredictionStates(CallbackInfo ci) {
        ClientLevel self = (ClientLevel) (Object) this;
        ClientProjectilePredictor.tick(self);
        ClientCushionPredictor.tick(self);
    }
}
