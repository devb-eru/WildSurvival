package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

record StatusDiscoveryRules(int c08SurvivedTypes, int c08AnalyzedSamples, int c09DistinctNeutralizations,
                            int c09IngredientCategories, int c11ComparedSamples, int c11CombatSuccesses,
                            int portableSampleCapacity, String portableItem, String medicineItem,
                            String researchFacility, String purificationSample, Map<String, String> samples,
                            Set<String> neutralizableStatuses, Map<String, String> cleanseMethods) {
    static final StatusDiscoveryRules S1 = load();
    static final List<String> NODES = List.of("C08", "C09", "C11");
    static final Set<String> INGREDIENT_CATEGORIES = Set.of("MILK", "HONEY", "HERB", "PURIFICATION");

    StatusDiscoveryRules {
        samples = Map.copyOf(samples);
        neutralizableStatuses = Set.copyOf(neutralizableStatuses);
        cleanseMethods = Map.copyOf(cleanseMethods);
        if (c08SurvivedTypes < 1 || c08AnalyzedSamples < 1 || c08AnalyzedSamples > portableSampleCapacity
                || c09DistinctNeutralizations < 1 || c09DistinctNeutralizations > neutralizableStatuses.size()
                || c09IngredientCategories < 1 || c09IngredientCategories > 4 || c11ComparedSamples < 1
                || c11ComparedSamples > samples.size() || c11CombatSuccesses < 1 || portableSampleCapacity < 1
                || portableItem.isBlank() || medicineItem.isBlank() || researchFacility.isBlank()
                || purificationSample.isBlank() || cleanseMethods.isEmpty()) {
            throw new IllegalArgumentException("Invalid Season 1 status discovery data");
        }
    }

    void verify(ProductionContentCatalog content) {
        if (!content.discoveriesById().keySet().containsAll(NODES)
                || !content.nonEquipmentItemsById().containsKey(portableItem)
                || !content.materialsById().keySet().containsAll(samples.keySet())
                || !content.materialsById().keySet().containsAll(Set.of(medicineItem, purificationSample))
                || !content.facilitiesById().containsKey(researchFacility)
                || !content.statusesById().keySet().containsAll(samples.values())) {
            throw new IllegalArgumentException("Season 1 status discovery data references unknown catalog IDs");
        }
    }

    private static StatusDiscoveryRules load() {
        var source = Objects.requireNonNull(StatusDiscoveryRules.class.getResourceAsStream(
                "/season/status-discoveries.json"), "Season 1 status discovery data");
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, StatusDiscoveryRules.class);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
