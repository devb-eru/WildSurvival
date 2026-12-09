package com.lsc.corp.wsplugin.finale;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FinalProgressionRegressionTest {
    @Test
    void endlessRotationRaisesOnlyBudgetAndStaysWithinEachProfileCap() {
        var rules = FinalProgressionRules.S1;
        assertEquals(List.of(90, 94, 98, 102, 108),
                java.util.stream.IntStream.rangeClosed(51, 55).map(rules::threatBudget).boxed().toList());
        assertEquals(92, rules.threatBudget(56));
        assertEquals(110, rules.threatBudget(Integer.MAX_VALUE - 1));
        assertEquals(600, rules.stageOneRetrySeconds());
        assertTrue(rules.firstWithdrawalReturnsKey());
    }

    @Test
    void keyOverlayKeepsTheOrderedSlotsAndConsumesOneOfEachInput() {
        var rules = FinalProgressionRules.S1;
        var ids = List.of("WSR-STABILIZED_FRAME", "WSR-POWER_MATRIX", "WSR-CALIBRATED_LENS", "WSR-PURIFY_MATRIX");
        var inputs = java.util.stream.IntStream.range(0, ids.size()).mapToObj(slot ->
                new ProductionContentCatalog.IngredientEntry(slot, "ITEM", ids.get(slot), 2, true)).toList();
        var old = new ProductionContentCatalog.RecipeEntry(FinalProgressionRules.KEY_RECIPE,
                FinalProgressionRules.KEY, 1, "CRAFT", "RESOURCE-DATA-D50-001",
                "ORDERED_3X3", inputs, List.of());
        var current = rules.keyRecipe(old);
        assertEquals(49, current.minimumDay());
        assertEquals("RS-D49-CALIBRATION", current.requiredResearchId());
        assertEquals("FAC-R01", current.requiredFacilityId());
        assertEquals(3600, current.processTicks());
        assertEquals(List.of(0, 1, 2, 3), current.ingredients().stream()
                .map(ProductionContentCatalog.IngredientEntry::slot).toList());
        assertTrue(current.ingredients().stream().allMatch(item -> item.amount() == 1 && item.consume()));
        assertTrue(old.ingredients().stream().allMatch(item -> item.amount() == 2));
    }

    @Test
    void legacyCompletedStageRepairsTheRunAndCapturesStableResultsBeforePresentation() {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-legacy";
        run.state = "RUNNING";
        run.day = 56;
        run.finalObjective.state = "COMPLETED";
        run.finalObjective.completionCommitted = true;
        run.finalObjective.coreSubdued = true;
        run.finalObjective.purificationTicks = 3_600;
        run.finalObjective.confirmationUuids.add("member");
        run.discoveryIds.add("C30");
        run.committedKeys.add("world:FIRST_SIGNAL_SENT");
        run.finalObjective.completedTransactionSteps.add(FinalCompletionPolicy.PRESENTATION);
        assertTrue(FinalCompletionPolicy.oldCompletionNeedsRepair(run));
        assertFalse(FinalCompletionPolicy.committed(run));

        FinalCompletionPolicy.commit(run, "signal", 8_000);

        assertTrue(FinalCompletionPolicy.committed(run));
        assertEquals("final-completion:s1-legacy", run.finalObjective.result.completionId);
        assertEquals(56, run.finalObjective.result.completedDay);
        assertFalse(run.finalObjective.completedTransactionSteps.contains(FinalCompletionPolicy.PRESENTATION));
        assertEquals(3, run.finalObjective.result.responseHeaders.size());
        assertFalse(FinalCompletionPolicy.oldCompletionNeedsRepair(run));
    }
}
