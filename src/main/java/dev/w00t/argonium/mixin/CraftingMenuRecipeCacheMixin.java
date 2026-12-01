package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuRecipeCacheMixin {
    @Unique
    private RecipeHolder<CraftingRecipe> w00t$lastRecipe;

    @ModifyArg(
            method = "lambda$slotsChanged$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/CraftingMenu;slotChangedCraftingGrid(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/inventory/ResultContainer;Lnet/minecraft/world/item/crafting/RecipeHolder;)V"
            ),
            index = 5
    )
    private RecipeHolder<CraftingRecipe> w00t$provideRecipeHint(RecipeHolder<CraftingRecipe> original) {
        if (original != null || !W00tConfig.get().isRecipeOptEnabled()) {
            return original;
        }
        return this.w00t$lastRecipe;
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "lambda$slotsChanged$0", at = @At("TAIL"))
    private void w00t$recordMatchedRecipe(Level level, BlockPos pos, CallbackInfo ci) {
        if (!W00tConfig.get().isRecipeOptEnabled()) {
            return;
        }
        RecipeHolder<?> used = ((AbstractCraftingMenuAccessor) this).w00t$getResultSlots().getRecipeUsed();
        if (used != null && used.value() instanceof CraftingRecipe) {
            if (used == this.w00t$lastRecipe) {
                W00tStats.recipeCacheHits.increment();
            } else {
                this.w00t$lastRecipe = (RecipeHolder<CraftingRecipe>) used;
            }
        }
    }
}
