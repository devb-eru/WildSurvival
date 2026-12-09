package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.RecipeEntry;
import com.lsc.corp.wsplugin.finale.FinalProgressionRules;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressionCraftReserveTest {
    @Test
    void optionalCraftCannotIncreaseAShortageInTheRemainingCallAndReconstructionRecipes() throws Exception {
        var bundles = new ContentBundleService(getClass().getClassLoader());
        bundles.loadAndValidate();
        var recipes = bundles.productionCatalog().recipes().stream().map(FinalProgressionRules.S1::keyRecipe)
                .collect(Collectors.toUnmodifiableMap(RecipeEntry::id, entry -> entry));
        RunSnapshot run = new RunSnapshot();
        run.day = 31;
        String aggregate = "WSR-HARD_AGGREGATE";
        assertFalse(ProgressionCraftReserve.addedShortages(run, recipes::get, Map.of(aggregate, 1),
                Map.of(aggregate, 1)).isEmpty());
        assertTrue(ProgressionCraftReserve.addedShortages(run, recipes::get, Map.of(aggregate, 200),
                Map.of(aggregate, 1)).isEmpty());

        run.defeatedBossIds.add("BOSS-D40");
        run.finalObjective.signalKeyAvailable = true;
        for (int index = 1; index <= 7; index++) {
            RunSnapshot.FacilityInstanceState facility = new RunSnapshot.FacilityInstanceState();
            facility.facilityType = "FAC-R0" + Math.min(index, 5);
            facility.hp = 100;
            run.facilities.put("facility-" + index, facility);
        }
        assertTrue(ProgressionCraftReserve.addedShortages(run, recipes::get, Map.of(aggregate, 1),
                Map.of(aggregate, 1)).isEmpty());
    }
}
