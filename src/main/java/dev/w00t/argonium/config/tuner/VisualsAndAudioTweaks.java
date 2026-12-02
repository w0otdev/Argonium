package dev.w00t.argonium.config.tuner;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.Map;

import static dev.w00t.argonium.config.tuner.ConfigFormatEditors.*;

final class VisualsAndAudioTweaks {
    private VisualsAndAudioTweaks() {}

    static List<ModTweakSpec> specs() {
        return List.of(
                visual("lambdynlights", List.of("lambdynlights"), "LambDynamicLights",
                        "Tunes quality mode, culling scheduler, adaptive ticking & background sleep",
                        (dir, ctx) -> editToml(dir.resolve("lambdynlights.toml"), "lambdynlights.toml", Map.of(
                                "", Map.of(
                                        "mode", ctx.pick("\"fastest\"", "\"fast\"", "\"fancy\""),
                                        "chunk_rebuild_scheduler", "\"culling\""
                                ),
                                "adaptive_ticking", Map.of(
                                        "slow", String.valueOf(ctx.pickInt(8, 5, 5)),
                                        "slower", String.valueOf(ctx.pickInt(12, 8, 8)),
                                        "background_sleep", "true"
                                )
                        ))),

                visual("bettergrass", List.of("bettergrass", "bettergrassify"), "BetterGrassify",
                        "Selects FAST vs FANCY grass edges per preset and enforces resource pack compatibility",
                        (dir, ctx) -> {
                            String mode = ctx.pick("FAST", "FANCY", "FANCY");
                            return TuneOutcome.merge(
                                    editJson(dir.resolve("bettergrass.json"), "bettergrass.json", root -> {
                                        int c = 0;
                                        c += setPathStringIfPresent(root, "general.betterGrassMode", mode);
                                        c += setPathBoolIfPresent(root, "general.resourcePackCompatibilityMode", true);
                                        return c;
                                    }),
                                    editJson5(dir.resolve("bettergrass.json5"), "bettergrass.json5", Map.of(
                                            "betterGrassMode", "\"" + mode + "\"",
                                            "resourcePackCompatibilityMode", "true"
                                    ))
                            );
                        }),

                visual("betterclouds", List.of("betterclouds"), "Better Clouds",
                        "Enables persistent buffers, frustum culling, sampler caching & tunes cloud chunk size",
                        (dir, ctx) -> editJson(dir.resolve("betterclouds-v1.json"), "betterclouds-v1.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "usePersistentBuffers", true);
                            c += setBoolIfPresent(root, "useFrustumCulling", true);
                            c += setBoolIfPresent(root, "useSamplerCaching", true);
                            c += setIntIfPresent(root, "chunkSize", ctx.pickInt(64, 32, 32));
                            c += setDoubleIfPresent(root, "samplingScale", ctx.pickDouble(0.75, 1.0, 1.0));
                            c += setBoolIfPresent(root, "cloudsDisabledMessageEnabled", false);
                            return c;
                        })),

                visual("fabricskyboxes", List.of("fabricskyboxes"), "FabricSkyBoxes",
                        "Disables skybox debug mode and debug HUD overlay",
                        (dir, ctx) -> editJson(dir.resolve("fabricskyboxes-config.json"), "fabricskyboxes-config.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "generalSettings.debugMode", false);
                            c += setPathBoolIfPresent(root, "generalSettings.debugHud", false);
                            return c;
                        })),

                visual("skyboxify", List.of("skyboxify"), "Skyboxify",
                        "Disables debug overlays/eager preloading and tunes texture filtering",
                        (dir, ctx) -> editJson(dir.resolve("skyboxify.json"), "skyboxify.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "debug", false);
                            c += setBoolIfPresent(root, "preloadTextures", false);
                            c += setStringIfPresent(root, "filteringMode", ctx.pick("NEAREST", "NEAREST", "LINEAR"));
                            return c;
                        })),

                visual("smoothskies", List.of("smoothskies"), "Smooth Skies",
                        "Tunes sky dome tessellation distance per preset",
                        (dir, ctx) -> editJson(dir.resolve("smoothskies.json"), "smoothskies.json", root ->
                                setIntIfPresent(root, "distance", ctx.pickInt(64, 96, 128)))),

                visual("simplefog", List.of("simplefog"), "Simple Fog Control",
                        "Sanitizes inverted or extreme overworld fog bounds that break visibility & culling",
                        (dir, ctx) -> editJson(dir.resolve("simplefog.json"), "simplefog.json", root -> {
                            JsonElement startEl = root.get("overworldStart");
                            JsonElement endEl = root.get("overworldEnd");
                            if (startEl == null || endEl == null
                                    || !startEl.isJsonPrimitive() || !endEl.isJsonPrimitive()) {
                                return 0;
                            }
                            double start = startEl.getAsDouble();
                            double end = endEl.getAsDouble();
                            if (!Double.isFinite(start) || !Double.isFinite(end)
                                    || (start > end && Math.max(Math.abs(start), Math.abs(end)) > 1.0e8)) {
                                root.addProperty("overworldStart", 100_000.0);
                                root.addProperty("overworldEnd", 110_000.0);
                                return 2;
                            }
                            return 0;
                        })),

                visual("blur", List.of("blur"), "Blur+",
                        "Reduces in-game blur cost in Performance mode and keeps title screen/ID overlay clean",
                        (dir, ctx) -> editJson(dir.resolve("blur.json"), "blur.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "reduceInGameBlur", ctx.pickBool(true, false, false));
                            c += setBoolIfPresent(root, "blurTitleScreen", false);
                            c += setBoolIfPresent(root, "showScreenID", false);
                            return c;
                        })),

                visual("blurperfected", List.of("blurperfected"), "Blur Perfected",
                        "Tunes container blur pass and fade duration per preset",
                        (dir, ctx) -> editJson(dir.resolve("blurperfected.json"), "blurperfected.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "blurContainers", ctx.pickBool(false, true, true));
                            c += setBoolIfPresent(root, "blurTitleScreen", false);
                            c += setIntIfPresent(root, "fadeTimeMillis", ctx.pickInt(150, 250, 300));
                            return c;
                        })),

                visual("motionblur", List.of("motionblur"), "Motion Blur",
                        "Pauses motion blur shader pass inside inventory & pause menus",
                        (dir, ctx) -> editJson(dir.resolve("motionblur.json"), "motionblur.json", root ->
                                setBoolIfPresent(root, "pauseInGuis", true))),

                visual("chunksfadein", List.of("chunksfadein"), "Chunks Fade In",
                        "Shortens chunk pop-in animation duration and toggles fade pass per preset",
                        (dir, ctx) -> editProperties(dir.resolve("chunksfadein.properties"), "chunksfadein.properties", Map.of(
                                "animation-time", ctx.pick("0.8", "1.5", "2.5"),
                                "fade-enabled", String.valueOf(ctx.pickBool(false, true, true))
                        ), null, " = ")),

                visual("enhancedvisuals", List.of("enhancedvisuals"), "EnhancedVisuals",
                        "Disables damage debug telemetry and enables blur shader compatibility fix",
                        (dir, ctx) -> editJson(dir.resolve("enhancedvisuals-client.json"), "enhancedvisuals-client.json", root -> {
                            int c = 0;
                            c += setPathBoolIfPresent(root, "general.enableDamageDebug", false);
                            c += setPathBoolIfPresent(root, "general.fixBlurShader", true);
                            return c;
                        })),

                visual("cubes-without-borders", List.of("cubes-without-borders"), "Cubes Without Borders",
                        "Ensures borderless fullscreen mode for instant alt-tab without GPU mode switches",
                        (dir, ctx) -> editJson(dir.resolve("cubes-without-borders.json"), "cubes-without-borders.json", root -> {
                            int c = 0;
                            c += setStringIfPresent(root, "fullscreenMode", "BORDERLESS");
                            c += setStringIfPresent(root, "preferredFullscreenMode", "BORDERLESS");
                            return c;
                        })),

                visual("vulkanmod", List.of("vulkanmod"), "VulkanMod",
                        "Enables indirect draw, unique opaque layer, entity culling & coordinates builder threads",
                        (dir, ctx) -> editJson(dir.resolve("vulkanmod_settings.json"), "vulkanmod_settings.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "indirectDraw", true);
                            c += setBoolIfPresent(root, "uniqueOpaqueLayer", true);
                            c += setBoolIfPresent(root, "entityCulling", true);
                            c += setIntIfPresent(root, "builderThreads", ctx.budget().sodiumThreads());
                            return c;
                        })),

                audio("sound_physics_remastered", List.of("sound_physics_remastered", "soundphysics"),
                        "Sound Physics Remastered",
                        "Skips ambient sound raycasts and scales reverb/occlusion ray counts per preset",
                        (dir, ctx) -> editProperties(
                                dir.resolve("sound_physics_remastered").resolve("soundphysics.properties"),
                                "sound_physics_remastered/soundphysics.properties",
                                Map.of(
                                        "evaluate_ambient_sounds", "false",
                                        "environment_evaluation_ray_count", String.valueOf(ctx.pickInt(16, 24, 32)),
                                        "environment_evaluation_ray_bounces", String.valueOf(ctx.pickInt(2, 3, 4)),
                                        "max_occlusion_rays", String.valueOf(ctx.pickInt(8, 12, 16))
                                ),
                                null,
                                "="
                        )),

                audio("soundphysicsperfected", List.of("soundphysicsperfected", "sound_physics_perfected"),
                        "Sound Physics Perfected",
                        "Tunes ray cast count, bounce count, processing range, tick rate & UI FX skip",
                        (dir, ctx) -> editJson5(dir.resolve("SoundPhysicsPerfected.json5"), "SoundPhysicsPerfected.json5", Map.of(
                                "raysCast", String.valueOf(ctx.pickInt(96, 144, 200)),
                                "raysBounced", String.valueOf(ctx.pickInt(2, 3, 3)),
                                "procRange", String.valueOf(ctx.pickInt(128, 160, 200)),
                                "tickRate", String.valueOf(ctx.pickInt(15, 12, 10)),
                                "maxSounds", String.valueOf(ctx.pickInt(64, 80, 100)),
                                "debug", "\"OFF\"",
                                "disableFXOnUI", String.valueOf(ctx.pickBool(true, true, false))
                        ))),

                audio("dsurround", List.of("dsurround"), "Dynamic Surroundings",
                        "Enables sound pruning/retry throttling, tunes reverb rays & discards non-client plays",
                        (dir, ctx) -> editJson(dir.resolve("dsurround").resolve("dsurround.json"),
                                "dsurround/dsurround.json", root -> {
                                    int c = 0;
                                    c += setPathBoolIfPresent(root, "soundSystem.enableSoundPruning", true);
                                    c += setPathBoolIfPresent(root, "soundSystem.throttleDeviceRetries", true);
                                    c += setPathIntIfPresent(root, "soundSystem.cullInterval", ctx.pickInt(30, 20, 20));
                                    c += setPathIntIfPresent(root, "enhancedSounds.reverbRays", ctx.pickInt(16, 24, 32));
                                    c += setPathIntIfPresent(root, "enhancedSounds.reverbBounces", ctx.pickInt(2, 3, 4));
                                    c += setPathIntIfPresent(root, "enhancedSounds.reverbRayTraceDistance", ctx.pickInt(64, 96, 128));
                                    c += setPathBoolIfPresent(root, "soundOptions.discardNonClientSoundPlays", true);
                                    c += setPathBoolIfPresent(root, "soundOptions.logStacktraceWhenDiscarding", false);
                                    return c;
                                })),

                audio("presencefootsteps", List.of("presencefootsteps"), "Presence Footsteps",
                        "Disables debug visualiser and caps max stepping entities tracked per tick",
                        (dir, ctx) -> editJson5(dir.resolve("presencefootsteps").resolve("userconfig.json"),
                                "presencefootsteps/userconfig.json", Map.of(
                                        "debug.visualiser", "false",
                                        "performance.maxSteppingEntities", String.valueOf(ctx.pickInt(24, 36, 50))
                                ))),

                audio("ambientsounds", List.of("ambientsounds"), "AmbientSounds",
                        "Tunes block-environment scan step batch size per tick",
                        (dir, ctx) -> editJson(dir.resolve("ambientsounds-client.json"), "ambientsounds-client.json", root ->
                                setPathIntIfPresent(root, "general.scanStepAmount", ctx.pickInt(64, 100, 100)))),

                audio("rsls", List.of("rsls"), "Raise Sound Limit Simplified",
                        "Balances OpenAL source & streaming channel caps to avoid mixer overhead",
                        (dir, ctx) -> editProperties(dir.resolve("rsls.properties"), "rsls.properties", Map.of(
                                "maxSourcesCount", String.valueOf(ctx.pickInt(256, 384, 512)),
                                "maxStreamingSources", String.valueOf(ctx.pickInt(8, 8, 12))
                        ), null, "=")),

                audio("soundculling", List.of("soundculling", "sound_culling"), "Sound Culling",
                        "Prioritizes player/directional sounds, disables debug logs & tunes per-region caps",
                        (dir, ctx) -> editJson(dir.resolve("soundculling.json"), "soundculling.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "debugLogging", false);
                            c += setBoolIfPresent(root, "directionalPriority", true);
                            c += setBoolIfPresent(root, "distancePriority", true);
                            c += setBoolIfPresent(root, "protectPlayerSounds", true);
                            c += setIntIfPresent(root, "maxTotalPerRegion", ctx.pickInt(6, 8, 12));
                            return c;
                        })),

                audio("extremesoundmuffler", List.of("extremesoundmuffler"), "Extreme Sound Muffler",
                        "Keeps blacklisted UI/music/ambient sounds excluded from the live ALL list",
                        (dir, ctx) -> editJson5(dir.resolve("extremesoundmuffler.json5"), "extremesoundmuffler.json5", Map.of(
                                "General settings.lawfulAllList", "false"
                        ))),

                audio("auditory", List.of("auditory"), "Auditory Continued",
                        "Trims high-frequency leaf/plant block sounds under Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("auditory.json"), "auditory.json", root -> {
                            boolean keep = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setPathBoolIfPresent(root, "block_sounds.blockSoundsConfig.leafSounds", keep);
                            c += setPathBoolIfPresent(root, "block_sounds.blockSoundsConfig.plantSounds", keep);
                            return c;
                        })),

                audio("soundify-reborn", List.of("soundify-reborn", "soundify"), "Soundify",
                        "Disables join suggestion chat prompt overhead",
                        (dir, ctx) -> editJson(dir.resolve("soundify-reborn.json"), "soundify-reborn.json", root ->
                                setBoolIfPresent(root, "showJoinSuggestion", false))),

                audio("coolrain", List.of("coolrain"), "CoolRain",
                        "Toggles extra thunder/evaporation sound passes per preset",
                        (dir, ctx) -> editJson(dir.resolve("coolrain.json"), "coolrain.json", root -> {
                            boolean keep = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setBoolIfPresent(root, "additionalThunderSounds", keep);
                            c += setBoolIfPresent(root, "evaporativeSounds", keep);
                            return c;
                        }))
        );
    }

    private static ModTweakSpec visual(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.LIGHTING_AND_SKY, summary, action);
    }

    private static ModTweakSpec audio(
            String id,
            List<String> modIds,
            String displayName,
            String summary,
            ModTweakSpec.ModTweakAction action
    ) {
        return new ModTweakSpec(id, modIds, displayName, ModCategory.AUDIO_AND_AMBIENCE, summary, action);
    }
}
