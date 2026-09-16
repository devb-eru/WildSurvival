package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Executable PURSUIT rows of EVENT-DATA-001 §9 for the P2 Day 1~3 vertical slice. */
public final class EarlyPressurePolicy {
    private static final String C = "EN-D1-01";
    private static final String F = "EN-D1-02";
    private static final String R = "EN-D2-01";

    private EarlyPressurePolicy() { }

    public record Wave(int offsetSeconds, List<String> enemyIds, boolean separateDirection) {
        public Wave {
            enemyIds = List.copyOf(enemyIds);
        }
    }

    public record Plan(String mode, int budget, List<Wave> waves) {
        public Plan {
            waves = List.copyOf(waves);
        }

        public List<String> flattenedEnemyIds() {
            return waves.stream().flatMap(wave -> wave.enemyIds().stream()).toList();
        }
    }

    public static boolean authoritativeDay(int day) {
        return day >= 1 && day <= 3;
    }

    public static Plan plan(int day, int partySize,
                            Map<String, ProductionContentCatalog.EnemyEntry> enemiesById) {
        if (!authoritativeDay(day)) throw new IllegalArgumentException("No early pressure row for Day " + day);
        int size = Math.max(1, Math.min(4, partySize));
        List<Wave> base = switch (day) {
            case 1 -> List.of(new Wave(0, List.of(C, C, F), false),
                    new Wave(45, List.of(C, F, F), false));
            case 2 -> List.of(new Wave(0, List.of(C, C, F, R), false),
                    new Wave(45, List.of(C, R), false));
            case 3 -> List.of(new Wave(0, List.of(C, C, F, F), false),
                    new Wave(32, List.of(C, R), false),
                    new Wave(66, List.of(C, R), false));
            default -> throw new IllegalStateException("Unreachable Day " + day);
        };
        int twoPlayerBudget = switch (day) {
            case 1 -> 6;
            case 2 -> 8;
            case 3 -> 10;
            default -> throw new IllegalStateException("Unreachable Day " + day);
        };
        int target = switch (size) {
            case 1 -> Math.max(1, (int) Math.floor(twoPlayerBudget * 0.70));
            case 2 -> twoPlayerBudget;
            case 3 -> (int) Math.ceil(twoPlayerBudget * 1.30);
            case 4 -> (int) Math.ceil(twoPlayerBudget * 1.60);
            default -> throw new IllegalStateException("Unreachable party size " + size);
        };
        List<List<String>> mutable = new ArrayList<>();
        for (Wave wave : base) mutable.add(new ArrayList<>(wave.enemyIds()));
        int remaining = target - twoPlayerBudget;
        if (remaining < 0) {
            // Solo removes late budget first, never an active first-wave enemy.
            for (int waveIndex = mutable.size() - 1; waveIndex >= 0 && remaining < 0; waveIndex--) {
                List<String> entries = mutable.get(waveIndex);
                for (int index = entries.size() - 1; index >= 0 && remaining < 0; index--) {
                    int cost = cost(entries.get(index), enemiesById);
                    if (cost <= -remaining) {
                        entries.remove(index);
                        remaining += cost;
                    }
                }
            }
        } else if (remaining > 0) {
            int separate = size == 4 ? (remaining + 1) / 2 : 0;
            int shared = remaining - separate;
            for (int index = 0; index < shared; index++) {
                mutable.get(index % Math.min(2, mutable.size())).add(index % 2 == 0 ? C : F);
            }
            if (separate > 0) {
                List<String> additional = new ArrayList<>();
                for (int index = 0; index < separate; index++) additional.add(index % 2 == 0 ? C : F);
                mutable.add(additional);
            }
        }
        List<Wave> waves = new ArrayList<>();
        for (int index = 0; index < mutable.size(); index++) {
            if (mutable.get(index).isEmpty()) continue;
            boolean separate = index >= base.size();
            int offset = separate ? Math.min(82, base.getLast().offsetSeconds() + 20)
                    : base.get(index).offsetSeconds();
            waves.add(new Wave(offset, mutable.get(index), separate));
        }
        int spent = waves.stream().flatMap(wave -> wave.enemyIds().stream())
                .mapToInt(id -> cost(id, enemiesById)).sum();
        if (spent != target) throw new IllegalStateException("Early pressure budget mismatch Day " + day
                + ": expected=" + target + " actual=" + spent);
        return new Plan("PURSUIT", target, waves);
    }

    private static int cost(String id, Map<String, ProductionContentCatalog.EnemyEntry> enemiesById) {
        ProductionContentCatalog.EnemyEntry enemy = enemiesById.get(id);
        if (enemy == null || enemy.budgetCost() < 1) {
            throw new IllegalArgumentException("Missing executable early pressure enemy " + id);
        }
        return enemy.budgetCost();
    }
}
