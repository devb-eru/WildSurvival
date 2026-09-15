package com.lsc.corp.wsplugin.run;

/** Day-only logical wall clock; a whole-party absence cannot silently consume preparation time. */
public final class DayClockPolicy {
    private DayClockPolicy() { }

    public static boolean pause(RunSnapshot.DayState day, long wallNowEpochMs) {
        if (day.pausedAtEpochMs > 0L) return false;
        day.pausedAtEpochMs = Math.max(1L, wallNowEpochMs);
        return true;
    }

    public static long resume(RunSnapshot.DayState day, long wallNowEpochMs) {
        if (day.pausedAtEpochMs <= 0L) return 0L;
        long elapsed = Math.max(0L, wallNowEpochMs - day.pausedAtEpochMs);
        day.totalPausedMillis = Math.addExact(day.totalPausedMillis, elapsed);
        day.pausedAtEpochMs = 0L;
        day.lastActiveAtEpochMs = wallNowEpochMs;
        return elapsed;
    }

    public static long effectiveNow(RunSnapshot.DayState day, long wallNowEpochMs) {
        if (day == null) return wallNowEpochMs;
        long ongoing = day.pausedAtEpochMs > 0L
                ? Math.max(0L, wallNowEpochMs - day.pausedAtEpochMs) : 0L;
        return wallNowEpochMs - day.totalPausedMillis - ongoing;
    }

    public static long elapsedSinceStart(RunSnapshot.DayState day, long wallNowEpochMs) {
        return Math.max(0L, effectiveNow(day, wallNowEpochMs) - day.startedAtEpochMs);
    }
}
