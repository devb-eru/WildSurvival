package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;

class SeasonWorldTimePolicyTest {
    private static RunSnapshot.DayState day() {
        RunSnapshot.DayState day = new RunSnapshot.DayState();
        day.startedAtEpochMs = 1_000L;
        day.warningStartedAtEpochMs = 241_000L;
        day.pressureStartedAtEpochMs = 331_000L;
        day.pressureEndsAtEpochMs = 421_000L;
        return day;
    }

    @Test
    void sevenMinuteCycleMapsToDawnSunsetNightAndNextDawn() {
        RunSnapshot.DayState day = day();
        assertEquals(23_000L, SeasonWorldTimePolicy.minecraftTime(day, 1_000L));
        assertEquals(5_500L, SeasonWorldTimePolicy.minecraftTime(day, 121_000L));
        assertEquals(12_000L, SeasonWorldTimePolicy.minecraftTime(day, 241_000L));
        assertEquals(12_500L, SeasonWorldTimePolicy.minecraftTime(day, 286_000L));
        assertEquals(13_000L, SeasonWorldTimePolicy.minecraftTime(day, 331_000L));
        assertEquals(18_000L, SeasonWorldTimePolicy.minecraftTime(day, 376_000L));
        assertEquals(23_000L, SeasonWorldTimePolicy.minecraftTime(day, 421_000L));
        assertEquals(23_000L, SeasonWorldTimePolicy.minecraftTime(day, 900_000L));
    }

    @Test
    void fullPartyAbsenceFreezesBothDayAndSky() {
        RunSnapshot.DayState day = day();
        assertEquals(5_500L, SeasonWorldTimePolicy.minecraftTime(day, 121_000L));
        DayClockPolicy.pause(day, 121_000L);
        assertEquals(5_500L, SeasonWorldTimePolicy.minecraftTime(day, 3_721_000L));
        DayClockPolicy.resume(day, 3_721_000L);
        assertEquals(5_500L, SeasonWorldTimePolicy.minecraftTime(day, 3_721_000L));
        assertEquals(12_000L, SeasonWorldTimePolicy.minecraftTime(day, 3_841_000L));
    }
}
