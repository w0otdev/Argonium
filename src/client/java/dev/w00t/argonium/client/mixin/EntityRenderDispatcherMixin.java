package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.client.util.EntityCullingBridge;
import dev.w00t.argonium.client.util.EntityRenderBudget;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.mixin.AbstractArrowAccessor;
import dev.w00t.argonium.util.ProjectileVisibility;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Shadow
    public Entity crosshairPickEntity;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void w00t$beginEntityFrame(Camera camera, Entity crosshairPickEntity, CallbackInfo ci) {
        EntityRenderBudget.beginFrame();
    }

    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private <E extends Entity> void w00t$capEntityDensity(
            E entity,
            Frustum frustum,
            double camX,
            double camY,
            double camZ,
            float partialTick,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        int entityId = entity.getId();
        if (ClientProjectilePredictor.shouldHideServerEntity(entityId)
                || ClientCushionPredictor.isPredictedBroken(entityId)) {
            cir.setReturnValue(false);
            return;
        }
        if (ClientProjectilePredictor.isPredictedId(entityId)
                || ClientCushionPredictor.isPredictedId(entityId)) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isEntityRenderOptEnabled()) {
            return;
        }
        boolean isGroundedArrow = entity instanceof AbstractArrow arrow
                && ((AbstractArrowAccessor) arrow).w00t$isInGround();
        if (entity == this.crosshairPickEntity
                || entity instanceof Player
                || entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Display
                || entity instanceof AbstractMinecart
                || entity instanceof AbstractBoat
                || (entity instanceof Projectile && !isGroundedArrow)
                || entity instanceof EyeOfEnder
                || entity.hasCustomName()) {
            return;
        }

        if (W00tCompat.hasEntityCulling() && EntityCullingBridge.isAlreadyCulled(entity)) {
            return;
        }

        W00tProfile p = cfg.profile();
        double distSq = entity.distanceToSqr(camX, camY, camZ);
        if (isGroundedArrow) {
            if (ProjectileVisibility.shouldCullGroundedArrow(distSq, p.groundedArrowMaxDist)) {
                W00tStats.entitiesDensityCulled.increment();
                W00tStats.projectileOptSaved.increment();
                cir.setReturnValue(false);
                return;
            }
        } else if (entity instanceof Cushion && !entity.isVehicle()) {
            if (distSq > p.cushionMaxDist * p.cushionMaxDist) {
                W00tStats.entitiesDensityCulled.increment();
                W00tStats.cushionOptSaved.increment();
                cir.setReturnValue(false);
                return;
            }
        } else if (entity instanceof ItemEntity) {
            if (distSq > p.itemMaxDist * p.itemMaxDist) {
                W00tStats.entitiesDensityCulled.increment();
                cir.setReturnValue(false);
                return;
            }
        } else if (entity instanceof ExperienceOrb) {
            if (distSq > p.xpMaxDist * p.xpMaxDist) {
                W00tStats.entitiesDensityCulled.increment();
                cir.setReturnValue(false);
                return;
            }
        } else if (distSq < p.closeProtectDistSq) {
            return;
        }

        int sx = SectionPos.blockToSectionCoord(entity.getBlockX());
        int sy = SectionPos.blockToSectionCoord(entity.getBlockY());
        int sz = SectionPos.blockToSectionCoord(entity.getBlockZ());
        if (!EntityRenderBudget.tryAcquire(
                entity.getType(),
                sx, sy, sz,
                p.maxCluster,
                p.maxGlobal
        )) {
            W00tStats.entitiesDensityCulled.increment();
            cir.setReturnValue(false);
        }
    }
}
