package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.PathFailTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(PathNavigation.class)
public abstract class PathFailBackoffMixin {
    @Shadow
    @Final
    protected Level level;

    @Unique
    private final PathFailTracker w00t$failTracker = new PathFailTracker();

    @Inject(
            method = "createPath(Ljava/util/Set;IZIF)Lnet/minecraft/world/level/pathfinder/Path;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void w00t$throttleRepeatedFail(
            Set<BlockPos> targets,
            int regionOffset,
            boolean offsetUpward,
            int accuracy,
            float followRange,
            CallbackInfoReturnable<Path> cir
    ) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isPathBackoffEnabled() || targets == null || targets.size() != 1) {
            return;
        }
        BlockPos target = targets.iterator().next();
        if (this.w00t$failTracker.shouldThrottle(target.asLong(), this.level.getGameTime())) {
            W00tStats.pathFailsThrottled.increment();
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "createPath(Ljava/util/Set;IZIF)Lnet/minecraft/world/level/pathfinder/Path;",
            at = @At("RETURN")
    )
    private void w00t$recordPathOutcome(
            Set<BlockPos> targets,
            int regionOffset,
            boolean offsetUpward,
            int accuracy,
            float followRange,
            CallbackInfoReturnable<Path> cir
    ) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isPathBackoffEnabled() || targets == null || targets.size() != 1) {
            return;
        }
        BlockPos target = targets.iterator().next();
        Path result = cir.getReturnValue();
        boolean reachable = result != null && result.canReach();
        this.w00t$failTracker.recordResult(
                target.asLong(),
                this.level.getGameTime(),
                reachable,
                cfg.profile().pathCooldown
        );
    }
}
