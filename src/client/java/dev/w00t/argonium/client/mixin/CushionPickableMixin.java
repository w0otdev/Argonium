package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientCushionPredictor;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Cushion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockAttachedEntity.class)
public abstract class CushionPickableMixin {
    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void w00t$disablePickOnPredictedBrokenCushion(CallbackInfoReturnable<Boolean> cir) {
        BlockAttachedEntity self = (BlockAttachedEntity) (Object) this;
        if (self.level().isClientSide()
                && (Object) this instanceof Cushion
                && ClientCushionPredictor.isPredictedBroken(self.getId())) {
            cir.setReturnValue(false);
        }
    }
}
