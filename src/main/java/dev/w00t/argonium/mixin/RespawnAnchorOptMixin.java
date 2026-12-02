package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.AnchorWaterCheck;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces stream/BlockPos allocations in {@code RespawnAnchorBlock.explode} with a zero-allocation
 * mutable-pos water adjacency check and a shared dry {@link ExplosionDamageCalculator}.
 */
@Mixin(RespawnAnchorBlock.class)
public abstract class RespawnAnchorOptMixin {
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void w00t$fastExplode(BlockState state, ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (!W00tConfig.get().isRespawnAnchorOptEnabled()) {
            return;
        }
        level.removeBlock(pos, false);
        boolean inWater = AnchorWaterCheck.hasFlowingWaterAdjacentOrAbove(level, pos);
        ExplosionDamageCalculator calc = AnchorWaterCheck.calculatorFor(pos, inWater);
        Vec3 center = Vec3.atCenterOf(pos);
        level.explode(
                null,
                level.damageSources().badRespawnPointExplosion(center),
                calc,
                center,
                5.0F,
                true,
                Level.ExplosionInteraction.BLOCK
        );
        W00tStats.anchorOptSaved.increment();
        ci.cancel();
    }
}
