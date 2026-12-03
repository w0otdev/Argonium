package dev.w00t.argonium.config.tuner;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static dev.w00t.argonium.config.tuner.ConfigFormatEditors.*;

final class EngineAndRenderTweaks {
    private static final List<String> ENTITY_CULLING_PROJECTILE_WHITELIST = List.of(
            "minecraft:ender_pearl",
            "minecraft:arrow",
            "minecraft:spectral_arrow",
            "minecraft:trident",
            "minecraft:snowball",
            "minecraft:egg",
            "minecraft:wind_charge",
            "minecraft:breeze_wind_charge",
            "minecraft:splash_potion",
            "minecraft:lingering_potion",
            "minecraft:experience_bottle",
            "minecraft:fireball",
            "minecraft:small_fireball",
            "minecraft:eye_of_ender"
    );

    private EngineAndRenderTweaks() {}

    static List<ModTweakSpec> specs() {
        return List.of(
                spec("sodium", List.of("sodium"), "Sodium",
                        "Chunk builder threads, defer mode, block-face/fog/entity culling & visible-only texture animations",
                        (dir, ctx) -> editJson(dir.resolve("sodium-options.json"), "sodium-options.json", root -> {
                            JsonElement perfElem = root.get("performance");
                            if (perfElem == null || !perfElem.isJsonObject()) {
                                return 0;
                            }
                            JsonObject perf = perfElem.getAsJsonObject();
                            int c = 0;
                            c += setIntOrAdd(perf, "chunk_builder_threads", ctx.budget().sodiumThreads());
                            boolean hasBakedBlockEntityMod = ctx.isModLoaded("obe")
                                    || ctx.isModLoaded("enhancedblockentities")
                                    || ctx.isModLoaded("betterblockentities");
                            String deferMode = hasBakedBlockEntityMod
                                    ? "ZERO_FRAMES"
                                    : ctx.pick("ALWAYS", "ALWAYS", "ZERO_FRAMES");
                            c += setStringOrAdd(perf, "chunk_build_defer_mode", deferMode);
                            c += setBoolIfPresent(perf, "use_block_face_culling", true);
                            c += setBoolIfPresent(perf, "use_fog_occlusion", true);
                            c += setBoolIfPresent(perf, "use_entity_culling", true);
                            c += setBoolIfPresent(perf, "animate_only_visible_textures", true);
                            c += setBoolIfPresent(perf, "use_compact_vertex_format", true);
                            c += setBoolIfPresent(perf, "use_no_error_gl_context", true);
                            return c;
                        })),

                spec("sodium-extra", List.of("sodium-extra"), "Sodium Extra",
                        "Steady debug HUD refresh, beacon beam height cap, adaptive sync & rain splash toggle",
                        (dir, ctx) -> editJson(dir.resolve("sodium-extra-options.json"), "sodium-extra-options.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "render_settings.limit_beacon_beam_height", ctx.pickBool(true, true, false));
                            c += setPathBoolIfPresent(root, "extra_settings.steady_debug_hud", true);
                            c += setPathIntIfPresent(root, "extra_settings.steady_debug_hud_refresh_interval", ctx.pickInt(4, 2, 1));
                            c += setPathBoolIfPresent(root, "extra_settings.use_adaptive_sync", true);
                            c += setPathBoolIfPresent(root, "particle_settings.rain_splash", ctx.pickBool(false, true, true));
                            return c;
                        })),

                spec("immediatelyfast", List.of("immediatelyfast"), "ImmediatelyFast",
                        "HUD/map/font batching, framebuffer switch elimination & experimental sign text buffering",
                        (dir, ctx) -> editJson(dir.resolve("immediatelyfast.json"), "immediatelyfast.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "enhanced_batching", true);
                            c += setBoolIfPresent(root, "font_atlas_resizing", true);
                            c += setBoolIfPresent(root, "skip_text_translucency_sorting", true);
                            c += setBoolIfPresent(root, "fast_text_lookup", true);
                            c += setBoolIfPresent(root, "avoid_redundant_framebuffer_switching", true);
                            c += setBoolIfPresent(root, "batch_animated_item_updates", true);
                            c += setBoolIfPresent(root, "hud_batching", true);
                            c += setBoolIfPresent(root, "map_atlas_generation", true);
                            c += setBoolIfPresent(root, "experimental_sign_text_buffering", ctx.pickBool(true, true, false));
                            return c;
                        })),

                spec("entityculling", List.of("entityculling"), "EntityCulling",
                        "Tick/frustum culling budgets & projectile whitelist for safe low-latency throws",
                        (dir, ctx) -> editJson(dir.resolve("entityculling.json"), "entityculling.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "tickCulling", true);
                            c += setBoolIfPresent(root, "blockEntityFrustumCulling", true);
                            c += setIntIfPresent(root, "tracingDistance", ctx.budget().entityCullingTracingDistance());
                            c += setIntIfPresent(root, "sleepDelay", ctx.budget().entityCullingSleepDelay());
                            c += setBoolIfPresent(root, "skipMarkerArmorStands", true);
                            c += ensureStringArrayContains(root, "tickCullingWhitelist", ENTITY_CULLING_PROJECTILE_WHITELIST);
                            return c;
                        })),

                spec("moreculling", List.of("moreculling"), "More Culling",
                        "Leaves depth culling, blockstate/sign-text/rain/item-frame/painting culling",
                        (dir, ctx) -> editToml(dir.resolve("moreculling.toml"), "moreculling.toml", Map.of("", Map.of(
                                "leavesCullingMode", ctx.budget().moreCullingLeavesMode(),
                                "leavesCullingAmount", String.valueOf(ctx.budget().moreCullingLeavesAmount()),
                                "signTextCulling", "true",
                                "rainCulling", "true",
                                "useBlockStateCulling", "true",
                                "itemFrameMapCulling", "true",
                                "useItemFrameLOD", "true",
                                "paintingCulling", "true",
                                "beaconBeamCulling", "true",
                                "endGatewayCulling", "true"
                        )))),

                spec("iris", List.of("iris", "oculus"), "Iris / Oculus",
                        "Disables shader update check overhead and debug shader diagnostics",
                        (dir, ctx) -> editProperties(dir.resolve("iris.properties"), "iris.properties", Map.of(
                                "disableUpdateMessage", "true",
                                "enableDebugOptions", "false"
                        ), null, "=")),

                spec("distanthorizons", List.of("distanthorizons", "distant_horizons"), "Distant Horizons",
                        "Coordinates LOD builder threads with Sodium/C2ME & enables frustum/directional culling",
                        (dir, ctx) -> editToml(dir.resolve("DistantHorizons.toml"), "DistantHorizons.toml", Map.of(
                                "client.advanced.multiThreading", Map.of(
                                        "numberOfThreads", String.valueOf(ctx.distantHorizonsThreads()),
                                        "runTimeRatio", ctx.pick("0.5", "0.75", "1.0")
                                ),
                                "client.advanced.graphics.culling", Map.of(
                                        "disableFrustumCulling", "false",
                                        "disableDirectionalCulling", "false"
                                )
                        ))),

                spec("bobby", List.of("bobby"), "Bobby",
                        "Disables fake-chunk block entities & tunes fake-chunk unload delay",
                        (dir, ctx) -> editProperties(dir.resolve("bobby.conf"), "bobby.conf", Map.of(
                                "no-block-entities", "true",
                                "unload-delay-secs", String.valueOf(ctx.pickInt(30, 60, 90)),
                                "taint-fake-chunks", "false"
                        ), null, "=")),

                spec("voxy", List.of("voxy"), "Voxy",
                        "Balances Voxy LOD service threads and avoids fighting Sodium chunk builder threads",
                        (dir, ctx) -> editJson(dir.resolve("voxy-config.json"), "voxy-config.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "service_threads", ctx.voxyThreads());
                            c += setBoolIfPresent(root, "dont_use_sodium_builder_threads", false);
                            return c;
                        })),

                spec("enhancedblockentities", List.of("enhancedblockentities"), "Enhanced Block Entities",
                        "Enables baked chunk rendering for chests/signs/beds/shulkers & smart sign text culling",
                        (dir, ctx) -> editProperties(dir.resolve("enhanced_bes.properties"), "enhanced_bes.properties", Map.of(
                                "render_enhanced_chests", "true",
                                "render_enhanced_signs", "true",
                                "render_enhanced_beds", "true",
                                "render_enhanced_shulker_boxes", "true",
                                "render_enhanced_bells", "true",
                                "render_enhanced_decorated_pots", "true",
                                "sign_text_rendering", ctx.pick("smart", "smart", "most_accurate")
                        ), null, "=")),

                spec("betterblockentities", List.of("betterblockentities"), "Better Block Entities",
                        "Enables optimized mesh rendering for chests/signs/shulkers/beds & tunes sign distance",
                        (dir, ctx) -> editJson(dir.resolve("betterblockentities.json"), "betterblockentities.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "master_optimize", true);
                            c += setBoolIfPresent(root, "optimize_chests", true);
                            c += setBoolIfPresent(root, "optimize_signs", true);
                            c += setBoolIfPresent(root, "optimize_shulkers", true);
                            c += setBoolIfPresent(root, "optimize_beds", true);
                            c += setBoolIfPresent(root, "optimize_bells", true);
                            c += setBoolIfPresent(root, "optimize_decoratedpots", true);
                            c += setIntIfPresent(root, "sign_text_render_distance", ctx.pickInt(12, 16, 32));
                            return c;
                        })),

                spec("obe", List.of("obe"), "Optimized Block Entities",
                        "Tunes shulker box ambient occlusion cost on dense storage walls",
                        (dir, ctx) -> editJson(dir.resolve("obe.json"), "obe.json", root ->
                                setStringIfPresent(root, "shulker_box_ambient_occlusion", ctx.pick("false", "true", "true")))),

                spec("fastchest", List.of("fastchest"), "FastChest",
                        "Switches chest rendering to static baked block models under Performance/Balanced",
                        (dir, ctx) -> editProperties(dir.resolve("fast-chest.properties"), "fast-chest.properties", Map.of(
                                "simplifiedChest", String.valueOf(ctx.pickBool(true, true, false))
                        ), null, "=")),

                spec("cullleaves", List.of("cullleaves"), "Cull Leaves",
                        "Enables inner leaf & root culling in Performance/Balanced; restores full leaves in Vanilla Look",
                        (dir, ctx) -> editJson(dir.resolve("cullleaves.json"), "cullleaves.json", root -> {
                            boolean on = ctx.pickBool(true, true, false);
                            int c = 0;
                            c += setBoolIfPresent(root, "enabled", on);
                            c += setBoolIfPresent(root, "cullRoots", on);
                            return c;
                        })),

                spec("optileaves", List.of("optileaves"), "OptiLeaves",
                        "Tunes leaf culling depth and disables debug logging",
                        (dir, ctx) -> editJson(dir.resolve("optileaves.json"), "optileaves.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "enabled", ctx.pickBool(true, true, false));
                            c += setIntIfPresent(root, "depth", ctx.pickInt(1, 2, 3));
                            c += setBoolIfPresent(root, "debug", false);
                            return c;
                        })),

                spec("dynamic_fps", List.of("dynamic_fps", "dynamicfps"), "Dynamic FPS",
                        "Caps background/unfocused and hidden window frame rates cleanly",
                        (dir, ctx) -> editJson(dir.resolve("dynamic_fps.json"), "dynamic_fps.json", root -> {
                            int c = 0;
                            c += setPathIntIfPresent(root, "states.unfocused.frame_rate_target", ctx.pickInt(10, 15, 20));
                            c += setPathIntIfPresent(root, "states.hidden.frame_rate_target", ctx.pickInt(1, 5, 10));
                            return c;
                        })),

                spec("exordium", List.of("exordium"), "Exordium",
                        "Tunes HUD/GUI decoupled rendering rate per preset",
                        (dir, ctx) -> editJson(dir.resolve("exordium.json"), "exordium.json", root ->
                                setIntIfPresent(root, "fps", ctx.pickInt(30, 45, 60)))),

                spec("gnetum", List.of("gnetum"), "Gnetum",
                        "Enables fast FBO blit and tunes HUD pass FPS cap",
                        (dir, ctx) -> editJson(dir.resolve("gnetum.json"), "gnetum.json", root -> {
                            int c = 0;
                            c += setPathStringIfPresent(root, "fastFboBlit.value", "ON");
                            c += setIntIfPresent(root, "maxFps", ctx.pickInt(45, 60, 60));
                            c += setIntIfPresent(root, "screenMaxFps", ctx.pickInt(20, 30, 60));
                            return c;
                        })),

                spec("entity_model_features", List.of("entity_model_features"), "Entity Model Features (EMF)",
                        "Disables model debug logging/exporting and tunes CEM update frequency",
                        (dir, ctx) -> editJson(dir.resolve("entity_model_features.json"), "entity_model_features.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "logModelCreationData", false);
                            c += setBoolIfPresent(root, "debugOnRightClick", false);
                            c += setBoolIfPresent(root, "automaticModelExporting", false);
                            c += setStringIfPresent(root, "modelUpdateFrequency", ctx.pick("Slow", "Average", "Fast"));
                            return c;
                        })),

                spec("entity_texture_features", List.of("entity_texture_features"), "Entity Texture Features (ETF)",
                        "Tunes ETF texture update frequency and emissive block entity pass",
                        (dir, ctx) -> editJson(dir.resolve("entity_texture_features.json"), "entity_texture_features.json", root -> {
                            int c = 0;
                            c += setStringIfPresent(root, "textureUpdateFrequency_V2", ctx.pick("Slow", "Average", "Fast"));
                            c += setBoolIfPresent(root, "enableEmissiveBlockEntities", ctx.pickBool(false, true, true));
                            return c;
                        })),

                spec("citresewn", List.of("citresewn"), "CIT Resewn",
                        "Widens item texture cache window and suppresses console warning spam",
                        (dir, ctx) -> editJson(dir.resolve("citresewn.json"), "citresewn.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "cache_ms", ctx.pickInt(200, 100, 50));
                            c += setBoolIfPresent(root, "mute_errors", true);
                            c += setBoolIfPresent(root, "mute_warns", true);
                            return c;
                        })),

                spec("continuity", List.of("continuity"), "Continuity",
                        "Tunes emissive connected-texture pass under Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("continuity.json"), "continuity.json", root ->
                                setBoolIfPresent(root, "emissive_textures", ctx.pickBool(false, true, true)))),

                spec("resolutionscaler", List.of("resolutionscaler"), "Resolution Scaler",
                        "Disables TAAU debug history and keeps adaptive disocclusion/motion heuristics on",
                        (dir, ctx) -> editJson(dir.resolve("resolutionscaler.json"), "resolutionscaler.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "taauDebugHistory", false);
                            c += setBoolIfPresent(root, "taauAdaptiveHistoryTrust", true);
                            c += setBoolIfPresent(root, "taauDisocclusion", true);
                            c += setBoolIfPresent(root, "taauEntityMotion", true);
                            c += setBoolIfPresent(root, "taauSmoothJitterOrder", true);
                            c += setBoolIfPresent(root, "voxyNativeLodDetail", true);
                            return c;
                        })),

                spec("gpu_booster", List.of("gpu_booster", "gpubooster"), "GPU Booster",
                        "Enables OpenGL DSA, constant cache, fast math & command caching safely",
                        (dir, ctx) -> editJson(dir.resolve("gpu_booster_config.json"), "gpu_booster_config.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "core_dsa", true);
                            c += setBoolIfPresent(root, "const_cache", true);
                            c += setBoolIfPresent(root, "fast_math", true);
                            c += setBoolIfPresent(root, "command_caching", true);
                            c += setBoolIfPresent(root, "remove_err_check", false);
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
        return new ModTweakSpec(id, modIds, displayName, ModCategory.ENGINE_AND_RENDER, summary, action);
    }
}
