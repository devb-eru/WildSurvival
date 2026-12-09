package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.IngredientEntry;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.RecipeEntry;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SurvivalProgressionRules(InterruptCore interruptCore, Clinic clinic,
                                       RevivalCore revivalCore, RevivalRitual revivalRitual,
                                       Map<String, BenchTrial> benchTrials, Training training) {
    private static final String DATA = "/season/day40-survival.json";
    private static final String METHOD_KEY = "evidence:interrupt-method:";
    private static final String PATTERN_KEY = "evidence:interrupt-pattern:";
    private static final String INTERRUPTED_KEY = "evidence:channel-interrupted:";

    public static SurvivalProgressionRules standard() {
        return Loaded.RULES;
    }

    private static final class Loaded {
        private static final SurvivalProgressionRules RULES = load();
    }

    private static SurvivalProgressionRules load() {
        var stream = SurvivalProgressionRules.class.getResourceAsStream(DATA);
        if (stream == null) throw new IllegalStateException("Missing " + DATA);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var rules = new Gson().fromJson(reader, SurvivalProgressionRules.class);
            if (rules.clinic().variants().size() != 2 || rules.revivalCore().variants().size() != 2
                    || rules.interruptCore().proof().confirmedCombatActionTags().size()
                    != rules.interruptCore().proof().distinctCount()
                    || rules.interruptCore().proof().consumed()) {
                throw new IllegalStateException("Invalid " + DATA);
            }
            return rules;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read " + DATA, failure);
        }
    }

    public List<RecipeEntry> recipes(List<RecipeEntry> published) {
        var projected = new ArrayList<RecipeEntry>();
        for (RecipeEntry recipe : published) {
            Variant clinicVariant = variant(clinic.variants(), recipe.id());
            Variant coreVariant = variant(revivalCore.variants(), recipe.id());
            if (clinicVariant != null) {
                projected.add(clinicRecipe(clinicVariant, recipe));
            } else if (coreVariant != null) {
                projected.add(coreRecipe(coreVariant));
            } else if (interruptCore.recipeId().equals(recipe.id())) {
                projected.add(new RecipeEntry(recipe.id(), recipe.outputId(), recipe.outputAmount(),
                        recipe.recipeType(), recipe.inputAuthority(), recipe.layout(), recipe.ingredients(), recipe.raw(),
                        interruptCore.minimumDay(), interruptCore.requiredResearchId(), "", 0, 0, ""));
            } else {
                projected.add(recipe);
            }
        }
        for (Variant clinicVariant : clinic.variants()) {
            if (!clinicVariant.preserveBundleSlots()) projected.add(clinicRecipe(clinicVariant, null));
        }
        for (Variant coreVariant : revivalCore.variants()) {
            if (published.stream().noneMatch(recipe -> coreVariant.recipeId().equals(recipe.id()))) {
                projected.add(coreRecipe(coreVariant));
            }
        }
        return List.copyOf(projected);
    }

    private RecipeEntry clinicRecipe(Variant rule, RecipeEntry existing) {
        List<IngredientEntry> slots = rule.preserveBundleSlots() ? existing.ingredients() : itemSlots(rule);
        String layout = rule.preserveBundleSlots() ? existing.layout() : "ORDERED_3X3";
        return new RecipeEntry(rule.recipeId(), clinic.itemId(), 1, "FACILITY_KIT", "RESOURCE-DATA-D20-001",
                layout, slots, List.of(), rule.minimumDay(), "",
                rule.requiredFacility() == null ? "" : rule.requiredFacility(), 0, 0, "");
    }

    private RecipeEntry coreRecipe(Variant rule) {
        var slots = new ArrayList<>(itemSlots(rule));
        slots.add(new IngredientEntry(1, "PROOF", revivalCore.requiredProof(), 1, false));
        return new RecipeEntry(rule.recipeId(), revivalCore.itemId(), 1, "CRAFT", "RECIPE-LIST-001",
                "ORDERED_3X3", List.copyOf(slots), List.of(), rule.minimumDay(), "", revivalCore.requiredFacility(),
                revivalCore.requiredFacilityLevel(), revivalCore.durationSeconds() * 20, revivalCore.progressionReservePolicy());
    }

    private static List<IngredientEntry> itemSlots(Variant variant) {
        return variant.slots().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .flatMap(slot -> slot.getValue().entrySet().stream().map(item ->
                        new IngredientEntry(slot.getKey(), "ITEM", item.getKey(), item.getValue(), true)))
                .toList();
    }

    private static Variant variant(List<Variant> candidates, String id) {
        return candidates.stream().filter(candidate -> candidate.recipeId().equals(id)).findFirst().orElse(null);
    }

    public boolean overridesRecipe(String recipeId) {
        return interruptCore.recipeId().equals(recipeId) || variant(clinic.variants(), recipeId) != null
                || variant(revivalCore.variants(), recipeId) != null;
    }

    public int projectedFirstDay(String itemId, int publishedFirstDay) {
        if (clinic.itemId().equals(itemId)) return clinic.firstDay();
        if (revivalCore.itemId().equals(itemId)) return revivalCore.firstDay();
        return publishedFirstDay;
    }

    public boolean matchesGate(RunSnapshot run, RecipeEntry recipe) {
        if (!overridesRecipe(recipe.id())) return true;
        if (run.day < recipe.minimumDay()) return false;
        if (interruptCore.recipeId().equals(recipe.id())) {
            return ReconstructionPolicy.researchComplete(run, interruptCore.requiredResearchId());
        }
        Variant clinicVariant = variant(clinic.variants(), recipe.id());
        if (clinicVariant != null) return run.discoveryIds.contains(clinicVariant.requiredDiscovery())
                && (clinicVariant.requiredFacility() == null
                || com.lsc.corp.wsplugin.facility.FacilityStateAccess.active(run, clinicVariant.requiredFacility())
                || run.facility != null && run.facility.active && clinicVariant.requiredFacility().equals(run.facility.id));
        Variant coreVariant = variant(revivalCore.variants(), recipe.id());
        return (coreVariant.maximumDay() == 0 || run.day <= coreVariant.maximumDay())
                && run.discoveryIds.contains(revivalCore.requiredDiscovery())
                && run.reconstructionPartIds.contains("B");
    }

    public ReconstructionPolicy.Processing processing(String recipeId) {
        if (interruptCore.recipeId().equals(recipeId)) {
            return new ReconstructionPolicy.Processing(interruptCore.requiredResearchId(),
                    interruptCore.processingSecondsByFacility());
        }
        if (variant(revivalCore.variants(), recipeId) != null) {
            return new ReconstructionPolicy.Processing("", Map.of(revivalCore.requiredFacility(), revivalCore.durationSeconds()));
        }
        return null;
    }

    public boolean hasInterruptProof(RunSnapshot run, int amount) {
        return interruptCore.proof().confirmedCombatActionTags().stream()
                .filter(tag -> run.committedKeys.contains(METHOD_KEY + tag)).count() >= amount;
    }

    public boolean dayThirtyNineObserved(RunSnapshot run) {
        var inputs = interruptCore.researchInputs();
        return observedPatterns(run) >= inputs.distinctPatternCount()
                && hasResonanceSources(run);
    }

    public boolean hasResonanceSources(RunSnapshot run) {
        var inputs = interruptCore.researchInputs();
        return inputs.resonanceEvidence().entrySet().stream()
                .filter(source -> run.discoveryIds.contains(source.getKey()))
                .filter(source -> run.committedKeys.contains(resonanceSuccessKey(source.getKey())))
                .count() >= inputs.distinctResonanceSources();
    }

    public String resonanceEvidenceId(String discoveryId) {
        return interruptCore.researchInputs().resonanceEvidence().get(discoveryId);
    }

    public String resonanceSuccessKey(String discoveryId) {
        return "discovery-evidence:" + discoveryId + ":COMPLETE:" + resonanceEvidenceId(discoveryId);
    }

    public long observedPatterns(RunSnapshot run) {
        return run.committedKeys.stream().filter(key -> key.startsWith(PATTERN_KEY)).count();
    }

    public boolean hasDistinctChannelInterrupts(RunSnapshot run) {
        String byBreak = INTERRUPTED_KEY + "BREAK:";
        String byParry = INTERRUPTED_KEY + "PARRY:";
        List<String> broken = run.committedKeys.stream().filter(key -> key.startsWith(byBreak))
                .map(key -> key.substring(byBreak.length())).toList();
        return run.committedKeys.stream().filter(key -> key.startsWith(byParry))
                .map(key -> key.substring(byParry.length()))
                .anyMatch(pattern -> broken.stream().anyMatch(other -> !pattern.equals(other)));
    }

    public String channelInterruptedKey(String method, String patternId) {
        if (!"BREAK".equals(method) && !"PARRY".equals(method)) throw new IllegalArgumentException(method);
        return INTERRUPTED_KEY + method + ":" + patternId;
    }

    public String methodKey(String tag) {
        if (!interruptCore.proof().confirmedCombatActionTags().contains(tag)) throw new IllegalArgumentException(tag);
        return METHOD_KEY + tag;
    }

    public String patternKey(String actionId) {
        return PATTERN_KEY + actionId;
    }

    public record InterruptCore(String recipeId, int minimumDay, String requiredResearchId,
                                ResearchInputs researchInputs, Proof proof,
                                Map<String, Integer> processingSecondsByFacility) { }
    public record ResearchInputs(String requiredDiscovery, int distinctPatternCount, int distinctResonanceSources,
                                 Map<String, String> resonanceEvidence, int durationSeconds) { }
    public record Proof(String id, int distinctCount, List<String> confirmedCombatActionTags, boolean consumed) { }
    public record Clinic(String facilityId, String itemId, int firstDay, List<Variant> variants) { }
    public record RevivalCore(String itemId, int firstDay, String requiredDiscovery, String requiredProof,
                              String requiredFacility, int requiredFacilityLevel, int durationSeconds,
                              String progressionReservePolicy, List<Variant> variants) { }
    public record BenchTrial(int minimumDay, List<String> prerequisites, String facilityId,
                             Map<String, Integer> items, int durationSeconds, double movementLimitBlocks) { }
    public record Training(String facilityId, int minimumDay, String enemyTemplateId, List<String> patterns,
                           int telegraphTicks, int betweenPatternsTicks, double initialBreak,
                           int durationSeconds, double maximumDistanceBlocks, String statusTargetGrade) { }
    public record Variant(String recipeId, int minimumDay, int maximumDay, String requiredDiscovery,
                          String requiredFacility, Map<Integer, Map<String, Integer>> slots,
                          boolean preserveBundleSlots) { }
    public record RevivalRitual(int minimumDay, String requiredEncounterResult, String requiredDiscovery,
                                String requiredProof, String facilityId, int minimumFacilityLevel,
                                int durationSeconds, int maximumCasters, int maximumUsesPerTargetPerRun,
                                double casterAp, double minimumInterruptDamage, double maximumMovementBlocks,
                                int coreCount, boolean consumeCoreOnCompletionCommit, double returnedHealthFraction,
                                double returnedAp, int returnedInjuryStacks, int protectionSeconds) { }
}
