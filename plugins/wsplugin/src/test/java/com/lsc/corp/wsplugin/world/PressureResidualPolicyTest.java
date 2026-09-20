package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

class PressureResidualPolicyTest {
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
