package com.lsc.corp.wsplugin.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class BossCallPolicyTest {
    @Test
    void acceptsCompleteDayTenCall() {
        assertTrue(BossCallPolicy.validate(input(Set.of("C05", "C06", "C07"), false, true)).accepted());
        assertEquals(Set.of("C05", "C06"), BossCallPolicy.requiredPreflightDiscoveries(10));
    }

    @Test
    void refusesCallBeforeDiscoveryOrDuringCombat() {
        assertEquals("DISCOVERY_INCOMPLETE",
                BossCallPolicy.validate(input(Set.of("C05", "C06"), false, true)).reason());
        assertEquals("ACTIVE_COMBAT",
                BossCallPolicy.validate(input(Set.of("C05", "C06", "C07"), true, true)).reason());
        assertEquals("NO_VALID_STAKE_TRIANGLE",
                BossCallPolicy.validate(input(Set.of("C05", "C06", "C07"), false, false)).reason());
    }

    private static BossCallPolicy.Input input(Set<String> discoveries, boolean combat, boolean arena) {
        return new BossCallPolicy.Input("RUNNING", 10, 10, discoveries,
                BossCallPolicy.requiredDiscoveries(10), 2, combat, false, false,
                1, arena, "NO_VALID_STAKE_TRIANGLE");
    }
}
