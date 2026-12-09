package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

record MidseasonDiscoveryRules(String mutationDiscoveryId, int distinctCombatPatterns, Set<String> observedVariants,
                               String riftDiscoveryId, String riftEventId, int riftMinimumDay,
                               String riftReplayDiscovery, int riftPoints, int riftChannelSeconds) {
    private static final String RESOURCE = "/season/midseason-discoveries.json";

    static MidseasonDiscoveryRules load() {
        var stream = MidseasonDiscoveryRules.class.getResourceAsStream(RESOURCE);
        if (stream == null) throw new IllegalStateException("Missing " + RESOURCE);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var rules = new Gson().fromJson(reader, MidseasonDiscoveryRules.class);
            if (rules.distinctCombatPatterns() <= 0 || rules.observedVariants().isEmpty()
                    || rules.riftPoints() != 3 || rules.riftChannelSeconds() <= 0) {
                throw new IllegalArgumentException("Invalid " + RESOURCE);
            }
            return rules;
        } catch (IOException error) {
            throw new IllegalStateException("Cannot load " + RESOURCE, error);
        }
    }

    void validateAgainst(ProductionContentCatalog catalog) {
        var event = catalog.eventsById().get(riftEventId);
        if (event == null || event.firstDay() != riftMinimumDay || !event.mainEvent()
                || !catalog.discoveriesById().containsKey(riftDiscoveryId)
                || !catalog.discoveriesById().containsKey(riftReplayDiscovery)
                || !catalog.discoveriesById().containsKey(mutationDiscoveryId)) {
            throw new IllegalArgumentException("Invalid combat discovery or rift event reference");
        }
    }

    Set<String> observations(String variant, String actionId, String actualStatus) {
        Set<String> result = new LinkedHashSet<>();
        if (variant != null && observedVariants.contains(variant)) result.add("MUTATION-VARIANT:" + variant);
        if (actionId != null && !actionId.isBlank() && actualStatus != null && !actualStatus.isBlank()
                && !"NONE".equals(actualStatus)) result.add("MUTATION-PATTERN:" + actionId + ":" + actualStatus);
        return result;
    }

    boolean sufficientCombatPatterns(Set<String> evidence) {
        return evidence.stream().filter(value -> value.startsWith("EVIDENCE:MUTATION-VARIANT:")
                || value.startsWith("EVIDENCE:MUTATION-PATTERN:")).count() >= distinctCombatPatterns;
    }

    boolean riftCanOpen(RunSnapshot run) {
        if (run.seasonDay == null || run.day < riftMinimumDay || run.discoveryIds.contains(riftDiscoveryId)) return false;
        if (run.day == riftMinimumDay) return run.seasonDay.eventQueue.contains(riftEventId);
        return run.discoveryIds.contains(riftReplayDiscovery);
    }

    boolean riftComplete(MidseasonRiftState rift) {
        return rift != null && rift.sites.size() == riftPoints
                && rift.sites.values().stream().map(site -> site.x + ":" + site.y + ":" + site.z).distinct().count() == riftPoints
                && rift.sites.values().stream().allMatch(site -> site.stabilized);
    }
}
