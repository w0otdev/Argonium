package dev.w00t.argonium.client.config;

import com.mojang.serialization.Codec;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Argonium's settings as a plain vanilla options list, for installs without
 * Sodium. Same options, names and tooltips as the Sodium page.
 */
public final class W00tSettingsScreen extends OptionsSubScreen {

    public W00tSettingsScreen(Screen parent) {
        super(parent, net.minecraft.client.Minecraft.getInstance().options,
                Component.literal("Argonium"));
    }

    @Override
    protected void addOptions() {
        if (this.list == null) {
            return;
        }
        W00tConfig cfg = W00tConfig.get();

        this.list.addHeader(Component.translatable("argonium.settings.group.preset"));
        this.list.addBig(presetOption(cfg));

        this.list.addHeader(Component.translatable("argonium.settings.group.rendering"));
        this.list.addSmall(
                toggle("mesh_shader_terrain", cfg.meshShaderTerrain, v -> cfg.setCategory("mesh", v)),
                toggle("client_rendering", cfg.clientRendering, v -> cfg.setCategory("client", v)),
                toggle("dynamic_fps", cfg.dynamicFps, v -> cfg.setCategory("fps", v)));

        this.list.addHeader(Component.translatable("argonium.settings.group.game"));
        this.list.addSmall(
                toggle("server_optimizations", cfg.serverOptimizations, v -> cfg.setCategory("server", v)),
                toggle("client_prediction", cfg.clientPrediction, v -> cfg.setCategory("prediction", v)),
                toggle("audio_optimization", cfg.audioOptimization, v -> cfg.setCategory("audio", v)));

        this.list.addHeader(Component.translatable("argonium.settings.group.compat"));
        this.list.addSmall(
                toggle("auto_tune", cfg.autoTuneModConfigs, v -> cfg.setCategory("autotune", v)));
    }

    private static OptionInstance<Boolean> toggle(String key, boolean value, Consumer<Boolean> onChange) {
        return OptionInstance.createBoolean(
                "argonium.settings." + key,
                OptionInstance.<Boolean>cachedConstantTooltip(
                        Component.translatable("argonium.settings." + key + ".tooltip")),
                value,
                onChange::accept);
    }

    private static OptionInstance<W00tProfile> presetOption(W00tConfig cfg) {
        List<W00tProfile> values = Arrays.asList(W00tProfile.values());
        return new OptionInstance<>(
                "argonium.settings.preset",
                p -> net.minecraft.client.gui.components.Tooltip.create(Component.translatable(
                        "argonium.settings.preset.tooltip", Component.literal(p.description))),
                (caption, p) -> Component.translatable(switch (p) {
                    case BALANCED -> "argonium.settings.preset.balanced";
                    case PERFORMANCE -> "argonium.settings.preset.performance";
                    case ULTRA_SAFE -> "argonium.settings.preset.vanilla";
                }),
                new OptionInstance.Enum<>(values, Codec.INT.xmap(i -> values.get(i), Enum::ordinal)),
                cfg.profile(),
                p -> cfg.setPreset(p.name()));
    }
}
