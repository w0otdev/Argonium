package dev.w00t.argonium.util;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.Optional;

/**
 * Zero-allocation water adjacency check and client detonation policy for {@code RespawnAnchorBlock}.
 */
public final class AnchorWaterCheck {
    public static final ExplosionDamageCalculator DRY_CALCULATOR = new ExplosionDamageCalculator();

    private static final int[] HORIZONTAL_DX = {0, 0, -1, 1};
    private static final int[] HORIZONTAL_DZ = {-1, 1, 0, 0};

    private AnchorWaterCheck() {}

    /**
     * Mirrors vanilla {@code RespawnAnchorBlock.explode} water detection without allocating
     * streams or temporary {@link BlockPos} instances.
     */
    public static boolean hasFlowingWaterAdjacentOrAbove(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int px = pos.getX();
        int py = pos.getY();
        int pz = pos.getZ();

        for (int i = 0; i < 4; i++) {
            int nx = px + HORIZONTAL_DX[i];
            int nz = pz + HORIZONTAL_DZ[i];
            cursor.set(nx, py, nz);
            if (isWaterThatWouldFlow(level, cursor)) {
                return true;
            }
        }

        cursor.set(px, py + 1, pz);
        return level.getFluidState(cursor).is(FluidTags.WATER);
    }

    private static boolean isWaterThatWouldFlow(Level level, BlockPos.MutableBlockPos cursor) {
        FluidState fluid = level.getFluidState(cursor);
        if (!fluid.is(FluidTags.WATER)) {
            return false;
        }
        if (fluid.isSource()) {
            return true;
        }
        if ((float) fluid.getAmount() < 2.0f) {
            return false;
        }
        int origY = cursor.getY();
        cursor.setY(origY - 1);
        boolean belowIsWater = level.getFluidState(cursor).is(FluidTags.WATER);
        cursor.setY(origY);
        return !belowIsWater;
    }

    /**
     * Returns whether the client should predict a respawn anchor explosion.
     *
     * <p>{@code EnvironmentAttributes.RESPAWN_ANCHOR_WORKS} is not synced over the network in
     * MC 26.3, so we explicitly require Overworld or End dimension in addition to {@code !envAnchorWorks}.
     */
    public static boolean shouldPredictDetonation(
            boolean isOverworldOrEnd,
            boolean envAnchorWorks,
            int charge,
            boolean canInteract
    ) {
        return charge > 0 && canInteract && !envAnchorWorks && isOverworldOrEnd;
    }

    public static ExplosionDamageCalculator calculatorFor(BlockPos pos, boolean inWater) {
        return inWater ? new WaterAnchorCalculator(pos) : DRY_CALCULATOR;
    }

    private static final class WaterAnchorCalculator extends ExplosionDamageCalculator {
        private final BlockPos anchorPos;

        private WaterAnchorCalculator(BlockPos anchorPos) {
            this.anchorPos = anchorPos;
        }

        @Override
        public Optional<Float> getBlockExplosionResistance(
                Explosion explosion,
                BlockGetter reader,
                BlockPos checkPos,
                BlockState checkState,
                FluidState fluidState
        ) {
            if (checkPos.equals(this.anchorPos)) {
                return Optional.of(Blocks.WATER.getExplosionResistance());
            }
            return super.getBlockExplosionResistance(explosion, reader, checkPos, checkState, fluidState);
        }
    }
}
