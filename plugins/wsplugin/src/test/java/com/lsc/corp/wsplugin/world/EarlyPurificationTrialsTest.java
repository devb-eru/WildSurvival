package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.List;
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

    @Test
    void pressureSampleUsesOnlyTheActualEnemySlotAndTheUnspentDailyBudget() throws Exception {
        var bundles = new ContentBundleService(getClass().getClassLoader());
        bundles.loadAndValidate();
        var enemy = bundles.productionCatalog().enemiesById().get("EN-D8-E01");
        RunSnapshot run = new RunSnapshot();
        run.day = 8;
        run.seasonDay.lockedResourceBudgets.addAll(List.of(32, 19, 28, 10, 6));
        var encounter = pressure(run, enemy.id());
        assertTrue(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "MUT_SKITTER"));
        assertFalse(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "fake", enemy, "MUT_SKITTER"));
        encounter.defeatedSpawnSlots.add(0);
        assertFalse(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "MUT_SKITTER"));
        encounter.defeatedSpawnSlots.clear();
        run.committedKeys.add(EarlyPurificationPolicy.pressureSampleKey("encounter"));
        assertFalse(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "MUT_SKITTER"));
        run.committedKeys.clear();
        run.seasonDay.lockedResourceBudgets.set(4, 0);
        assertFalse(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "MUT_SKITTER"));
        run.seasonDay.lockedResourceBudgets.set(4, 7);
        run.day = 9;
        assertFalse(EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "MUT_SKITTER"));
    }

    @Test
    void publishedDayTwentyOnePressurePlansContainARepeatableSampleSource() throws Exception {
        var bundles = new ContentBundleService(getClass().getClassLoader());
        bundles.loadAndValidate();
        var published = bundles.productionCatalog();
        var resources = EarlyPurificationPolicy.RULES.pressureSamples();
        assertTrue(published.materialsById().containsKey(resources.resourceId()));
        var day = published.daysByNumber().get(21);
        RunSnapshot run = new RunSnapshot();
        run.day = 21;
        run.seasonDay.lockedResourceBudgets.addAll(day.resourceBudgetTotals());
        for (int size = 1; size <= 4; size++) {
            for (long seed = 0; seed < 64; seed++) {
                var plan = SeasonDayPolicy.enemyPlan(published.enemiesById(), 21,
                        SeasonDayPolicy.threatForParty(day, published.eventsById(), size), seed);
                assertTrue(plan.stream().map(published.enemiesById()::get).anyMatch(enemy -> {
                    pressure(run, enemy.id());
                    return EarlyPurificationPolicy.eligiblePressureSample(run, "encounter", 0, "entity", enemy, "");
                }));
            }
        }
    }

    private static RunSnapshot.EncounterState pressure(RunSnapshot run, String enemyId) {
        var encounter = new RunSnapshot.EncounterState();
        encounter.day = run.day;
        encounter.state = "ACTIVE";
        encounter.plannedEnemyIds.add(enemyId);
        var slot = new RunSnapshot.PressureSpawnSlotState();
        slot.entityUuid = "entity";
        encounter.pressureSpawnSlots.put(0, slot);
        run.encounters.put("encounter", encounter);
        return encounter;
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
