package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Set;

public final class DiscoveryPolicy {
    private DiscoveryPolicy() { }

    public static String desiredState(ProductionContentCatalog.DiscoveryEntry definition,
                                      RunSnapshot run, RunSnapshot.DiscoveryNodeState state) {
        if (run.discoveryIds.contains(definition.id()) || "MASTERED".equals(state.state)) {
            return "MASTERED".equals(state.state) ? "MASTERED" : "DISCOVERED";
        }
        boolean prerequisites = prerequisites(definition, run);
        if (!prerequisites || run.day < earliestDay(definition)) return "HIDDEN";
        if (state.evidence.stream().anyMatch(value -> value.startsWith("COMPLETE:"))) return "DISCOVERED";
        int evidenceCount = state.evidence.size();
        if (evidenceCount >= 3) return "EXPERIMENT";
        if (evidenceCount >= 2) return "HYPOTHESIS";
        return "CLUE";
    }

    public static boolean mayComplete(ProductionContentCatalog.DiscoveryEntry definition,
                                      RunSnapshot run, Set<String> evidence) {
        return run.day >= earliestDay(definition)
                && prerequisites(definition, run)
                && evidence.stream().anyMatch(value -> value.startsWith("COMPLETE:"));
    }

    private static int earliestDay(ProductionContentCatalog.DiscoveryEntry definition) {
        int rescueDay = MockRescueRules.S1.earliestDay(definition.id(), definition.recommendedDayMin());
        return EarlyPurificationPolicy.earliestDay(definition.id(), rescueDay);
    }

    private static boolean prerequisites(ProductionContentCatalog.DiscoveryEntry definition, RunSnapshot run) {
        return definition.prerequisiteIds().stream().allMatch(run.discoveryIds::contains)
                && (!"C29".equals(definition.id()) || run.discoveryIds.contains("C28"));
    }
}
