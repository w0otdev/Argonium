package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CushionItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CushionItem.class)
public abstract class CushionItemPredictMixin {
    @Invoker("recalculateContextForSpecialCollisionShapes")
    private static UseOnContext w00t$recalculateContext(UseOnContext ctx) {
        throw new AssertionError();
    }

    @Inject(method = "useOn", at = @At("RETURN"))
    private void w00t$predictCushionPlace(
            UseOnContext ctx,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!cir.getReturnValue().consumesAction()) {
            return;
        }
        if (!ctx.getLevel().isClientSide() || !(ctx.getLevel() instanceof ClientLevel clientLevel)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || ctx.getPlayer() != mc.player || !W00tConfig.get().isClientPredictionEnabled()) {
            return;
        }
        UseOnContext adjusted = w00t$recalculateContext(ctx);
        if (adjusted.getClickedFace() != Direction.UP) {
            return;
        }
        BlockPlaceContext placeCtx = new BlockPlaceContext(adjusted);
        Vec3 spawnPos = Vec3.atCenterOfWithY(placeCtx.getClickedPos(), adjusted.getClickLocation().y);
        float yaw = Direction.fromYRot(placeCtx.getRotation()).toYRot();
        ClientCushionPredictor.predictPlace(
                clientLevel,
                (LocalPlayer) ctx.getPlayer(),
                ctx.getItemInHand(),
                spawnPos,
                yaw
        );
    }
}
