package dev.w00t.argonium.mesh.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.config.W00tConfig;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkUpdateTypes;
import net.caffeinemc.mods.sodium.client.render.chunk.DeferMode;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Smooths Sodium's chunk-upload and translucent-sort spikes after a teleport
 * (and at high frame rates in general):
 *
 * <ol>
 *   <li>Sodium's {@code updateChunks} floors its per-frame upload budget at 10 ms
 *       ({@code MIN_UPLOAD_DURATION_BUDGET = 10_000_000L}), which at 200+ FPS (4-5 ms frames)
 *       lets one frame spend 10 ms uploading chunks. Lowering that floor to 2 ms (1 ms during a
 *       teleport burst) keeps frame times proportional to the player's actual FPS without
 *       slowing down low-FPS machines (where {@code 0.3 * averageFrameDuration} already exceeds 2 ms).</li>
 *   <li>Sodium constructs {@code RenderSectionManager} with {@code DYNAMIC_DEFER_NEARBY_ZERO_FRAMES},
 *       so translucent sorts triggered by a teleport or gliding camera run on the blocking
 *       {@code ZERO_FRAMES} collector and stall the render thread in {@code awaitCompletion} while
 *       worker threads are busy meshing new chunks. Deferring pure sort updates during the
 *       post-teleport burst removes that render-thread stall.</li>
 *   <li>{@code collectChunkBuildResults} normally drains every completed job in one frame.
 *       During a teleport burst we cap the drain inside {@code processChunkBuilds} to 10 results
 *       per frame (~1,800-2,400 sections/s at 180-240 FPS), while leaving {@code destroy()}
 *       uncapped so shutdown always frees every native buffer.</li>
 * </ol>
 */
@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class SodiumTeleportPacerMixin {
    @Unique
    private static final long ARGONIUM_STEADY_MIN_UPLOAD_NS = 2_000_000L;

    @Unique
    private static final long ARGONIUM_TELEPORT_MIN_UPLOAD_NS = 1_000_000L;

    @Unique
    private static final int ARGONIUM_TELEPORT_MAX_POLLS_PER_FRAME = 6;

    @Unique
    private boolean argonium$inProcessChunkBuilds;

    @Unique
    private int argonium$polledThisFrame;

    @ModifyConstant(
            method = "updateChunks",
            constant = @Constant(longValue = 10_000_000L),
            require = 0
    )
    private long argonium$scaleMinUploadBudget(long original) {
        if (!W00tConfig.get().clientRendering) {
            return original;
        }
        return TeleportBurstGuard.isActive()
                ? ARGONIUM_TELEPORT_MIN_UPLOAD_NS
                : ARGONIUM_STEADY_MIN_UPLOAD_NS;
    }

    @Inject(
            method = "getDeferModeForPendingUpdate(I)Lnet/caffeinemc/mods/sodium/client/render/chunk/DeferMode;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void argonium$deferTeleportSorts(int type, CallbackInfoReturnable<DeferMode> cir) {
        if (!W00tConfig.get().clientRendering || !TeleportBurstGuard.isActive()) {
            return;
        }
        if (cir.getReturnValue() != DeferMode.ALWAYS && !ChunkUpdateTypes.isRebuild(type)) {
            cir.setReturnValue(DeferMode.ALWAYS);
        }
    }

    @Inject(method = "processChunkBuilds", at = @At("HEAD"), require = 0)
    private void argonium$beginProcessBuilds(CallbackInfo ci) {
        this.argonium$inProcessChunkBuilds = true;
        this.argonium$polledThisFrame = 0;
    }

    @Inject(method = "processChunkBuilds", at = @At("RETURN"), require = 0)
    private void argonium$endProcessBuilds(CallbackInfo ci) {
        this.argonium$inProcessChunkBuilds = false;
    }

    @WrapOperation(
            method = "collectChunkBuildResults",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/concurrent/ConcurrentLinkedDeque;poll()Ljava/lang/Object;"
            ),
            require = 0
    )
    private Object argonium$capTeleportBuildDrain(ConcurrentLinkedDeque<?> deque, Operation<Object> original) {
        if (this.argonium$inProcessChunkBuilds
                && W00tConfig.get().clientRendering
                && TeleportBurstGuard.isActive()) {
            if (this.argonium$polledThisFrame >= ARGONIUM_TELEPORT_MAX_POLLS_PER_FRAME) {
                return null;
            }
            Object result = original.call(deque);
            if (result != null) {
                this.argonium$polledThisFrame++;
            }
            return result;
        }
        return original.call(deque);
    }
}
