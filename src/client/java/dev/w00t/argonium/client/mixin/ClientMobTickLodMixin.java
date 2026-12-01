package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.EntityCullingBridge;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ClientMobTickLodMixin extends Entity {
    @Shadow
    public int hurtTime;

    protected ClientMobTickLodMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleClientMobAiStep(CallbackInfo ci) {
        if (!this.level().isClientSide()) {
            return;
        }
        if (this.hurtTime > 0 || this.isPassenger() || this.isVehicle()) {
            return;
        }
        Object selfObj = this;
        if (!(selfObj instanceof Mob mob) || selfObj instanceof EnderDragon || selfObj instanceof WitherBoss) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isClientMobTickLodEnabled()) {
            return;
        }

        W00tProfile p = cfg.profile();
        int interval = 1;
        if (W00tCompat.hasEntityCulling() && EntityCullingBridge.isAlreadyCulled(mob)) {
            interval = p.clientCulledMobTickInterval;
        } else {
            Minecraft mc = Minecraft.getInstance();
            Entity cam = mc != null ? mc.getCameraEntity() : null;
            if (cam != null && mob.distanceToSqr(cam) > p.clientFarMobTickDistSq) {
                interval = p.clientFarMobTickInterval;
            }
        }

        if (interval > 1 && ((this.tickCount + this.getId()) % interval) != 0) {
            W00tStats.clientMobTicksSaved.increment();
            ci.cancel();
        }
    }
}
