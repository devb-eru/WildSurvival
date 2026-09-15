package com.lsc.corp.wsplugin.world;

/** Bounded Day 1 environment guarantee; never creates registered resources or gear. */
public final class StartSitePolicy {
    private StartSitePolicy() { }

    public static Guarantee guarantee(int visibleLogs, int visibleStone, int availableFiber,
                                      boolean foodSource) {
        if (visibleLogs < 0 || visibleStone < 0 || availableFiber < 0)
            throw new IllegalArgumentException("Negative candidate resource count");
        return new Guarantee(Math.max(0, 12 - visibleLogs), Math.max(0, 4 - availableFiber),
                Math.max(0, 8 - visibleStone), foodSource ? 0 : 3);
    }

    public static boolean complete(int logs, int stone, int fiber, boolean foodSource) {
        return logs >= 12 && stone >= 8 && fiber >= 4 && foodSource;
    }

    public static int score(int logs, int stone, int fiber, boolean foodSource) {
        return Math.min(12, logs) * 3 + Math.min(8, stone) * 2
                + Math.min(4, fiber) * 4 + (foodSource ? 5 : 0);
    }

    public record Guarantee(int logs, int string, int cobblestone, int bread) {
        public boolean needed() { return logs + string + cobblestone + bread > 0; }
    }
}
