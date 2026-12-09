package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SurvivalProgressionRulesTest {
    private final SurvivalProgressionRules rules = SurvivalProgressionRules.standard();

    @Test
    void revivalRecipesUseIndependentDayBoundariesAndKeepPartBAsNonConsumingProof() {
        var projected = rules.recipes(List.of());
        var early = projected.stream().filter(row -> row.id().equals("WSRCP-D21-REVIVAL")).findFirst().orElseThrow();
        var regular = projected.stream().filter(row -> row.id().equals("WSRCP-D31-S01")).findFirst().orElseThrow();
        var run = new RunSnapshot();
        run.discoveryIds.add("C16");
        run.day = 21;
        assertFalse(rules.matchesGate(run, early));
        run.reconstructionPartIds.add("B");
        assertTrue(rules.matchesGate(run, early));
        assertFalse(rules.matchesGate(run, regular));
        run.day = 30;
        assertTrue(rules.matchesGate(run, early));
        run.day = 31;
        assertFalse(rules.matchesGate(run, early));
        assertTrue(rules.matchesGate(run, regular));
        assertEquals("FAC-S11", regular.requiredFacilityId());
        assertEquals(1, regular.requiredFacilityLevel());
        assertEquals(1_200, regular.processTicks());
        assertEquals(Map.of("FAC-S11", 60), rules.processing(regular.id()).stations());
        assertTrue(regular.ingredients().contains(
                new ProductionContentCatalog.IngredientEntry(4, "ITEM", "WSR-HARD_AGGREGATE", 1, true)));
        assertTrue(regular.ingredients().stream().anyMatch(ingredient -> "WSP-REBUILD-PART-B".equals(ingredient.key())
                && "PROOF".equals(ingredient.kind()) && !ingredient.consume()));
    }

    @Test
    void repeatedMethodAndSameInterruptedPatternDoNotProvideDistinctEvidence() {
        var run = new RunSnapshot();
        run.committedKeys.add(rules.methodKey("PARRY"));
        run.committedKeys.add(rules.methodKey("PARRY"));
        run.committedKeys.add(rules.methodKey("COUNTER"));
        assertFalse(rules.hasInterruptProof(run, 3));
        run.committedKeys.add(rules.methodKey("STATUS_CONVERT"));
        assertTrue(rules.hasInterruptProof(run, 3));
        run.committedKeys.add(rules.channelInterruptedKey("BREAK", "ED50-1"));
        run.committedKeys.add(rules.channelInterruptedKey("PARRY", "ED50-1"));
        assertFalse(rules.hasDistinctChannelInterrupts(run));
        run.committedKeys.add(rules.channelInterruptedKey("PARRY", "ED50-2"));
        assertTrue(rules.hasDistinctChannelInterrupts(run));
    }

    @Test
    void dayThirtyNineObservationNeedsFourPatternsAndTheThreeApprovedDiscoveries() {
        var run = new RunSnapshot();
        run.discoveryIds.addAll(List.of("C22", "C24", "C26"));
        for (int index = 1; index <= 4; index++) run.committedKeys.add(rules.patternKey("ED50-" + index));
        assertFalse(rules.dayThirtyNineObserved(run));
        run.discoveryIds.add("C25");
        assertFalse(rules.dayThirtyNineObserved(run));
        for (String discovery : List.of("C22", "C24", "C25")) {
            run.committedKeys.add(rules.resonanceSuccessKey(discovery));
        }
        assertTrue(rules.dayThirtyNineObserved(run));
        assertEquals(Map.of("FAC-S08", 150, "FAC-P04", 225), rules.processing("WSRCP-D50-P10").stations());
    }

    @Test
    void theTwoResonanceBenchTrialsUseTheirOwnMaterialsAndThePhysicalTrainingUsesRegisteredPatterns() {
        var tool = rules.benchTrials().get("C22");
        assertEquals(Map.of("WSR-HARD_AGGREGATE", 1, "WSR-REINFORCED_ALLOY", 1, "WSR-RESONANT_RESIDUE", 1),
                tool.items());
        var stability = rules.benchTrials().get("C25");
        assertEquals(Map.of("WSR-STABLE_CORE", 1, "WSR-HIGH_DENSITY_ALLOY", 1, "WSR-PATTERN_RESIDUE", 1),
                stability.items());
        assertEquals(3, tool.durationSeconds());
        assertEquals(3, stability.durationSeconds());
        assertEquals("FAC-S10", rules.training().facilityId());
        assertEquals(2, rules.training().patterns().stream().distinct().count());
        assertEquals("BOSS", rules.training().statusTargetGrade());
    }
}
