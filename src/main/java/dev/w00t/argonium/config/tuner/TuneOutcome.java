package dev.w00t.argonium.config.tuner;

import java.util.ArrayList;
import java.util.List;

public record TuneOutcome(
        boolean configFound,
        int filesChanged,
        int keysChanged,
        List<String> changedFiles
) {
    private static final TuneOutcome NOT_FOUND = new TuneOutcome(false, 0, 0, List.of());
    private static final TuneOutcome FOUND_UNCHANGED = new TuneOutcome(true, 0, 0, List.of());

    public static TuneOutcome notFound() {
        return NOT_FOUND;
    }

    public static TuneOutcome foundUnchanged() {
        return FOUND_UNCHANGED;
    }

    public static TuneOutcome of(String fileLabel, int keysChanged) {
        if (keysChanged <= 0) {
            return FOUND_UNCHANGED;
        }
        return new TuneOutcome(true, 1, keysChanged, List.of(fileLabel));
    }

    public static TuneOutcome merge(TuneOutcome... outcomes) {
        boolean found = false;
        int files = 0;
        int keys = 0;
        List<String> changed = new ArrayList<>();
        for (TuneOutcome o : outcomes) {
            if (o == null) {
                continue;
            }
            if (o.configFound()) {
                found = true;
            }
            files += o.filesChanged();
            keys += o.keysChanged();
            if (!o.changedFiles().isEmpty()) {
                changed.addAll(o.changedFiles());
            }
        }
        if (!found) {
            return NOT_FOUND;
        }
        if (files == 0 && keys == 0) {
            return FOUND_UNCHANGED;
        }
        return new TuneOutcome(true, files, keys, List.copyOf(changed));
    }
}
