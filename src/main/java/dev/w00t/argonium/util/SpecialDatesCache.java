package dev.w00t.argonium.util;

import java.time.MonthDay;

public final class SpecialDatesCache {
    private static final long REFRESH_MS = 60_000L;
    private static volatile long lastCheckMs;
    private static volatile MonthDay cachedDay;

    private SpecialDatesCache() {}

    public static MonthDay dayNow() {
        long now = System.currentTimeMillis();
        MonthDay day = cachedDay;
        if (day == null || (now - lastCheckMs) >= REFRESH_MS) {
            day = MonthDay.now();
            cachedDay = day;
            lastCheckMs = now;
        }
        return day;
    }
}
