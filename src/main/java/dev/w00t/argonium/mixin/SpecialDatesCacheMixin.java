package dev.w00t.argonium.mixin;

import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.util.SpecialDatesCache;
import net.minecraft.util.SpecialDates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.time.MonthDay;

@Mixin(SpecialDates.class)
public abstract class SpecialDatesCacheMixin {
    @Inject(method = "dayNow", at = @At("HEAD"), cancellable = true)
    private static void w00t$cachedDayNow(CallbackInfoReturnable<MonthDay> cir) {
        if (W00tConfig.get().isSpecialDatesCacheEnabled()) {
            cir.setReturnValue(SpecialDatesCache.dayNow());
        }
    }
}
