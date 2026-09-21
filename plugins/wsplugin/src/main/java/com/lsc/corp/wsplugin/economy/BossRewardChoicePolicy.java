package com.lsc.corp.wsplugin.economy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class BossRewardChoicePolicy {
    private BossRewardChoicePolicy() { }

    public static List<String> draw(List<String> source, long seed, int count) {
        List<String> candidates = new ArrayList<>(source.stream().distinct().sorted().toList());
        java.util.Collections.shuffle(candidates, new Random(seed));
        return List.copyOf(candidates.subList(0, Math.min(Math.max(0, count), candidates.size())));
    }

    public static int winner(Map<String, Integer> votes, int choiceCount) {
        if (choiceCount <= 0) throw new IllegalArgumentException("choiceCount must be positive");
        Map<Integer, Long> counts = new LinkedHashMap<>();
        votes.values().stream().filter(index -> index >= 0 && index < choiceCount)
                .forEach(index -> counts.merge(index, 1L, Long::sum));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry::getKey))
                .findFirst().orElse(Map.entry(0, 0L)).getKey();
    }
}
