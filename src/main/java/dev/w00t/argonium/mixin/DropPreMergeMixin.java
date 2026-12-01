package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.ItemBurstPreMerger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Mixin(ServerLevel.class)
public abstract class DropPreMergeMixin {
    @Unique
    private static final ItemBurstPreMerger<ItemEntity> w00t$PRE_MERGER = new ItemBurstPreMerger<>();

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void w00t$preMergeBurstDrops(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isDropPreMergeEnabled()) {
            return;
        }
        if (entity == null || entity.getClass() != ItemEntity.class) {
            return;
        }
        ItemEntity incoming = (ItemEntity) entity;
        if (incoming.hasCustomName()) {
            return;
        }
        ItemStack incomingStack = incoming.getItem();
        if (incomingStack.isEmpty()
                || !incomingStack.isStackable()
                || incomingStack.getCount() >= incomingStack.getMaxStackSize()) {
            return;
        }

        ServerLevel self = (ServerLevel) (Object) this;
        long now = self.getGameTime();
        long key = ItemBurstPreMerger.packLevelChunkKey(
                System.identityHashCode(self),
                incoming.getBlockX() >> 4,
                incoming.getBlockZ() >> 4
        );

        List<ItemEntity> candidates = w00t$PRE_MERGER.candidatesFor(key, now);
        if (!candidates.isEmpty()) {
            double maxDistSq = cfg.profile().dropPreMergeRadiusSq;
            int incDelay = ((ItemEntityAccessor) incoming).w00t$getPickupDelay();
            UUID incTarget = ((ItemEntityAccessor) incoming).w00t$getTarget();
            Entity incOwner = incoming.getOwner();

            for (int i = 0, n = candidates.size(); i < n; i++) {
                ItemEntity existing = candidates.get(i);
                if (existing == incoming
                        || !existing.isAlive()
                        || existing.isRemoved()
                        || existing.level() != self) {
                    continue;
                }
                if (existing.distanceToSqr(incoming) > maxDistSq) {
                    continue;
                }
                ItemEntityAccessor exAcc = (ItemEntityAccessor) existing;
                if (exAcc.w00t$getPickupDelay() != incDelay
                        || !Objects.equals(exAcc.w00t$getTarget(), incTarget)
                        || !Objects.equals(existing.getOwner(), incOwner)) {
                    continue;
                }
                ItemStack exStack = existing.getItem();
                if (exStack.getCount() >= exStack.getMaxStackSize()
                        || !ItemEntity.areMergable(exStack, incomingStack)) {
                    continue;
                }
                int move = Math.min(incomingStack.getCount(), exStack.getMaxStackSize() - exStack.getCount());
                if (move > 0) {
                    existing.setItem(exStack.copyWithCount(exStack.getCount() + move));
                    incomingStack.shrink(move);
                    W00tStats.dropsPreMerged.increment();
                    if (incomingStack.isEmpty()) {
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }

        if (!incomingStack.isEmpty()) {
            w00t$PRE_MERGER.remember(key, now, incoming);
        }
    }
}
