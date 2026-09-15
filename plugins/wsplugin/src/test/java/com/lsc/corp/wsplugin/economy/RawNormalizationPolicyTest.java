package com.lsc.corp.wsplugin.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

final class RawNormalizationPolicyTest {
    @Test
    void mixedLogsTakeExactlyFourFromPersonalStorageAndPreserveTheRemainder() {
        RawNormalizationPolicy.Plan plan = RawNormalizationPolicy.plan(
                RawNormalizationPolicy.definition("WSN-RAW-WOOD"), List.of(
                        new RawNormalizationPolicy.InputStack(0, "OAK_LOG", 64, null, true, 0),
                        new RawNormalizationPolicy.InputStack(1, "OAK_LOG", 2, null, true, 0),
                        new RawNormalizationPolicy.InputStack(2, "BIRCH_LOG", 3, null, true, 0),
                        new RawNormalizationPolicy.InputStack(3, "OAK_LOG", 64, "WSR-WOOD", true, 0)));
        assertEquals("WSR-WOOD", plan.outputId());
        assertEquals(java.util.Map.of(1, 2, 2, 2), plan.takenBySlot());
        assertEquals(java.util.Map.of("OAK_LOG", 0, "BIRCH_LOG", 1), plan.targetByMaterial());
    }

    @Test
    void registeredLookalikesAndInsufficientVanillaRawNeverMatch() {
        assertNull(RawNormalizationPolicy.plan(RawNormalizationPolicy.definition("WSN-RAW-WOOD"), List.of(
                new RawNormalizationPolicy.InputStack(1, "OAK_LOG", 3, null, true, 0),
                new RawNormalizationPolicy.InputStack(2, "OAK_LOG", 1, "WSR-WOOD", true, 0))));
    }

    @Test
    void stoneAndFiberUseTheirLockedLedgerUnits() {
        assertEquals(8, RawNormalizationPolicy.definition("WSN-RAW-STONE").requiredValue());
        assertEquals(4, RawNormalizationPolicy.definition("WSN-RAW-FIBER").requiredValue());
        assertEquals(11, RawNormalizationPolicy.definitions().size());
    }

    @Test
    void foodChoosesTheSmallestActualNutritionAboveTwelve() {
        RawNormalizationPolicy.Plan plan = RawNormalizationPolicy.plan(
                RawNormalizationPolicy.definition("WSN-RAW-RATION"), List.of(
                        new RawNormalizationPolicy.InputStack(1, "COOKED_BEEF", 2, null, false, 8),
                        new RawNormalizationPolicy.InputStack(2, "APPLE", 1, null, false, 4),
                        new RawNormalizationPolicy.InputStack(3, "GOLDEN_APPLE", 10, null, false, 4)));
        assertEquals(12, plan.consumedValue());
        assertEquals(java.util.Map.of(1, 1, 2, 1), plan.takenBySlot());
    }
}
