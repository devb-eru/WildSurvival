package com.lsc.corp.wsplugin.world;

public final class PressureControlPolicy {
    public static final long REQUIRED_CONTINUOUS_CONTROL_MILLIS = 5_000L;

    private PressureControlPolicy() {
    }

    public static Decision evaluate(long now, boolean hardControlled, long startedAt) {
        if (!hardControlled) return new Decision(0L, false);
        long start = startedAt > 0L ? startedAt : now;
        return new Decision(start, now - start >= REQUIRED_CONTINUOUS_CONTROL_MILLIS);
    }

    public record Decision(long startedAt, boolean completed) {
    }
}
