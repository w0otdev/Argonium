package dev.w00t.argonium.client.util;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.util.AnchorWaterCheck;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side prediction and ambient/explosion throttling for {@code RespawnAnchorBlock}.
 */
public final class ClientAnchorPredictor {
    private static final AnchorPredictionState STATE = new AnchorPredictionState();
    private static final int MAX_EXPLOSION_BURSTS_PER_TICK = 4;

    private ClientAnchorPredictor() {}

    public static void tryPredictDetonate(
            ClientLevel level,
            LocalPlayer player,
            BlockPos pos,
            BlockState state
    ) {
        if (level == null || player == null || pos == null || state == null) {
            return;
        }
        int charge = state.getValue(RespawnAnchorBlock.CHARGE);
        boolean isOverworldOrEnd = level.dimension().equals(Level.OVERWORLD) || level.dimension().equals(Level.END);
        boolean envWorks = Boolean.TRUE.equals(
                level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, pos));
        boolean canInteract = !player.isSpectator()
                && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(player, pos);

        if (!AnchorWaterCheck.shouldPredictDetonation(isOverworldOrEnd, envWorks, charge, canInteract)) {
            return;
        }

        // Executed inside MultiPlayerGameMode.useItemOn's startPrediction(), so BlockStatePredictionHandler
        // records and automatically rolls back if the server rejects the interaction.
        level.removeBlock(pos, false);

        if (!W00tCompat.hasExplosionOverhaul()) {
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.5;
            double cz = pos.getZ() + 0.5;
            RandomSource rnd = level.getRandom();
            float pitch = (1.0f + (rnd.nextFloat() - rnd.nextFloat()) * 0.2f) * 0.7f;
            level.playLocalSound(
                    cx,
                    cy,
                    cz,
                    SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.BLOCKS,
                    4.0f,
                    pitch,
                    false
            );
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 1.0, 0.0, 0.0);
            STATE.recordDetonation(cx, cy, cz, System.nanoTime());
        }
        W00tStats.anchorPredictions.increment();
    }

    public static boolean shouldSuppressExplosionSoundAndParticle(Vec3 center) {
        if (center == null || W00tCompat.hasExplosionOverhaul()) {
            return false;
        }
        return STATE.consumeMatchingServerExplosion(center.x, center.y, center.z, System.nanoTime());
    }

    public static boolean shouldThrottleBurstParticle(ClientLevel level, Vec3 center) {
        if (level == null || center == null || W00tCompat.hasExplosionOverhaul()) {
            return false;
        }
        if (!W00tConfig.get().isEntityRenderOptEnabled()) {
            return false;
        }
        return STATE.shouldThrottleExplosionBurst(level.getGameTime(), MAX_EXPLOSION_BURSTS_PER_TICK);
    }

    public static boolean shouldAllowAnimateTick(ClientLevel level, BlockPos pos) {
        if (level == null || pos == null) {
            return true;
        }
        if (WorldJoinWarmup.isWarmingUp() || TeleportBurstGuard.isActive()) {
            W00tStats.anchorOptSaved.increment();
            return false;
        }
        W00tProfile profile = W00tConfig.get().profile();
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc != null && mc.gameRenderer != null ? mc.gameRenderer.mainCamera() : null;
        if (cam != null && cam.isInitialized()) {
            Vec3 c = cam.position();
            double dx = (pos.getX() + 0.5) - c.x;
            double dy = (pos.getY() + 0.5) - c.y;
            double dz = (pos.getZ() + 0.5) - c.z;
            double maxDist = profile.anchorParticleMaxDist;
            if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                W00tStats.anchorOptSaved.increment();
                return false;
            }
        }
        if (!STATE.tryAcquireAnimateTick(level.getGameTime(), profile.anchorAmbientPerTickCap)) {
            W00tStats.anchorOptSaved.increment();
            return false;
        }
        return true;
    }

    public static void clear() {
        STATE.clear();
    }
}
