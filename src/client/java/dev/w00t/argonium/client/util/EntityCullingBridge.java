package dev.w00t.argonium.client.util;

import dev.tr7zw.entityculling.access.Cullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class EntityCullingBridge {
    private EntityCullingBridge() {}

    public static boolean isAlreadyCulled(Entity entity) {
        return entity instanceof Cullable c && !c.isForcedVisible() && (c.isCulled() || c.isOutOfCamera());
    }

    public static boolean isAlreadyCulled(BlockEntity blockEntity) {
        return blockEntity instanceof Cullable c && !c.isForcedVisible() && (c.isCulled() || c.isOutOfCamera());
    }

    public static void forceVisible(Entity entity) {
        if (entity instanceof Cullable c) {
            c.setCulled(false);
            c.setOutOfCamera(false);
            c.setTimeout();
        }
    }
}
