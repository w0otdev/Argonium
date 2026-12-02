package dev.w00t.argonium.client.config;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tMod;
import net.minecraft.client.gui.screens.Screen;

/**
 * The one place that decides which screen "Argonium settings" means.
 *
 * <p>With Sodium installed that is Sodium's own video settings, opened on
 * Argonium's page, so every setting lives in one familiar UI. Without Sodium
 * (or if Sodium's internals ever change shape) it falls back to the
 * standalone status screen.
 */
public final class ArgoniumSettings {
    private static boolean sodiumFailed;

    private ArgoniumSettings() {}

    public static boolean usesSodiumPage() {
        return !sodiumFailed && W00tCompat.hasSodium();
    }

    public static Screen create(Screen parent) {
        if (usesSodiumPage()) {
            try {
                // Separate class: Sodium types are only loaded on this branch.
                return dev.w00t.argonium.mesh.sodium.ArgoniumSodiumSettings.screen(parent);
            } catch (Throwable t) {
                sodiumFailed = true;
                W00tMod.LOGGER.warn("[Argonium] Could not open Argonium's Sodium settings page; "
                        + "using the standalone screen instead", t);
            }
        }
        return new W00tConfigScreen(parent);
    }
}
