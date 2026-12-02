package dev.w00t.argonium.config.tuner;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.w00t.argonium.config.tuner.ConfigFormatEditors.*;

final class CpuAndMemoryTweaks {
    private CpuAndMemoryTweaks() {}

    static List<ModTweakSpec> specs() {
        return List.of(
                spec("c2me", List.of("c2me"), "C2ME",
                        "Coordinates global executor parallelism, concurrent chunk loads & send rate with CPU budget",
                        (dir, ctx) -> {
                            var b = ctx.budget();
                            return editToml(dir.resolve("c2me.toml"), "c2me.toml", Map.of(
                                    "", Map.of("globalExecutorParallelism", String.valueOf(b.c2meParallelism())),
                                    "clientSideConfig.modifyMaxVDConfig", Map.of("enableExtRenderDistanceProtocol", "false"),
                                    "fixes.clientSideConfig.modifyMaxVDConfig", Map.of("enableExtRenderDistanceProtocol", "false"),
                                    "noTickViewDistance", Map.of(
                                            "maxConcurrentChunkLoads", String.valueOf(b.c2meMaxConcurrentLoads()),
                                            "enableExtRenderDistanceProtocol", "false",
                                            "chunkSendingSpeedMultiplierPercentage", String.valueOf(b.c2meChunkSendPct())
                                    )
                            ));
                        }),

                spec("modernfix", List.of("modernfix"), "ModernFix",
                        "Preserves mixin classinfo compatibility, enables Identifier deduplication & Lithium biome cache guard",
                        (dir, ctx) -> {
                            Map<String, String> upsert = new LinkedHashMap<>();
                            upsert.put("mixin.perf.clear_mixin_classinfo", "false");
                            upsert.put("mixin.perf.deduplicate_location", "true");
                            if (ctx.isModLoaded("lithium")) {
                                upsert.put("mixin.perf.remove_biome_temperature_cache", "false");
                            }
                            return editProperties(
                                    dir.resolve("modernfix-mixins.properties"),
                                    "modernfix-mixins.properties",
                                    null,
                                    upsert,
                                    "="
                            );
                        }),

                spec("lithium", List.of("lithium"), "Lithium",
                        "Ensures core blockstate alloc, nearby entity tracking & chunk palette mixins stay enabled if overridden",
                        (dir, ctx) -> editProperties(dir.resolve("lithium.properties"), "lithium.properties", Map.of(
                                "mixin.alloc.blockstate", "true",
                                "mixin.ai.nearby_entity_tracking", "true",
                                "mixin.chunk.palette", "true"
                        ), null, "=")),

                spec("ferritecore", List.of("ferritecore"), "FerriteCore",
                        "Ensures FastMap, MRL compacting, predicate & propertyMap memory savings remain active",
                        (dir, ctx) -> editProperties(dir.resolve("ferritecore.mixin.properties"), "ferritecore.mixin.properties", Map.of(
                                "compactFastMap", "true",
                                "mrlCompact", "true",
                                "predicates", "true",
                                "propertyMap", "true",
                                "multipart", "true"
                        ), null, "=")),

                spec("badoptimizations", List.of("badoptimizations"), "BadOptimizations",
                        "Enables all safe lightmap/sky/renderer/FOV/toast caches and disables config log spam",
                        (dir, ctx) -> editColonTxt(dir.resolve("badoptimizations.txt"), "badoptimizations.txt", Map.ofEntries(
                                Map.entry("enable_lightmap_caching", "true"),
                                Map.entry("enable_sky_color_caching", "true"),
                                Map.entry("enable_debug_renderer_disable_if_not_needed", "true"),
                                Map.entry("enable_particle_manager_optimization", "true"),
                                Map.entry("enable_toast_optimizations", "true"),
                                Map.entry("enable_sky_angle_caching_in_worldrenderer", "true"),
                                Map.entry("enable_entity_renderer_caching", "true"),
                                Map.entry("enable_block_entity_renderer_caching", "true"),
                                Map.entry("enable_entity_flag_caching", "true"),
                                Map.entry("enable_remove_redundant_fov_calculations", "true"),
                                Map.entry("enable_remove_tutorial_if_not_demo", "true"),
                                Map.entry("log_config", "false")
                        ), true)),

                spec("scalablelux", List.of("scalablelux"), "ScalableLux",
                        "Pins lighting engine worker thread count to avoid oversubscribing C2ME and Sodium",
                        (dir, ctx) -> editProperties(dir.resolve("scalablelux.properties"), "scalablelux.properties", Map.of(
                                "parallelism", String.valueOf(ctx.scalableLuxThreads())
                        ), null, "=")),

                spec("noisium", List.of("noisium"), "Noisium",
                        "Ensures chunk noise, shape config, chunk section & chained block source optimizations stay enabled",
                        (dir, ctx) -> editJson(dir.resolve("noisium.json"), "noisium.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "noiseChunkGenerator", true);
                            c += setBoolIfPresent(root, "generationShapeConfig", true);
                            c += setBoolIfPresent(root, "chunkSection", true);
                            c += setBoolIfPresent(root, "chainedBlockSource", true);
                            return c;
                        })),

                spec("threadtweak", List.of("threadtweak"), "ThreadTweak",
                        "Balances worker pool size and render/server/IO thread priorities",
                        (dir, ctx) -> editJson(dir.resolve("threadtweak.json"), "threadtweak.json", root -> {
                            int c = 0;
                            c += setPathIntIfPresent(root, "threadCount.bootstrap", 1);
                            c += setPathIntIfPresent(root, "threadCount.main", ctx.workerMainThreads());
                            c += setPathIntIfPresent(root, "threadPriority.game", ctx.pickInt(7, 6, 5));
                            c += setPathIntIfPresent(root, "threadPriority.main", 2);
                            c += setPathIntIfPresent(root, "threadPriority.io", 1);
                            c += setPathIntIfPresent(root, "threadPriority.integratedServer", ctx.pickInt(6, 5, 5));
                            return c;
                        })),

                spec("smoothboot", List.of("smoothboot"), "Smooth Boot",
                        "Tunes bootstrap/main executor count and thread priorities to prevent startup freezes",
                        (dir, ctx) -> editJson(dir.resolve("smoothboot.json"), "smoothboot.json", root -> {
                            int c = 0;
                            c += setPathIntIfPresent(root, "threadCount.bootstrap", 1);
                            c += setPathIntIfPresent(root, "threadCount.main", ctx.workerMainThreads());
                            c += setPathIntIfPresent(root, "threadPriority.game", ctx.pickInt(7, 6, 5));
                            c += setPathIntIfPresent(root, "threadPriority.main", 2);
                            c += setPathIntIfPresent(root, "threadPriority.io", 1);
                            c += setPathIntIfPresent(root, "threadPriority.integratedServer", ctx.pickInt(6, 5, 5));
                            return c;
                        })),

                spec("ixeris", List.of("ixeris"), "Ixeris",
                        "Enables busy-wait frame limiter, flexible threading, raw mouse input & disables debug logs",
                        (dir, ctx) -> editToml(dir.resolve("ixeris.toml"), "ixeris.toml", Map.of(
                                "", Map.of(
                                        "allowBusyWaitInFramerateLimiter", "true",
                                        "flexibleThreading", "true",
                                        "fullyBlockingMode", "false",
                                        "logPollingCalls", "false",
                                        "logBlockingCalls", "false",
                                        "logCacheIssues", "false"
                                ),
                                "bufferedRawInput", Map.of("mouse", "true")
                        ))),

                spec("stutterfix", List.of("stutterfix"), "StutterFix",
                        "Tunes executor pool count, render/server thread priorities & removes yield jitter",
                        (dir, ctx) -> editJson(dir.resolve("stutterfix-config.json"), "stutterfix-config.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "main_worker_executor_count", ctx.workerMainThreads());
                            c += setIntIfPresent(root, "render_thread_priority", ctx.pickInt(7, 6, 5));
                            c += setIntIfPresent(root, "server_thread_priority", ctx.pickInt(6, 5, 5));
                            c += setBoolIfPresent(root, "render_remove_yield", true);
                            return c;
                        })),

                spec("reflex", List.of("reflex"), "Reflex AntiLag",
                        "Ensures frame-pacing latency reduction is active without diagnostic file logging",
                        (dir, ctx) -> editJson(dir.resolve("reflex.json"), "reflex.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "reflexEnabled", true);
                            c += setBoolIfPresent(root, "enableDiagnosticLogging", false);
                            return c;
                        })),

                spec("fastquit", List.of("fastquit"), "FastQuit",
                        "Skips blocking saving screen and balances background world-save priority",
                        (dir, ctx) -> editToml(dir.resolve("fastquit.toml"), "fastquit.toml", Map.of("", Map.of(
                                "renderSavingScreen", "false",
                                "backgroundPriority", String.valueOf(ctx.pickInt(2, 2, 3)),
                                "allowMultipleServers", "true"
                        )))),

                spec("languagereload", List.of("languagereload"), "Language Reload",
                        "Keeps fast multilingual recipe/item search active",
                        (dir, ctx) -> editJson(dir.resolve("languagereload.json"), "languagereload.json", root ->
                                setBoolIfPresent(root, "multilingualItemSearch", true))),

                spec("asynclogger", List.of("asynclogger"), "Async Logger",
                        "Keeps async log queue enabled and suppresses debug log overhead",
                        (dir, ctx) -> editToml(dir.resolve("asynclogger.toml"), "asynclogger.toml", Map.of("", Map.of(
                                "enabled", "true",
                                "testPerformance", "false",
                                "noDebugLog", String.valueOf(ctx.pickBool(true, true, false))
                        )))),

                spec("jasione", List.of("jasione"), "Jasione",
                        "Enables bytecode optimizer and disables startup analysis/dump logging",
                        (dir, ctx) -> editToml(dir.resolve("jasione.toml"), "jasione.toml", Map.of(
                                "", Map.of("enabled", "true"),
                                "debug", Map.of(
                                        "printAnalysisFailure", "false",
                                        "printOptimization", "false",
                                        "dumpClasses", "false"
                                )
                        ))),

                spec("stfu", List.of("stfu"), "Stfu",
                        "Skips splash/terrain screens, tunes render/server/IO thread priorities & fade settings",
                        (dir, ctx) -> editJson5(dir.resolve("stfu.json5"), "stfu.json5", Map.of(
                                "disableSplash", "true",
                                "disableLoadingTerrain", "true",
                                "disableWorldAdvice", "true",
                                "disableWidgetFade", String.valueOf(ctx.pickBool(true, true, false)),
                                "renderThreadPriority", String.valueOf(ctx.pickInt(8, 7, 5)),
                                "serverThreadPriority", String.valueOf(ctx.pickInt(7, 6, 5)),
                                "ioThreadPriority", "1"
                        ))),

                spec("fastload", List.of("fastload"), "Fastload",
                        "Tunes join pregen radius per profile and disables raw debug stat dumps",
                        (dir, ctx) -> editJson5(dir.resolve("fastload.json5"), "fastload.json5", Map.of(
                                "pregen_chunk_radius", String.valueOf(ctx.pickInt(0, 2, 5)),
                                "debug.raw_debug_stats", "false"
                        ))),

                spec("dashloader", List.of("dashloader"), "DashLoader",
                        "Scales asset cache rebuild threads to physical cores and enables fast mode",
                        (dir, ctx) -> editJson(dir.resolve("dashloader.json"), "dashloader.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "maxThreads", ctx.dashLoaderThreads());
                            c += setBoolIfPresent(root, "fastMode", true);
                            return c;
                        })),

                spec("debugify", List.of("debugify"), "Debugify",
                        "Disables startup update checker and unsafe multiplayer gameplay overrides",
                        (dir, ctx) -> editJson(dir.resolve("debugify.json"), "debugify.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "optOutUpdater", true);
                            c += setBoolIfPresent(root, "gameplayFixesInMultiplayer", false);
                            return c;
                        })),

                spec("memoryleakfix", List.of("memoryleakfix"), "Memory Leak Fix",
                        "Ensures target-entity, biome-temperature & screenshot leak patches stay enabled",
                        (dir, ctx) -> editJson(dir.resolve("memoryleakfix.json"), "memoryleakfix.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "targetEntityLeak", true);
                            c += setBoolIfPresent(root, "biomeTemperatureLeak", true);
                            c += setBoolIfPresent(root, "screenshotLeak", true);
                            return c;
                        })),

                spec("lite_cpu", List.of("lite_cpu", "litecpu"), "LiteCPU",
                        "Balances adaptive particle, entity, block-entity and distant chunk update throttling",
                        (dir, ctx) -> editJson(dir.resolve("lite_cpu.json"), "lite_cpu.json", root -> {
                            boolean opt = ctx.pickBool(true, true, false);
                            int c = 0;
                            c += setBoolIfPresent(root, "throttleParticles", opt);
                            c += setIntIfPresent(root, "maxParticles", ctx.pickInt(350, 500, 1000));
                            c += setBoolIfPresent(root, "cullDistantParticles", opt);
                            c += setIntIfPresent(root, "particleCullDistance", ctx.pickInt(36, 48, 64));
                            c += setBoolIfPresent(root, "enhancedFrustumCulling", true);
                            c += setBoolIfPresent(root, "autoEntityDistanceCulling", opt);
                            c += setBoolIfPresent(root, "cullDistantBlockEntities", opt);
                            c += setBoolIfPresent(root, "throttleDistantChunkUpdates", opt);
                            return c;
                        }))
        );
    }

    private static ModTweakSpec spec(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.CPU_AND_MEMORY, summary, action);
    }
}
