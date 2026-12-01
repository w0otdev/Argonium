package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.ModelQuadCuller;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Mixin(UnbakedCuboidGeometry.class)
public abstract class ModelHiddenFaceCullingMixin {
    @Unique
    private static final ThreadLocal<Boolean> w00t$REENTERING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Shadow
    public static QuadCollection bake(
            List<CuboidModelElement> elements,
            TextureSlots textureSlots,
            ModelBaker modelBaker,
            ModelState modelState,
            ModelDebugName debugName
    ) {
        throw new AssertionError();
    }

    @Inject(
            method = "bake(Ljava/util/List;Lnet/minecraft/client/resources/model/sprite/TextureSlots;Lnet/minecraft/client/resources/model/ModelBaker;Lnet/minecraft/client/renderer/block/dispatch/ModelState;Lnet/minecraft/client/resources/model/ModelDebugName;)Lnet/minecraft/client/resources/model/geometry/QuadCollection;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void w00t$cullHiddenFaces(
            List<CuboidModelElement> elements,
            TextureSlots textureSlots,
            ModelBaker modelBaker,
            ModelState modelState,
            ModelDebugName debugName,
            CallbackInfoReturnable<QuadCollection> cir
    ) {
        if (w00t$REENTERING.get()) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();
        int maxElems = cfg.profile().modelCullMaxElements;
        if (!cfg.isModelCullingEnabled() || elements.size() < 2 || elements.size() > maxElems) {
            return;
        }

        List<ModelQuadCuller.CuboidBox> boxes = new ArrayList<>(elements.size());
        for (int i = 0, n = elements.size(); i < n; i++) {
            CuboidModelElement elem = elements.get(i);
            Map<ModelQuadCuller.AxisDir, Boolean> faceOpaque = new EnumMap<>(ModelQuadCuller.AxisDir.class);
            for (Map.Entry<Direction, CuboidFace> entry : elem.faces().entrySet()) {
                Material.Baked baked = modelBaker.materials().resolveSlot(textureSlots, entry.getValue().texture(), debugName);
                boolean opaque = !baked.forceTranslucent() && baked.sprite().contents().transparency().isOpaque();
                faceOpaque.put(toAxisDir(entry.getKey()), opaque);
            }
            boxes.add(new ModelQuadCuller.CuboidBox(
                    i,
                    elem.from().x(), elem.from().y(), elem.from().z(),
                    elem.to().x(), elem.to().y(), elem.to().z(),
                    elem.rotation() != null,
                    faceOpaque
            ));
        }

        List<Map<ModelQuadCuller.AxisDir, Boolean>> culled = ModelQuadCuller.cull(boxes, maxElems);
        if (culled == null) {
            return;
        }

        List<CuboidModelElement> filtered = new ArrayList<>(elements.size());
        long culledFaces = 0;
        for (int i = 0, n = elements.size(); i < n; i++) {
            CuboidModelElement orig = elements.get(i);
            Map<ModelQuadCuller.AxisDir, Boolean> kept = culled.get(i);
            if (kept == null) {
                filtered.add(orig);
                continue;
            }
            int removed = orig.faces().size() - kept.size();
            culledFaces += Math.max(0, removed);
            if (kept.isEmpty()) {
                continue;
            }
            Map<Direction, CuboidFace> newFaces = new EnumMap<>(Direction.class);
            for (Map.Entry<Direction, CuboidFace> entry : orig.faces().entrySet()) {
                if (kept.containsKey(toAxisDir(entry.getKey()))) {
                    newFaces.put(entry.getKey(), entry.getValue());
                }
            }
            filtered.add(new CuboidModelElement(
                    orig.from(),
                    orig.to(),
                    newFaces,
                    orig.rotation(),
                    orig.shadeDirectionOverride(),
                    orig.lightEmission()
            ));
        }

        if (culledFaces > 0) {
            W00tStats.modelQuadsCulled.add(culledFaces);
        }

        w00t$REENTERING.set(Boolean.TRUE);
        try {
            cir.setReturnValue(bake(filtered, textureSlots, modelBaker, modelState, debugName));
        } finally {
            w00t$REENTERING.set(Boolean.FALSE);
        }
    }

    @Unique
    private static ModelQuadCuller.AxisDir toAxisDir(Direction dir) {
        return switch (dir) {
            case DOWN -> ModelQuadCuller.AxisDir.DOWN;
            case UP -> ModelQuadCuller.AxisDir.UP;
            case NORTH -> ModelQuadCuller.AxisDir.NORTH;
            case SOUTH -> ModelQuadCuller.AxisDir.SOUTH;
            case WEST -> ModelQuadCuller.AxisDir.WEST;
            case EAST -> ModelQuadCuller.AxisDir.EAST;
        };
    }
}
