package com.lsc.corp.wsplugin.combat;

import java.util.List;
import java.util.Objects;

/** 초반 적 증강·변이를 회차 시드로 고정하고 수치 효과를 계산한다. */
public final class EnemyVariantPolicy {
    private EnemyVariantPolicy() { }

    public static String resolve(String requested, long runSeed, String encounterId,
                                 int spawnSlot, String lockedDay8Mutation) {
        if (requested == null || requested.isBlank()) return "";
        long stable = runSeed ^ Objects.hash(encounterId == null ? "" : encounterId, spawnSlot);
        return switch (requested) {
            case "SILVER_LOCKED_L3" -> List.of("EAUG-S-01", "EAUG-S-02", "EAUG-S-04")
                    .get(Math.floorMod(stable, 3));
            case "MUTATION_POOL_D8" -> (stable & 1L) == 0L ? "MUT_CARAPACE" : "MUT_SKITTER";
            case "MUTATION_ALTERNATE_D9" -> "MUT_CARAPACE".equals(lockedDay8Mutation)
                    ? "MUT_SKITTER" : "MUT_CARAPACE";
            default -> requested;
        };
    }

    public static int telegraphTicks(int baseTicks, String augmentId) {
        return "EAUG-S-02".equals(augmentId) ? Math.max(6, baseTicks - 1) : baseTicks;
    }

    public static double guardImpact(double base, String augmentId) {
        return "EAUG-S-04".equals(augmentId) ? base * 1.12 : base;
    }

    public record CarapaceState(String lastAxis, int consecutiveHits,
                                String resistedAxis, long resistedUntilEpochMs) { }
    public record CarapaceResult(double damageMultiplier, CarapaceState next) { }

    public static CarapaceResult carapace(CarapaceState state, String axis, long nowEpochMs) {
        CarapaceState current = state == null ? new CarapaceState("", 0, "", 0L) : state;
        boolean resisting = axis.equals(current.resistedAxis()) && nowEpochMs < current.resistedUntilEpochMs();
        String resistedAxis = current.resistedAxis();
        long resistedUntil = current.resistedUntilEpochMs();
        if (!resistedAxis.isBlank() && !axis.equals(resistedAxis)) {
            resistedAxis = "";
            resistedUntil = 0L;
        }
        int consecutive = axis.equals(current.lastAxis()) ? current.consecutiveHits() + 1 : 1;
        if (consecutive >= 3) {
            resistedAxis = axis;
            resistedUntil = nowEpochMs + 4_000L;
            consecutive = 0;
        }
        return new CarapaceResult(resisting ? 0.80 : 1.0,
                new CarapaceState(axis, consecutive, resistedAxis, resistedUntil));
    }
}
