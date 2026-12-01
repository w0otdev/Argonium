package dev.w00t.argonium;

import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.util.concurrent.atomic.AtomicBoolean;

public final class W00tPreLaunch implements PreLaunchEntrypoint {
    private static final AtomicBoolean RAN = new AtomicBoolean(false);

    @Override
    public void onPreLaunch() {
        if (!RAN.compareAndSet(false, true)) {
            return;
        }
        try {
            W00tConfig cfg = W00tConfig.get();
            if (cfg.isAutoTuneModConfigsEnabled()) {
                CompanionConfigTuner.runAutoTune(cfg);
            }
        } catch (Throwable t) {
            W00tMod.LOGGER.warn("[Argonium] Companion auto-tuner skipped due to preLaunch error", t);
        }
    }
}
