package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.content.ProductionBundleValidator;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunRepository;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.nio.file.Path;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EarlyPressurePolicyTest {
    private static ProductionContentCatalog content;
    @TempDir Path tempDirectory;

    @BeforeAll
    static void loadContent() throws Exception {
        content = new ProductionBundleValidator().validateDirectory(
                Path.of("src/main/resources/content/ws-content-r2")).catalog();
    }

    @Test
    void twoPlayerRowsMatchEventDataPursuitTimesCompositionAndBudget() {
        var day1 = EarlyPressurePolicy.plan(1, 2, content.enemiesById());
        assertEquals(6, day1.budget());
        assertEquals(List.of(0, 45), day1.waves().stream().map(EarlyPressurePolicy.Wave::offsetSeconds).toList());
        assertEquals(List.of("EN-D1-01", "EN-D1-01", "EN-D1-02"), day1.waves().getFirst().enemyIds());
        assertEquals(List.of("EN-D1-01", "EN-D1-02", "EN-D1-02"), day1.waves().getLast().enemyIds());
        var day2 = EarlyPressurePolicy.plan(2, 2, content.enemiesById());
        assertEquals(8, day2.budget());
        assertEquals(List.of(0, 45), day2.waves().stream().map(EarlyPressurePolicy.Wave::offsetSeconds).toList());
        assertEquals(List.of("EN-D1-01", "EN-D1-01", "EN-D1-02", "EN-D2-01"),
                day2.waves().getFirst().enemyIds());
        assertEquals(List.of("EN-D1-01", "EN-D2-01"), day2.waves().getLast().enemyIds());
        var day3 = EarlyPressurePolicy.plan(3, 2, content.enemiesById());
        assertEquals(10, day3.budget());
        assertEquals(List.of(0, 32, 66), day3.waves().stream().map(EarlyPressurePolicy.Wave::offsetSeconds).toList());
        assertEquals(List.of("EN-D1-01", "EN-D2-01"), day3.waves().getLast().enemyIds());
    }

    @Test
    void allPartySizesSpendExactBudgetWithoutExtraEliteOrUnsupportedEnemy() {
        for (String mode : List.of("PURSUIT", "SETTLEMENT_ASSAULT", "RIFT_PRESSURE")) {
            for (int day = 1; day <= 9; day++) {
                for (int size = 1; size <= 4; size++) {
                    var plan = EarlyPressurePolicy.plan(day, mode, size, content.enemiesById());
                    int spent = plan.flattenedSlots().stream()
                            .mapToInt(EarlyPressurePolicy.EnemySlot::budgetCost).sum();
                    assertEquals(plan.budget(), spent, "Day " + day + " " + mode + " party " + size);
                    assertTrue(plan.waves().stream().allMatch(wave -> wave.offsetSeconds() <= 82));
                    assertTrue(plan.flattenedEnemyIds().stream().allMatch(content.enemiesById()::containsKey));
                    long elites = plan.flattenedEnemyIds().stream()
                            .filter(id -> content.enemiesById().get(id).elite()).count();
                    assertEquals(day >= 8 ? 1 : 0, elites, "elite count Day " + day + " " + mode);
                    if (day == 9 && size >= 3) assertEquals(4, plan.waves().size());
                }
            }
        }
        assertEquals(List.of(6, 8, 10, 11, 13, 14, 16, 18, 20), java.util.stream.IntStream.rangeClosed(1, 9)
                .map(day -> EarlyPressurePolicy.plan(day, 2, content.enemiesById()).budget()).boxed().toList());
        assertEquals(List.of(10, 13, 16, 18, 21, 23, 26, 29, 32), java.util.stream.IntStream.rangeClosed(1, 9)
                .map(day -> EarlyPressurePolicy.plan(day, 4, content.enemiesById()).budget()).boxed().toList());
    }

    @Test
    void modeSpecificRowsAndVariantsRemainExplicit() {
        var settlement = EarlyPressurePolicy.plan(4, "SETTLEMENT_ASSAULT", 2, content.enemiesById());
        assertEquals(List.of(0, 38, 70), settlement.waves().stream()
                .map(EarlyPressurePolicy.Wave::offsetSeconds).toList());
        assertEquals(List.of("EN-D1-01", "EN-D1-01", "EN-D2-01"),
                settlement.waves().getFirst().enemyIds());
        var rift = EarlyPressurePolicy.plan(2, "RIFT_PRESSURE", 2, content.enemiesById());
        assertEquals(List.of(0, 42), rift.waves().stream()
                .map(EarlyPressurePolicy.Wave::offsetSeconds).toList());
        assertEquals(List.of(0, 1), rift.waves().getFirst().slots().stream()
                .map(EarlyPressurePolicy.EnemySlot::group).toList());
        assertTrue(EarlyPressurePolicy.plan(2, "RIFT_PRESSURE", 1, content.enemiesById())
                .flattenedSlots().stream().filter(slot -> slot.group() >= 0)
                .allMatch(slot -> slot.group() == 0));
        var day5 = EarlyPressurePolicy.plan(5, "PURSUIT", 2, content.enemiesById());
        assertTrue(day5.flattenedSlots().stream().anyMatch(slot ->
                "SILVER_LOCKED_L3".equals(slot.variant()) && slot.budgetCost() == 4));
        assertTrue(EarlyPressurePolicy.plan(8, "PURSUIT", 2, content.enemiesById())
                .flattenedSlots().stream().anyMatch(slot -> "MUTATION_POOL_D8".equals(slot.variant())));
        assertTrue(EarlyPressurePolicy.plan(9, "PURSUIT", 2, content.enemiesById())
                .flattenedSlots().stream().anyMatch(slot -> "MUTATION_ALTERNATE_D9".equals(slot.variant())));
        EarlyPressurePolicy.Plan augmented = null;
        for (long seed = 0; seed < 1_000 && augmented == null; seed++) {
            var candidate = EarlyPressurePolicy.plan(6, "PURSUIT", 2, content.enemiesById(), seed);
            if (candidate.flattenedSlots().stream().anyMatch(slot -> "SILVER_LOCKED_L3".equals(slot.variant()))) {
                augmented = candidate;
            }
        }
        assertTrue(augmented != null, "Day 6 15% silver branch must be reachable");
        assertEquals(14, augmented.flattenedSlots().stream()
                .mapToInt(EarlyPressurePolicy.EnemySlot::budgetCost).sum());
    }

    @Test
    void aLateWaveAndLockedTwoPlayerBudgetSurviveAnOfflineDayPause() throws Exception {
        var plan = EarlyPressurePolicy.plan(1, 2, content.enemiesById());
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-early-pressure-save";
        run.contentRevision = "ws-content-r2";
        run.state = "RUNNING";
        run.seasonDay.day = 1;
        run.seasonDay.lockedPressurePartySize = 2;
        run.seasonDay.lockedThreatBudget3 = plan.budget();
        run.seasonDay.lastActiveAtEpochMs = 20_000L;
        RunSnapshot.EncounterState encounter = new RunSnapshot.EncounterState();
        encounter.encounterId = "DAY-1-ENCOUNTER";
        encounter.day = 1;
        encounter.startedAtEpochMs = 10_000L;
        encounter.pressureMode = plan.mode();
        encounter.plannedEnemyIds.addAll(plan.flattenedEnemyIds());
        encounter.scheduledWaveEnds.addAll(List.of(3, 6));
        encounter.scheduledWaveOffsetsSeconds.addAll(List.of(0, 45));
        encounter.nextEnemyIndex = 3;
        encounter.waveIndex = 1;
        encounter.pendingWaveFromIndex = 3;
        encounter.pendingWaveEndIndex = 6;
        for (int slotIndex = 3; slotIndex < 6; slotIndex++) {
            RunSnapshot.PressureSpawnSlotState slot = new RunSnapshot.PressureSpawnSlotState();
            slot.world = "world";
            slot.x = -20.0 + slotIndex;
            slot.y = 65.0;
            slot.z = 4.0;
            encounter.pressureSpawnSlots.put(slotIndex, slot);
        }
        encounter.telegraphedWaveIndices.add(0);
        encounter.defeatedSpawnSlots.add(1);
        encounter.waveReleaseNotBeforeEpochMs = 55_000L;
        run.encounters.put(encounter.encounterId, encounter);
        DayClockPolicy.pause(run.seasonDay, 20_000L);
        RunRepository.season1(tempDirectory).save(run);

        RunSnapshot restored = RunRepository.season1(tempDirectory).load().orElseThrow();
        assertEquals(2, restored.seasonDay.lockedPressurePartySize);
        assertEquals(6, restored.seasonDay.lockedThreatBudget3);
        var late = restored.encounters.get("DAY-1-ENCOUNTER");
        assertEquals(List.of(3, 6), late.scheduledWaveEnds);
        assertEquals(List.of(0, 45), late.scheduledWaveOffsetsSeconds);
        assertEquals(3, late.nextEnemyIndex);
        assertEquals(1, late.waveIndex);
        assertEquals(3, late.pendingWaveFromIndex);
        assertEquals(6, late.pendingWaveEndIndex);
        assertEquals("world", late.pressureSpawnSlots.get(3).world);
        assertEquals(-17.0, late.pressureSpawnSlots.get(3).x);
        assertTrue(late.defeatedSpawnSlots.contains(1));
        assertEquals(55_000L, late.waveReleaseNotBeforeEpochMs);
        assertEquals(20_000L, DayClockPolicy.effectiveNow(restored.seasonDay, 3_620_000L));
        DayClockPolicy.resume(restored.seasonDay, 3_620_000L);
        assertEquals(54_000L, DayClockPolicy.effectiveNow(restored.seasonDay, 3_654_000L));
        assertEquals(55_000L, late.startedAtEpochMs
                + late.scheduledWaveOffsetsSeconds.get(1) * 1000L);
    }

    @Test
    void corruptReservedSlotStopsRecoveryInsteadOfInventingAnotherSpawnLocation() throws Exception {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-corrupt-reservation";
        run.contentRevision = "ws-content-r2";
        RunSnapshot.EncounterState encounter = new RunSnapshot.EncounterState();
        encounter.encounterId = "DAY-1-ENCOUNTER";
        encounter.plannedEnemyIds.add("EN-D1-01");
        encounter.pendingWaveFromIndex = 0;
        encounter.pendingWaveEndIndex = 1;
        run.encounters.put(encounter.encounterId, encounter);
        RunRepository.season1(tempDirectory).save(run);
        assertThrows(IOException.class, () -> RunRepository.season1(tempDirectory).load());
    }

    @Test
    void residualUnissuedSlotsAndPhaseEndSurviveRestartWithoutPretendingTheyWereSpawned() throws Exception {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-residual-save";
        run.contentRevision = "ws-content-r2";
        run.state = "RUNNING";
        run.seasonDay.day = 1;
        run.seasonDay.state = "COMPLETED";
        run.seasonDay.warningStartedAtEpochMs = 250_000L;
        run.seasonDay.pressureStartedAtEpochMs = 340_000L;
        run.seasonDay.pressureEndsAtEpochMs = 430_000L;
        RunSnapshot.EncounterState encounter = new RunSnapshot.EncounterState();
        encounter.encounterId = "DAY-1-ENCOUNTER";
        encounter.day = 1;
        encounter.state = "RESIDUAL";
        encounter.plannedEnemyIds.addAll(List.of("EN-D1-01", "EN-D1-01", "EN-D1-02"));
        encounter.scheduledWaveEnds.addAll(List.of(1, 3));
        encounter.scheduledWaveOffsetsSeconds.addAll(List.of(0, 45));
        encounter.nextEnemyIndex = 1;
        encounter.waveIndex = 1;
        encounter.defeatedSpawnSlots.add(0);
        encounter.unspawnedResidualSlots.addAll(List.of(1, 2));
        run.encounters.put(encounter.encounterId, encounter);
        RunRepository.season1(tempDirectory).save(run);

        RunSnapshot restored = RunRepository.season1(tempDirectory).load().orElseThrow();
        assertEquals(430_000L, restored.seasonDay.pressureEndsAtEpochMs);
        var residual = restored.encounters.get(encounter.encounterId);
        assertEquals("RESIDUAL", residual.state);
        assertEquals(1, residual.nextEnemyIndex);
        assertEquals(List.of(1, 2), List.copyOf(residual.unspawnedResidualSlots));
        assertEquals(1, residual.waveIndex);
    }
}
