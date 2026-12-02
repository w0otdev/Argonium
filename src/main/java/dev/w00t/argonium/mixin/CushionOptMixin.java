package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.CushionGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optimizes {@code Cushion} periodic survival and fire scans by removing {@code BlockMatcher} /
 * {@code VoxelShape} / {@code AABB} allocations and caching static single-column support state.
 */
@Mixin(Cushion.class)
public abstract class CushionOptMixin {
    @Unique
    private BlockState w00t$cachedAtState;

    @Unique
    private BlockState w00t$cachedBelowState;

    @Unique
    private boolean w00t$cachedSurvives;

    @Unique
    private int w00t$checksSinceFullRefresh;

    @Inject(method = "setPos(DDD)V", at = @At("HEAD"))
    private void w00t$invalidateCacheOnMove(double x, double y, double z, CallbackInfo ci) {
        this.w00t$cachedSurvives = false;
        this.w00t$cachedAtState = null;
        this.w00t$cachedBelowState = null;
        this.w00t$checksSinceFullRefresh = 0;
    }

    @Inject(method = "destroyIfInFire", at = @At("HEAD"), cancellable = true)
    private void w00t$fastDestroyIfInFire(ServerLevel serverLevel, CallbackInfo ci) {
        if (!W00tConfig.get().isCushionOptEnabled()) {
            return;
        }
        Cushion self = (Cushion) (Object) this;
        if (self.isRemoved()) {
            ci.cancel();
            return;
        }
        AABB bb = self.getBoundingBox().nextDeflated();
        int minX = Mth.floor(bb.minX);
        int minY = Mth.floor(bb.minY);
        int minZ = Mth.floor(bb.minZ);
        int maxX = Mth.floor(bb.maxX);
        int maxY = Mth.floor(bb.maxY);
        int maxZ = Mth.floor(bb.maxZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        outer:
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    if (serverLevel.getBlockState(cursor).is(BlockTags.FIRE)) {
                        self.hurtServer(serverLevel, self.damageSources().inFire(), 1.0f);
                        break outer;
                    }
                }
            }
        }
        W00tStats.cushionOptSaved.increment();
        ci.cancel();
    }

    @Inject(method = "tickAtCheckInterval", at = @At("HEAD"), cancellable = true)
    private void w00t$fastTickAtCheckInterval(CallbackInfo ci) {
        if (!W00tConfig.get().isCushionOptEnabled()) {
            return;
        }
        Cushion self = (Cushion) (Object) this;
        if (!(self.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        AABB bb = self.getBoundingBox();
        if (!CushionGeometry.isSingleColumnAligned(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ)) {
            return;
        }
        int bx = Mth.floor(bb.minX);
        int by = Mth.floor(bb.minY);
        int bz = Mth.floor(bb.minZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(bx, by, bz);
        BlockState atState = serverLevel.getBlockState(cursor);
        cursor.setY(by - 1);
        BlockState belowState = serverLevel.getBlockState(cursor);
        if (CushionGeometry.canSkipCachedSurvivalCheck(
                true,
                this.w00t$cachedSurvives,
                atState == this.w00t$cachedAtState,
                belowState == this.w00t$cachedBelowState,
                atState.getFluidState().isEmpty(),
                atState.is(BlockTags.FIRE),
                this.w00t$checksSinceFullRefresh
        )) {
            this.w00t$checksSinceFullRefresh++;
            W00tStats.cushionOptSaved.increment();
            ci.cancel();
        }
    }

    @Inject(method = "survives", at = @At("HEAD"), cancellable = true)
    private void w00t$useCachedSurvives(CallbackInfoReturnable<Boolean> cir) {
        if (!W00tConfig.get().isCushionOptEnabled()) {
            return;
        }
        Cushion self = (Cushion) (Object) this;
        if (self.level().isClientSide()) {
            return;
        }
        AABB bb = self.getBoundingBox();
        if (!CushionGeometry.isSingleColumnAligned(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ)) {
            return;
        }
        int bx = Mth.floor(bb.minX);
        int by = Mth.floor(bb.minY);
        int bz = Mth.floor(bb.minZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(bx, by, bz);
        BlockState atState = self.level().getBlockState(cursor);
        cursor.setY(by - 1);
        BlockState belowState = self.level().getBlockState(cursor);
        // tickAtCheckInterval increments w00t$checksSinceFullRefresh right before BlockAttachedEntity calls survives().
        if (this.w00t$checksSinceFullRefresh > 0
                && this.w00t$checksSinceFullRefresh <= 4
                && this.w00t$cachedSurvives
                && atState == this.w00t$cachedAtState
                && belowState == this.w00t$cachedBelowState
                && atState.getFluidState().isEmpty()
                && !atState.is(BlockTags.FIRE)) {
            W00tStats.cushionOptSaved.increment();
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "survives", at = @At("RETURN"))
    private void w00t$recordSurvivesCache(CallbackInfoReturnable<Boolean> cir) {
        Cushion self = (Cushion) (Object) this;
        if (self.level().isClientSide()) {
            return;
        }
        AABB bb = self.getBoundingBox();
        if (!CushionGeometry.isSingleColumnAligned(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ)) {
            this.w00t$cachedSurvives = false;
            return;
        }
        int bx = Mth.floor(bb.minX);
        int by = Mth.floor(bb.minY);
        int bz = Mth.floor(bb.minZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(bx, by, bz);
        this.w00t$cachedAtState = self.level().getBlockState(cursor);
        cursor.setY(by - 1);
        this.w00t$cachedBelowState = self.level().getBlockState(cursor);
        this.w00t$cachedSurvives = cir.getReturnValueZ();
        this.w00t$checksSinceFullRefresh = 0;
    }
}
