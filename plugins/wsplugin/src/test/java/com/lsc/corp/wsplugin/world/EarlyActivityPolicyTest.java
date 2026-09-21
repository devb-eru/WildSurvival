package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EarlyActivityPolicyTest {
    @Test
    void parsesObjectiveInteractionCounts() {
        assertEquals(2, EarlyActivityPolicy.requiredInteractions("잔해 3개 중 유효 부품 2개 회수"));
        assertEquals(3, EarlyActivityPolicy.requiredInteractions("서로 다른 채굴점 3개 확보"));
        assertEquals(1, EarlyActivityPolicy.requiredInteractions("표본 채취 후 정화 또는 소각"));
    }

    @Test
    void scalesFiveResourceAxesForPartySize() {
        var solo = EarlyActivityPolicy.rewards("5/3/1/0/0", 2);
        assertEquals(3, solo.size());
        assertEquals(4, solo.get(0).amount());
        assertEquals(2, solo.get(1).amount());
        assertEquals(1, solo.get(2).amount());
        assertEquals(6, EarlyActivityPolicy.rewards("5/0/0/0/0", 4).getFirst().amount());
    }

    @Test
    void dayTenSafetyIsConclusiveCallEvidence() {
        var evidence = EarlyActivityPolicy.completionEvidence("ACT-D10-SAFETY").getFirst();
        assertEquals("C07", evidence.discoveryId());
        assertTrue(evidence.conclusive());
        assertFalse(EarlyActivityPolicy.completionEvidence("ACT-D9-ELITE_TRACE").getFirst().conclusive());
    }
}
