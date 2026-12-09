package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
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

    static String sampleKey(Sample sample) {
        return SAMPLE_KEY + sample.category() + ":" + sample.itemId();
    }

    static boolean verifiedCatalystSynthesis(RunSnapshot run) {
        return run.resourceTransactions.values().stream().anyMatch(tx -> "COMMITTED".equals(tx.state)
                && RULES.reactionRecipeId().equals(tx.costId) && RULES.reactionOutputId().equals(tx.outputId)
                && tx.inputSignature != null && !tx.inputSignature.isBlank());
    }

    static String qualifyingField(RunSnapshot run, String world, double x, double y, double z, long now, String preferred) {
        String candidate = null;
        double radius = RULES.portableRadiusBlocks();
        for (RunSnapshot.FacilityInstanceState field : FacilityStateAccess.instances(run).values()) {
            if (!RULES.portableFacilityId().equals(field.facilityType) || !"ACTIVE".equals(field.state)
                    || field.hp <= 0.0 || !world.equals(field.world) || FacilityStateAccess.expired(field, now)) continue;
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
    record Rules(Map<String, Integer> earliestDays, String analyzerItemId, String requiredPriorBoss,
                         List<Sample> samples, String reactionRecipeId, String reactionOutputId,
                         String portableFacilityId, long portableDurationMillis, double portableRadiusBlocks) { }

}
