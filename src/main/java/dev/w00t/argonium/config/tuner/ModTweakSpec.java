package dev.w00t.argonium.config.tuner;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

public record ModTweakSpec(
        String id,
        List<String> modIds,
        String displayName,
        ModCategory category,
        String summary,
        ModTweakAction action
) {
    @FunctionalInterface
    public interface ModTweakAction {
        TuneOutcome tune(Path configDir, TuneContext ctx);
    }

    public boolean isLoaded(Predicate<String> checker) {
        if (checker == null) {
            return false;
        }
        for (String modId : modIds) {
            if (checker.test(modId)) {
                return true;
            }
        }
        return false;
    }
}
