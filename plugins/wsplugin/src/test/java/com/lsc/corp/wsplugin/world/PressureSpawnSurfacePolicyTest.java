package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PressureSpawnSurfacePolicyTest {
    @Test
    void avoidsCanopyCliffsAndSpawnsTooNearOrFarFromPlayers() {
        assertTrue(PressureSpawnSurfacePolicy.safeHeight(65.0, 63, 20));
        assertFalse(PressureSpawnSurfacePolicy.safeHeight(65.0, 88, 20));
        assertFalse(PressureSpawnSurfacePolicy.safeHeight(65.0, 65, 8));
        assertFalse(PressureSpawnSurfacePolicy.safeHeight(65.0, 65, 31));
    }
}
