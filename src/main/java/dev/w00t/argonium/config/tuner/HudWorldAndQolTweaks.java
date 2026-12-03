package dev.w00t.argonium.config.tuner;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static dev.w00t.argonium.config.tuner.ConfigFormatEditors.*;

final class HudWorldAndQolTweaks {
    private static final List<String> IMMERSIVE_OPT_ANIMATED_BLOCK_ENTITIES = List.of(
            "minecraft:chest",
            "minecraft:trapped_chest",
            "minecraft:ender_chest",
            "minecraft:shulker_box"
    );

    private HudWorldAndQolTweaks() {}

    static List<ModTweakSpec> specs() {
        return List.of(
                hud("xaeroworldmap", List.of("xaeroworldmap"), "Xaero's World Map",
                        "Caps map writing distance per preset to avoid background chunk-color stutter",
                        (dir, ctx) -> editLines(dir.resolve("xaeroworldmap.txt"), "xaeroworldmap.txt", (input, output) -> {
                            int changed = 0;
                            int target = ctx.budget().xaeroMapWritingDistance();
                            for (String line : input) {
                                if (line.startsWith("mapWritingDistance:")) {
                                    String rawVal = line.substring("mapWritingDistance:".length()).trim();
                                    try {
                                        int current = Integer.parseInt(rawVal);
                                        if (target < 0) {
                                            if (current >= 0) {
                                                output.add("mapWritingDistance:-1");
                                                changed++;
                                                continue;
                                            }
                                        } else if (current < 0 || current > target) {
                                            output.add("mapWritingDistance:" + target);
                                            changed++;
                                            continue;
                                        }
                                    } catch (NumberFormatException ignored) {
                                    }
                                }
                                output.add(line);
                            }
                            return changed;
                        })),

                hud("xaerominimap", List.of("xaerominimap"), "Xaero's Minimap",
                        "Disables entity icon debug flags and hides invisible radar entities",
                        (dir, ctx) -> editColonTxt(dir.resolve("xaerominimap.txt"), "xaerominimap.txt", Map.of(
                                "debugEntityIcons", "false",
                                "debugEntityVariantIds", "false",
                                "radarHideInvisibleEntities", "true"
                        ), false)),

                hud("xaeroplus", List.of("xaeroplus"), "XaeroPlus",
                        "Enables minimap FPS limiter and fast region zip writes",
                        (dir, ctx) -> editColonTxt(dir.resolve("xaeroplus.txt"), "xaeroplus.txt", Map.of(
                                "[XP] Minimap FPS Limiter", "true",
                                "[XP] Minimap FPS Limit", String.format(Locale.ROOT, "%.1f", ctx.budget().xaeroMinimapFpsLimit()),
                                "[XP] Fast Zip Writes", "true"
                        ), false)),

                hud("voxelmap", List.of("voxelmap"), "VoxelMap",
                        "Disables welcome prompt and update notifier overhead",
                        (dir, ctx) -> editColonTxt(dir.resolve("voxelmap.properties"), "voxelmap.properties", Map.of(
                                "Welcome Message", "false",
                                "Update Notifier", "false"
                        ), false)),

                hud("journeymap", List.of("journeymap"), "JourneyMap",
                        "Disables startup update checks and trims log verbosity",
                        (dir, ctx) -> editJson(dir.resolve("journeymap-server.json"), "journeymap-server.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "checkUpdates", false);
                            c += setStringIfPresent(root, "logLevel", "INFO");
                            return c;
                        })),

                hud("litematica", List.of("litematica"), "Litematica",
                        "Prevents render-thread timeouts and tunes entity sync cache timeout",
                        (dir, ctx) -> editJson(dir.resolve("litematica.json"), "litematica.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "Generic.renderThreadNoTimeout", true);
                            c += setPathDoubleIfPresent(root, "Generic.entityDataSyncCacheTimeout",
                                    ctx.pickDouble(5.0, 3.0, 2.0));
                            return c;
                        })),

                hud("minihud", List.of("minihud"), "MiniHUD",
                        "Disables verbose debug message logging",
                        (dir, ctx) -> editJson(dir.resolve("minihud.json"), "minihud.json", root ->
                                setPathBoolIfPresent(root, "Generic.debugMessages", false))),

                hud("jade", List.of("jade"), "Jade",
                        "Disables Jade debug mode and hides overlay from tab list / GUIs",
                        (dir, ctx) -> editJson(dir.resolve("jade").resolve("jade.json"), "jade/jade.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "general.debug", false);
                            c += setPathBoolIfPresent(root, "general.hideFromTabList", true);
                            c += setPathBoolIfPresent(root, "general.hideFromGUIs", true);
                            return c;
                        })),

                hud("wthit", List.of("wthit"), "WTHIT",
                        "Hides WTHIT tooltip overlay from player list and debug screen",
                        (dir, ctx) -> editJson(dir.resolve("wthit").resolve("waila.json"), "wthit/waila.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "general.hideFromPlayerList", true);
                            c += setPathBoolIfPresent(root, "general.hideFromDebug", true);
                            return c;
                        })),

                hud("appleskin", List.of("appleskin"), "AppleSkin",
                        "Disables extra F3 debug food string allocation",
                        (dir, ctx) -> editJson5(dir.resolve("appleskin.json5"), "appleskin.json5", Map.of(
                                "showFoodDebugInfo", "false"
                        ))),

                hud("betterf3", List.of("betterf3"), "BetterF3",
                        "Tunes F3 animation/shadow draw cost and disables background profiler",
                        (dir, ctx) -> editJson(dir.resolve("betterf3.json"), "betterf3.json", root -> {
                            boolean visual = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setPathBoolIfPresent(root, "general.animations", visual);
                            c += setPathBoolIfPresent(root, "general.shadow_text", visual);
                            c += setPathBoolIfPresent(root, "general.always_show_profiler", false);
                            return c;
                        })),

                hud("fpsdisplay", List.of("fpsdisplay"), "FPS-Display",
                        "Reduces HUD text shadow and extended stat polling under Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("fpsdisplay.json"), "fpsdisplay.json", root -> {
                            boolean extra = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setBoolIfPresent(root, "textShadows", extra);
                            c += setBoolIfPresent(root, "advancedStats", extra);
                            return c;
                        })),

                hud("modmenu", List.of("modmenu"), "Mod Menu",
                        "Disables background mod update HTTP checks and update badges",
                        (dir, ctx) -> editJson(dir.resolve("modmenu.json"), "modmenu.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "update_checker", false);
                            c += setBoolIfPresent(root, "button_update_badge", false);
                            c += setBoolIfPresent(root, "easter_eggs", ctx.pickBool(false, true, true));
                            return c;
                        })),

                hud("legendarytooltips", List.of("legendarytooltips"), "Legendary Tooltips",
                        "Keeps MC-271840 tooltip fix active and trims shine/shadow passes in Performance mode",
                        (dir, ctx) -> editToml(dir.resolve("legendarytooltips.toml"), "legendarytooltips.toml", Map.of(
                                "client.visual_options", Map.of(
                                        "fix_mc271840", "true",
                                        "shine_effect", String.valueOf(ctx.pickBool(false, true, true)),
                                        "tooltip_shadow", String.valueOf(ctx.pickBool(false, true, true))
                                )
                        ))),

                hud("itemborders", List.of("itemborders"), "Item Borders",
                        "Skips common-tier border draw and trims extra glow in Performance mode",
                        (dir, ctx) -> editToml(dir.resolve("itemborders.toml"), "itemborders.toml", Map.of(
                                "client.options", Map.of(
                                        "extra_glow", String.valueOf(ctx.pickBool(false, true, true)),
                                        "show_for_common", "false"
                                )
                        ))),

                hud("advancementplaques", List.of("advancementplaques"), "Advancement Plaques",
                        "Tunes advancement toast display duration",
                        (dir, ctx) -> editToml(dir.resolve("advancementplaques.toml"), "advancementplaques.toml", Map.of(
                                "client.duration_options", Map.of(
                                        "task_duration", Double.toString(ctx.pickDouble(4.0, 6.0, 7.0))
                                )
                        ))),

                hud("light-overlay", List.of("light-overlay", "lightoverlay"), "Light Overlay",
                        "Limits chunk scan range and skips transparent/water block overlay checks",
                        (dir, ctx) -> editJson5(dir.resolve("light-overlay.json5"), "light-overlay.json5", Map.of(
                                "chunkScanRange", String.valueOf(ctx.pickInt(2, 3, 4)),
                                "chunkScanRangeVertical", String.valueOf(ctx.pickInt(16, 20, 25)),
                                "hideTransparent", "true",
                                "hideWater", "true"
                        ))),

                world("spark", List.of("spark"), "spark",
                        "Disables always-on background profiler to avoid continuous sampling overhead",
                        (dir, ctx) -> editJson(dir.resolve("spark").resolve("config.json"), "spark/config.json", root ->
                                setBoolIfPresent(root, "backgroundProfiler", false))),

                world("vcraft-reborn", List.of("vcraft-reborn"), "Nexora / VCraft",
                        "Controls background world scans and particle caps per preset",
                        (dir, ctx) -> editJson(dir.resolve("nexora-performance.json"), "nexora-performance.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "disableWorldScans", ctx.budget().nexoraDisableWorldScans());
                            c += setBoolIfPresent(root, "reduceParticleCaps", ctx.budget().nexoraReduceParticleCaps());
                            return c;
                        })),

                world("vmp", List.of("vmp"), "Very Many Players (VMP)",
                        "Enables async login chunks, portals, Netty loops & optimized entity tracking without chat spam",
                        (dir, ctx) -> editProperties(dir.resolve("vmp.properties"), "vmp.properties", Map.of(
                                "use_async_chunks_on_login_v2", "true",
                                "use_async_logging", "true",
                                "use_async_portals", "true",
                                "use_multiple_netty_event_loops", "true",
                                "use_optimized_entity_tracking", "true",
                                "optimized_entity_tracking_use_staging_area", "true",
                                "show_async_loading_messages", "false",
                                "show_chunk_tracking_messages", "false"
                        ), null, "=")),

                world("immersive_optimization", List.of("immersive_optimization"), "Immersive Optimization",
                        "Enables entity/BE distance, tracking & viewport culling while keeping ender pearls and animated chests/shulker boxes unthrottled",
                        (dir, ctx) -> editJson(dir.resolve("immersive_optimization.json"), "immersive_optimization.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "enableEntities", true);
                            c += setBoolIfPresent(root, "enableBlockEntities", true);
                            c += setBoolIfPresent(root, "enableDistanceCulling", true);
                            c += setBoolIfPresent(root, "enableTrackingCulling", true);
                            c += setBoolIfPresent(root, "enableViewportCulling", true);
                            c += setIntIfPresent(root, "stressedThreshold", ctx.pickInt(35, 45, 50));
                            c += setIntIfPresent(root, "blocksPerLevel", ctx.pickInt(48, 64, 96));
                            c += setPathBoolIfPresent(root, "entities.minecraft:ender_pearl", false);
                            var blockEntities = resolveObject(root, "blockEntities");
                            if (blockEntities != null) {
                                for (String beId : IMMERSIVE_OPT_ANIMATED_BLOCK_ENTITIES) {
                                    c += setBoolOrAdd(blockEntities, beId, false);
                                }
                            }
                            return c;
                        })),

                world("servercore", List.of("servercore"), "ServerCore",
                        "Enables fast biome lookups and toggles activation range / dynamic tick scaling per preset",
                        (dir, ctx) -> {
                            String opt = String.valueOf(ctx.pickBool(true, true, false));
                            return editToml(dir.resolve("servercore").resolve("config.toml"), "servercore/config.toml", Map.of(
                                    "features", Map.of("fast_biome_lookups", "true"),
                                    "activation_range", Map.of("enabled", opt),
                                    "dynamic", Map.of("enabled", opt)
                            ));
                        }),

                world("letmedespawn", List.of("letmedespawn"), "Let Me Despawn",
                        "Ensures spawner and trial-spawner mobs respect despawn cleanup rules",
                        (dir, ctx) -> editJson5(dir.resolve("letmedespawn").resolve("letmedespawn.json5"),
                                "letmedespawn/letmedespawn.json5", Map.of(
                                        "enableStandardSpawnerDespawn", "true",
                                        "enableTrialSpawnerDespawn", "true"
                                ))),

                world("structure_layout_optimizer", List.of("structure_layout_optimizer"), "Structure Layout Optimizer",
                        "Enables shuffled template pool deduplication under Performance mode",
                        (dir, ctx) -> editJson5(dir.resolve("structure_layout_optimizer.jsonc"),
                                "structure_layout_optimizer.jsonc", Map.of(
                                        "deduplicateShuffledTemplatePoolElementList",
                                        String.valueOf(ctx.pickBool(true, false, false))
                                ))),

                world("too_many_entities", List.of("too_many_entities", "toomanyentities"), "Too Many Entities",
                        "Tunes per-type entity density limits and distance hiding",
                        (dir, ctx) -> editJson(dir.resolve("too_many_entities.json"), "too_many_entities.json", root -> {
                            int cap = ctx.pickInt(48, 64, 128);
                            int c = 0;
                            c += setIntIfPresent(root, "maxEntityCount", cap);
                            c += setIntIfPresent(root, "maxHostileCount", cap);
                            c += setIntIfPresent(root, "maxPassiveCount", cap);
                            c += setBoolIfPresent(root, "hideBasedOnDistance", true);
                            return c;
                        })),

                world("lazy-ai", List.of("lazy-ai", "lazyai"), "Lazy AI",
                        "Tunes dynamic mob AI distance scaling and close/far block thresholds",
                        (dir, ctx) -> editJson(dir.resolve("lazy-ai.json"), "lazy-ai.json", root -> {
                            int c = 0;
                            c += setStringIfPresent(root, "AIOptimizationType", "Dynamic");
                            c += setStringIfPresent(root, "DistanceScaling", ctx.pick("High", "Medium", "Low"));
                            c += setIntIfPresent(root, "BlockDistance_Close", ctx.pickInt(48, 64, 96));
                            c += setIntIfPresent(root, "BlockDistance_Far", ctx.pickInt(128, 196, 256));
                            c += setBoolIfPresent(root, "EnableVanillaMobTicking", ctx.pickBool(false, false, true));
                            return c;
                        })),

                world("cartoptimizer", List.of("cartoptimizer"), "Cart Optimizer",
                        "Enables packet/entity batching, distant cart culling, static tick skip & LOD rendering",
                        (dir, ctx) -> editJson(dir.resolve("cartoptimizer.json"), "cartoptimizer.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "enablePacketBatching", true);
                            c += setBoolIfPresent(root, "enableEntityBatching", true);
                            c += setBoolIfPresent(root, "cullDistantCarts", true);
                            c += setDoubleIfPresent(root, "cartCullDistance", ctx.pickDouble(48.0, 64.0, 96.0));
                            c += setBoolIfPresent(root, "skipTicksForStaticCarts", true);
                            c += setIntIfPresent(root, "staticCartSkipTicks", ctx.pickInt(8, 5, 2));
                            c += setBoolIfPresent(root, "optimizedCartRendering", true);
                            c += setBoolIfPresent(root, "reduceLodDistance", true);
                            c += setIntIfPresent(root, "maxExplosionParticles", ctx.pickInt(50, 100, 200));
                            return c;
                        })),

                world("tntcartoptimizer", List.of("tntcartoptimizer"), "TNT Cart Optimizer",
                        "Keeps TNT minecart batching enabled and disables verbose log spam",
                        (dir, ctx) -> editJson(dir.resolve("tntcartoptimizer.json"), "tntcartoptimizer.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "enabled", true);
                            c += setBoolIfPresent(root, "log", false);
                            return c;
                        })),

                world("railoptimization", List.of("railoptimization"), "Rail Optimization",
                        "Ensures rail redstone propagation optimization remains active",
                        (dir, ctx) -> editJson(dir.resolve("railoptimization.json"), "railoptimization.json", root ->
                                setBoolIfPresent(root, "enabled", true))),

                world("hopperhedgehog", List.of("hopperhedgehog"), "Hopper Hedgehog",
                        "Keeps hopper fast-transfer and loop reset optimizations enabled",
                        (dir, ctx) -> editJson(dir.resolve("hopperhedgehog.json"), "hopperhedgehog.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "HopperFunctions", true);
                            c += setBoolIfPresent(root, "HopperLoopReset", true);
                            return c;
                        })),

                world("boosters", List.of("boosters"), "Boosters",
                        "Aligns AI/BE/item throttling and entity culling distances with Argonium profile",
                        (dir, ctx) -> editJson(dir.resolve("boosters.json"), "boosters.json", root -> {
                            boolean opt = ctx.pickBool(true, true, false);
                            int c = 0;
                            c += setBoolIfPresent(root, "enabled", true);
                            c += setBoolIfPresent(root, "enableAiThrottle", opt);
                            c += setBoolIfPresent(root, "enableEntityCulling", opt);
                            c += setBoolIfPresent(root, "enableBlockEntityThrottle", opt);
                            c += setBoolIfPresent(root, "enableItemThrottle", opt);
                            c += setDoubleIfPresent(root, "entityCullingMaxDistance", ctx.pickDouble(56.0, 72.0, 128.0));
                            c += setIntIfPresent(root, "aiThrottleIntervalTicks", ctx.pickInt(4, 3, 1));
                            return c;
                        })),

                world("sleepwarp", List.of("sleepwarp"), "SleepWarp",
                        "Suppresses sleep-warp error log spam and balances night-skip simulation ticks",
                        (dir, ctx) -> editJson(dir.resolve("sleepwarp.json"), "sleepwarp.json", root -> {
                            boolean fullSim = ctx.pickBool(false, false, true);
                            int c = 0;
                            c += setBoolIfPresent(root, "log_error_messages", false);
                            c += setBoolIfPresent(root, "tick_block_entities", fullSim);
                            c += setBoolIfPresent(root, "tick_monsters", fullSim);
                            c += setIntIfPresent(root, "max_ticks_added", ctx.pickInt(20, 40, 60));
                            return c;
                        })),

                world("chunky", List.of("chunky"), "Chunky",
                        "Reduces pregeneration console status spam frequency",
                        (dir, ctx) -> editJson(dir.resolve("chunky").resolve("config.json"), "chunky/config.json", root ->
                                setIntIfPresent(root, "updateInterval", ctx.pickInt(5, 2, 1)))),

                world("worldedit", List.of("worldedit"), "WorldEdit",
                        "Bounds calculation timeout, undo history depth & suppresses command file logging",
                        (dir, ctx) -> editProperties(dir.resolve("worldedit").resolve("worldedit.properties"),
                                "worldedit/worldedit.properties", Map.of(
                                        "calculation-timeout", "100",
                                        "history-size", String.valueOf(ctx.pickInt(10, 15, 20)),
                                        "log-commands", "false"
                                ), null, "=")),

                qol("skinlayers3d", List.of("skinlayers3d", "skinlayers"), "3D Skin Layers",
                        "Tunes 3D voxel skin LOD distance and fast-render mode",
                        (dir, ctx) -> editJson(dir.resolve("skinlayers.json"), "skinlayers.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "renderDistanceLOD", ctx.pickInt(6, 10, 14));
                            c += setBoolIfPresent(root, "fastRender", ctx.pickBool(true, true, false));
                            return c;
                        })),

                qol("waveycapes", List.of("waveycapes"), "Wavey Capes",
                        "Switches cape physics & mesh style to lightweight modes under Performance",
                        (dir, ctx) -> editJson(dir.resolve("waveycapes.json"), "waveycapes.json", root -> {
                            int c = 0;
                            c += setStringIfPresent(root, "capeStyle", ctx.pick("BLOCKY", "SMOOTH", "SMOOTH"));
                            c += setStringIfPresent(root, "capeMovement", ctx.pick("VANILLA", "BASIC_SIMULATION_3D", "BASIC_SIMULATION_3D"));
                            return c;
                        })),

                qol("notenoughanimations", List.of("notenoughanimations"), "Not Enough Animations",
                        "Disables heavy leg smoothing & animated lanterns in Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("notenoughanimations.json"), "notenoughanimations.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "disableLegSmoothing", ctx.pickBool(true, false, false));
                            c += setBoolIfPresent(root, "animateLanterns", ctx.pickBool(false, true, true));
                            return c;
                        })),

                qol("firstperson", List.of("firstperson"), "First-Person Model",
                        "Keeps lightweight non-dynamic mode and toggles stuck arrow/feature pass per preset",
                        (dir, ctx) -> editJson(dir.resolve("firstperson.json"), "firstperson.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "dynamicMode", false);
                            c += setBoolIfPresent(root, "renderStuckFeatures", ctx.pickBool(false, true, true));
                            return c;
                        })),

                qol("elytratrails", List.of("elytratrails"), "Elytra Contrails",
                        "Enables speed-dependent trail culling and shortens contrail lifetime",
                        (dir, ctx) -> editJson(dir.resolve("elytratrails.json"), "elytratrails.json", root -> {
                            int c = 0;
                            c += setPathDoubleIfPresent(root, "clientPlayerConfig.trailLifetime", ctx.pickDouble(1.2, 2.0, 2.5));
                            c += setPathBoolIfPresent(root, "clientPlayerConfig.speedDependentTrail", true);
                            return c;
                        })),

                qol("visualworkbench", List.of("visualworkbench"), "Visual Workbench",
                        "Disables rotating crafting-table items & result render under Performance mode",
                        (dir, ctx) -> editToml(dir.resolve("visualworkbench-client.toml"), "visualworkbench-client.toml", Map.of("", Map.of(
                                "rotate_ingredients", ctx.pick("\"NONE\"", "\"CLOSEST_PLAYER\"", "\"CLOSEST_PLAYER\""),
                                "result_rendering", String.valueOf(ctx.pickBool(false, true, true))
                        )))),

                qol("easyanvils", List.of("easyanvils"), "Easy Anvils",
                        "Toggles floating 3D anvil item rendering under Performance mode",
                        (dir, ctx) -> editToml(dir.resolve("easyanvils-client.toml"), "easyanvils-client.toml", Map.of("", Map.of(
                                "render_anvil_contents", String.valueOf(ctx.pickBool(false, true, true))
                        )))),

                qol("easymagic", List.of("easymagic"), "Easy Magic",
                        "Tunes floating enchanting-table item rendering (NONE / FLAT / FLOATING)",
                        (dir, ctx) -> editToml(dir.resolve("easymagic-client.toml"), "easymagic-client.toml", Map.of("", Map.of(
                                "render_enchanting_table_contents", ctx.pick("\"NONE\"", "\"FLAT\"", "\"FLOATING\"")
                        )))),

                qol("lootbeams", List.of("lootbeams"), "Loot Beams",
                        "Tunes dynamic beam animations, glow pass & fade-in distance",
                        (dir, ctx) -> TuneOutcome.merge(
                                editToml(dir.resolve("lootbeams").resolve("dynamic_config.toml"),
                                        "lootbeams/dynamic_config.toml", Map.of("", Map.of(
                                                "enable_dynamic", String.valueOf(ctx.pickBool(false, true, true))
                                        ))),
                                editToml(dir.resolve("lootbeams").resolve("light_config.toml"),
                                        "lootbeams/light_config.toml", Map.of(
                                                "beam", Map.of("beam_fade_in_distance", Double.toString(ctx.pickDouble(10.0, 15.0, 20.0))),
                                                "glow", Map.of("enable_glow", String.valueOf(ctx.pickBool(false, true, true)))
                                        ))
                        )),

                qol("bettercombat", List.of("bettercombat"), "Better Combat",
                        "Disables debug OBB hitboxes and trims weapon trails/sweeps under Performance",
                        (dir, ctx) -> {
                            String visual = String.valueOf(ctx.pickBool(false, true, true));
                            return editJson5(dir.resolve("bettercombat").resolve("client.json5"),
                                    "bettercombat/client.json5", Map.of(
                                            "isDebugOBBEnabled", "false",
                                            "isShowingWeaponTrails", visual,
                                            "isSweepingParticleEnabled", visual
                                    ));
                        }),

                qol("smooth_animations", List.of("smooth_animations"), "Smooth Animations",
                        "Disables debug server hitboxes while preserving lag fallback smoothing",
                        (dir, ctx) -> editJson(dir.resolve("smooth_animations.json"), "smooth_animations.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "debug_server_hitboxes", false);
                            c += setBoolIfPresent(root, "server_lag_fallback", true);
                            c += setBoolIfPresent(root, "catch_up_frame_time_after_tick", true);
                            return c;
                        })),

                qol("smoothgui", List.of("smoothgui"), "Smooth GUI",
                        "Disables forced background blur & config mode, and tunes GUI slide duration",
                        (dir, ctx) -> editJson(dir.resolve("smoothgui.json"), "smoothgui.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "alwaysBlurBackground", false);
                            c += setBoolIfPresent(root, "configMode", false);
                            c += setIntIfPresent(root, "animationTime", ctx.pickInt(180, 300, 450));
                            return c;
                        })),

                qol("smoothscroll", List.of("smoothscroll"), "Smooth Scrolling",
                        "Keeps hotbar scroll animations snappy so hotbar swaps feel responsive",
                        (dir, ctx) -> editJson(dir.resolve("smoothscroll.json"), "smoothscroll.json", root ->
                                setPathDoubleIfPresent(root, "Hotbar.Smoothness", ctx.pickDouble(10.0, 20.0, 20.0)))),

                qol("snappy_blocks", List.of("snappy_blocks"), "Snappy Blocks",
                        "Disables extra 3D break cubes, enables calm mode & trims chips in Performance",
                        (dir, ctx) -> editJson(dir.resolve("snappy_blocks.json"), "snappy_blocks.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "cubes", false);
                            c += setBoolIfPresent(root, "calm", ctx.pickBool(true, false, false));
                            c += setBoolIfPresent(root, "chips", ctx.pickBool(false, true, true));
                            return c;
                        })),

                qol("ok_zoomer", List.of("ok_zoomer"), "Ok Zoomer",
                        "Enables smart occlusion culling during zoom and avoids persistent HUD redraw",
                        (dir, ctx) -> editJson5(dir.resolve("ok_zoomer").resolve("config.json5"),
                                "ok_zoomer/config.json5", Map.of(
                                        "appearance.smart_occlusion", "true",
                                        "appearance.persistent_interface", "false"
                                ))),

                qol("cosmetica", List.of("cosmetica"), "Cosmetica",
                        "Disables background version check HTTP request",
                        (dir, ctx) -> editProperties(dir.resolve("cosmetica").resolve("cosmetica.properties"),
                                "cosmetica/cosmetica.properties", Map.of(
                                        "enable_version_checker", "false"
                                ), null, "=")),

                qol("my_totem_doll", List.of("my_totem_doll"), "My Totem Doll",
                        "Disables totem doll debug logging",
                        (dir, ctx) -> editJson5(dir.resolve("my_totem_doll.json5"), "my_totem_doll.json5", Map.of(
                                "debug_log_enabled", "false"
                        ))),

                qol("flow", List.of("flow"), "Flow",
                        "Reduces inventory blur and cross-inventory transition overhead",
                        (dir, ctx) -> editJson(dir.resolve("flow.config.json"), "flow.config.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "disableBgBlur", ctx.pickBool(true, false, false));
                            c += setBoolIfPresent(root, "disableCrossInventoryAnimations", ctx.pickBool(true, true, false));
                            return c;
                        }))
        );
    }

    private static ModTweakSpec hud(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.MAPS_AND_HUD, summary, action);
    }

    private static ModTweakSpec world(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.WORLD_AND_SERVER, summary, action);
    }

    private static ModTweakSpec qol(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.ANIMATION_AND_QOL, summary, action);
    }
}
