package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

class EarlyPurificationTrialsTest {
    @Test
    void dayTwentyOneUsesTheOriginalPriorDiscoveryAndBossChecksInOrder() {
        for (String id : new String[] {"C14", "C15", "C16"}) {
            assertEquals(21, EarlyPurificationPolicy.earliestDay(id, 25));
        }
        assertEquals(24, EarlyPurificationPolicy.earliestDay("C17", 24));
        RunSnapshot run = new RunSnapshot();
        run.day = 20;
        run.discoveryIds.add("C13");
        run.defeatedBossIds.add("BOSS-D20");
        assertFalse(EarlyPurificationPolicy.prerequisites(run, "C14"));
        run.day = 21;
        run.defeatedBossIds.clear();
        assertFalse(EarlyPurificationPolicy.prerequisites(run, "C14"));
        run.defeatedBossIds.add("BOSS-D20");
        assertTrue(EarlyPurificationPolicy.prerequisites(run, "C14"));
        assertFalse(EarlyPurificationPolicy.prerequisites(run, "C15"));
        run.discoveryIds.add("C14");
        assertFalse(EarlyPurificationPolicy.prerequisites(run, "C15"));
        run.discoveryIds.add("C04");
        assertTrue(EarlyPurificationPolicy.prerequisites(run, "C15"));
        assertFalse(EarlyPurificationPolicy.prerequisites(run, "C16"));
        run.discoveryIds.add("C15");
        assertTrue(EarlyPurificationPolicy.prerequisites(run, "C16"));
    }

    @Test
    void sampleFamiliesAndCatalystRecipeRequireActualCommittedEvidence() {
        RunSnapshot run = new RunSnapshot();
        var keys = EarlyPurificationPolicy.sampleKeys();
        run.committedKeys.add(keys.get(0));
        run.committedKeys.add(keys.get(0));
        run.committedKeys.add(keys.get(1));
        assertFalse(EarlyPurificationPolicy.analyzedSamples(run));
        run.committedKeys.add(keys.get(2));
        assertTrue(EarlyPurificationPolicy.analyzedSamples(run));

        var craft = new RunSnapshot.ResourceTransactionState();
        craft.costId = "WSRCP-D50-P01";
        craft.outputId = "WSR-PURIFY_CATALYST";
        craft.inputSignature = "matching-production-grid";
        craft.state = "PROCESSING";
        run.resourceTransactions.put("craft", craft);
        assertFalse(EarlyPurificationPolicy.verifiedCatalystSynthesis(run));
        craft.state = "COMMITTED";
        assertTrue(EarlyPurificationPolicy.verifiedCatalystSynthesis(run));
        craft.costId = "unrelated";
        assertFalse(EarlyPurificationPolicy.verifiedCatalystSynthesis(run));
    }

    @Test
    void thirtySecondsRequireTheSameActiveInRangeFieldAndResetWhenThePlayerLeaves() {
        RunSnapshot run = new RunSnapshot();
        var field = purifier("field-1");
        run.facilities.put(field.instanceId, field);
        var alternate = purifier("field-2");
        run.facilities.put(alternate.instanceId, alternate);
        assertEquals(field.instanceId, EarlyPurificationPolicy.qualifyingField(run, "world", .5, .5, .5, 5_000, null));
        assertEquals(alternate.instanceId,
                EarlyPurificationPolicy.qualifyingField(run, "world", .5, .5, .5, 5_000, alternate.instanceId));
        assertNull(EarlyPurificationPolicy.qualifyingField(run, "world", 6, .5, .5, 5_000, field.instanceId));
        assertNull(EarlyPurificationPolicy.qualifyingField(run, "nether", .5, .5, .5, 5_000, field.instanceId));
        var visit = EarlyPurificationPolicy.continueExposure(null, "run", field.instanceId, 5_000);
        assertFalse(EarlyPurificationPolicy.sustained(visit, 34_999));
        var continuous = EarlyPurificationPolicy.continueExposure(visit, "run", field.instanceId, 35_000);
        assertTrue(EarlyPurificationPolicy.sustained(continuous, 35_000));
        var switched = EarlyPurificationPolicy.continueExposure(visit, "run", alternate.instanceId, 35_000);
        assertFalse(EarlyPurificationPolicy.sustained(switched, 35_000));
        var afterLeaving = EarlyPurificationPolicy.continueExposure(null, "run", field.instanceId, 35_000);
        assertFalse(EarlyPurificationPolicy.sustained(afterLeaving, 35_000));

        field.expiresAtEpochMs = 5_001;
        alternate.state = "DEGRADED";
        assertNull(EarlyPurificationPolicy.qualifyingField(run, "world", .5, .5, .5, 5_001, field.instanceId));
    }

    private static RunSnapshot.FacilityInstanceState purifier(String id) {
        var facility = new RunSnapshot.FacilityInstanceState();
        facility.instanceId = id;
        facility.facilityType = "FAC-P05";
        facility.world = "world";
        facility.state = "ACTIVE";
        facility.hp = 1;
        return facility;
    }
}
