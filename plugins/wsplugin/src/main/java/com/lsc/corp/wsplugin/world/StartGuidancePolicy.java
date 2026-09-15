package com.lsc.corp.wsplugin.world;

/** Pure, vanilla-client-readable directions for the first Day 1 preparation window. */
public final class StartGuidancePolicy {
    private StartGuidancePolicy() { }

    public static String direction(double fromX, double fromZ, int toX, int toZ) {
        double dx = toX + 0.5 - fromX;
        double dz = toZ + 0.5 - fromZ;
        if (Math.hypot(dx, dz) < 3.0) return "바로 근처";
        String eastWest = dx >= 0.0 ? "동" : "서";
        String northSouth = dz >= 0.0 ? "남" : "북";
        if (Math.abs(dx) >= Math.abs(dz) * 2.0) return eastWest + "쪽";
        if (Math.abs(dz) >= Math.abs(dx) * 2.0) return northSouth + "쪽";
        return northSouth + eastWest + "쪽";
    }

    public static int distanceBlocks(double fromX, double fromZ, int toX, int toZ) {
        return (int) Math.round(Math.hypot(toX + 0.5 - fromX, toZ + 0.5 - fromZ));
    }

    public static int remainingSeconds(long nowEpochMs, long pressureAtEpochMs) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE,
                (pressureAtEpochMs - nowEpochMs + 999L) / 1000L));
    }

    public static double preparationProgress(long nowEpochMs, long startedAtEpochMs,
                                             long pressureAtEpochMs) {
        long duration = Math.max(1L, pressureAtEpochMs - startedAtEpochMs);
        return Math.max(0.0, Math.min(1.0, (pressureAtEpochMs - nowEpochMs) / (double) duration));
    }
}
