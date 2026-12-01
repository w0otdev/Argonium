/*
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package dev.w00t.argonium.mesh.sodium;

import dev.w00t.argonium.client.config.W00tConfigScreen;

import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Argonium's Plug &amp; Play entry inside Sodium's video settings.
 * Shows the monochrome Argonium icon in Sodium's left sidebar and opens
 * {@link W00tConfigScreen} with a single click—no manual sliders or knobs.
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
        mod.addPage(builder.createExternalPage()
                .setName(Component.translatable("argonium_mesh.options.sodium_page"))
                .setScreenConsumer(sodiumScreen ->
                        Minecraft.getInstance().gui.setScreen(new W00tConfigScreen(sodiumScreen))));
    }
}
