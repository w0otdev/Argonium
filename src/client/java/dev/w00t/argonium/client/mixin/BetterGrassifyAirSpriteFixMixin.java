package dev.w00t.argonium.client.mixin;

import dev.ultimatchamp.bettergrass.util.SpriteCalculator;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpriteCalculator.class, remap = false)
public abstract class BetterGrassifyAirSpriteFixMixin {
    @Inject(method = "calculateSprite", at = @At("HEAD"), cancellable = true)
    private static void w00t$guardAirState(
            BlockState state,
            Direction direction,
            RandomSource random,
            CallbackInfoReturnable<TextureAtlasSprite> cir
    ) {
        if (!W00tConfig.get().isBetterGrassFixEnabled()) {
            return;
        }
        if (state == null || state.isAir()) {
            W00tStats.betterGrassAirFixed.increment();
            cir.setReturnValue(null);
        }
    }
}
