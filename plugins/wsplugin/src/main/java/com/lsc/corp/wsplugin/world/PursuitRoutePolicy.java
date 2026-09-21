package com.lsc.corp.wsplugin.world;

public final class PursuitRoutePolicy {
    public static final long BLOCKED_CONFIRMATION_MILLIS = 3_000L;

    private PursuitRoutePolicy() {
    }

    public static Decision evaluate(long now, boolean anyRouteOpen, long blockedProbeStartedAt,
                                    boolean alreadyBlocked) {
        if (alreadyBlocked) return new Decision(blockedProbeStartedAt, true);
        if (anyRouteOpen) return new Decision(0L, false);
        long started = blockedProbeStartedAt > 0L ? blockedProbeStartedAt : now;
        return new Decision(started, now - started >= BLOCKED_CONFIRMATION_MILLIS);
    }

    public record Decision(long blockedProbeStartedAt, boolean blocked) {
    }
}
