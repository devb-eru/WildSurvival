package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StartSitePolicyTest {
    @Test
    void completeNaturalSiteNeedsNoFallback() {
        assertTrue(StartSitePolicy.complete(12, 8, 4, true));
        assertFalse(StartSitePolicy.guarantee(12, 8, 4, true).needed());
    }

    @Test
    void fallbackContainsOnlyMissingVanillaRawAndFood() {
        assertFalse(StartSitePolicy.complete(9, 7, 0, false));
        assertEquals(new StartSitePolicy.Guarantee(3, 4, 1, 3),
                StartSitePolicy.guarantee(9, 7, 0, false));
        assertTrue(StartSitePolicy.guarantee(0, 0, 0, false).needed());
    }

    @Test
    void negativeCandidateCountsCannotProduceAnOverfilledCache() {
        assertThrows(IllegalArgumentException.class, () -> StartSitePolicy.guarantee(-1, 0, 0, false));
    }

    @Test
    void countsSharedUnlockOnceAndCraftingCostsForEveryPlayer() {
        var pair = StartSitePolicy.forPartySize(2);
        assertFalse(pair.complete(12, 8, 4, true));
        assertEquals(new StartSitePolicy.Guarantee(8, 4, 8, 0), pair.guarantee(12, 8, 4, true));
        var four = StartSitePolicy.forPartySize(4);
        assertTrue(four.complete(36, 32, 16, true));
        assertEquals(new StartSitePolicy.Guarantee(36, 16, 32, 3), four.guarantee(0, 0, 0, false));
    }
}
