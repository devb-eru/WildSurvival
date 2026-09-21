package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SettlementAssaultPolicyTest {
    @Test
    void damageStartsAfterSixSecondsAndRepeatsEveryTwoSeconds() {
        long start = 10_000L;
        var initial = SettlementAssaultPolicy.evaluate(start, true, false, 0L, 0L);
        assertEquals(start, initial.unattendedSince());
        assertFalse(initial.damage());
        assertFalse(SettlementAssaultPolicy.evaluate(start + 5_999L, true, false,
                initial.unattendedSince(), 0L).damage());
        assertTrue(SettlementAssaultPolicy.evaluate(start + 6_000L, true, false,
                initial.unattendedSince(), 0L).damage());
        assertFalse(SettlementAssaultPolicy.evaluate(start + 7_999L, true, false,
                initial.unattendedSince(), start + 6_000L).damage());
        assertTrue(SettlementAssaultPolicy.evaluate(start + 8_000L, true, false,
                initial.unattendedSince(), start + 6_000L).damage());
    }

    @Test
    void defenderOrMissingEnemyResetsUnattendedTimer() {
        assertEquals(0L, SettlementAssaultPolicy.evaluate(20_000L,
                true, true, 10_000L, 12_000L).unattendedSince());
        assertEquals(0L, SettlementAssaultPolicy.evaluate(20_000L,
                false, false, 10_000L, 12_000L).unattendedSince());
    }

    @Test
    void damageUsesThreePercentOfTargetMaximumHp() {
        assertEquals(30.0, SettlementAssaultPolicy.damage(1_000.0));
        assertEquals(0.0, SettlementAssaultPolicy.damage(-10.0));
    }
}
