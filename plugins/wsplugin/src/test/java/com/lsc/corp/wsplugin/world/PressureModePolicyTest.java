package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class PressureModePolicyTest {
    private static PressureModePolicy.Member member(String id, double x) {
        return new PressureModePolicy.Member(id, "world", x, 64.0, 0.0);
    }

    @Test
    void facilityPrecedesSplitAndLocksHighestThreatNetwork() {
        var lock = PressureModePolicy.choose(List.of(member("a", 0), member("b", 80)),
                List.of(new PressureModePolicy.Facility("one", "A", 5, 100, 100, 0),
                        new PressureModePolicy.Facility("two", "B", 4, 100, 100, 0),
                        new PressureModePolicy.Facility("three", "B", 3, 100, 100, 0)), 1_000L);
        assertEquals("SETTLEMENT_ASSAULT", lock.mode());
        assertEquals("B", lock.targetNetworkId());
        assertEquals(2, lock.clusters().size());
    }

    @Test
    void splitOnlyWhenThirtyTwoBlockConnectionGraphBreaks() {
        var chained = PressureModePolicy.choose(List.of(member("a", 0), member("b", 30),
                member("c", 60)), List.of(), 1_000L);
        assertEquals("PURSUIT", chained.mode());
        assertEquals(1, chained.clusters().size());
        var split = PressureModePolicy.choose(List.of(member("a", 0), member("b", 33)),
                List.of(), 1_000L);
        assertEquals("RIFT_PRESSURE", split.mode());
        assertEquals(2, split.clusters().size());
        assertNull(split.targetNetworkId());
    }

    @Test
    void damagedOrUnusedFacilityHasLessThreatAndTiesAreStable() {
        var lock = PressureModePolicy.choose(List.of(member("a", 0)),
                List.of(new PressureModePolicy.Facility("one", "A", 10, 20, 100, 0),
                        new PressureModePolicy.Facility("two", "B", 5, 100, 100, 0)), 1_000L);
        assertEquals("B", lock.targetNetworkId());
        var tie = PressureModePolicy.choose(List.of(member("a", 0)),
                List.of(new PressureModePolicy.Facility("one", "Z", 5, 100, 100, 0),
                        new PressureModePolicy.Facility("two", "A", 5, 100, 100, 0)), 1_000L);
        assertEquals("A", tie.targetNetworkId());
    }
}
