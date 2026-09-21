package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PressureControlPolicyTest {
    @Test
    void requiresFiveContinuousSecondsAndResetsWhenControlBreaks() {
        var started = PressureControlPolicy.evaluate(10_000L, true, 0L);
        assertEquals(10_000L, started.startedAt());
        assertFalse(started.completed());
        assertFalse(PressureControlPolicy.evaluate(14_999L, true, started.startedAt()).completed());
        assertTrue(PressureControlPolicy.evaluate(15_000L, true, started.startedAt()).completed());
        assertEquals(0L, PressureControlPolicy.evaluate(12_000L, false, started.startedAt()).startedAt());
    }
}
