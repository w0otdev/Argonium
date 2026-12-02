package dev.w00t.argonium;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.config.tuner.ModCategory;
import dev.w00t.argonium.config.tuner.ModTweakCatalog;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class W00tMod implements ModInitializer {
    public static final String MOD_ID = "argonium";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        W00tConfig cfg = W00tConfig.get();
        LOGGER.info("[Argonium] Initialized (preset={}, client={}, fps={}, audio={}, server={}, pred={}) | {}",
                cfg.profile().name(),
                cfg.clientRendering,
                cfg.dynamicFps,
                cfg.audioOptimization,
                cfg.serverOptimizations,
                cfg.clientPrediction,
                W00tCompat.formatCompatBadge());

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var root = Commands.literal("argonium")
                    .then(Commands.literal("status")
                            .executes(ctx -> {
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "[Argonium] Preset=" + W00tConfig.get().profile().name()
                                                + " | " + W00tCompat.formatCompatBadge()
                                                + "\n" + W00tStats.formatSummary()), false);
                                return 1;
                            }))
                    .then(Commands.literal("reload")
                            .executes(ctx -> {
                                W00tConfig reloaded = W00tConfig.reload();
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "[Argonium] Config reloaded (preset=" + reloaded.profile().name() + ")."), false);
                                return 1;
                            }))
                    .then(Commands.literal("resetstats")
                            .executes(ctx -> {
                                W00tStats.reset();
                                ctx.getSource().sendSuccess(() -> Component.literal("[Argonium] Stats reset."), false);
                                return 1;
                            }))
                    .then(Commands.literal("autotune")
                            .executes(ctx -> {
                                var report = CompanionConfigTuner.runAutoTuneNow(W00tConfig.get());
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "[Argonium] " + report.formatShort() + " (restart if modified)"), false);
                                return 1;
                            }))
                    .then(Commands.literal("mods")
                            .executes(ctx -> {
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        ModTweakCatalog.formatModListSummary(W00tCompat::isLoaded, null)), false);
                                return 1;
                            })
                            .then(Commands.argument("category", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        builder.suggest("all");
                                        for (ModCategory cat : ModCategory.values()) {
                                            builder.suggest(cat.key());
                                        }
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        String raw = StringArgumentType.getString(ctx, "category");
                                        ModCategory cat = "all".equalsIgnoreCase(raw) ? null : ModCategory.parse(raw);
                                        if (!"all".equalsIgnoreCase(raw) && cat == null) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                    "[Argonium] Unknown category: " + raw
                                                            + " (use all, engine, cpu, particles, visuals, audio, hud, world, qol)"));
                                            return 0;
                                        }
                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                ModTweakCatalog.formatModListSummary(W00tCompat::isLoaded, cat)), false);
                                        return 1;
                                    })))
                    .then(Commands.literal("profile")
                            .then(Commands.argument("preset", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        for (W00tProfile p : W00tProfile.values()) {
                                            builder.suggest(p.name().toLowerCase());
                                        }
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        String raw = StringArgumentType.getString(ctx, "preset");
                                        if (W00tConfig.get().setPreset(raw)) {
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "[Argonium] Preset = " + W00tConfig.get().profile().displayName()), false);
                                            return 1;
                                        }
                                        ctx.getSource().sendFailure(Component.literal(
                                                "[Argonium] Unknown preset: " + raw + " (use balanced, performance, ultra_safe)"));
                                        return 0;
                                    })))
                    .then(Commands.literal("toggle")
                            .then(Commands.argument("key", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        for (W00tConfig.CategoryOption opt : W00tConfig.CATEGORIES) {
                                            builder.suggest(opt.key());
                                        }
                                        return builder.buildFuture();
                                    })
                                    .then(Commands.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                String key = StringArgumentType.getString(ctx, "key");
                                                boolean val = BoolArgumentType.getBool(ctx, "value");
                                                if (W00tConfig.get().setCategory(key, val)) {
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "[Argonium] Set " + key + " = " + val), false);
                                                    return 1;
                                                }
                                                ctx.getSource().sendFailure(Component.literal(
                                                        "[Argonium] Unknown category: " + key + " (use client, mesh, fps, audio, server, prediction, autotune)"));
                                                return 0;
                                            }))));
            dispatcher.register(root);
        });
    }
}
