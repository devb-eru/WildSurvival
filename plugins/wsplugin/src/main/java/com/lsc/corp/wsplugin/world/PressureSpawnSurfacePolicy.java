package com.lsc.corp.wsplugin.world;

/** Height/range gate for a dry pressure spawn near the player's current traversal level. */
public final class PressureSpawnSurfacePolicy {
    private PressureSpawnSurfacePolicy() { }

    public static boolean safeHeight(double anchorY, int spawnY, int horizontalRadius) {
        return horizontalRadius >= 12 && horizontalRadius <= 30
                && Math.abs(spawnY - anchorY) <= 6.0;
    }
}
