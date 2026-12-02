package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BowItem.class)
public abstract class BowPredictMixin {
    @Inject(method = "releaseUsing", at = @At("RETURN"))
    private void w00t$predictBowRelease(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int timeLeft,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!cir.getReturnValueZ() || !level.isClientSide() || !(level instanceof ClientLevel clientLevel)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || entity != mc.player || !W00tConfig.get().isClientPredictionEnabled()) {
            return;
        }
        LocalPlayer player = (LocalPlayer) entity;
        int drawDuration = ((BowItem) (Object) this).getUseDuration(stack, entity) - timeLeft;
        float power = BowItem.getPowerForTime(drawDuration);
        if (power < 0.1f) {
            return;
        }
        ItemStack ammo = player.getProjectile(stack);
        if (!ammo.isEmpty()) {
            ClientProjectilePredictor.predictBowShot(clientLevel, player, stack, ammo, power);
        }
    }
}
