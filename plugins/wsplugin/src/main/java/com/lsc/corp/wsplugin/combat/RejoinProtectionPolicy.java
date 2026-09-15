package com.lsc.corp.wsplugin.combat;

/** One non-aggressive escape window per minute; reconnect spam cannot keep a player invulnerable. */
public final class RejoinProtectionPolicy {
    public static final long DURATION_MILLIS = 5_000L;
    public static final long COOLDOWN_MILLIS = 60_000L;

    private RejoinProtectionPolicy() { }

    public static boolean canActivate(String lifeState, long previousActivationAtEpochMs,
                                      long nowEpochMs) {
        return "ACTIVE".equals(lifeState) && nowEpochMs > 0L
                && (previousActivationAtEpochMs <= 0L
                || nowEpochMs - previousActivationAtEpochMs >= COOLDOWN_MILLIS);
    }

    public static boolean active(long untilEpochMs, long nowEpochMs) {
        return untilEpochMs > nowEpochMs;
    }
}
