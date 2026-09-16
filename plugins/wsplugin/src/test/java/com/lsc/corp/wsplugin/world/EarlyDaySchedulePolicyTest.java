package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

class EarlyDaySchedulePolicyTest {
    @Test
    void dayOneThroughNineUseFourMinuteActivityNinetySecondWarningAndPressure() {
        var timeline = EarlyDaySchedulePolicy.timeline(10_000L, 240_000L, 90_000L, 90_000L);
        assertEquals(250_000L, timeline.warningAt());
        assertEquals(340_000L, timeline.pressureAt());
        assertEquals(430_000L, timeline.pressureEndsAt());
        assertEquals(EarlyDaySchedulePolicy.Phase.ACTIVITY,
                EarlyDaySchedulePolicy.phase(timeline, 249_999L));
        assertEquals(EarlyDaySchedulePolicy.Phase.WARNING,
                EarlyDaySchedulePolicy.phase(timeline, 250_000L));
        assertEquals(EarlyDaySchedulePolicy.Phase.PRESSURE,
                EarlyDaySchedulePolicy.phase(timeline, 340_000L));
        assertEquals(EarlyDaySchedulePolicy.Phase.ENDED,
                EarlyDaySchedulePolicy.phase(timeline, 430_000L));
        assertEquals(250_000L, EarlyDaySchedulePolicy.nextBoundary(timeline, 20_000L));
        assertEquals(340_000L, EarlyDaySchedulePolicy.nextBoundary(timeline, 300_000L));
    }

    @Test
    void refusesAZeroLengthPhase() {
        assertThrows(IllegalArgumentException.class,
                () -> EarlyDaySchedulePolicy.timeline(0L, 0L, 90_000L, 90_000L));
    }

    @Test
    void offlinePausePreservesBothWarningAndPressureBoundaries() {
        var timeline = EarlyDaySchedulePolicy.timeline(10_000L, 240_000L, 90_000L, 90_000L);
        var day = new RunSnapshot.DayState();
        day.startedAtEpochMs = timeline.startedAt();
        day.warningStartedAtEpochMs = timeline.warningAt();
        day.pressureStartedAtEpochMs = timeline.pressureAt();
        day.pressureEndsAtEpochMs = timeline.pressureEndsAt();
        DayClockPolicy.pause(day, 200_000L);
        assertEquals(200_000L, DayClockPolicy.effectiveNow(day, 3_800_000L));
        DayClockPolicy.resume(day, 3_800_000L);
        assertEquals(250_000L, DayClockPolicy.effectiveNow(day, 3_850_000L));
        assertEquals(340_000L, DayClockPolicy.effectiveNow(day, 3_940_000L));
        assertEquals(430_000L, DayClockPolicy.effectiveNow(day, 4_030_000L));
    }
}
