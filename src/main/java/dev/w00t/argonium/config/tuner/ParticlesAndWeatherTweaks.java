package dev.w00t.argonium.config.tuner;

import java.util.List;
import java.util.Map;

import static dev.w00t.argonium.config.tuner.ConfigFormatEditors.*;

final class ParticlesAndWeatherTweaks {
    private ParticlesAndWeatherTweaks() {}

    static List<ModTweakSpec> specs() {
        return List.of(
                spec("particle_core", List.of("particle_core"), "Particle Core",
                        "Tunes particle sheet caps, render distance multiplier, aggressive culling & reduction chance",
                        (dir, ctx) -> {
                            var b = ctx.budget();
                            return editToml(dir.resolve("particle_core_config.toml"), "particle_core_config.toml", Map.of("", Map.of(
                                    "maxParticlesPerSheet", String.valueOf(b.particleMaxPerSheet()),
                                    "particleRenderDistanceMultiplier", Double.toString(b.particleDistMultiplier()),
                                    "cullingBehavior", "\"AGGRESSIVE\"",
                                    "reduceAllChance", Double.toString(b.particleReduceAllChance())
                            )));
                        }),

                spec("asyncparticles", List.of("asyncparticles"), "AsyncParticles",
                        "Enables parallel cleanup, particle light cache, weather async tick & GPU acceleration",
                        (dir, ctx) -> editJson(dir.resolve("asyncparticles").resolve("asyncparticles.json"),
                                "asyncparticles/asyncparticles.json", root -> {
                                    int c = 0;
                                    c += setPathIntIfPresent(root, "particle.particleLimit", ctx.pickInt(4096, 8192, 16384));
                                    c += setPathStringIfPresent(root, "particle.cleanupStrategy", "PARALLEL_WITH_TICK");
                                    c += setPathBoolIfPresent(root, "particle.particleLightCache", true);
                                    c += setPathBoolIfPresent(root, "particle.cullUnderwaterParticleType", true);
                                    c += setPathBoolIfPresent(root, "tick.tickWeatherAsync", true);
                                    c += setPathBoolIfPresent(root, "tick.deferredTextureTick", true);
                                    c += setPathBoolIfPresent(root, "rendering.gpuAcceleration", true);
                                    return c;
                                })),

                spec("particlerain", List.of("particlerain"), "Particle Rain",
                        "Caps rain/snow particle density, radius & vertical surface scan range",
                        (dir, ctx) -> TuneOutcome.merge(
                                editJson(dir.resolve("particlerain").resolve("config.json"),
                                        "particlerain/config.json", root -> {
                                            int c = 0;
                                            c += setPathIntIfPresent(root, "perf.particleAmount", ctx.pickInt(600, 1000, 1500));
                                            c += setPathIntIfPresent(root, "perf.particleDistance", ctx.pickInt(12, 16, 20));
                                            c += setPathIntIfPresent(root, "perf.surfaceRange", ctx.pickInt(64, 80, 100));
                                            return c;
                                        }),
                                editJson5(dir.resolve("particlerain.json5"), "particlerain.json5", Map.of(
                                        "maxParticleAmount", String.valueOf(ctx.pickInt(600, 1000, 1500)),
                                        "particleDensity", String.valueOf(ctx.pickInt(50, 80, 100)),
                                        "particleRadius", String.valueOf(ctx.pickInt(16, 20, 25))
                                ))
                        )),

                spec("particletweaks", List.of("particletweaks"), "Particle Tweaks",
                        "Trims heavy ambient cave-dust, flowing-fluid & cascade emitters in Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("particletweaks").resolve("config.json"),
                                "particletweaks/config.json", root -> {
                                    boolean keep = ctx.pickBool(false, true, true);
                                    int c = 0;
                                    c += setBoolIfPresent(root, "trailerCaveDust", keep);
                                    c += setBoolIfPresent(root, "trailerFlowingFluids", keep);
                                    c += setBoolIfPresent(root, "trailerCascades", keep);
                                    return c;
                                })),

                spec("particular", List.of("particular"), "Particular",
                        "Toggles high-frequency cave dust, cascade mist, footsteps, pollen & spores per profile",
                        (dir, ctx) -> {
                            String val = String.valueOf(ctx.pickBool(false, true, true));
                            return TuneOutcome.merge(
                                    editToml(dir.resolve("particular-common.toml"), "particular-common.toml", Map.of(
                                            "general.enabledEffects", Map.of(
                                                    "caveDust", val,
                                                    "cascadeMist", val,
                                                    "footstepDust", val,
                                                    "pollen", val,
                                                    "spores", val
                                            )
                                    )),
                                    editJson5(dir.resolve("particular.json5"), "particular.json5", Map.of(
                                            "caveDust", val,
                                            "cascadeMist", val,
                                            "footstepDust", val,
                                            "pollen", val,
                                            "spores", val
                                    ))
                            );
                        }),

                spec("fallingleaves", List.of("fallingleaves"), "Falling Leaves",
                        "Tunes leaf lifespan, spawn rate, snowflake rate & minimum clearance",
                        (dir, ctx) -> {
                            Map<String, String> desired = Map.of(
                                    "displayDebugData", "false",
                                    "leafLifespan", String.valueOf(ctx.pickInt(100, 160, 200)),
                                    "leafSpawnRate", String.valueOf(ctx.pickInt(5, 10, 20)),
                                    "snowflakeSpawnRate", String.valueOf(ctx.pickInt(8, 15, 30)),
                                    "minimumFreeSpaceBelow", String.valueOf(ctx.pickInt(2, 1, 1))
                            );
                            return TuneOutcome.merge(
                                    editJson(dir.resolve("fallingleaves.json"), "fallingleaves.json", root -> {
                                        int c = 0;
                                        c += setBoolIfPresent(root, "displayDebugData", false);
                                        c += setIntIfPresent(root, "leafLifespan", ctx.pickInt(100, 160, 200));
                                        c += setIntIfPresent(root, "leafSpawnRate", ctx.pickInt(5, 10, 20));
                                        c += setIntIfPresent(root, "snowflakeSpawnRate", ctx.pickInt(8, 15, 30));
                                        c += setIntIfPresent(root, "minimumFreeSpaceBelow", ctx.pickInt(2, 1, 1));
                                        return c;
                                    }),
                                    editJson5(dir.resolve("fallingleaves2.json"), "fallingleaves2.json", desired)
                            );
                        }),

                spec("effective", List.of("effective"), "Effective",
                        "Scales waterfall splash/cloud/mist density and skips first-tick water particle bursts",
                        (dir, ctx) -> editJson(dir.resolve("effective.json"), "effective.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "flowingWaterSplashingDensity", ctx.pickInt(20, 40, 50));
                            c += setDoubleIfPresent(root, "cascadeCloudDensity", ctx.pickDouble(1.0, 2.0, 2.5));
                            c += setDoubleIfPresent(root, "cascadeMistDensity", ctx.pickDouble(0.4, 0.8, 1.0));
                            c += setBoolIfPresent(root, "shouldFlowingWaterSpawnParticlesOnFirstTick", ctx.pickBool(false, false, true));
                            return c;
                        })),

                spec("effectual", List.of("effectual"), "Effectual",
                        "Trims breath steam, fire sparks & drip particles in Performance mode",
                        (dir, ctx) -> editJson(dir.resolve("effectual.json"), "effectual.json", root -> {
                            boolean keep = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setBoolIfPresent(root, "mouthSteam", keep);
                            c += setBoolIfPresent(root, "fireEntitySparks", keep);
                            c += setBoolIfPresent(root, "waterDrip", keep);
                            return c;
                        })),

                spec("wakes", List.of("wakes"), "Wakes",
                        "Tunes wake grid resolution and mob/item wake spawning overhead",
                        (dir, ctx) -> editJson(dir.resolve("wakes.json"), "wakes.json", root -> {
                            int c = 0;
                            c += setStringIfPresent(root, "wakeResolution", ctx.pick("EIGHT", "SIXTEEN", "SIXTEEN"));
                            c += setBoolIfPresent(root, "spawnParticles", ctx.pickBool(false, true, true));
                            c += setStringIfPresent(root, "mobSpawning", ctx.pick("DISABLED", "ONLY_SIMULATION", "ONLY_SIMULATION"));
                            c += setStringIfPresent(root, "itemSpawning", ctx.pick("DISABLED", "ONLY_SIMULATION", "ONLY_SIMULATION"));
                            return c;
                        })),

                spec("explosiveenhancement", List.of("explosiveenhancement"), "Explosive Enhancement",
                        "Tunes explosion spark size, shockwaves & underwater sparks",
                        (dir, ctx) -> editJson(dir.resolve("explosiveenhancement.json"), "explosiveenhancement.json", root -> {
                            boolean keep = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setDoubleIfPresent(root, "spark_size", ctx.pickDouble(3.0, 4.5, 5.3));
                            c += setBoolIfPresent(root, "show_shockwave", keep);
                            c += setBoolIfPresent(root, "show_underwater_sparks", keep);
                            return c;
                        })),

                spec("explosionoverhaul", List.of("explosionoverhaul"), "Explosion Overhaul",
                        "Enables explosion clustering and tunes dust/mist raycast frequency & spark multipliers",
                        (dir, ctx) -> TuneOutcome.merge(
                                editToml(dir.resolve("explosionoverhaul").resolve("explosionoverhaul-client.toml"),
                                        "explosionoverhaul/explosionoverhaul-client.toml", Map.of("", Map.of(
                                                "groundDustRaycastFrequency", String.valueOf(ctx.pickInt(16, 10, 10)),
                                                "groundMistRaycastFrequency", String.valueOf(ctx.pickInt(16, 10, 10)),
                                                "lineSparkAmountMultiplier", Double.toString(ctx.pickDouble(0.5, 0.85, 1.0)),
                                                "plasmaSmokeFrequency", Double.toString(ctx.pickDouble(0.15, 0.25, 0.25))
                                        ))),
                                editToml(dir.resolve("explosionoverhaul").resolve("explosionoverhaul-common.toml"),
                                        "explosionoverhaul/explosionoverhaul-common.toml", Map.of(
                                                "General", Map.of("enableExplosionClustering", "true")
                                        ))
                        )),

                spec("havingablast", List.of("havingablast"), "Having a Blast",
                        "Bounds explosion debris, pending block queue & visual intensity",
                        (dir, ctx) -> editJson(dir.resolve("havingablast.json"), "havingablast.json", root -> {
                            int c = 0;
                            c += setIntIfPresent(root, "maxDebris", ctx.pickInt(500, 1200, 2000));
                            c += setIntIfPresent(root, "maxPendingBlocks", ctx.pickInt(50000, 100000, 200000));
                            c += setIntIfPresent(root, "intensity", ctx.pickInt(60, 85, 100));
                            return c;
                        })),

                spec("visuality", List.of("visuality"), "Visuality",
                        "Toggles decorative slime, sparkle, soul & shiny armor particles per profile",
                        (dir, ctx) -> editJson(dir.resolve("visuality.json"), "visuality.json", root -> {
                            boolean keep = ctx.pickBool(false, true, true);
                            int c = 0;
                            c += setBoolIfPresent(root, "slime_enabled", keep);
                            c += setBoolIfPresent(root, "sparkle_enabled", keep);
                            c += setBoolIfPresent(root, "soul_enabled", keep);
                            c += setBoolIfPresent(root, "shiny_armor_enabled", keep);
                            return c;
                        })),

                spec("make_bubbles_pop", List.of("make_bubbles_pop"), "Make Bubbles Pop",
                        "Prevents out-of-water bubble rendering and caps active bubble particles",
                        (dir, ctx) -> editJson(dir.resolve("make_bubbles_pop.json"), "make_bubbles_pop.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "allow_bubbles_in_air", false);
                            c += setIntIfPresent(root, "bubble_particle_limit", ctx.pickInt(64, 128, 256));
                            return c;
                        })),

                spec("subtle_effects", List.of("subtle_effects"), "Subtle Effects",
                        "Enables particle culling in unloaded chunks and tunes particle render distance",
                        (dir, ctx) -> editToml(dir.resolve("subtle_effects").resolve("general.toml"),
                                "subtle_effects/general.toml", Map.of("", Map.of(
                                        "particleRenderDistance", String.valueOf(ctx.pickInt(24, 40, 64)),
                                        "enableParticleCulling", "true",
                                        "cullParticlesInUnloadedChunks", "true"
                                )))),

                spec("windy", List.of("windy"), "Windy",
                        "Requires sky visibility for wind emitters and scales wind spawn frequency",
                        (dir, ctx) -> editJson(dir.resolve("windy-config.json"), "windy-config.json", root -> {
                            int c = 0;
                            c += setBoolIfPresent(root, "windMustSeeSky", true);
                            c += setDoubleIfPresent(root, "windFrequency", ctx.pickDouble(0.5, 0.8, 1.0));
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
        return new ModTweakSpec(id, modIds, displayName, ModCategory.PARTICLES_AND_WEATHER, summary, action);
    }
}
