package dev.w00t.argonium.client.util;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.mixin.AbstractArrowAccessor;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Client-side projectile predictor that spawns local immediate projectiles on throw/shot
 * and reconciles them seamlessly against authoritative server entity spawn packets.
 */
public final class ClientProjectilePredictor {
    private static final ProjectilePredictionState STATE = new ProjectilePredictionState();
    private static final long SOUND_DEDUP_WINDOW_NS = 750_000_000L;

    private ClientProjectilePredictor() {}

    public static boolean isPredictedId(int id) {
        return ProjectilePredictionState.isPredictedId(id);
    }

    public static boolean shouldHideServerEntity(int id) {
        return STATE.shouldHideServerEntity(id);
    }

    public static void predictThrowable(ClientLevel level, LocalPlayer player, ItemStack stack, Item item) {
        if (level == null || player == null || stack == null || stack.isEmpty()) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return;
        }
        if (item instanceof EnderpearlItem && W00tCompat.hasPearlOptimizer()) {
            return;
        }

        Projectile proj = null;
        float pitchOffset = 0.0f;
        float velocity = 1.5f;
        double spawnX = player.getX();
        double spawnY = player.getEyeY() - 0.10000000149011612;
        double spawnZ = player.getZ();

        if (item instanceof EnderpearlItem) {
            proj = new ThrownEnderpearl(level, player, stack);
        } else if (item instanceof SnowballItem) {
            proj = new Snowball(level, player, stack);
        } else if (item instanceof EggItem) {
            proj = new ThrownEgg(level, player, stack);
        } else if (item instanceof SplashPotionItem) {
            proj = new ThrownSplashPotion(level, player, stack);
            pitchOffset = -20.0f;
            velocity = 0.5f;
        } else if (item instanceof LingeringPotionItem) {
            proj = new ThrownLingeringPotion(level, player, stack);
            pitchOffset = -20.0f;
            velocity = 0.5f;
        } else if (item instanceof ExperienceBottleItem) {
            proj = new ThrownExperienceBottle(level, player, stack);
            pitchOffset = -20.0f;
            velocity = 0.7f;
        } else if (item instanceof WindChargeItem) {
            Vec3 eyePos = player.getEyePosition();
            spawnX = player.position().x;
            spawnY = eyePos.y;
            spawnZ = player.position().z;
            proj = new WindCharge(player, level, spawnX, spawnY, spawnZ);
        }

        if (proj == null) {
            return;
        }
        proj.setPos(spawnX, spawnY, spawnZ);
        proj.setOwner(player);
        proj.shootFromRotation(player, player.getXRot(), player.getYRot(), pitchOffset, velocity, 0.0f);
        spawnLocalPredicted(level, proj, false);
    }

    public static void predictBowShot(ClientLevel level, LocalPlayer player, ItemStack bow, ItemStack ammo, float power) {
        if (level == null || player == null || ammo == null || ammo.isEmpty() || power < 0.1f) {
            return;
        }
        AbstractArrow arrow;
        if (ammo.getItem() instanceof ArrowItem arrowItem) {
            arrow = arrowItem.createArrow(level, ammo, player, bow);
        } else {
            arrow = new Arrow(level, player, ammo.copyWithCount(1), bow);
        }
        if (power == 1.0f) {
            arrow.setCritArrow(true);
        }
        arrow.setOwner(player);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, power * 3.0f, 0.0f);
        spawnLocalPredicted(level, arrow, true);
    }

    public static void predictCrossbowShot(
            ClientLevel level,
            LocalPlayer player,
            ItemStack crossbow,
            ChargedProjectiles charged
    ) {
        if (level == null || player == null || charged == null || charged.isEmpty()) {
            return;
        }
        float power = charged.contains(Items.FIREWORK_ROCKET) ? 1.6f : 3.15f;
        List<ItemStack> items = charged.itemCopies().toList();
        int count = items.size();
        if (count == 0) {
            return;
        }
        float spread = 10.0f;
        float angleStep = count == 1 ? 0.0f : (2.0f * spread) / (count - 1);
        float initialOffset = ((count - 1) % 2) * angleStep / 2.0f;
        float dirSign = 1.0f;

        Vec3 up = player.getUpVector(1.0f);
        Vec3 view = player.getViewVector(1.0f);
        for (int i = 0; i < count; i++) {
            ItemStack item = items.get(i);
            if (item.isEmpty()) {
                continue;
            }
            float angleDeg = initialOffset + dirSign * ((i + 1) / 2) * angleStep;
            dirSign = -dirSign;

            Projectile proj;
            if (item.is(Items.FIREWORK_ROCKET)) {
                proj = new FireworkRocketEntity(
                        level,
                        item,
                        player,
                        player.getX(),
                        player.getEyeY() - 0.15000000596046448,
                        player.getZ(),
                        true
                );
            } else {
                AbstractArrow arrow = item.getItem() instanceof ArrowItem ai
                        ? ai.createArrow(level, item, player, crossbow)
                        : new Arrow(level, player, item.copyWithCount(1), crossbow);
                arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
                proj = arrow;
            }

            Quaternionf q = new Quaternionf().setAngleAxis(
                    angleDeg * 0.017453292f,
                    up.x,
                    up.y,
                    up.z
            );
            Vector3f vec = view.toVector3f().rotate(q);
            proj.setOwner(player);
            proj.shoot(vec.x(), vec.y(), vec.z(), power, 0.0f);
            spawnLocalPredicted(level, proj, true);
        }

        level.playLocalSound(
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.CROSSBOW_SHOOT,
                SoundSource.PLAYERS,
                1.0f,
                1.0f,
                false
        );
        ClientSoundDedup.record(
                SoundEvents.CROSSBOW_SHOOT.location().toString(),
                player.getX(),
                player.getY(),
                player.getZ(),
                System.nanoTime(),
                SOUND_DEDUP_WINDOW_NS
        );
    }

    public static void predictTridentThrow(ClientLevel level, LocalPlayer player, ItemStack trident) {
        if (level == null || player == null || trident == null || trident.isEmpty()) {
            return;
        }
        ThrownTrident entity = new ThrownTrident(level, player, trident.copyWithCount(1));
        entity.setOwner(player);
        entity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 2.5f, 0.0f);
        spawnLocalPredicted(level, entity, true);
    }

    public static void predictFireworkLaunch(
            ClientLevel level,
            LocalPlayer player,
            ItemStack firework,
            Vec3 clickLocation,
            Direction clickedFace
    ) {
        if (level == null || player == null || firework == null || firework.isEmpty() || clickLocation == null || clickedFace == null) {
            return;
        }
        double x = clickLocation.x + clickedFace.getStepX() * 0.15;
        double y = clickLocation.y + clickedFace.getStepY() * 0.15;
        double z = clickLocation.z + clickedFace.getStepZ() * 0.15;
        FireworkRocketEntity entity = new FireworkRocketEntity(level, player, x, y, z, firework.copyWithCount(1));
        entity.setOwner(player);
        spawnLocalPredicted(level, entity, true);
    }

    private static void spawnLocalPredicted(ClientLevel level, Projectile proj, boolean persistent) {
        int id = allocateUniqueId(level);
        proj.setId(id);
        level.addEntity(proj);
        if (W00tCompat.hasEntityCulling()) {
            EntityCullingBridge.forceVisible(proj);
        }
        Vec3 dm = proj.getDeltaMovement();
        STATE.register(
                id,
                proj.getType().toString(),
                proj.getX(),
                proj.getY(),
                proj.getZ(),
                dm.x,
                dm.y,
                dm.z,
                persistent,
                System.nanoTime(),
                level.getGameTime()
        );
        W00tStats.projectilePredictions.increment();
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

    public static void onServerEntityAdding(ClientLevel level, Entity entity) {
        if (level == null || !(entity instanceof Projectile proj) || isPredictedId(entity.getId())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc != null ? mc.player : null;
        if (player == null) {
            return;
        }
        boolean ownedByPlayer = proj.getOwner() == player;
        boolean localFirework = proj instanceof FireworkRocketEntity
                && STATE.activeCount() > 0
                && proj.distanceToSqr(player) <= 64.0;
        if (!ownedByPlayer && !localFirework) {
            return;
        }

        String typeKey = proj.getType().toString();
        double curPredDistSq = Double.MAX_VALUE;
        IntList active = STATE.activePredictedIds();
        for (int i = 0, n = active.size(); i < n; i++) {
            Entity pred = level.getEntity(active.getInt(i));
            if (pred != null && typeKey.equals(pred.getType().toString())) {
                double d2 = pred.distanceToSqr(proj);
                if (d2 < curPredDistSq) {
                    curPredDistSq = d2;
                }
            }
        }

        Vec3 dm = proj.getDeltaMovement();
        ProjectilePredictionState.MatchResult result = STATE.matchServerSpawn(
                proj.getId(),
                typeKey,
                proj.getX(),
                proj.getY(),
                proj.getZ(),
                curPredDistSq,
                dm.x,
                dm.y,
                dm.z,
                System.nanoTime(),
                level.getGameTime()
        );
        if (result.outcome() == ProjectilePredictionState.MatchOutcome.SWAP_TO_SERVER_NOW
                && result.predictedId() != 0) {
            level.removeEntity(result.predictedId(), Entity.RemovalReason.DISCARDED);
        }
    }

    public static void onPredictedProjectileHit(Projectile proj) {
        if (proj == null || !(proj.level() instanceof ClientLevel level)) {
            return;
        }
        int id = proj.getId();
        if (!isPredictedId(id)) {
            return;
        }
        if (STATE.onPredictedHit(id, level.getGameTime())) {
            level.removeEntity(id, Entity.RemovalReason.DISCARDED);
        }
    }

    public static void onServerEntitiesRemoved(ClientLevel level, IntList serverIds) {
        if (level == null || serverIds == null) {
            return;
        }
        for (int i = 0, n = serverIds.size(); i < n; i++) {
            int serverId = serverIds.getInt(i);
            int predId = STATE.onServerEntityRemoved(serverId);
            if (predId != 0) {
                level.removeEntity(predId, Entity.RemovalReason.DISCARDED);
            }
        }
    }

    public static void onServerFireworkExplode(ClientLevel level, int serverId) {
        if (level == null) {
            return;
        }
        int predId = STATE.releasePersistentForServer(serverId);
        if (predId != 0) {
            level.removeEntity(predId, Entity.RemovalReason.DISCARDED);
        }
    }

    public static void tick(ClientLevel level) {
        if (level == null) {
            return;
        }
        IntList boundServers = STATE.boundServerIds();
        for (int i = 0, n = boundServers.size(); i < n; i++) {
            int serverId = boundServers.getInt(i);
            Entity serverEnt = level.getEntity(serverId);
            if (serverEnt instanceof AbstractArrow arrow
                    && (((AbstractArrowAccessor) arrow).w00t$isInGround() || arrow.isNoPhysics())) {
                int predId = STATE.releasePersistentForServer(serverId);
                if (predId != 0) {
                    level.removeEntity(predId, Entity.RemovalReason.DISCARDED);
                }
            }
        }

        IntArrayList expired = new IntArrayList();
        STATE.collectExpired(level.getGameTime(), expired);
        for (int i = 0, n = expired.size(); i < n; i++) {
            level.removeEntity(expired.getInt(i), Entity.RemovalReason.DISCARDED);
        }

        if (W00tCompat.hasEntityCulling()) {
            IntList active = STATE.activePredictedIds();
            for (int i = 0, n = active.size(); i < n; i++) {
                Entity e = level.getEntity(active.getInt(i));
                if (e != null) {
                    EntityCullingBridge.forceVisible(e);
                }
            }
        }
    }

    public static void clear() {
        STATE.clear();
    }
}
