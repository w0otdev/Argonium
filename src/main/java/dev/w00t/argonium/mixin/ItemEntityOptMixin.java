package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ItemEntity.class)
public abstract class ItemEntityOptMixin extends Entity {
    @Shadow
    private int age;

    @Shadow
    private int pickupDelay;

    @Shadow
    public abstract ItemStack getItem();

    @Unique
    private int w00t$lastFailedPlayerId = -1;

    @Unique
    private long w00t$nextPickupAttemptTick = 0L;

    @Unique
    private int w00t$preTouchCount = -1;

    protected ItemEntityOptMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @ModifyArgs(
            method = "mergeWithNeighbours",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"
            )
    )
    private void w00t$expandMergeRadius(Args args) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isItemOptEnabled()) {
            return;
        }
        W00tProfile p = cfg.profile();
        args.set(0, p.itemMergeH);
        args.set(1, p.itemMergeV);
        args.set(2, p.itemMergeH);
    }

    @Inject(method = "mergeWithNeighbours", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleStationaryMerge(CallbackInfo ci) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isItemOptEnabled()) {
            return;
        }
        if (this.onGround() && this.getDeltaMovement().lengthSqr() < 1.0e-4) {
            ItemStack stack = this.getItem();
            if (stack.getCount() >= stack.getMaxStackSize()) {
                ci.cancel();
                return;
            }
            int interval = cfg.profile().itemMergeInterval;
            if (this.age > 20 && ((this.tickCount + this.getId()) % interval) != 0) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void w00t$throttleFullInventoryPickup(Player player, CallbackInfo ci) {
        if (this.level().isClientSide()
                || this.pickupDelay != 0
                || !W00tConfig.get().isPickupThrottleEnabled()) {
            this.w00t$preTouchCount = -1;
            return;
        }
        long now = this.level().getGameTime();
        if (player.getId() == this.w00t$lastFailedPlayerId && now < this.w00t$nextPickupAttemptTick) {
            W00tStats.pickupScansThrottled.increment();
            ci.cancel();
            return;
        }
        this.w00t$preTouchCount = this.getItem().getCount();
    }

    @Inject(method = "playerTouch", at = @At("RETURN"))
    private void w00t$recordPickupAttemptOutcome(Player player, CallbackInfo ci) {
        if (this.level().isClientSide() || this.w00t$preTouchCount <= 0) {
            return;
        }
        int before = this.w00t$preTouchCount;
        this.w00t$preTouchCount = -1;
        if (this.pickupDelay == 0 && !this.isRemoved() && this.getItem().getCount() == before) {
            this.w00t$lastFailedPlayerId = player.getId();
            this.w00t$nextPickupAttemptTick = this.level().getGameTime() + W00tConfig.get().profile().pickupFailCooldown;
        } else {
            this.w00t$lastFailedPlayerId = -1;
            this.w00t$nextPickupAttemptTick = 0L;
        }
    }
}
