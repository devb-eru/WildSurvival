package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PressureObjectivePolicyTest {
    @Test
    void handledBudgetUsesSlotCostsOnceAcrossAllResponseKinds() {
        assertEquals(7, PressureObjectivePolicy.handledBudget(
                List.of(1, 2, 3, 4), Set.of(0, 1), Set.of(1), Set.of(3)));
        assertEquals(7, PressureObjectivePolicy.requiredHandledBudget(10));
        assertEquals(8, PressureObjectivePolicy.requiredHandledBudget(11));
    }

    @Test
    void pursuitRequiresSeventyPercentEvenAfterTravel() {
        var incomplete = evaluate("PURSUIT", 10, 6, 48.0, false, 40, 0, 0, 0, 2);
        assertEquals(PressureObjectivePolicy.Outcome.ACTIVE, incomplete.outcome());
        assertTrue(incomplete.modeObjectiveComplete());

        var clear = evaluate("PURSUIT", 10, 7, 0.0, false, 40, 0, 0, 0, 2);
        assertEquals(PressureObjectivePolicy.Outcome.FULL_CLEAR, clear.outcome());
    }

    @Test
    void blockedPursuitRequiresSeventySecondsAndSeventyPercent() {
        assertEquals(PressureObjectivePolicy.Outcome.ACTIVE,
                evaluate("PURSUIT", 10, 7, 0.0, true, 69, 0, 0, 0, 2).outcome());
        assertEquals(PressureObjectivePolicy.Outcome.FULL_CLEAR,
                evaluate("PURSUIT", 10, 7, 0.0, true, 70, 0, 0, 0, 2).outcome());
    }

    @Test
    void settlementBreachPrecedesTimeoutAndClearNeedsAWorkingCore() {
        assertEquals(PressureObjectivePolicy.Outcome.FACILITY_BREACH,
                evaluate("SETTLEMENT_ASSAULT", 10, 7, 0.0, false,
                        20, 0, 0, 0, 2).outcome());
        assertEquals(PressureObjectivePolicy.Outcome.FULL_CLEAR,
                evaluate("SETTLEMENT_ASSAULT", 10, 7, 0.0, false,
                        20, 1, 0, 0, 2).outcome());
    }

    @Test
    void riftNeedsEveryCoreAndBudgetForFullClear() {
        var open = evaluate("RIFT_PRESSURE", 10, 7, 0.0, false, 89, 0, 2, 1, 2);
        assertEquals(PressureObjectivePolicy.Outcome.ACTIVE, open.outcome());
        assertFalse(open.modeObjectiveComplete());

        var clear = evaluate("RIFT_PRESSURE", 10, 7, 0.0, false, 30, 0, 2, 2, 2);
        assertEquals(PressureObjectivePolicy.Outcome.FULL_CLEAR, clear.outcome());

        var residual = evaluate("RIFT_PRESSURE", 10, 7, 0.0, false, 90, 0, 2, 1, 2);
        assertEquals(PressureObjectivePolicy.Outcome.SURVIVED_RESIDUAL, residual.outcome());
        assertTrue(residual.residualCoreRequired());
    }

    @Test
    void partyWipeAlwaysHasHighestPriority() {
        var result = evaluate("PURSUIT", 10, 10, 100.0, false, 90, 1, 0, 0, 0);
        assertEquals(PressureObjectivePolicy.Outcome.PARTY_WIPE, result.outcome());
    }

    private PressureObjectivePolicy.Evaluation evaluate(String mode, int total, int handled,
                                                        double distance, boolean blocked, long elapsed,
                                                        int cores, int rifts, int stable, int survivors) {
        return PressureObjectivePolicy.evaluate(new PressureObjectivePolicy.Input(
                mode, total, handled, distance, blocked, elapsed, cores, rifts, stable, survivors));
    }
}
