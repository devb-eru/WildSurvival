package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog.RecipeEntry;
import com.lsc.corp.wsplugin.finale.FinalProgressionRules;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

final class ProgressionCraftReserve {
    private static final String[] RECONSTRUCTION_FACILITIES = {"R01", "R02", "R03", "R04", "R05"};
    // Expand outputs before any recipes that produce their inputs. The revival materials remain ledger inputs.
    private static final String[] PROCESSING_ORDER = {"P10", "P11", "P12", "P13", "P14", "P09", "P08", "P07", "P05"};

    private ProgressionCraftReserve() { }

    static Map<String, Integer> addedShortages(RunSnapshot run, Function<String, RecipeEntry> recipes,
                                               Map<String, Integer> available, Map<String, Integer> optionalCost) {
        Map<String, Integer> remaining = new LinkedHashMap<>(available);
        optionalCost.forEach((id, count) -> remaining.merge(id, -count, Integer::sum));
        Map<String, Integer> planned = required(run, recipes, available);
        Map<String, Integer> after = required(run, recipes, remaining);
        Map<String, Integer> shortages = new LinkedHashMap<>();
        for (String id : optionalCost.keySet()) {
            int beforeDeficit = Math.max(0, planned.getOrDefault(id, 0) - available.getOrDefault(id, 0));
            int afterDeficit = Math.max(0, after.getOrDefault(id, 0) - remaining.getOrDefault(id, 0));
            if (afterDeficit > beforeDeficit) shortages.put(id, afterDeficit);
        }
        return shortages;
    }

    private static Map<String, Integer> required(RunSnapshot run, Function<String, RecipeEntry> recipes,
                                                  Map<String, Integer> available) {
        Map<String, Integer> needed = new LinkedHashMap<>();
        if (!run.defeatedBossIds.contains("BOSS-D40")) {
            RecipeEntry call = recipes.apply("WSRCP-D40-CALL");
            if (available.getOrDefault(call.outputId(), 0) == 0) addIngredients(needed, call, 1);
        }
        for (String suffix : RECONSTRUCTION_FACILITIES) {
            int existing = (int) run.facilities.values().stream().filter(facility ->
                    ("FAC-" + suffix).equals(facility.facilityType) && facility.hp > 0).count();
            int count = Math.max(0, ("R05".equals(suffix) ? 3 : 1) - existing);
            if (count > 0) addIngredients(needed, recipes.apply("WSRCP-" + suffix), count);
        }
        if (!run.finalObjective.signalKeyAvailable && run.finalObjective.stage < 2) {
            addIngredients(needed, recipes.apply(FinalProgressionRules.KEY_RECIPE), 1);
        }
        for (String suffix : PROCESSING_ORDER) {
            RecipeEntry recipe = recipes.apply("WSRCP-D50-" + suffix);
            int missing = needed.getOrDefault(recipe.outputId(), 0) - available.getOrDefault(recipe.outputId(), 0);
            if (missing > 0) addIngredients(needed, recipe, Math.ceilDiv(missing, recipe.outputAmount()));
        }
        return needed;
    }

    private static void addIngredients(Map<String, Integer> needed, RecipeEntry recipe, int batches) {
        for (var ingredient : recipe.ingredients()) {
            if (ingredient.consume() && "ITEM".equals(ingredient.kind())) {
                needed.merge(ingredient.key(), ingredient.amount() * batches, Integer::sum);
            }
        }
    }
}
