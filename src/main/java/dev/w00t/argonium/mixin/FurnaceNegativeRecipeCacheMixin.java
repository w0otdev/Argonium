package dev.w00t.argonium.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceNegativeRecipeCacheMixin {
    @Unique
    private static final ThreadLocal<FurnaceNegativeRecipeCacheMixin> w00t$CURRENT = new ThreadLocal<>();

    @Unique
    private Item w00t$lastFailedItem;

    @Unique
    private int w00t$lastFailedPatchHash;

    @Unique
    private RecipeManager w00t$lastRecipeMgr;

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void w00t$enterFurnaceTick(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            AbstractFurnaceBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        if (W00tConfig.get().isRecipeOptEnabled()) {
            w00t$CURRENT.set((FurnaceNegativeRecipeCacheMixin) (Object) blockEntity);
        }
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void w00t$exitFurnaceTick(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            AbstractFurnaceBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        w00t$CURRENT.remove();
    }

    @Redirect(
            method = "serverTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/server/level/ServerLevel;)Ljava/util/Optional;"
            )
    )
    private static Optional<RecipeHolder<AbstractCookingRecipe>> w00t$cachedCheckWithNegativeCache(
            RecipeManager.CachedCheck<SingleRecipeInput, AbstractCookingRecipe> quickCheck,
            RecipeInput input,
            ServerLevel level
    ) {
        FurnaceNegativeRecipeCacheMixin self = w00t$CURRENT.get();
        if (self == null || !(input instanceof SingleRecipeInput single)) {
            return quickCheck.getRecipeFor((SingleRecipeInput) input, level);
        }

        ItemStack stack = single.item();
        Item item = stack.getItem();
        int patchHash = stack.getComponentsPatch().hashCode();
        RecipeManager mgr = level.recipeAccess();

        if (self.w00t$lastFailedItem == item
                && self.w00t$lastFailedPatchHash == patchHash
                && self.w00t$lastRecipeMgr == mgr) {
            W00tStats.furnaceNegativeHits.increment();
            return Optional.empty();
        }

        Optional<RecipeHolder<AbstractCookingRecipe>> result = quickCheck.getRecipeFor(single, level);
        if (result.isEmpty()) {
            self.w00t$lastFailedItem = item;
            self.w00t$lastFailedPatchHash = patchHash;
            self.w00t$lastRecipeMgr = mgr;
        } else {
            self.w00t$lastFailedItem = null;
            self.w00t$lastRecipeMgr = null;
        }
        return result;
    }
}
