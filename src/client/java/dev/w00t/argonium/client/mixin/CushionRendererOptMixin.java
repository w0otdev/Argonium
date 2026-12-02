package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.model.object.cushion.CushionModel;
import net.minecraft.client.renderer.entity.CushionRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.IdentityHashMap;

/**
 * Caches {@link RenderType} instances per cushion dye texture {@link Identifier} across frames
 * so rendering multiple cushions never repeatedly allocates RenderTypes.
 */
@Mixin(CushionRenderer.class)
public abstract class CushionRendererOptMixin {
    @Unique
    private static final IdentityHashMap<Identifier, RenderType> w00t$RENDER_TYPE_CACHE = new IdentityHashMap<>(24);

    @WrapOperation(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/CushionRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/object/cushion/CushionModel;renderType(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
            )
    )
    private RenderType w00t$cacheCushionRenderType(
            CushionModel model,
            Identifier texture,
            Operation<RenderType> original
    ) {
        if (!W00tConfig.get().clientRendering || texture == null) {
            return original.call(model, texture);
        }
        RenderType cached = w00t$RENDER_TYPE_CACHE.get(texture);
        if (cached != null) {
            W00tStats.cushionOptSaved.increment();
            return cached;
        }
        RenderType created = original.call(model, texture);
        if (created != null) {
            w00t$RENDER_TYPE_CACHE.put(texture, created);
        }
        return created;
    }
}
