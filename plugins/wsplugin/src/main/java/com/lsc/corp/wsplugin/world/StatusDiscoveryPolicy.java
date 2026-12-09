package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class StatusDiscoveryPolicy {
    static final String SURVIVED = "SURVIVED:";
    static final String ANALYZED = "ANALYZED:";
    static final String NEUTRALIZED = "NEUTRALIZED:";
    static final String COMBINATION = "COMBINATION:";
    static final String COMPARED = "COMPARED:";
    static final String COMBAT = "COMBAT:";
    private static final String OBSERVATION = "EVIDENCE:";
    private final StatusDiscoveryRules rules;

    StatusDiscoveryPolicy(StatusDiscoveryRules rules) {
        this.rules = rules;
    }

    boolean available(RunSnapshot run, ProductionContentCatalog.DiscoveryEntry node) {
        return run != null && "SEASON_1".equals(run.runType) && "RUNNING".equals(run.state)
                && run.day >= node.recommendedDayMin() && run.discoveryIds.containsAll(node.prerequisiteIds())
                && !run.discoveryIds.contains(node.id());
    }

    Set<String> values(RunSnapshot run, String node, String kind) {
        var state = run.discoveryNodes.get(node);
        if (state == null) return Set.of();
        var prefix = OBSERVATION + kind;
        var values = new HashSet<String>();
        for (String entry : state.evidence) {
            if (entry.startsWith(prefix)) values.add(entry.substring(prefix.length()));
        }
        return values;
    }

    String conclusion(RunSnapshot run, String node) {
        return switch (node) {
            case "C08" -> values(run, node, SURVIVED).size() >= rules.c08SurvivedTypes() ? "SURVIVED_HARMFUL_STATUSES"
                    : sampleCount(run, node, ANALYZED) >= rules.c08AnalyzedSamples() ? "ANALYZED_MEDICAL_SAMPLES" : null;
            case "C09" -> neutralizations(run) >= rules.c09DistinctNeutralizations() ? "NEUTRALIZED_DISTINCT_STATUSES"
                    : values(run, node, COMBINATION).stream().anyMatch(this::validCombination) ? "TESTED_REMEDY_CATEGORIES" : null;
            case "C11" -> sampleCount(run, node, COMPARED) >= rules.c11ComparedSamples() ? "COMPARED_STATUS_SAMPLES"
                    : values(run, node, COMBAT).size() >= rules.c11CombatSuccesses() ? "CONFIRMED_COMBAT_RESPONSES" : null;
            default -> throw new IllegalArgumentException("Unexpected status discovery " + node);
        };
    }

    long sampleCount(RunSnapshot run, String node, String kind) {
        return values(run, node, kind).stream().filter(rules.samples()::containsKey).count();
    }

    List<String> newSamples(RunSnapshot run, String node, String proof, Set<String> heldSamples, int capacity) {
        var studied = values(run, node, proof);
        return heldSamples.stream().filter(rules.samples()::containsKey).filter(id -> !studied.contains(id))
                .sorted().limit(capacity).toList();
    }

    String combination(Set<String> categories) {
        var selected = categories.stream().filter(StatusDiscoveryRules.INGREDIENT_CATEGORIES::contains).sorted()
                .limit(rules.c09IngredientCategories()).toList();
        return selected.size() == rules.c09IngredientCategories() ? String.join("+", selected) : null;
    }

    int neutralizations(RunSnapshot run) {
        var masks = new HashMap<String, Set<String>>();
        for (String entry : values(run, "C09", NEUTRALIZED)) {
            String[] parts = entry.split(":", -1);
            if (parts.length == 2 && rules.neutralizableStatuses().contains(parts[0])
                    && rules.cleanseMethods().containsValue(parts[1])) {
                masks.computeIfAbsent(parts[0], ignored -> new HashSet<>()).add(parts[1]);
            }
        }
        var statusByMethod = new HashMap<String, String>();
        for (String status : masks.keySet()) match(status, masks, statusByMethod, new HashSet<>());
        return statusByMethod.size();
    }

    private boolean match(String status, Map<String, Set<String>> masks, Map<String, String> statusByMethod,
                          Set<String> visited) {
        for (String method : masks.get(status)) {
            if (!visited.add(method)) continue;
            String current = statusByMethod.get(method);
            if (current == null || match(current, masks, statusByMethod, visited)) {
                statusByMethod.put(method, status);
                return true;
            }
        }
        return false;
    }

    private boolean validCombination(String evidence) {
        Set<String> categories = new HashSet<>(List.of(evidence.split("\\+")));
        return categories.size() >= rules.c09IngredientCategories()
                && StatusDiscoveryRules.INGREDIENT_CATEGORIES.containsAll(categories);
    }
}
