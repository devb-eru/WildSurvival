package com.lsc.corp.wsplugin.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DayClockPolicyTest {
    @TempDir Path tempDirectory;

    @Test
    void fullPartyAbsencePreservesTheRemainingPreparationWindowAcrossRestart() {
        RunSnapshot.DayState day = new RunSnapshot.DayState();
        day.startedAtEpochMs = 10_000L;
        day.pressureStartedAtEpochMs = 100_000L;
        day.lastActiveAtEpochMs = 40_000L;
        assertTrue(DayClockPolicy.pause(day, day.lastActiveAtEpochMs));
        assertFalse(DayClockPolicy.pause(day, 41_000L));
        assertEquals(40_000L, DayClockPolicy.effectiveNow(day, 3_640_000L));
        assertEquals(60_000L, day.pressureStartedAtEpochMs - DayClockPolicy.effectiveNow(day, 3_640_000L));
        assertEquals(3_600_000L, DayClockPolicy.resume(day, 3_640_000L));
        assertEquals(40_000L, DayClockPolicy.effectiveNow(day, 3_640_000L));
        assertEquals(100_000L, DayClockPolicy.effectiveNow(day, 3_700_000L));
    }

    @Test
    void multiplePausesAccumulateWithoutChangingHistoricalStartTimestamp() {
        RunSnapshot.DayState day = new RunSnapshot.DayState();
        day.startedAtEpochMs = 10_000L;
        assertTrue(DayClockPolicy.pause(day, 20_000L));
        assertEquals(5_000L, DayClockPolicy.resume(day, 25_000L));
        assertTrue(DayClockPolicy.pause(day, 30_000L));
        assertEquals(10_000L, DayClockPolicy.resume(day, 40_000L));
        assertEquals(15_000L, day.totalPausedMillis);
        assertEquals(10_000L, day.startedAtEpochMs);
        assertEquals(15_000L, DayClockPolicy.elapsedSinceStart(day, 40_000L));
    }

    @Test
    void durableSeasonSnapshotRetainsPausedDayDeadline() throws Exception {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-day-clock-test";
        run.contentRevision = "ws-content-r2";
        run.state = "RUNNING";
        run.seasonDay.startedAtEpochMs = 10_000L;
        run.seasonDay.pressureStartedAtEpochMs = 100_000L;
        run.seasonDay.lastActiveAtEpochMs = 40_000L;
        DayClockPolicy.pause(run.seasonDay, run.seasonDay.lastActiveAtEpochMs);
        RunRepository repository = RunRepository.season1(tempDirectory);
        repository.save(run);

        RunSnapshot restored = RunRepository.season1(tempDirectory).load().orElseThrow();
        assertEquals(40_000L, DayClockPolicy.effectiveNow(restored.seasonDay, 3_640_000L));
        assertEquals(3_600_000L, DayClockPolicy.resume(restored.seasonDay, 3_640_000L));
        assertEquals(60_000L, restored.seasonDay.pressureStartedAtEpochMs
                - DayClockPolicy.effectiveNow(restored.seasonDay, 3_640_000L));
    }
}
