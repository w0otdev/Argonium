package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.BlockEntityRenderBudget;
import dev.w00t.argonium.client.util.EntityCullingBridge;
import dev.w00t.argonium.client.util.FontWidthCache;
import dev.w00t.argonium.client.util.MinimapThrottleState;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockEntityRenderDispatcher.class, priority = 1100)
public abstract class BlockEntityRenderDispatcherMixin {
    @Shadow
    private Vec3 cameraPos;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void w00t$beginBlockEntityFrame(Vec3 cameraPos, CallbackInfo ci) {
        BlockEntityRenderBudget.beginFrame();
    }

    @Inject(method = "onResourceManagerReload", at = @At("HEAD"))
    private void w00t$invalidateFontCacheOnReload(ResourceManager resourceManager, CallbackInfo ci) {
        FontWidthCache.invalidateAll();
        MinimapThrottleState.invalidateAll();
        RenderLightCache.clearAll();
    }

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity, S extends BlockEntityRenderState> void w00t$capBlockEntityRender(
            E blockEntity,
            float partialTick,
            ModelFeatureRenderer.CrumblingOverlay crumblingOverlay,
            boolean renderOffScreen,
            CallbackInfoReturnable<S> cir
    ) {
        if (blockEntity == null || renderOffScreen || this.cameraPos == null) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isBlockEntityRenderOptEnabled()) {
            return;
        }

        boolean storage = blockEntity instanceof ChestBlockEntity
                || blockEntity instanceof EnderChestBlockEntity
                || blockEntity instanceof ShulkerBoxBlockEntity
                || blockEntity instanceof CampfireBlockEntity;
        boolean decor = !storage && (blockEntity instanceof BannerBlockEntity
                || blockEntity instanceof SignBlockEntity
                || blockEntity instanceof EnchantingTableBlockEntity
                || blockEntity instanceof BellBlockEntity
                || blockEntity instanceof DecoratedPotBlockEntity
                || blockEntity instanceof SkullBlockEntity);
        if (!storage && !decor) {
            return;
        }
        if (blockEntity instanceof LidBlockEntity lid && lid.getOpenNess(0.5f) > 0.0f) {
            return;
        }
        if (blockEntity instanceof ShulkerBoxBlockEntity shulker && shulker.getProgress(0.5f) > 0.0f) {
            return;
        }

        if (W00tCompat.hasEntityCulling() && EntityCullingBridge.isAlreadyCulled(blockEntity)) {
            return;
        }

        W00tProfile p = cfg.profile();
        BlockPos pos = blockEntity.getBlockPos();
        double dx = (pos.getX() + 0.5) - this.cameraPos.x;
        double dy = (pos.getY() + 0.5) - this.cameraPos.y;
        double dz = (pos.getZ() + 0.5) - this.cameraPos.z;
        double distSq = dx * dx + dy * dy + dz * dz;

        if (distSq < p.beCloseProtectDistSq) {
            return;
        }
        if (decor && distSq > p.beDecorMaxDist * p.beDecorMaxDist) {
            W00tStats.blockEntitiesCulled.increment();
            cir.setReturnValue(null);
            return;
        }

        if (!BlockEntityRenderBudget.tryAcquire(
                blockEntity.getType(),
                pos.getX() >> 4,
                pos.getY() >> 4,
                pos.getZ() >> 4,
                p.beMaxCluster,
                p.beMaxGlobal
        )) {
            W00tStats.blockEntitiesCulled.increment();
            cir.setReturnValue(null);
        }
    }
}
