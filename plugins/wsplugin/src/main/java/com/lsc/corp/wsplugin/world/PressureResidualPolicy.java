package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunSnapshot;

/** 90초가 지난 뒤에도 남은 압박 예산의 보상·발행 조건을 계산한다. */
public final class PressureResidualPolicy {
    private PressureResidualPolicy() { }

    public static boolean allIssuedSlotsDefeated(RunSnapshot.EncounterState encounter) {
        for (int index = 0; index < encounter.nextEnemyIndex; index++) {
            if (!encounter.defeatedSpawnSlots.contains(index)
                    && !encounter.controlledSpawnSlots.contains(index)
                    && !encounter.sealedSpawnSlots.contains(index)) return false;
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
