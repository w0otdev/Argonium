package dev.w00t.argonium.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import xaero.lib.client.config.ClientConfigManager;
import xaero.lib.common.config.option.ConfigOption;
import xaero.lib.common.config.profile.ConfigProfile;

import java.util.IdentityHashMap;

@Mixin(value = ClientConfigManager.class, remap = false)
public abstract class XaeroConfigCacheMixin {
    @Unique
    private static final Object W00T_NULL = new Object();

    @Unique
    private static final long CACHE_TTL_NS = 250_000_000L;

    @Unique
    private static final int RECHECK_STRIDE = 64;

    @Unique
    private final IdentityHashMap<ConfigOption<?>, Object> w00t$effectiveCache = new IdentityHashMap<>(64);

    @Unique
    private ConfigProfile w00t$cachedProfile;

    @Unique
    private long w00t$cacheStampNs;

    @Unique
    private ConfigOption<?> w00t$lastOption;

    @Unique
    private Object w00t$lastValue;

    @Unique
    private int w00t$recheckCountdown;

    @WrapMethod(
            method = "getEffective(Lxaero/lib/common/config/profile/ConfigProfile;Lxaero/lib/common/config/option/ConfigOption;)Ljava/lang/Object;"
    )
    @SuppressWarnings("unchecked")
    private <T> T w00t$cacheEffectiveConfig(ConfigProfile profile, ConfigOption<T> option, Operation<T> original) {
        if (option == null || !W00tConfig.get().clientRendering || !RenderSystem.isOnRenderThread()) {
            return original.call(profile, option);
        }
        if (profile == this.w00t$cachedProfile && this.w00t$recheckCountdown > 0) {
            this.w00t$recheckCountdown--;
            if (option == this.w00t$lastOption) {
                W00tStats.xaeroConfigCacheHits.increment();
                return this.w00t$lastValue == W00T_NULL ? null : (T) this.w00t$lastValue;
            }
            Object fast = this.w00t$effectiveCache.get(option);
            if (fast != null) {
                this.w00t$lastOption = option;
                this.w00t$lastValue = fast;
                W00tStats.xaeroConfigCacheHits.increment();
                return fast == W00T_NULL ? null : (T) fast;
            }
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null && mc.gui.screen() != null) {
            if (!this.w00t$effectiveCache.isEmpty()) {
                this.w00t$effectiveCache.clear();
            }
            this.w00t$lastOption = null;
            this.w00t$lastValue = null;
            this.w00t$recheckCountdown = 0;
            return original.call(profile, option);
        }
        long now = System.nanoTime();
        if (profile != this.w00t$cachedProfile || (now - this.w00t$cacheStampNs) >= CACHE_TTL_NS) {
            this.w00t$effectiveCache.clear();
            this.w00t$lastOption = null;
            this.w00t$lastValue = null;
            this.w00t$cachedProfile = profile;
            this.w00t$cacheStampNs = now;
        }
        this.w00t$recheckCountdown = RECHECK_STRIDE;
        Object cached = this.w00t$effectiveCache.get(option);
        if (cached != null) {
            this.w00t$lastOption = option;
            this.w00t$lastValue = cached;
            W00tStats.xaeroConfigCacheHits.increment();
            return cached == W00T_NULL ? null : (T) cached;
        }
        T computed = original.call(profile, option);
        Object boxed = computed == null ? W00T_NULL : computed;
        this.w00t$effectiveCache.put(option, boxed);
        this.w00t$lastOption = option;
        this.w00t$lastValue = boxed;
        return computed;
    }
}
