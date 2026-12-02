package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireworkRocketItem.class)
public abstract class FireworkPredictMixin {
    @Inject(method = "useOn", at = @At("RETURN"))
    private void w00t$predictFireworkUseOn(
            UseOnContext ctx,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!cir.getReturnValue().consumesAction()) {
            return;
        }
        if (!ctx.getLevel().isClientSide() || !(ctx.getLevel() instanceof ClientLevel clientLevel)) {
            return;
        }
        Player player = ctx.getPlayer();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || player == null || player != mc.player || player.isFallFlying()) {
            return;
        }
        if (!W00tConfig.get().isClientPredictionEnabled()) {
            return;
        }
        ClientProjectilePredictor.predictFireworkLaunch(
                clientLevel,
                (LocalPlayer) player,
                ctx.getItemInHand(),
                ctx.getClickLocation(),
                ctx.getClickedFace()
        );
    }
}
