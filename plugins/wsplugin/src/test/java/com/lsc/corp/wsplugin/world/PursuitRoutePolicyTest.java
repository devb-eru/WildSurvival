package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PursuitRoutePolicyTest {
    @Test
    void confirmsBlockedRouteOnlyAfterThreeSeconds() {
        var started = PursuitRoutePolicy.evaluate(20_000L, false, 0L, false);
        assertEquals(20_000L, started.blockedProbeStartedAt());
        assertFalse(started.blocked());
        assertFalse(PursuitRoutePolicy.evaluate(22_999L, false,
                started.blockedProbeStartedAt(), false).blocked());
        assertTrue(PursuitRoutePolicy.evaluate(23_000L, false,
                started.blockedProbeStartedAt(), false).blocked());
        assertEquals(0L, PursuitRoutePolicy.evaluate(21_000L, true,
                started.blockedProbeStartedAt(), false).blockedProbeStartedAt());
    }
}
