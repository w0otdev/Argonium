package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.vcraft.reborn.client.hud.overlay.ArmorHudRenderer", remap = false)
public abstract class VcraftArmorHudCacheMixin {
    @Shadow
    private void advanceSlides(long now) {}

    @Unique
    private int w00t$cachedEntityId = Integer.MIN_VALUE;

    @Unique
    private int w00t$cachedLevelId;

    @Unique
    private long w00t$cachedGameTime = Long.MIN_VALUE;

    @Unique
    private boolean w00t$cachedSynced;

    @Inject(method = "sync(J)Z", at = @At("HEAD"), cancellable = true)
    private void w00t$reuseSameTickArmorSync(long now, CallbackInfoReturnable<Boolean> cir) {
        if (!W00tConfig.get().clientRendering) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || (mc.gui != null && mc.gui.screen() != null)) {
            return;
        }
        if (!(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        if (this.w00t$cachedSynced
                && System.identityHashCode(mc.level) == this.w00t$cachedLevelId
                && mc.level.getGameTime() == this.w00t$cachedGameTime
                && player.getId() == this.w00t$cachedEntityId) {
            this.advanceSlides(now);
            W00tStats.vcraftArmorSyncSkipped.increment();
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "sync(J)Z", at = @At("RETURN"))
    private void w00t$recordArmorSyncTick(long now, CallbackInfoReturnable<Boolean> cir) {
        boolean synced = cir.getReturnValueZ();
        this.w00t$cachedSynced = synced;
        if (synced) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null && mc.getCameraEntity() instanceof Player player) {
                this.w00t$cachedLevelId = System.identityHashCode(mc.level);
                this.w00t$cachedGameTime = mc.level.getGameTime();
                this.w00t$cachedEntityId = player.getId();
                return;
            }
            this.w00t$cachedSynced = false;
        }
        this.w00t$cachedEntityId = Integer.MIN_VALUE;
    }
}
