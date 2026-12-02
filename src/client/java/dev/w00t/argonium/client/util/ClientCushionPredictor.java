package dev.w00t.argonium.client.util;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Client-side prediction for {@code Cushion} placement, breaking, and sitting on multiplayer
 * servers so cushions react instantaneously without waiting for server entity round-trips.
 */
public final class ClientCushionPredictor {
    private static final CushionPredictionState STATE = new CushionPredictionState();
    private static final long SOUND_DEDUP_WINDOW_NS = 750_000_000L;

    private ClientCushionPredictor() {}

    public static boolean isPredictedId(int id) {
        return CushionPredictionState.isPredictedId(id);
    }

    public static boolean isPredictedBroken(int id) {
        return STATE.isPredictedBroken(id);
    }

    public static void predictPlace(
            ClientLevel level,
            LocalPlayer player,
            ItemStack stack,
            Vec3 spawnPos,
            float yaw
    ) {
        if (level == null || player == null || stack == null || spawnPos == null) {
            return;
        }
        AABB spawnAabb = EntityTypes.CUSHION.getSpawnAABB(spawnPos);
        List<Cushion> existing = level.getEntitiesOfClass(Cushion.class, spawnAabb);
        for (int i = 0, n = existing.size(); i < n; i++) {
            if (!STATE.isPredictedBroken(existing.get(i).getId())) {
                return;
            }
        }

        Cushion predicted = new Cushion(EntityTypes.CUSHION, level);
        DyeColor color = stack.getOrDefault(DataComponents.CUSHION_COLOR, DyeColor.WHITE);
        predicted.setColor(color);
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName != null) {
            predicted.setCustomName(customName);
        }
        predicted.snapTo(spawnPos, yaw, 0.0f);

        int id = allocateUniqueId(level);
        predicted.setId(id);
        level.addEntity(predicted);
        if (W00tCompat.hasEntityCulling()) {
            EntityCullingBridge.forceVisible(predicted);
        }

        long nowNs = System.nanoTime();
        level.playLocalSound(
                spawnPos.x,
                spawnPos.y,
                spawnPos.z,
                SoundEvents.CUSHION_PLACE,
                SoundSource.BLOCKS,
                0.75f,
                0.8f,
                false
        );
        ClientSoundDedup.record(
                SoundEvents.CUSHION_PLACE.location().toString(),
                spawnPos.x,
                spawnPos.y,
                spawnPos.z,
                nowNs,
                SOUND_DEDUP_WINDOW_NS
        );

        STATE.registerPlaced(id, spawnPos.x, spawnPos.y, spawnPos.z, nowNs, level.getGameTime());
        W00tStats.cushionPredictions.increment();
    }

    public static void predictBreak(ClientLevel level, LocalPlayer player, Cushion target) {
        if (level == null || player == null || target == null || target.isRemoved()) {
            return;
        }
        if (!player.mayBuild() || target.isInvulnerable()) {
            return;
        }

        long nowNs = System.nanoTime();
        level.playLocalSound(
                target.getX(),
                target.getY(),
                target.getZ(),
                SoundEvents.CUSHION_BREAK,
                SoundSource.BLOCKS,
                1.0f,
                1.0f,
                false
        );
        ClientSoundDedup.record(
                SoundEvents.CUSHION_BREAK.location().toString(),
                target.getX(),
                target.getY(),
                target.getZ(),
                nowNs,
                SOUND_DEDUP_WINDOW_NS
        );

        BlockParticleOption particle = new BlockParticleOption(
                ParticleTypes.BLOCK,
                Blocks.WOOL.pick(target.getColor()).defaultBlockState()
        );
        RandomSource rnd = level.getRandom();
        double spreadX = target.getBbWidth() / 4.0;
        double spreadY = target.getBbHeight() / 4.0;
        double spreadZ = target.getBbWidth() / 4.0;
        double baseY = target.getY(0.6666666666666666);
        for (int i = 0; i < 10; i++) {
            double px = target.getX() + rnd.nextGaussian() * spreadX;
            double py = baseY + rnd.nextGaussian() * spreadY;
            double pz = target.getZ() + rnd.nextGaussian() * spreadZ;
            level.addParticle(
                    particle,
                    px,
                    py,
                    pz,
                    rnd.nextGaussian() * 0.05,
                    rnd.nextGaussian() * 0.05,
                    rnd.nextGaussian() * 0.05
            );
        }

        int targetId = target.getId();
        if (isPredictedId(targetId)) {
            STATE.unregisterPlaced(targetId);
            level.removeEntity(targetId, Entity.RemovalReason.DISCARDED);
        } else {
            STATE.markServerBroken(targetId, level.getGameTime());
        }
        W00tStats.cushionPredictions.increment();
    }

    public static void onInteractPredictedCushion(Cushion target, InteractionHand hand) {
        if (target == null || hand == null) {
            return;
        }
        STATE.queuePendingSit(target.getX(), target.getY(), target.getZ(), hand.ordinal(), System.nanoTime());
    }

    public static void onServerEntityAdding(ClientLevel level, Entity entity) {
        if (level == null || !(entity instanceof Cushion c) || isPredictedId(entity.getId())) {
            return;
        }
        long nowNs = System.nanoTime();
        int predId = STATE.matchServerSpawn(c.getX(), c.getY(), c.getZ(), nowNs);
        if (predId != 0) {
            level.removeEntity(predId, Entity.RemovalReason.DISCARDED);
        }
        int handOrd = STATE.consumePendingSit(c.getX(), c.getY(), c.getZ(), nowNs);
        if (handOrd >= 0) {
            InteractionHand[] hands = InteractionHand.values();
            InteractionHand hand = handOrd < hands.length ? hands[handOrd] : InteractionHand.MAIN_HAND;
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                mc.execute(() -> {
                    if (mc.gameMode != null && mc.player != null && !c.isRemoved()) {
                        mc.gameMode.interact(mc.player, c, new EntityHitResult(c), hand);
                    }
                });
            }
        }
    }

    public static void onServerEntitiesRemoved(IntList serverIds) {
        if (serverIds == null) {
            return;
        }
        for (int i = 0, n = serverIds.size(); i < n; i++) {
            STATE.onServerRemoved(serverIds.getInt(i));
        }
    }

    public static void tick(ClientLevel level) {
        if (level == null) {
            return;
        }
        IntArrayList expired = new IntArrayList();
        STATE.collectExpired(level.getGameTime(), System.nanoTime(), expired);
        for (int i = 0, n = expired.size(); i < n; i++) {
            level.removeEntity(expired.getInt(i), Entity.RemovalReason.DISCARDED);
        }
    }

    private static int allocateUniqueId(ClientLevel level) {
        for (int i = 0; i < 64; i++) {
            int candidate = STATE.allocateId();
            if (level.getEntity(candidate) == null) {
                return candidate;
            }
        }
        return STATE.allocateId();
    }

    public static void clear() {
        STATE.clear();
    }
}
