package com.lsc.corp.wsplugin.boss;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossPatternPolicyTest {
    @Test
    void coneUsesFacingAndRange() {
        assertTrue(BossPatternPolicy.inCone(0, 0, 1, 0, 4, 1, 5, 130));
        assertFalse(BossPatternPolicy.inCone(0, 0, 1, 0, -4, 0, 5, 130));
        assertFalse(BossPatternPolicy.inCone(0, 0, 1, 0, 6, 0, 5, 130));
    }

    @Test
    void lineRejectsTargetsBehindOrOutsideCorridor() {
        assertTrue(BossPatternPolicy.inLine(0, 0, 1, 0, 10, 1, 18, 1.75));
        assertFalse(BossPatternPolicy.inLine(0, 0, 1, 0, 10, 2, 18, 1.75));
        assertFalse(BossPatternPolicy.inLine(0, 0, 1, 0, -1, 0, 18, 1.75));
    }

    @Test
    void ringAndQuadrantsHaveStableBoundaries() {
        assertTrue(BossPatternPolicy.inRing(0, 0, 5, 0, 3, 7));
        assertFalse(BossPatternPolicy.inRing(0, 0, 2, 0, 3, 7));
        assertTrue(BossPatternPolicy.inQuadrant(0, 0, 1, -1, 0));
        assertFalse(BossPatternPolicy.inQuadrant(0, 0, -1, -1, 0));
    }

    @Test
    void recoveryRadiusIsStrictlyOutside() {
        assertFalse(BossPatternPolicy.outsideRecoveryRadius(0, 0, 64, 0, 64));
        assertTrue(BossPatternPolicy.outsideRecoveryRadius(0, 0, 64.1, 0, 64));
    }
}
