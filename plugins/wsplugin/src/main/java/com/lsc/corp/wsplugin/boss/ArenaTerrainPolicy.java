package com.lsc.corp.wsplugin.boss;

public final class ArenaTerrainPolicy {
    private ArenaTerrainPolicy() {
    }

    public static Decision evaluate(Metrics metrics) {
        if (metrics == null) return Decision.rejected("TERRAIN_SCAN_MISSING");
        if (metrics.sampleCount() <= 0) return Decision.rejected("NO_GROUND_SAMPLES");
        if (metrics.platformRatio() < 0.60) return Decision.rejected("INSUFFICIENT_PLATFORM");
        if (metrics.connectedStakePaths() < metrics.requiredStakePaths()) {
            return Decision.rejected("STAKE_PATH_BLOCKED");
        }
        if (metrics.maximumStepHeight() > 4.0) return Decision.rejected("STEP_TOO_STEEP");
        if (metrics.liquidRatio() > 0.35) return Decision.rejected("TOO_MUCH_LIQUID");
        if (metrics.lavaRatio() > 0.10) return Decision.rejected("TOO_MUCH_LAVA");
        if (metrics.protectedOverlap()) return Decision.rejected("PROTECTED_AREA_OVERLAP");
        if (!metrics.bodyPassage()) return Decision.rejected("BOSS_PASSAGE_BLOCKED");
        String profile;
        if (metrics.liquidRatio() >= 0.20) profile = "WATER_RING";
        else if (metrics.heightRange() >= 6.0) profile = "HIGH_GROUND";
        else if (metrics.coverCount() >= 3) profile = "COVER_RICH";
        else if (metrics.coverCount() <= 2) profile = "COVER_SPARSE";
        else profile = "STANDARD";
        return new Decision(true, "OK", profile);
    }

    public record Metrics(int sampleCount, double platformRatio, int connectedStakePaths,
                          int requiredStakePaths, double maximumStepHeight, double heightRange, double liquidRatio,
                          double lavaRatio, boolean protectedOverlap, boolean bodyPassage,
                          int coverCount) {
    }

    public record Decision(boolean accepted, String reason, String terrainProfile) {
        private static Decision rejected(String reason) {
            return new Decision(false, reason, "");
        }
    }
}
