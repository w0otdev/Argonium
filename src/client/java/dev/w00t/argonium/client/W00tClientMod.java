package dev.w00t.argonium.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tMod;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.config.W00tConfigScreen;
import dev.w00t.argonium.client.mesh.W00tMeshBridge;
import dev.w00t.argonium.client.util.ClientAnchorPredictor;
import dev.w00t.argonium.client.util.ClientCushionPredictor;
import dev.w00t.argonium.client.util.ClientProjectilePredictor;
import dev.w00t.argonium.client.util.ClientSoundDedup;
import dev.w00t.argonium.client.util.DimensionTransitionEffect;
import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.client.util.RenderLightCache;
import dev.w00t.argonium.client.util.TeleportBurstGuard;
import dev.w00t.argonium.client.util.TeleportCameraTransition;
import dev.w00t.argonium.client.util.WorldJoinWarmup;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.config.tuner.ModCategory;
import dev.w00t.argonium.config.tuner.ModTweakCatalog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class W00tClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        W00tConfig cfg = W00tConfig.get();
        W00tMeshBridge.init();
        W00tMod.LOGGER.info("[Argonium] Client initialized (preset={}, client={}, mesh={}, fps={}, audio={}) | {}",
                cfg.profile().name(),
                cfg.clientRendering,
                cfg.meshShaderTerrain,
                cfg.dynamicFps,
                cfg.audioOptimization,
                W00tCompat.formatCompatBadge());

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            WorldJoinWarmup.onWorldJoin();
            TeleportBurstGuard.onWorldChange();
            TeleportCameraTransition.onWorldChange();
            ClientProjectilePredictor.clear();
            ClientCushionPredictor.clear();
            ClientAnchorPredictor.clear();
            ClientSoundDedup.clear();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            WorldJoinWarmup.onWorldDisconnect();
            TeleportBurstGuard.onWorldChange();
            TeleportCameraTransition.onWorldChange();
            ClientProjectilePredictor.clear();
            ClientCushionPredictor.clear();
            ClientAnchorPredictor.clear();
            ClientSoundDedup.clear();
            DimensionTransitionEffect.onWorldDisconnect();
            RenderLightCache.clearAll();
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            var root = ClientCommands.literal("argonium-client")
                    .then(ClientCommands.literal("status")
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Component.literal(
                                        "[Argonium] Preset=" + W00tConfig.get().profile().name()
                                                + " | " + W00tCompat.formatCompatBadge()
                                                + " | " + W00tMeshBridge.formatStatus()
                                                + "\n" + W00tStats.formatSummary()));
                                return 1;
                            }))
                    .then(ClientCommands.literal("mesh")
                            .executes(ctx -> {
                                W00tMeshBridge.openOptionsScreen();
                                return 1;
                            }))
                    .then(ClientCommands.literal("reload")
                            .executes(ctx -> {
                                W00tConfig reloaded = W00tConfig.reload();
                                HudCacheState.invalidate();
                                ctx.getSource().sendFeedback(Component.literal(
                                        "[Argonium] Client config reloaded (preset=" + reloaded.profile().name() + ")."));
                                return 1;
                            }))
                    .then(ClientCommands.literal("resetstats")
                            .executes(ctx -> {
                                W00tStats.reset();
                                ctx.getSource().sendFeedback(Component.literal("[Argonium] Stats reset."));
                                return 1;
                            }))
                    .then(ClientCommands.literal("autotune")
                            .executes(ctx -> {
                                var report = CompanionConfigTuner.runAutoTuneNow(W00tConfig.get());
                                ctx.getSource().sendFeedback(Component.literal(
                                        "[Argonium] " + report.formatShort() + " (restart if modified)"));
                                return 1;
                            }))
                    .then(ClientCommands.literal("mods")
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Component.literal(
                                        ModTweakCatalog.formatModListSummary(W00tCompat::isLoaded, null)));
                                return 1;
                            })
                            .then(ClientCommands.argument("category", StringArgumentType.word())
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
                                            ctx.getSource().sendError(Component.literal(
                                                    "[Argonium] Unknown category: " + raw
                                                            + " (use all, engine, cpu, particles, visuals, audio, hud, world, qol)"));
                                            return 0;
                                        }
                                        ctx.getSource().sendFeedback(Component.literal(
                                                ModTweakCatalog.formatModListSummary(W00tCompat::isLoaded, cat)));
                                        return 1;
                                    })))
                    .then(ClientCommands.literal("config")
                            .executes(ctx -> {
                                Minecraft mc = Minecraft.getInstance();
                                mc.execute(() -> mc.gui.setScreen(new W00tConfigScreen(mc.gui.screen())));
                                return 1;
                            }))
                    .then(ClientCommands.literal("teleportcam")
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Component.literal(
                                        "[Argonium] Smooth Teleport Camera = "
                                                + (TeleportCameraTransition.isEnabled() ? "ON" : "OFF")
                                                + " (use /argonium-client teleportcam on|off)"));
                                return 1;
                            })
                            .then(ClientCommands.literal("on")
                                    .executes(ctx -> {
                                        TeleportCameraTransition.setEnabled(true);
                                        ctx.getSource().sendFeedback(Component.literal(
                                                "[Argonium] Smooth Teleport Camera = ON"));
                                        return 1;
                                    }))
                            .then(ClientCommands.literal("off")
                                    .executes(ctx -> {
                                        TeleportCameraTransition.setEnabled(false);
                                        ctx.getSource().sendFeedback(Component.literal(
                                                "[Argonium] Smooth Teleport Camera = OFF"));
                                        return 1;
                                    })))
                    .then(ClientCommands.literal("dimfx")
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Component.literal(
                                        "[Argonium] Dimension Transition FX = "
                                                + (DimensionTransitionEffect.isEnabled() ? "ON" : "OFF")
                                                + " (use /argonium-client dimfx on|off|test [overworld|nether|end|custom])"));
                                return 1;
                            })
                            .then(ClientCommands.literal("on")
                                    .executes(ctx -> {
                                        DimensionTransitionEffect.setEnabled(true);
                                        ctx.getSource().sendFeedback(Component.literal(
                                                "[Argonium] Dimension Transition FX = ON"));
                                        return 1;
                                    }))
                            .then(ClientCommands.literal("off")
                                    .executes(ctx -> {
                                        DimensionTransitionEffect.setEnabled(false);
                                        ctx.getSource().sendFeedback(Component.literal(
                                                "[Argonium] Dimension Transition FX = OFF"));
                                        return 1;
                                    }))
                            .then(ClientCommands.literal("test")
                                    .executes(ctx -> {
                                        Minecraft mc = Minecraft.getInstance();
                                        String dimId = mc != null && mc.level != null
                                                ? mc.level.dimension().identifier().toString()
                                                : "minecraft:overworld";
                                        DimensionTransitionEffect.Theme theme = DimensionTransitionEffect.Theme.fromDimensionId(dimId);
                                        DimensionTransitionEffect.triggerPreview(theme);
                                        ctx.getSource().sendFeedback(Component.literal(
                                                "[Argonium] Previewing dimension transition FX (" + theme.name() + ")"));
                                        return 1;
                                    })
                                    .then(ClientCommands.argument("theme", StringArgumentType.word())
                                            .suggests((ctx, builder) -> {
                                                builder.suggest("overworld");
                                                builder.suggest("nether");
                                                builder.suggest("end");
                                                builder.suggest("custom");
                                                return builder.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                String raw = StringArgumentType.getString(ctx, "theme");
                                                DimensionTransitionEffect.Theme theme = DimensionTransitionEffect.Theme.parse(raw);
                                                if (theme == null) {
                                                    ctx.getSource().sendError(Component.literal(
                                                            "[Argonium] Unknown theme: " + raw + " (use overworld, nether, end, custom)"));
                                                    return 0;
                                                }
                                                DimensionTransitionEffect.triggerPreview(theme);
                                                ctx.getSource().sendFeedback(Component.literal(
                                                        "[Argonium] Previewing dimension transition FX (" + theme.name() + ")"));
                                                return 1;
                                            }))))
                    .then(ClientCommands.literal("profile")
                            .then(ClientCommands.argument("preset", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        for (W00tProfile p : W00tProfile.values()) {
                                            builder.suggest(p.name().toLowerCase());
                                        }
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        String raw = StringArgumentType.getString(ctx, "preset");
                                        if (W00tConfig.get().setPreset(raw)) {
                                            HudCacheState.invalidate();
                                            ctx.getSource().sendFeedback(Component.literal(
                                                    "[Argonium] Preset = " + W00tConfig.get().profile().displayName()));
                                            return 1;
                                        }
                                        ctx.getSource().sendError(Component.literal(
                                                "[Argonium] Unknown preset: " + raw + " (use balanced, performance, ultra_safe)"));
                                        return 0;
                                    })));
            dispatcher.register(root);
        });
    }
}
