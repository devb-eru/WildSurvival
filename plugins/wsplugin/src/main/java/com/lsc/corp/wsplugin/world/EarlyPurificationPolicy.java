package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.EnemyEntry;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class EarlyPurificationPolicy {
    static final Rules RULES = readRules();
    private static final String SAMPLE_KEY = "purification-mutation-sample:";

    private EarlyPurificationPolicy() { }

    public static int earliestDay(String id, int publishedDay) {
        return RULES.earliestDays().getOrDefault(id, publishedDay);
    }

    static boolean prerequisites(RunSnapshot run, String discovery) {
        if (!eligibleDay(run, discovery)) return false;
        return switch (discovery) {
            case "C14" -> run.discoveryIds.contains("C13") && run.defeatedBossIds.contains(RULES.requiredPriorBoss());
            case "C15" -> run.discoveryIds.contains("C04") && run.discoveryIds.contains("C14");
            case "C16" -> run.discoveryIds.contains("C15");
            default -> false;
        };
    }

    static boolean eligibleDay(RunSnapshot run, String discovery) {
        return run.day >= earliestDay(discovery, Integer.MAX_VALUE);
    }

    static boolean analyzedSamples(RunSnapshot run) {
        return RULES.samples().stream().allMatch(sample -> run.committedKeys.contains(sampleKey(sample)));
    }

    static List<String> sampleKeys() {
        return RULES.samples().stream().map(EarlyPurificationPolicy::sampleKey).toList();
    }

    static boolean eligiblePressureSample(RunSnapshot run, String encounterId, int slot, String entityId,
                                          EnemyEntry enemy, String variant) {
        PressureSamples options = RULES.pressureSamples();
        if (run.seasonDay == null || run.seasonDay.lockedResourceBudgets.size() <= options.budgetLane()
                || run.seasonDay.lockedResourceBudgets.get(options.budgetLane()) < options.budgetCost()
                || (!options.earlyDays().contains(run.day) && run.day < options.laterMinimumDay())
                || !enemy.rewardsPlayers() || (!enemy.elite()
                && !options.minorVariants().contains(variant) && !options.corruptionEnemies().contains(enemy.id()))) {
            return false;
        }
        var encounter = run.encounters.get(encounterId);
        if (encounter == null || encounter.day != run.day || !"ACTIVE".equals(encounter.state)
                || run.committedKeys.contains(pressureSampleKey(encounterId))
                || slot < 0 || slot >= encounter.plannedEnemyIds.size()
                || !enemy.id().equals(encounter.plannedEnemyIds.get(slot))
                || encounter.defeatedSpawnSlots.contains(slot) || encounter.sealedSpawnSlots.contains(slot)) {
            return false;
        }
        var reserved = encounter.pressureSpawnSlots.get(slot);
        return reserved != null && entityId.equals(reserved.entityUuid);
    }

    static String pressureSampleKey(String encounterId) {
        return "purification-pressure-sample:" + encounterId;
    }

    static String sampleKey(Sample sample) {
        return SAMPLE_KEY + sample.category() + ":" + sample.itemId();
    }

    static boolean verifiedCatalystSynthesis(RunSnapshot run) {
        return run.resourceTransactions.values().stream().anyMatch(tx -> "COMMITTED".equals(tx.state)
                && RULES.reactionRecipeId().equals(tx.costId) && RULES.reactionOutputId().equals(tx.outputId)
                && tx.inputSignature != null && !tx.inputSignature.isBlank());
    }

    static String qualifyingField(RunSnapshot run, String world, double x, double y, double z, long now, String preferred) {
        return qualifyingField(run, world, x, y, z, now, preferred, ignored -> true);
    }

    static String qualifyingField(RunSnapshot run, String world, double x, double y, double z, long now, String preferred,
                                  java.util.function.Predicate<String> eligible) {
        String candidate = null;
        double radius = RULES.portableRadiusBlocks();
        for (RunSnapshot.FacilityInstanceState field : FacilityStateAccess.instances(run).values()) {
            if (!RULES.portableFacilityId().equals(field.facilityType) || !"ACTIVE".equals(field.state)
                    || field.hp <= 0.0 || !world.equals(field.world) || FacilityStateAccess.expired(field, now)
                    || !eligible.test(field.instanceId)) continue;
            double dx = field.x + .5 - x;
            double dy = field.y + .5 - y;
            double dz = field.z + .5 - z;
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            if (field.instanceId.equals(preferred)) return preferred;
            if (candidate == null || field.instanceId.compareTo(candidate) < 0) candidate = field.instanceId;
        }
        return candidate;
    }

    static Exposure continueExposure(Exposure previous, String runId, String purifier, long now) {
        return previous != null && runId.equals(previous.runId()) && purifier.equals(previous.facilityId())
                ? previous : new Exposure(runId, purifier, now);
    }

    static boolean sustained(Exposure exposure, long now) {
        return now - exposure.startedAt() >= RULES.portableDurationMillis();
    }

    private static Rules readRules() {
        String path = "/season/early-purification.json";
        var stream = EarlyPurificationPolicy.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Rules rules = new Gson().fromJson(reader, Rules.class);
            if (rules.samples().stream().map(Sample::category).distinct().count() != 3
                    || rules.samples().stream().map(Sample::itemId).distinct().count() != 3
                    || rules.portableDurationMillis() != 30_000L) throw new IllegalStateException("Invalid " + path);
            return rules;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read " + path, failure);
        }
    }

    record Exposure(String runId, String facilityId, long startedAt) { }
    record Sample(String category, String itemId, String label, String display) { }
    record PressureSamples(List<Integer> earlyDays, int laterMinimumDay, String resourceId, int amount,
                           int budgetLane, int budgetCost, List<String> minorVariants, List<String> corruptionEnemies) { }
    record Rules(Map<String, Integer> earliestDays, String analyzerItemId, String requiredPriorBoss,
                         List<Sample> samples, String reactionRecipeId, String reactionOutputId,
                         PressureSamples pressureSamples, String portableFacilityId, long portableDurationMillis,
                         double portableRadiusBlocks) { }

}
