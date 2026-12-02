package dev.w00t.argonium.mesh.sodium;

import dev.w00t.argonium.client.config.W00tConfigScreen;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.mesh.gui.ArgoniumMeshOptionsScreen;

import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.BooleanOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.Config;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Argonium's settings as native Sodium option pages: the same tabs, toggles,
 * tooltips and Apply button as the rest of Sodium's video settings.
 *
 * <p>Only ever class-loaded when Sodium is installed (callers go through
 * {@code ArgoniumSettings}, which checks first).
 */
public final class ArgoniumSodiumSettings {

    private static final StorageEventHandler SAVE = () -> W00tConfig.get().save();

    private ArgoniumSodiumSettings() {
    }

    // ------------------------------------------------------------------
    // Pages
    // ------------------------------------------------------------------

    static void addPages(ConfigBuilder builder, ModOptionsBuilder mod) {
        mod.addPage(builder.createOptionPage()
                .setName(tr("argonium.settings.page.general"))
                .addOptionGroup(presetGroup(builder))
                .addOptionGroup(builder.createOptionGroup()
                        .setName(tr("argonium.settings.group.rendering"))
                        .addOption(toggle(builder, "mesh_shader_terrain", OptionImpact.HIGH,
                                () -> W00tConfig.get().meshShaderTerrain,
                                v -> W00tConfig.get().meshShaderTerrain = v)
                                .setFlags(OptionFlag.REQUIRES_GAME_RESTART))
                        .addOption(toggle(builder, "client_rendering", OptionImpact.HIGH,
                                () -> W00tConfig.get().clientRendering,
                                v -> W00tConfig.get().clientRendering = v))
                        .addOption(toggle(builder, "dynamic_fps", OptionImpact.MEDIUM,
                                () -> W00tConfig.get().dynamicFps,
                                v -> W00tConfig.get().dynamicFps = v)))
                .addOptionGroup(builder.createOptionGroup()
                        .setName(tr("argonium.settings.group.game"))
                        .addOption(toggle(builder, "server_optimizations", OptionImpact.MEDIUM,
                                () -> W00tConfig.get().serverOptimizations,
                                v -> W00tConfig.get().serverOptimizations = v))
                        .addOption(toggle(builder, "client_prediction", OptionImpact.LOW,
                                () -> W00tConfig.get().clientPrediction,
                                v -> W00tConfig.get().clientPrediction = v))
                        .addOption(toggle(builder, "audio_optimization", OptionImpact.LOW,
                                () -> W00tConfig.get().audioOptimization,
                                v -> W00tConfig.get().audioOptimization = v)))
                .addOptionGroup(builder.createOptionGroup()
                        .setName(tr("argonium.settings.group.compat"))
                        .addOption(toggle(builder, "auto_tune", OptionImpact.LOW,
                                () -> W00tConfig.get().autoTuneModConfigs,
                                v -> W00tConfig.get().setCategory("autotune", v)))));

        mod.addPage(builder.createOptionPage()
                .setName(tr("argonium.settings.page.tools"))
                .addOptionGroup(builder.createOptionGroup()
                        .setName(tr("argonium.settings.group.tools"))
                        .addOption(builder.createExternalButtonOption(id("open_status"))
                                .setName(tr("argonium.settings.open_status"))
                                .setTooltip(tr("argonium.settings.open_status.tooltip"))
                                .setScreenConsumer(sodium -> Minecraft.getInstance().gui.setScreen(
                                        new W00tConfigScreen(new ArgoniumMeshSodiumReturnScreen(sodium), false))))
                        .addOption(builder.createExternalButtonOption(id("open_terrain_expert"))
                                .setName(tr("argonium.settings.open_terrain_expert"))
                                .setTooltip(tr("argonium.settings.open_terrain_expert.tooltip"))
                                .setScreenConsumer(sodium -> Minecraft.getInstance().gui.setScreen(
                                        new ArgoniumMeshOptionsScreen(new ArgoniumMeshSodiumReturnScreen(sodium)))))));
    }

    private static OptionGroupBuilder presetGroup(ConfigBuilder builder) {
        return builder.createOptionGroup()
                .setName(tr("argonium.settings.group.preset"))
                .addOption(builder.createEnumOption(id("preset"), W00tProfile.class)
                        .setName(tr("argonium.settings.preset"))
                        .setTooltip(p -> Component.translatable("argonium.settings.preset.tooltip",
                                Component.literal(p.description)))
                        .setElementNameProvider(ArgoniumSodiumSettings::presetName)
                        .setImpact(OptionImpact.VARIES)
                        .setDefaultValue(W00tProfile.BALANCED)
                        .setStorageHandler(SAVE)
                        // setPreset saves and re-runs the companion auto-tune.
                        .setBinding(p -> W00tConfig.get().setPreset(p.name()),
                                () -> W00tConfig.get().profile()));
    }

    private static BooleanOptionBuilder toggle(ConfigBuilder builder, String key, OptionImpact impact,
            Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return builder.createBooleanOption(id(key))
                .setName(tr("argonium.settings." + key))
                .setTooltip(tr("argonium.settings." + key + ".tooltip"))
                .setImpact(impact)
                .setDefaultValue(true)
                .setStorageHandler(SAVE)
                .setBinding(setter, getter);
    }

    private static Component presetName(W00tProfile profile) {
        return switch (profile) {
            case BALANCED -> tr("argonium.settings.preset.balanced");
            case PERFORMANCE -> tr("argonium.settings.preset.performance");
            case ULTRA_SAFE -> tr("argonium.settings.preset.vanilla");
        };
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ArgoniumMeshSodiumPage.NAMESPACE, path);
    }

    private static Component tr(String key) {
        return Component.translatable(key);
    }

    // ------------------------------------------------------------------
    // Opening Sodium's screen on Argonium's page
    // ------------------------------------------------------------------

    /** A screen that, once shown, swaps itself for Sodium's video settings focused on Argonium. */
    public static Screen screen(Screen parent) {
        return new Opener(parent);
    }

    private static final class Opener extends Screen {
        private final Screen parent;

        Opener(Screen parent) {
            super(Component.literal("Argonium"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            Screen sodium;
            try {
                sodium = VideoSettingsScreen.createScreen(this.parent);
            } catch (Throwable t) {
                dev.w00t.argonium.mesh.ArgoniumMeshLog.LOGGER.warn(
                        "Could not open Sodium's video settings; showing Argonium's status screen", t);
                this.minecraft.gui.setScreen(new W00tConfigScreen(this.parent));
                return;
            }
            this.minecraft.gui.setScreen(sodium);
            Config config = ConfigManager.CONFIG;
            if (config != null && sodium instanceof VideoSettingsScreen video) {
                for (ModOptions mod : config.getModOptions()) {
                    if (ArgoniumMeshSodiumPage.NAMESPACE.equals(mod.configId()) && !mod.pages().isEmpty()) {
                        video.jumpToPage(mod.pages().get(0));
                        break;
                    }
                }
            }
        }
    }
}
