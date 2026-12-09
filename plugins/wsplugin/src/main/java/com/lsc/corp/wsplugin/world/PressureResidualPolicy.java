package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** 90초가 지난 뒤에도 남은 압박 예산의 보상·발행 조건을 계산한다. */
public final class PressureResidualPolicy {
    private static final DayTenPrepRule DAY_TEN_PREP = loadDayTenPrepRule();

    private PressureResidualPolicy() { }

    static boolean isDayTenPrepDay(int day) {
        return day == DAY_TEN_PREP.bossDay();
    }

    static boolean isDayTenResidual(RunSnapshot.EncounterState encounter) {
        return encounter.day == DAY_TEN_PREP.residualDay();
    }

    static boolean isDayTenPrepOpen(RunSnapshot.DayState day) {
        return day != null && isDayTenPrepDay(day.day)
                && "PRESSURE".equals(day.state) && day.pressureStartedAtEpochMs > 0L;
    }

    static boolean dayTenPrepExpired(RunSnapshot.DayState day, long logicalNow) {
        return isDayTenPrepOpen(day) && logicalNow - day.pressureStartedAtEpochMs >= DAY_TEN_PREP.cleanupMillis();
    }

    static long dayTenPrepCleanupSeconds() {
        return DAY_TEN_PREP.cleanupMillis() / 1000L;
    }

    static String rewardKey(int day) {
        return "residual-reward:day" + day;
    }

    static String dayTenPrepExpiryKey(String encounterId) {
        return "day10-prep-residual-expiry:" + encounterId;
    }

    static boolean closedDuringDayTenPrep(RunSnapshot run, RunSnapshot.EncounterState encounter) {
        return isDayTenResidual(encounter) && (run.committedKeys.contains(dayTenPrepExpiryKey(encounter.encounterId))
                || run.committedKeys.contains(rewardKey(encounter.day)));
    }

    static void finishDayTenPrep(RunSnapshot.EncounterState encounter, long logicalNow, boolean completed) {
        encounter.state = completed ? "RESOLVED" : "EXPIRED";
        encounter.resolvedAtEpochMs = logicalNow;
        if (completed) {
            encounter.pressureOutcome = "FULL_CLEAR";
            encounter.rewardCommitted = true;
        } else {
            encounter.failureReason = "DAY_10_PREP_RESIDUAL_EXPIRED";
        }
        encounter.pendingWaveFromIndex = 0;
        encounter.pendingWaveEndIndex = 0;
        encounter.waveReleaseNotBeforeEpochMs = 0L;
        encounter.unspawnedResidualSlots.clear();
        encounter.spawnedEntityUuids.clear();
    }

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

    private static DayTenPrepRule loadDayTenPrepRule() {
        String path = "/season/day10-prep.json";
        var stream = PressureResidualPolicy.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            DayTenPrepRule rule = new Gson().fromJson(reader, DayTenPrepRule.class);
            if (rule == null || rule.residualDay() != 9 || rule.bossDay() != 10
                    || rule.cleanupMillis() != 90_000L) {
                throw new IllegalStateException("Invalid " + path);
            }
            return rule;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + path, exception);
        }
    }

    private record DayTenPrepRule(int residualDay, int bossDay, long cleanupMillis) { }
}
