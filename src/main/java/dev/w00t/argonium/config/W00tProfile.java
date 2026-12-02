package dev.w00t.argonium.config;

public enum W00tProfile {
    BALANCED(
            "Balanced (Auto-Tuned)",
            "Plug & play auto-tuned: smooth 60Hz HUD cache, 30Hz minimap, safe entity/BE/server budgets & Vulkan mesh shaders",
            false,
            512, 15, 5, true,
            true, 60, 30,
            24, 96, 36.0, 32.0, 24.0, 24.0, 24.0, 40.0,
            100.0, 450,
            4, 2, 576.0,
            32, 144, 64.0, 40.0,
            256, 0.002f,
            64, 1.25, 0.5, 10, 5, 8,
            true, 20, 20, 64,
            256, 6, 9.0,
            40.0, 48.0, 48.0, 24.0, 8
    ),
    PERFORMANCE(
            "Performance",
            "Tighter entity/BE/minimap/HUD limits for max FPS & TPS in dense bases",
            false,
            512, 10, 5, true,
            true, 45, 20,
            16, 64, 25.0, 24.0, 18.0, 16.0, 16.0, 28.0,
            64.0, 300,
            6, 3, 324.0,
            20, 96, 49.0, 28.0,
            256, 0.005f,
            64, 1.5, 0.75, 15, 8, 6,
            true, 30, 30, 48,
            160, 8, 12.25,
            28.0, 32.0, 32.0, 16.0, 4
    ),
    ULTRA_SAFE(
            "Vanilla Parity (Zero Visual Loss)",
            "100% vanilla visuals & behavior: pure caching, prealloc, hidden-face culling & thread balance only",
            true,
            512, 20, 10, false,
            false, 60, 60,
            48, 160, 64.0, 48.0, 32.0, 36.0, 32.0, 56.0,
            256.0, 667,
            1, 1, 1024.0,
            64, 256, 100.0, 56.0,
            256, 0.001f,
            64, 1.0, 0.25, 6, 4, 12,
            false, 20, 15, 96,
            512, 4, 6.25,
            64.0, 160.0, 128.0, 64.0, 64
    );

    public final String displayName;
    public final String description;
    public final boolean strictVanillaParity;

    public final int uboInitCap;

    public final int unfocusedFps;
    public final int minimizedFps;
    public final boolean skipMinimizedWorld;

    public final boolean hudCache;
    public final int hudRefreshHz;
    public final int minimapRefreshHz;

    public final int maxCluster;
    public final int maxGlobal;
    public final double closeProtectDistSq;
    public final double itemMaxDist;
    public final double xpMaxDist;
    public final double shadowMaxDist;
    public final double nameTagMaxDist;
    public final double layerMaxDist;
    public final double itemSingleMeshDistSq;
    public final int animateTickIterations;
    public final int clientCulledMobTickInterval;
    public final int clientFarMobTickInterval;
    public final double clientFarMobTickDistSq;

    public final int beMaxCluster;
    public final int beMaxGlobal;
    public final double beCloseProtectDistSq;
    public final double beDecorMaxDist;

    public final int modelCullMaxElements;
    public final float audioMinVol;

    public final int crafterCacheSize;
    public final double itemMergeH;
    public final double itemMergeV;
    public final int itemMergeInterval;
    public final int arrowInterval;
    public final int maxCollisions;
    public final boolean villagerLobotomizer;
    public final int villagerInterval;
    public final int pathCooldown;
    public final int maxFallingPerChunk;
    public final int maxFluidTicksPerChunk;
    public final int pickupFailCooldown;
    public final double dropPreMergeRadiusSq;
    public final double cushionMaxDist;
    public final double groundedArrowMaxDist;
    public final double projectileParticleMaxDist;
    public final double anchorParticleMaxDist;
    public final int anchorAmbientPerTickCap;

    W00tProfile(
            String displayName,
            String description,
            boolean strictVanillaParity,
            int uboInitCap,
            int unfocusedFps,
            int minimizedFps,
            boolean skipMinimizedWorld,
            boolean hudCache,
            int hudRefreshHz,
            int minimapRefreshHz,
            int maxCluster,
            int maxGlobal,
            double closeProtectDistSq,
            double itemMaxDist,
            double xpMaxDist,
            double shadowMaxDist,
            double nameTagMaxDist,
            double layerMaxDist,
            double itemSingleMeshDistSq,
            int animateTickIterations,
            int clientCulledMobTickInterval,
            int clientFarMobTickInterval,
            double clientFarMobTickDistSq,
            int beMaxCluster,
            int beMaxGlobal,
            double beCloseProtectDistSq,
            double beDecorMaxDist,
            int modelCullMaxElements,
            float audioMinVol,
            int crafterCacheSize,
            double itemMergeH,
            double itemMergeV,
            int itemMergeInterval,
            int arrowInterval,
            int maxCollisions,
            boolean villagerLobotomizer,
            int villagerInterval,
            int pathCooldown,
            int maxFallingPerChunk,
            int maxFluidTicksPerChunk,
            int pickupFailCooldown,
            double dropPreMergeRadiusSq,
            double cushionMaxDist,
            double groundedArrowMaxDist,
            double projectileParticleMaxDist,
            double anchorParticleMaxDist,
            int anchorAmbientPerTickCap
    ) {
        this.displayName = displayName;
        this.description = description;
        this.strictVanillaParity = strictVanillaParity;
        this.uboInitCap = uboInitCap;
        this.unfocusedFps = unfocusedFps;
        this.minimizedFps = minimizedFps;
        this.skipMinimizedWorld = skipMinimizedWorld;
        this.hudCache = hudCache;
        this.hudRefreshHz = hudRefreshHz;
        this.minimapRefreshHz = minimapRefreshHz;
        this.maxCluster = maxCluster;
        this.maxGlobal = maxGlobal;
        this.closeProtectDistSq = closeProtectDistSq;
        this.itemMaxDist = itemMaxDist;
        this.xpMaxDist = xpMaxDist;
        this.shadowMaxDist = shadowMaxDist;
        this.nameTagMaxDist = nameTagMaxDist;
        this.layerMaxDist = layerMaxDist;
        this.itemSingleMeshDistSq = itemSingleMeshDistSq;
        this.animateTickIterations = animateTickIterations;
        this.clientCulledMobTickInterval = clientCulledMobTickInterval;
        this.clientFarMobTickInterval = clientFarMobTickInterval;
        this.clientFarMobTickDistSq = clientFarMobTickDistSq;
        this.beMaxCluster = beMaxCluster;
        this.beMaxGlobal = beMaxGlobal;
        this.beCloseProtectDistSq = beCloseProtectDistSq;
        this.beDecorMaxDist = beDecorMaxDist;
        this.modelCullMaxElements = modelCullMaxElements;
        this.audioMinVol = audioMinVol;
        this.crafterCacheSize = crafterCacheSize;
        this.itemMergeH = itemMergeH;
        this.itemMergeV = itemMergeV;
        this.itemMergeInterval = itemMergeInterval;
        this.arrowInterval = arrowInterval;
        this.maxCollisions = maxCollisions;
        this.villagerLobotomizer = villagerLobotomizer;
        this.villagerInterval = villagerInterval;
        this.pathCooldown = pathCooldown;
        this.maxFallingPerChunk = maxFallingPerChunk;
        this.maxFluidTicksPerChunk = maxFluidTicksPerChunk;
        this.pickupFailCooldown = pickupFailCooldown;
        this.dropPreMergeRadiusSq = dropPreMergeRadiusSq;
        this.cushionMaxDist = cushionMaxDist;
        this.groundedArrowMaxDist = groundedArrowMaxDist;
        this.projectileParticleMaxDist = projectileParticleMaxDist;
        this.anchorParticleMaxDist = anchorParticleMaxDist;
        this.anchorAmbientPerTickCap = anchorAmbientPerTickCap;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public W00tProfile next() {
        W00tProfile[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static W00tProfile parse(String raw) {
        if (raw == null) {
            return null;
        }
        String norm = raw.trim().toUpperCase().replace('-', '_');
        for (W00tProfile p : values()) {
            if (p.name().equals(norm)) {
                return p;
            }
        }
        return null;
    }
}
