package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TridentItem.class)
public abstract class TridentPredictMixin {
    @Inject(method = "releaseUsing", at = @At("HEAD"))
    private void w00t$predictTridentThrow(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int timeLeft,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!level.isClientSide() || !(level instanceof ClientLevel clientLevel)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || entity != mc.player || !W00tConfig.get().isClientPredictionEnabled()) {
            return;
        }
        int heldTicks = ((TridentItem) (Object) this).getUseDuration(stack, entity) - timeLeft;
        if (heldTicks < 10 || stack.nextDamageWillBreak()) {
            return;
        }
        if (EnchantmentHelper.getTridentSpinAttackStrength(stack, entity) > 0.0f) {
            return;
        }
        ClientProjectilePredictor.predictTridentThrow(clientLevel, (LocalPlayer) entity, stack);
    }
}
