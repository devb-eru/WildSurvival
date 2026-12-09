package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

class PressureResidualPolicyTest {
    @Test
    void dayTenCleanupClockStartsInPrepAndStopsWithTheLogicalDay() {
        var day = new RunSnapshot.DayState();
        day.day = 10;
        day.state = "PREPARING";
        day.pressureStartedAtEpochMs = 10_000;
        assertFalse(PressureResidualPolicy.dayTenPrepExpired(day, 100_000));

        day.state = "PRESSURE";
        DayClockPolicy.pause(day, 40_000);
        assertFalse(PressureResidualPolicy.dayTenPrepExpired(day, DayClockPolicy.effectiveNow(day, 140_000)));
        DayClockPolicy.resume(day, 140_000);
        assertFalse(PressureResidualPolicy.dayTenPrepExpired(day, DayClockPolicy.effectiveNow(day, 199_999)));
        assertTrue(PressureResidualPolicy.dayTenPrepExpired(day, DayClockPolicy.effectiveNow(day, 200_000)));
        assertEquals(90, PressureResidualPolicy.dayTenPrepCleanupSeconds());

        day.day = 20;
        assertFalse(PressureResidualPolicy.dayTenPrepExpired(day, 200_000));
    }

    @Test
    void expiryClosesUnissuedAndPendingSlotsWithoutAwardingOrRewritingTheDayNineResult() {
        var encounter = new RunSnapshot.EncounterState();
        encounter.day = 9;
        encounter.state = "RESIDUAL";
        encounter.pressureOutcome = "SURVIVED_RESIDUAL";
        encounter.plannedEnemyIds.addAll(java.util.List.of("EN-D1-01", "EN-D1-02"));
        encounter.pendingWaveFromIndex = 0;
        encounter.pendingWaveEndIndex = 1;
        encounter.waveReleaseNotBeforeEpochMs = 80_000;
        encounter.unspawnedResidualSlots.add(1);
        encounter.spawnedEntityUuids.add("leftover");
        encounter.riftMarkerUuids.put(0, "marker");

        PressureResidualPolicy.finishDayTenPrep(encounter, 100_000, false);

        assertEquals("EXPIRED", encounter.state);
        assertEquals("SURVIVED_RESIDUAL", encounter.pressureOutcome);
        assertEquals(100_000, encounter.resolvedAtEpochMs);
        assertEquals(0, encounter.pendingWaveEndIndex);
        assertEquals(0, encounter.waveReleaseNotBeforeEpochMs);
        assertTrue(encounter.unspawnedResidualSlots.isEmpty());
        assertTrue(encounter.spawnedEntityUuids.isEmpty());
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));
        assertFalse(encounter.rewardCommitted);
        assertEquals("marker", encounter.riftMarkerUuids.get(0));
        assertEquals(2, encounter.plannedEnemyIds.size());
    }

    @Test
    void aCommittedDayNineRewardRemainsRecognizableAfterCleanup() {
        var run = new RunSnapshot();
        var encounter = new RunSnapshot.EncounterState();
        encounter.day = 9;
        encounter.encounterId = "DAY-9-ENCOUNTER";
        encounter.state = "RESIDUAL";
        assertFalse(PressureResidualPolicy.closedDuringDayTenPrep(run, encounter));

        PressureResidualPolicy.finishDayTenPrep(encounter, 99_999, true);
        run.committedKeys.add(PressureResidualPolicy.rewardKey(encounter.day));
        assertEquals("RESOLVED", encounter.state);
        assertEquals("FULL_CLEAR", encounter.pressureOutcome);
        assertTrue(encounter.rewardCommitted);
        assertTrue(PressureResidualPolicy.closedDuringDayTenPrep(run, encounter));

        encounter.day = 8;
        assertFalse(PressureResidualPolicy.closedDuringDayTenPrep(run, encounter));
    }

    @Test
    void rewardWaitsForEveryPlannedAndIssuedSlot() {
        var encounter = new RunSnapshot.EncounterState();
        encounter.state = "RESIDUAL";
        encounter.plannedEnemyIds.add("EN-D1-01");
        encounter.plannedEnemyIds.add("EN-D1-02");
        encounter.scheduledWaveEnds.add(1);
        encounter.scheduledWaveEnds.add(2);
        encounter.nextEnemyIndex = 1;
        encounter.defeatedSpawnSlots.add(0);
        encounter.unspawnedResidualSlots.add(1);
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));

        encounter.nextEnemyIndex = 2;
        encounter.unspawnedResidualSlots.clear();
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));
        encounter.defeatedSpawnSlots.add(1);
        assertTrue(PressureResidualPolicy.readyForReward(encounter, false));
        assertFalse(PressureResidualPolicy.readyForReward(encounter, true));
    }

    @Test
    void incompleteReservationAndMissingDefeatCannotGrantReward() {
        var encounter = new RunSnapshot.EncounterState();
        encounter.state = "RESIDUAL";
        encounter.plannedEnemyIds.add("EN-D1-01");
        encounter.scheduledWaveEnds.add(1);
        encounter.nextEnemyIndex = 1;
        encounter.defeatedSpawnSlots.add(0);
        encounter.pendingWaveFromIndex = 0;
        encounter.pendingWaveEndIndex = 1;
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));
        encounter.pendingWaveEndIndex = 0;
        encounter.defeatedSpawnSlots.clear();
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));
    }

    @Test
    void carriedWaveWaitsForAnotherPressureAndAvailableActiveCap() {
        assertFalse(PressureResidualPolicy.canReleaseCarriedWave("PREPARING", 0, 2, 7));
        assertFalse(PressureResidualPolicy.canReleaseCarriedWave("COMPLETED", 0, 2, 7));
        assertFalse(PressureResidualPolicy.canReleaseCarriedWave("PRESSURE", 6, 2, 7));
        assertTrue(PressureResidualPolicy.canReleaseCarriedWave("PRESSURE", 5, 2, 7));
    }

    @Test
    void unscheduledPressureCannotRewardAnUntrackedIssuedEnemy() {
        var encounter = new RunSnapshot.EncounterState();
        encounter.state = "RESIDUAL";
        encounter.plannedEnemyIds.add("EN-D4-01");
        encounter.nextEnemyIndex = 1;
        assertFalse(PressureResidualPolicy.readyForReward(encounter, false));
        encounter.defeatedSpawnSlots.add(0);
        assertTrue(PressureResidualPolicy.readyForReward(encounter, false));
    }

    @Test
    void controlledAndRiftSealedSlotsCountAsHandledWithoutDefeat() {
        var encounter = new RunSnapshot.EncounterState();
        encounter.state = "RESIDUAL";
        encounter.plannedEnemyIds.add("EN-D1-01");
        encounter.plannedEnemyIds.add("EN-D1-02");
        encounter.nextEnemyIndex = 2;
        encounter.controlledSpawnSlots.add(0);
        encounter.sealedSpawnSlots.add(1);
        assertTrue(PressureResidualPolicy.readyForReward(encounter, false));
    }
}
