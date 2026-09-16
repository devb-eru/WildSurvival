package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunSnapshot;

/** Pure gates for a pressure budget that survives its 90-second Day window. */
public final class PressureResidualPolicy {
    private PressureResidualPolicy() { }

    public static boolean allIssuedSlotsDefeated(RunSnapshot.EncounterState encounter) {
        if (encounter.scheduledWaveEnds.isEmpty()) return true;
        for (int index = 0; index < encounter.nextEnemyIndex; index++) {
            if (!encounter.defeatedSpawnSlots.contains(index)) return false;
        }
        return true;
    }

    public static boolean readyForReward(RunSnapshot.EncounterState encounter, boolean liveEnemiesRemain) {
        return "RESIDUAL".equals(encounter.state)
                && !liveEnemiesRemain
                && encounter.pendingWaveEndIndex <= encounter.pendingWaveFromIndex
                && encounter.nextEnemyIndex >= encounter.plannedEnemyIds.size()
                && encounter.unspawnedResidualSlots.isEmpty()
                && allIssuedSlotsDefeated(encounter);
    }

    public static boolean canReleaseCarriedWave(String currentDayState, int activeEnemies,
                                                 int incomingEnemies, int activeCap) {
        return "PRESSURE".equals(currentDayState)
                && activeEnemies >= 0 && incomingEnemies > 0 && activeCap > 0
                && activeEnemies + incomingEnemies <= activeCap;
    }
}
