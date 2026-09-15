package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class StartGuidancePolicyTest {
    @Test
    void pointsPlayersTowardTheCacheInsteadOfRepeatingAbsoluteCoordinates() {
        assertEquals("동쪽", StartGuidancePolicy.direction(-768.5, 288.5, -736, 288));
        assertEquals("서쪽", StartGuidancePolicy.direction(-88.5, -16.5, -120, -16));
        assertEquals("남쪽", StartGuidancePolicy.direction(0.5, 0.5, 0, 32));
        assertEquals("북동쪽", StartGuidancePolicy.direction(0.5, 0.5, 24, -24));
        assertEquals("바로 근처", StartGuidancePolicy.direction(0.5, 0.5, 1, 1));
        assertEquals(32, StartGuidancePolicy.distanceBlocks(-767.5, 288.5, -736, 288));
    }

    @Test
    void preparationBarUsesTheActualSavedDeadline() {
        assertEquals(90, StartGuidancePolicy.remainingSeconds(10_000L, 100_000L));
        assertEquals(1, StartGuidancePolicy.remainingSeconds(99_001L, 100_000L));
        assertEquals(0, StartGuidancePolicy.remainingSeconds(100_001L, 100_000L));
        assertEquals(1.0, StartGuidancePolicy.preparationProgress(10_000L, 10_000L, 100_000L));
        assertEquals(0.5, StartGuidancePolicy.preparationProgress(55_000L, 10_000L, 100_000L));
        assertEquals(0.0, StartGuidancePolicy.preparationProgress(100_000L, 10_000L, 100_000L));
    }
}
