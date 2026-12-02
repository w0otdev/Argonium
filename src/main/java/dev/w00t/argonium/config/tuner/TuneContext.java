package dev.w00t.argonium.config.tuner;

import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tProfile;

import java.util.Objects;
import java.util.function.Predicate;

public final class TuneContext {
    private final W00tProfile profile;
    private final CompanionConfigTuner.HardwareBudget budget;
    private final int logicalProcessors;
    private final Predicate<String> isModLoaded;

    public TuneContext(
            W00tProfile profile,
            CompanionConfigTuner.HardwareBudget budget,
            int logicalProcessors,
            Predicate<String> isModLoaded
    ) {
        this.profile = profile != null ? profile : W00tProfile.BALANCED;
        this.budget = Objects.requireNonNull(budget, "budget");
        this.logicalProcessors = Math.max(2, logicalProcessors);
        this.isModLoaded = Objects.requireNonNull(isModLoaded, "isModLoaded");
    }

    public W00tProfile profile() {
        return profile;
    }

    public CompanionConfigTuner.HardwareBudget budget() {
        return budget;
    }

    public int logicalProcessors() {
        return logicalProcessors;
    }

    public int physicalCores() {
        return Math.max(2, logicalProcessors / 2);
    }

    public int scalableLuxThreads() {
        return Math.clamp(physicalCores() / 2, 1, 4);
    }

    public int distantHorizonsThreads() {
        return Math.clamp(physicalCores() / 2, 1, 6);
    }

    public int voxyThreads() {
        return Math.clamp(physicalCores() / 2, 1, 6);
    }

    public int workerMainThreads() {
        return Math.clamp(logicalProcessors - 2, 2, 12);
    }

    public int dashLoaderThreads() {
        return Math.clamp(physicalCores(), 2, 8);
    }

    public int audioWorkerThreads() {
        return Math.clamp(physicalCores() / 4, 1, 2);
    }

    public <T> T pick(T perf, T balanced, T ultraSafe) {
        return switch (profile) {
            case PERFORMANCE -> perf;
            case BALANCED -> balanced;
            case ULTRA_SAFE -> ultraSafe;
        };
    }

    public int pickInt(int perf, int balanced, int ultraSafe) {
        return switch (profile) {
            case PERFORMANCE -> perf;
            case BALANCED -> balanced;
            case ULTRA_SAFE -> ultraSafe;
        };
    }

    public double pickDouble(double perf, double balanced, double ultraSafe) {
        return switch (profile) {
            case PERFORMANCE -> perf;
            case BALANCED -> balanced;
            case ULTRA_SAFE -> ultraSafe;
        };
    }

    public boolean pickBool(boolean perf, boolean balanced, boolean ultraSafe) {
        return switch (profile) {
            case PERFORMANCE -> perf;
            case BALANCED -> balanced;
            case ULTRA_SAFE -> ultraSafe;
        };
    }

    public boolean isModLoaded(String modId) {
        return modId != null && isModLoaded.test(modId);
    }

    public boolean isAnyLoaded(String... modIds) {
        if (modIds == null) {
            return false;
        }
        for (String id : modIds) {
            if (isModLoaded(id)) {
                return true;
            }
        }
        return false;
    }
}
