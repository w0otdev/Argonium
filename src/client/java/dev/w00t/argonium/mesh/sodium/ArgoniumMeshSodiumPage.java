/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.sodium;

import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;

import net.minecraft.resources.Identifier;

/**
 * Argonium's entry inside Sodium's video settings: the Argonium icon and
 * colour theme in Sodium's left sidebar, and the native option pages built
 * by {@link ArgoniumSodiumSettings}.
 */
public final class ArgoniumMeshSodiumPage {

    static final String NAMESPACE = "argonium";

    /** Full-color Argonium logo tile; rendered non-tinted in Sodium's sidebar. */
    static final Identifier ICON = Identifier.fromNamespaceAndPath(NAMESPACE, "textures/gui/config-icon.png");

    /** Coral-orange accent from the Argonium logo, as ARGB. */
    static final int THEME_BASE = 0xFFEA6E52;

    private ArgoniumMeshSodiumPage() {
    }

    static void addTo(ConfigBuilder builder, ModOptionsBuilder mod) {
        mod.setNonTintedIcon(ICON);
        mod.setColorTheme(builder.createColorTheme().setBaseThemeRGB(THEME_BASE));
        ArgoniumSodiumSettings.addPages(builder, mod);
    }
}
