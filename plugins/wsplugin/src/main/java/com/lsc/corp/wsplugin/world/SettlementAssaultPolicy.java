package com.lsc.corp.wsplugin.world;

public final class SettlementAssaultPolicy {
    public static final long UNATTENDED_GRACE_MILLIS = 6_000L;
    public static final long DAMAGE_INTERVAL_MILLIS = 2_000L;
    public static final double DAMAGE_MAX_HP_FRACTION = 0.03;
    public static final double DEFENDER_RADIUS = 12.0;

    private SettlementAssaultPolicy() {
    }

    public static Decision evaluate(long now, boolean activeEnemyPresent, boolean defenderPresent,
                                    long unattendedSince, long lastDamageAt) {
        if (!activeEnemyPresent || defenderPresent) return new Decision(0L, lastDamageAt, false);
        long since = unattendedSince > 0L ? unattendedSince : now;
        boolean graceElapsed = now - since >= UNATTENDED_GRACE_MILLIS;
        boolean intervalElapsed = lastDamageAt <= 0L || now - lastDamageAt >= DAMAGE_INTERVAL_MILLIS;
        return new Decision(since, lastDamageAt, graceElapsed && intervalElapsed);
    }

    public static double damage(double maximumHp) {
        return Math.max(0.0, maximumHp) * DAMAGE_MAX_HP_FRACTION;
    }

    public record Decision(long unattendedSince, long lastDamageAt, boolean damage) {
    }
}
