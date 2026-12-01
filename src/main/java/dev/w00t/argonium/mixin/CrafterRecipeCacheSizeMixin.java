package dev.w00t.argonium.mixin;

import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CrafterBlock.class)
public abstract class CrafterRecipeCacheSizeMixin {
    @ModifyArg(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/crafting/RecipeCache;<init>(I)V"
            ),
            index = 0
    )
    private static int w00t$expandCrafterRecipeCache(int size) {
        W00tConfig cfg = W00tConfig.get();
        if (!cfg.isRecipeOptEnabled()) {
            return size;
        }
        return Math.max(size, cfg.profile().crafterCacheSize);
    }
}
