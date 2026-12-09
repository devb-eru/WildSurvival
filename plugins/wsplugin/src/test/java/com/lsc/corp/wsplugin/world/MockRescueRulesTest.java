package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockRescueRulesTest {
    @Test
    void allowsPrerequisiteHoldersToRetrySoloOrCooperativelyUpToTheDayTwentyCall() {
        var rules = MockRescueRules.S1;
        var run = new RunSnapshot();
        run.state = "RUNNING";
        run.day = 11;
        assertFalse(rules.available(run));
        run.discoveryIds.add("C08");
        assertTrue(rules.available(run));
        assertEquals(11, rules.earliestDay("C10", 13));
        assertEquals(200, rules.carryTicks());
        run.day = 20;
        run.seasonDay.state = "PREPARING";
        assertTrue(rules.available(run));
        run.discoveryIds.add("C10");
        assertFalse(rules.available(run));
        run.discoveryIds.remove("C10");
        run.defeatedBossIds.add("BOSS-D20");
        assertFalse(rules.available(run));
        run.defeatedBossIds.clear();
        run.day = 21;
        assertFalse(rules.available(run));
    }
}
