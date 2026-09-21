package com.lsc.corp.wsplugin.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArenaTerrainPolicyTest {
    @Test
    void acceptsDayTenTerrainContractAndSelectsAdaptation() {
        ArenaTerrainPolicy.Decision result = ArenaTerrainPolicy.evaluate(
                metrics(0.72, 3, 3.0, 2.0, 0.22, 0.0, false, true, 4));

        assertTrue(result.accepted());
        assertEquals("WATER_RING", result.terrainProfile());
    }

    @Test
    void rejectsEachSafetyBoundaryBeforeManifestCreation() {
        assertEquals("INSUFFICIENT_PLATFORM", ArenaTerrainPolicy.evaluate(
                metrics(0.59, 3, 3.0, 2.0, 0.0, 0.0, false, true, 3)).reason());
        assertEquals("STAKE_PATH_BLOCKED", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 2, 3.0, 2.0, 0.0, 0.0, false, true, 3)).reason());
        assertEquals("STEP_TOO_STEEP", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 4.1, 5.0, 0.0, 0.0, false, true, 3)).reason());
        assertEquals("TOO_MUCH_LIQUID", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 3.0, 2.0, 0.36, 0.0, false, true, 3)).reason());
        assertEquals("TOO_MUCH_LAVA", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 3.0, 2.0, 0.10, 0.11, false, true, 3)).reason());
        assertEquals("PROTECTED_AREA_OVERLAP", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 3.0, 2.0, 0.0, 0.0, true, true, 3)).reason());
        assertEquals("BOSS_PASSAGE_BLOCKED", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 3.0, 2.0, 0.0, 0.0, false, false, 3)).reason());
        assertEquals("HIGH_GROUND", ArenaTerrainPolicy.evaluate(
                metrics(0.80, 3, 3.0, 7.0, 0.0, 0.0, false, true, 3)).terrainProfile());
    }

    private static ArenaTerrainPolicy.Metrics metrics(double platform, int paths, double step,
                                                       double heightRange, double liquid, double lava, boolean protectedArea,
                                                       boolean passage, int cover) {
        return new ArenaTerrainPolicy.Metrics(113, platform, paths, 3, step, heightRange, liquid, lava,
                protectedArea, passage, cover);
    }
}
