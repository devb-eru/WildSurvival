package com.lsc.corp.wsplugin.finale;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Execution values that extend the locked Season 1 catalog without rewriting it. */
public record FinalProgressionRules(
        int finalDay, int keyDay, String keyResearchId, String keyFacilityId, int keyProcessTicks,
        int stageOneRetrySeconds,
        boolean firstWithdrawalReturnsKey, String completionTitle, List<String> responseHeaders,
        int minimumEndlessWaves, int recoveryDeadlineDays, int recoveryReserve,
        List<EndlessProfile> endlessProfiles, Map<String, Integer> keyInputs, Map<String, MaterialRecovery> materials,
        String keyRecoveryEventId) {
    public static final String KEY = "WSR-FINAL_SIGNAL_KEY";
    public static final String KEY_RECIPE = "WSRCP-FINAL-KEY";
    public static final FinalProgressionRules S1 = load();

    public FinalProgressionRules {
        endlessProfiles = List.copyOf(endlessProfiles);
        keyInputs = Map.copyOf(keyInputs);
        materials = Map.copyOf(materials);
        responseHeaders = List.copyOf(responseHeaders);
        if (keyDay < 1 || finalDay != keyDay + 1 || stageOneRetrySeconds < 1 || recoveryDeadlineDays < 1
                || minimumEndlessWaves < 1 || recoveryReserve < 1 || endlessProfiles.size() != 5
                || keyInputs.isEmpty() || !materials.keySet().containsAll(keyInputs.keySet())
                || keyInputs.values().stream().anyMatch(value -> value < 1)
                || keyResearchId.isBlank() || keyFacilityId.isBlank() || keyProcessTicks < 20
                || keyRecoveryEventId.isBlank()
                || completionTitle.isBlank() || responseHeaders.size() != 3) {
            throw new IllegalArgumentException("Invalid Season 1 Final progression data");
        }
    }

    private static FinalProgressionRules load() {
        InputStream source = Objects.requireNonNull(FinalProgressionRules.class.getResourceAsStream(
                "/season/final-progression.json"), "Season 1 Final progression data");
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, FinalProgressionRules.class);
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    public EndlessProfile profile(int day) {
        if (day <= finalDay) throw new IllegalArgumentException("Endless rotation starts after the Final unlock Day");
        return endlessProfiles.get((day - finalDay - 1) % endlessProfiles.size());
    }

    public int threatBudget(int day) {
        EndlessProfile profile = profile(day);
        long growth = 2L * ((day - finalDay - 1) / endlessProfiles.size());
        return (int) Math.min(profile.budgetCap(), profile.baseBudget() + growth);
    }

    public ProductionContentCatalog.RecipeEntry keyRecipe(ProductionContentCatalog.RecipeEntry original) {
        if (!KEY_RECIPE.equals(original.id())) return original;
        var ingredients = original.ingredients().stream().map(input -> new ProductionContentCatalog.IngredientEntry(
                input.slot(), input.kind(), input.key(), Objects.requireNonNull(keyInputs.get(input.key())),
                input.consume())).toList();
        if (ingredients.size() != keyInputs.size() || !KEY.equals(original.outputId())) {
            throw new IllegalArgumentException("The locked Final key recipe differs from the executable input table");
        }
        return new ProductionContentCatalog.RecipeEntry(original.id(), original.outputId(), original.outputAmount(),
                original.recipeType(), original.inputAuthority(), original.layout(), ingredients, original.raw(),
                keyDay, keyResearchId, keyFacilityId, 1, keyProcessTicks, original.progressionReservePolicy());
    }

    public record EndlessProfile(String name, int baseBudget, int budgetCap, String eventId) {
        public EndlessProfile {
            if (name.isBlank() || eventId.isBlank() || baseBudget < 1 || budgetCap < baseBudget) {
                throw new IllegalArgumentException("Invalid endless Day profile");
            }
        }
    }

    public record MaterialRecovery(int value, String eventId) {
        public MaterialRecovery {
            if (value < 1 || eventId.isBlank()) throw new IllegalArgumentException("Invalid recovery reservation");
        }
    }
}
