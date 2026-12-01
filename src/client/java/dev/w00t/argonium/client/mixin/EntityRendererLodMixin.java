package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererLodMixin<T extends Entity, S extends EntityRenderState> {
    @Shadow
    @Final
    protected EntityRenderDispatcher entityRenderDispatcher;

    @Inject(method = "extractShadow", at = @At("HEAD"), cancellable = true)
    private void w00t$cullDistantShadow(S state, Minecraft minecraft, Level level, CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isEntityRenderOptEnabled()) {
            return;
        }
        double dist = cfg.profile().shadowMaxDist;
        if (state.distanceToCameraSq > dist * dist) {
            state.shadowPieces.clear();
            state.shadowRadius = 0.0f;
            W00tStats.shadowsCulled.increment();
            ci.cancel();
        }
    }

    @Inject(
            method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$cullDistantNameTags(
            T entity,
            S state,
            float partialTick,
            double maxSqDist,
            double maxSneakSqDist,
            CallbackInfo ci
    ) {
        if (entity instanceof Player) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isEntityRenderOptEnabled() || this.entityRenderDispatcher.camera == null) {
            return;
        }
        double distSq = this.entityRenderDispatcher.distanceToSqr(entity);
        state.distanceToCameraSq = distSq;
        double dist = cfg.profile().nameTagMaxDist;
        if (distSq > dist * dist) {
            state.nameTag = null;
            W00tStats.nameTagsCulled.increment();
            ci.cancel();
        }
    }
}
