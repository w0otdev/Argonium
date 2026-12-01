package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerLobotomizerMixin extends AbstractVillager {
    @Unique
    private boolean w00t$lobotomized = false;

    @Unique
    private int w00t$checkCooldown = 0;

    @Unique
    private double w00t$lastX = Double.NaN;

    @Unique
    private double w00t$lastZ = Double.NaN;

    protected VillagerLobotomizerMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract boolean shouldRestock(ServerLevel level);

    @Shadow
    public abstract void restock();

    @Inject(method = "customServerAiStep", at = @At("HEAD"))
    private void w00t$evaluateTrappedState(ServerLevel level, CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isVillagerLobotomizerEnabled()) {
            this.w00t$lobotomized = false;
            return;
        }
        if (this.isBaby() || this.isTrading() || this.isSleeping() || this.hurtTime > 0) {
            this.w00t$lobotomized = false;
            return;
        }
        if (--this.w00t$checkCooldown > 0) {
            return;
        }
        this.w00t$checkCooldown = 40 + (this.getId() & 7);

        double dx = Double.isNaN(this.w00t$lastX) ? 1.0 : Math.abs(this.getX() - this.w00t$lastX);
        double dz = Double.isNaN(this.w00t$lastZ) ? 1.0 : Math.abs(this.getZ() - this.w00t$lastZ);
        this.w00t$lastX = this.getX();
        this.w00t$lastZ = this.getZ();

        if (dx > 0.1 || dz > 0.1) {
            this.w00t$lobotomized = false;
            return;
        }

        BlockPos feet = this.blockPosition();
        BlockPos head = feet.above();
        boolean boxed = true;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos sideFeet = feet.relative(dir);
            BlockPos sideHead = head.relative(dir);
            boolean feetBlocked = !level.getBlockState(sideFeet).getCollisionShape(level, sideFeet).isEmpty();
            boolean headBlocked = !level.getBlockState(sideHead).getCollisionShape(level, sideHead).isEmpty();
            if (!feetBlocked && !headBlocked) {
                boxed = false;
                break;
            }
        }
        this.w00t$lobotomized = boxed;
    }

    @Redirect(
            method = "customServerAiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/Brain;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"
            )
    )
    private void w00t$throttleLobotomizedBrain(Brain<Villager> brain, ServerLevel level, LivingEntity entity) {
        W00tConfig cfg = W00tConfig.get();
        int interval = cfg.profile().villagerInterval;
        if (cfg.isVillagerLobotomizerEnabled()
                && this.w00t$lobotomized
                && interval > 1
                && ((this.tickCount + this.getId()) % interval) != 0) {
            if (((this.tickCount + this.getId()) % 200) == 0 && this.shouldRestock(level)) {
                this.restock();
            }
            W00tStats.villagerTicksSaved.increment();
            return;
        }
        brain.tick(level, (Villager) entity);
    }
}
