package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;

/** Maps one logical Season Day onto one complete Minecraft sky cycle. */
public final class SeasonWorldTimePolicy {
    public static final long DAWN = 23_000L;
    public static final long SUNSET = 12_000L;
    public static final long NIGHT = 13_000L;

    private SeasonWorldTimePolicy() { }

    public static long minecraftTime(RunSnapshot.DayState day, long wallNowEpochMs) {
        if (day == null || day.startedAtEpochMs <= 0L) return DAWN;
        long now = DayClockPolicy.effectiveNow(day, wallNowEpochMs);
        long activityEnd = day.warningStartedAtEpochMs;
        long warningEnd = day.pressureStartedAtEpochMs;
        long pressureEnd = day.pressureEndsAtEpochMs;
        if (activityEnd <= day.startedAtEpochMs || warningEnd <= activityEnd
                || pressureEnd <= warningEnd) return DAWN;
        if (now < activityEnd) {
            // 23,000 -> 24,000 -> 12,000: the next Day begins at predawn without a sky jump.
            return interpolate(DAWN, SUNSET + 24_000L,
                    day.startedAtEpochMs, activityEnd, now) % 24_000L;
        }
        if (now < warningEnd) {
            return interpolate(SUNSET, NIGHT, activityEnd, warningEnd, now);
        }
        if (now < pressureEnd) {
            return interpolate(NIGHT, DAWN, warningEnd, pressureEnd, now);
        }
        // A boss or unresolved encounter extends the night; it cannot silently start a new Day.
        return DAWN;
    }

    private static long interpolate(long from, long to, long start, long end, long now) {
        long elapsed = Math.max(0L, Math.min(now - start, end - start));
        return from + (to - from) * elapsed / (end - start);
    }
}
