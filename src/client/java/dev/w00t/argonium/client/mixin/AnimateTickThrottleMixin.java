package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ClientLevel.class)
public abstract class AnimateTickThrottleMixin {
    @ModifyConstant(method = "animateTick", constant = @Constant(intValue = 667))
    private int w00t$throttleAnimateTickIterations(int original) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isAnimateTickOptEnabled()) {
            return original;
        }
        int target = cfg.profile().animateTickIterations;
        if (WorldJoinWarmup.isWarmingUp()) {
            target = Math.min(target, 32);
        } else if (TeleportBurstGuard.isActive()) {
            target = Math.min(target, 64);
        }
        Minecraft mc = Minecraft.getInstance();
        if (cfg.isDynamicFpsEnabled() && mc != null && !mc.isWindowActive()) {
            target = Math.min(target, 128);
        }
        target = Math.max(1, target);
        if (target < original) {
            W00tStats.animateTicksSaved.add((long) (original - target) * 2L);
        }
        return target;
    }
}
