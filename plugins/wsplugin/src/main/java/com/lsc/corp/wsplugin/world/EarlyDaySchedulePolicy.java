package com.lsc.corp.wsplugin.world;

/** Authoritative Day 1~9 activity -> warning -> pressure timing from EVENT-DATA-001. */
public final class EarlyDaySchedulePolicy {
    private EarlyDaySchedulePolicy() { }

    public enum Phase { ACTIVITY, WARNING, PRESSURE, ENDED }

    public record Timeline(long startedAt, long warningAt, long pressureAt, long pressureEndsAt) { }

    public static Timeline timeline(long startedAt, long activityMillis,
                                    long warningMillis, long pressureMillis) {
        if (activityMillis < 1L || warningMillis < 1L || pressureMillis < 1L) {
            throw new IllegalArgumentException("Every early Day phase must be positive");
        }
        long warningAt = Math.addExact(startedAt, activityMillis);
        long pressureAt = Math.addExact(warningAt, warningMillis);
        return new Timeline(startedAt, warningAt, pressureAt, Math.addExact(pressureAt, pressureMillis));
    }

    public static Phase phase(Timeline timeline, long now) {
        if (now < timeline.warningAt()) return Phase.ACTIVITY;
        if (now < timeline.pressureAt()) return Phase.WARNING;
        if (now < timeline.pressureEndsAt()) return Phase.PRESSURE;
        return Phase.ENDED;
    }

    public static long nextBoundary(Timeline timeline, long now) {
        return switch (phase(timeline, now)) {
            case ACTIVITY -> timeline.warningAt();
            case WARNING -> timeline.pressureAt();
            case PRESSURE, ENDED -> timeline.pressureEndsAt();
        };
    }
}
