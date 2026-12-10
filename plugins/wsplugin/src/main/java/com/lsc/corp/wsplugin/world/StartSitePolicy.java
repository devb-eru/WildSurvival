package com.lsc.corp.wsplugin.world;

/** Bounded Day 1 environment guarantee; never creates registered resources or gear. */
public final class StartSitePolicy {
    private StartSitePolicy() { }

    public static Guarantee guarantee(int visibleLogs, int visibleStone, int availableFiber,
                                      boolean foodSource) {
        return forPartySize(1).guarantee(visibleLogs, visibleStone, availableFiber, foodSource);
    }

    public static boolean complete(int logs, int stone, int fiber, boolean foodSource) {
        return forPartySize(1).complete(logs, stone, fiber, foodSource);
    }

    public static int score(int logs, int stone, int fiber, boolean foodSource) {
        return forPartySize(1).score(logs, stone, fiber, foodSource);
    }

    public static Requirements forPartySize(int players) {
        if (players < 1 || players > 4) throw new IllegalArgumentException("Expected a party of 1 to 4 players");
        return new Requirements(4 + 8 * players, 8 * players, 4 * players);
    }

    public record Requirements(int logs, int stone, int fiber) {
        Guarantee guarantee(int visibleLogs, int visibleStone, int availableFiber, boolean foodSource) {
            if (visibleLogs < 0 || visibleStone < 0 || availableFiber < 0)
                throw new IllegalArgumentException("Negative candidate resource count");
            return new Guarantee(Math.max(0, logs - visibleLogs), Math.max(0, fiber - availableFiber),
                    Math.max(0, stone - visibleStone), foodSource ? 0 : 3);
        }

        boolean complete(int visibleLogs, int visibleStone, int availableFiber, boolean foodSource) {
            return visibleLogs >= logs && visibleStone >= stone && availableFiber >= fiber && foodSource;
        }

        int score(int visibleLogs, int visibleStone, int availableFiber, boolean foodSource) {
            return Math.min(logs, visibleLogs) * 3 + Math.min(stone, visibleStone) * 2
                    + Math.min(fiber, availableFiber) * 4 + (foodSource ? 5 : 0);
        }
    }

    public record Guarantee(int logs, int string, int cobblestone, int bread) {
        public boolean needed() { return logs + string + cobblestone + bread > 0; }
    }
}
