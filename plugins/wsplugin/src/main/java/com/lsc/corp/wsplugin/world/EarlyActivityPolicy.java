package com.lsc.corp.wsplugin.world;

import java.util.ArrayList;
import java.util.List;

public final class EarlyActivityPolicy {
    private static final List<String> RESOURCE_IDS = List.of(
            "WSR-WOOD", "WSR-RATION", "WSR-IRON", "WSR-COPPER", "WSR-TISSUE");

    private EarlyActivityPolicy() {
    }

    public static int requiredInteractions(String objectiveText) {
        if (objectiveText == null) return 1;
        if (objectiveText.contains("3회") || objectiveText.contains("3개 확보")
                || objectiveText.contains("세 방향")) return 3;
        if (objectiveText.contains("2회") || objectiveText.contains("2개")
                || objectiveText.contains("유효 부품 2개")) return 2;
        return 1;
    }

    public static List<ResourceReward> rewards(String resourceBudgetText, int partySize) {
        if (resourceBudgetText == null || resourceBudgetText.isBlank()) return List.of();
        String[] cells = resourceBudgetText.split("/");
        if (cells.length != RESOURCE_IDS.size()) {
            throw new IllegalArgumentException("활동 자원 예산은 5개 축이어야 합니다: " + resourceBudgetText);
        }
        double multiplier = partySize <= 2 ? 0.8 : partySize >= 4 ? 1.2 : 1.0;
        List<ResourceReward> rewards = new ArrayList<>();
        for (int index = 0; index < cells.length; index++) {
            int base = Integer.parseInt(cells[index]);
            int amount = base <= 0 ? 0 : Math.max(1, (int) Math.floor(base * multiplier));
            if (amount > 0) rewards.add(new ResourceReward(RESOURCE_IDS.get(index), amount));
        }
        return List.copyOf(rewards);
    }

    public static List<Evidence> completionEvidence(String activityId) {
        if (activityId == null) return List.of();
        if (activityId.equals("ACT-D10-SIGNAL")) {
            return List.of(new Evidence("C06", activityId, true),
                    new Evidence("C07", activityId, false));
        }
        if (activityId.equals("ACT-D10-CRYSTAL")) {
            return List.of(new Evidence("C05", activityId, true));
        }
        if (activityId.equals("ACT-D10-SAFETY")) {
            return List.of(new Evidence("C07", activityId, true));
        }
        if (activityId.startsWith("ACT-D1-")) {
            return List.of(new Evidence("C01", "ACTIVITY_MATERIAL_AND_TOOL_PATH", true),
                    new Evidence("C02", "ACTIVITY_FIELD_PROCESSING", true));
        }
        if (activityId.startsWith("ACT-D2-") || activityId.startsWith("ACT-D3-ORE")) {
            return List.of(new Evidence("C02", activityId, true));
        }
        if (activityId.startsWith("ACT-D3-")) return List.of(new Evidence("C03", activityId, true));
        if (activityId.contains("CRYSTAL") || activityId.contains("BLOOM")) {
            return List.of(new Evidence("C04", activityId, true));
        }
        if (activityId.startsWith("ACT-D5-") || activityId.startsWith("ACT-D6-")) {
            return List.of(new Evidence("C05", activityId, true));
        }
        if (activityId.equals("ACT-D7-SIGNAL")) {
            return List.of(new Evidence("C06", "MEASUREMENT_1", false),
                    new Evidence("C06", "MEASUREMENT_2", false));
        }
        if (activityId.startsWith("ACT-D7-") || activityId.startsWith("ACT-D8-")
                || activityId.equals("ACT-D9-SIGNAL")) {
            return List.of(new Evidence("C06", activityId, true));
        }
        if (activityId.startsWith("ACT-D9-")) {
            return List.of(new Evidence("C07", activityId, false));
        }
        return List.of();
    }

    public static boolean requiresSeparatedMeasurements(String activityId) {
        return activityId != null && activityId.contains("SIGNAL");
    }

    public record ResourceReward(String resourceId, int amount) {
    }

    public record Evidence(String discoveryId, String evidenceId, boolean conclusive) {
    }
}
