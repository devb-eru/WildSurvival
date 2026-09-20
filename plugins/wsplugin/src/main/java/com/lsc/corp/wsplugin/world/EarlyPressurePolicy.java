package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** EVENT-DATA-001 §9에 정의된 Day 1~9 압박 편성을 실행 가능한 형태로 제공한다. */
public final class EarlyPressurePolicy {
    private static final String C = "EN-D1-01", F = "EN-D1-02", R = "EN-D2-01";
    private static final String B = "EN-D4-01", A = "EN-D4-02", T = "EN-D5-01";
    private static final String D = "EN-D6-01", P = "EN-D6-02", G = "EN-D7-01";
    private static final String S = "EN-D7-02", E8 = "EN-D8-E01", E9 = "EN-D9-E01";

    private EarlyPressurePolicy() { }

    public record EnemySlot(String enemyId, int budgetCost, String variant, int group) { }

    public record Wave(int offsetSeconds, List<EnemySlot> slots, boolean separateDirection) {
        public Wave { slots = List.copyOf(slots); }
        public List<String> enemyIds() { return slots.stream().map(EnemySlot::enemyId).toList(); }
    }

    public record Plan(String mode, int budget, List<Wave> waves) {
        public Plan { waves = List.copyOf(waves); }
        public List<EnemySlot> flattenedSlots() {
            return waves.stream().flatMap(wave -> wave.slots().stream()).toList();
        }
        public List<String> flattenedEnemyIds() {
            return flattenedSlots().stream().map(EnemySlot::enemyId).toList();
        }
    }

    public static boolean authoritativeDay(int day) { return day >= 1 && day <= 9; }

    public static Plan plan(int day, int partySize,
                            Map<String, ProductionContentCatalog.EnemyEntry> enemiesById) {
        return plan(day, "PURSUIT", partySize, enemiesById, 0L);
    }

    public static Plan plan(int day, String mode, int partySize,
                            Map<String, ProductionContentCatalog.EnemyEntry> enemiesById) {
        return plan(day, mode, partySize, enemiesById, 0L);
    }

    public static Plan plan(int day, String mode, int partySize,
                            Map<String, ProductionContentCatalog.EnemyEntry> enemiesById, long runSeed) {
        if (!authoritativeDay(day)) throw new IllegalArgumentException("No pressure row for Day " + day);
        if (!List.of("PURSUIT", "SETTLEMENT_ASSAULT", "RIFT_PRESSURE").contains(mode)) {
            throw new IllegalArgumentException("Unknown pressure mode " + mode);
        }
        int size = Math.max(1, Math.min(4, partySize));
        List<Wave> base = applyEarlyAugmentChance(base(day, mode, enemiesById), day, mode, runSeed);
        int baseBudget = List.of(0, 6, 8, 10, 11, 13, 14, 16, 18, 20).get(day);
        int target = switch (size) {
            case 1 -> Math.max(1, (int) Math.floor(baseBudget * 0.70));
            case 2 -> baseBudget;
            case 3 -> (int) Math.ceil(baseBudget * 1.30);
            case 4 -> (int) Math.ceil(baseBudget * 1.60);
            default -> throw new IllegalStateException();
        };
        List<List<EnemySlot>> mutable = new ArrayList<>();
        for (Wave wave : base) mutable.add(new ArrayList<>(wave.slots()));
        int delta = target - baseBudget;
        if (delta < 0) removeLateBudget(mutable, -delta);
        else if (delta > 0) addPartyBudget(mutable, base, mode, day, size, delta, enemiesById);
        if ("RIFT_PRESSURE".equals(mode) && size == 1) {
            for (List<EnemySlot> slots : mutable) {
                for (int index = 0; index < slots.size(); index++) {
                    EnemySlot slot = slots.get(index);
                    if (slot.group() >= 0) slots.set(index,
                            new EnemySlot(slot.enemyId(), slot.budgetCost(), slot.variant(), 0));
                }
            }
        }
        List<Wave> waves = new ArrayList<>();
        for (int index = 0; index < mutable.size(); index++) {
            if (mutable.get(index).isEmpty()) continue;
            boolean separate = index >= base.size();
            int offset = separate ? 82 : base.get(index).offsetSeconds();
            waves.add(new Wave(offset, mutable.get(index), separate));
        }
        int spent = waves.stream().flatMap(wave -> wave.slots().stream())
                .mapToInt(EnemySlot::budgetCost).sum();
        if (spent != target) throw new IllegalStateException("Pressure budget mismatch Day " + day
                + " " + mode + ": expected=" + target + " actual=" + spent);
        return new Plan(mode, target, waves);
    }

    private static List<Wave> applyEarlyAugmentChance(List<Wave> base, int day, String mode, long seed) {
        if (day < 6 || day > 7 || Math.floorMod(java.util.Objects.hash(seed, day, mode), 100) >= 15) {
            return base;
        }
        List<List<EnemySlot>> mutable = new ArrayList<>();
        for (Wave wave : base) mutable.add(new ArrayList<>(wave.slots()));
        boolean augmented = false;
        for (List<EnemySlot> slots : mutable) {
            for (int index = 0; index < slots.size(); index++) {
                EnemySlot slot = slots.get(index);
                if (!augmented && slot.budgetCost() >= 2 && slot.variant().isBlank()) {
                    slots.set(index, new EnemySlot(slot.enemyId(), slot.budgetCost() + 1,
                            "SILVER_LOCKED_L3", slot.group()));
                    augmented = true;
                }
            }
        }
        if (!augmented) return base;
        boolean removed = false;
        for (int wave = mutable.size() - 1; wave >= 0 && !removed; wave--) {
            for (int index = mutable.get(wave).size() - 1; index >= 0; index--) {
                if (mutable.get(wave).get(index).budgetCost() == 1) {
                    mutable.get(wave).remove(index);
                    removed = true;
                    break;
                }
            }
        }
        if (!removed) throw new IllegalStateException("No cost-1 slot for early enemy augment budget");
        List<Wave> result = new ArrayList<>();
        for (int index = 0; index < base.size(); index++) {
            result.add(new Wave(base.get(index).offsetSeconds(), mutable.get(index),
                    base.get(index).separateDirection()));
        }
        return List.copyOf(result);
    }

    private static List<Wave> base(int day, String mode,
                                   Map<String, ProductionContentCatalog.EnemyEntry> enemies) {
        List<Wave> raw = switch (mode) {
            case "PURSUIT" -> switch (day) {
                case 1 -> waves(w(0, "C C F"), w(45, "C F F"));
                case 2 -> waves(w(0, "C C F R"), w(45, "C R"));
                case 3 -> waves(w(0, "C C F F"), w(32, "C R"), w(66, "C R"));
                case 4 -> waves(w(0, "C R"), w(32, "B F F"), w(68, "A"));
                case 5 -> waves(w(0, "C R"), w(30, "T F F"), w(66, "B+ C"));
                case 6 -> waves(w(0, "C R"), w(30, "D P P"), w(70, "R C C"));
                case 7 -> waves(w(0, "C C R R"), w(34, "G S"), w(72, "P P"));
                case 8 -> waves(w(0, "C C R"), w(32, "E8 F F"), w(72, "C C R"));
                case 9 -> waves(w(0, "C C P P"), w(32, "E9 R"), w(72, "G F"));
                default -> throw new IllegalStateException();
            };
            case "SETTLEMENT_ASSAULT" -> switch (day) {
                case 1 -> waves(w(0, "C C C"), w(45, "C F F"));
                case 2 -> waves(w(0, "C C R"), w(45, "C C R"));
                case 3 -> waves(w(0, "C C R"), w(34, "F F R"), w(68, "C C"));
                case 4 -> waves(w(0, "C C R"), w(38, "B C"), w(70, "A"));
                case 5 -> waves(w(0, "C C R"), w(34, "T C"), w(68, "B+ C"));
                case 6 -> waves(w(0, "C C R R"), w(35, "D P C"), w(72, "P"));
                case 7 -> waves(w(0, "C C R"), w(34, "G C C"), w(70, "S R C C"));
                case 8 -> waves(w(0, "C C C R"), w(36, "E8"), w(72, "G C C"));
                case 9 -> waves(w(0, "C C R F"), w(36, "E9"), w(72, "G S C"));
                default -> throw new IllegalStateException();
            };
            case "RIFT_PRESSURE" -> switch (day) {
                case 1 -> waves(r(0, "C F"), w(50, "C C"));
                case 2 -> waves(r(0, "C"), r(42, "F R"));
                case 3 -> waves(r(0, "C F"), r(40, "R"), w(72, "C C"));
                case 4 -> waves(r(0, "C F"), w(38, "B"), w(70, "A C"));
                case 5 -> waves(r(0, "C F"), w(38, "T"), w(68, "B+ C C"));
                case 6 -> waves(r(0, "C R"), w(40, "D"), w(70, "P P C"));
                case 7 -> waves(r(0, "R"), r(36, "G"), w(72, "S F F F"));
                case 8 -> waves(r(0, "C F"), w(38, "E8"), mix(72, "R", "C C"));
                case 9 -> waves(r(0, "C R"), w(38, "E9"), w(72, "G F F F"));
                default -> throw new IllegalStateException();
            };
            default -> throw new IllegalStateException();
        };
        return raw.stream().map(wave -> normalize(wave, enemies)).toList();
    }

    private static Wave w(int offset, String symbols) { return symbols(offset, symbols, -1, false); }
    private static Wave r(int offset, String perRift) {
        List<EnemySlot> slots = new ArrayList<>();
        slots.addAll(symbols(offset, perRift, 0, false).slots());
        slots.addAll(symbols(offset, perRift, 1, false).slots());
        return new Wave(offset, slots, false);
    }
    private static Wave mix(int offset, String perRift, String shared) {
        List<EnemySlot> slots = new ArrayList<>(r(offset, perRift).slots());
        slots.addAll(symbols(offset, shared, -1, false).slots());
        return new Wave(offset, slots, false);
    }
    private static Wave symbols(int offset, String text, int group, boolean separate) {
        List<EnemySlot> slots = new ArrayList<>();
        for (String symbol : text.split(" ")) slots.add(symbol(symbol, group));
        return new Wave(offset, slots, separate);
    }
    private static EnemySlot symbol(String symbol, int group) {
        return switch (symbol) {
            case "C" -> new EnemySlot(C, 1, "", group);
            case "F" -> new EnemySlot(F, 1, "", group);
            case "R" -> new EnemySlot(R, 2, "", group);
            case "B" -> new EnemySlot(B, 3, "", group);
            case "B+" -> new EnemySlot(B, 4, "SILVER_LOCKED_L3", group);
            case "A" -> new EnemySlot(A, 3, "", group);
            case "T" -> new EnemySlot(T, 3, "", group);
            case "D" -> new EnemySlot(D, 3, "", group);
            case "P" -> new EnemySlot(P, 2, "", group);
            case "G" -> new EnemySlot(G, 3, "", group);
            case "S" -> new EnemySlot(S, 3, "", group);
            case "E8" -> new EnemySlot(E8, 8, "MUTATION_POOL_D8", group);
            case "E9" -> new EnemySlot(E9, 8, "MUTATION_ALTERNATE_D9", group);
            default -> throw new IllegalArgumentException("Unknown pressure symbol " + symbol);
        };
    }
    private static Wave normalize(Wave wave, Map<String, ProductionContentCatalog.EnemyEntry> enemies) {
        for (EnemySlot slot : wave.slots()) {
            ProductionContentCatalog.EnemyEntry enemy = enemies.get(slot.enemyId());
            if (enemy == null || enemy.budgetCost() < 1) {
                throw new IllegalArgumentException("Missing pressure enemy " + slot.enemyId());
            }
            if (slot.variant().isBlank() && enemy.budgetCost() != slot.budgetCost()) {
                throw new IllegalArgumentException("Pressure cost mismatch " + slot.enemyId());
            }
        }
        return wave;
    }
    private static List<Wave> waves(Wave... waves) { return List.of(waves); }

    private static void removeLateBudget(List<List<EnemySlot>> waves, int amount) {
        int remaining = amount;
        for (int waveIndex = waves.size() - 1; waveIndex >= 0 && remaining > 0; waveIndex--) {
            List<EnemySlot> slots = waves.get(waveIndex);
            for (int index = slots.size() - 1; index >= 0 && remaining > 0; index--) {
                EnemySlot slot = slots.get(index);
                if (slot.budgetCost() <= remaining && !slot.variant().startsWith("MUTATION")) {
                    slots.remove(index);
                    remaining -= slot.budgetCost();
                }
            }
        }
        if (remaining != 0) throw new IllegalStateException("Cannot reduce solo pressure budget by " + amount);
    }

    private static void addPartyBudget(List<List<EnemySlot>> mutable, List<Wave> base,
                                       String mode, int day, int size, int amount,
                                       Map<String, ProductionContentCatalog.EnemyEntry> enemies) {
        int separate = size == 4 ? (amount + 1) / 2 : day == 9 && size == 3 ? 1 : 0;
        int shared = amount - separate;
        for (int index = 0; index < shared; index++) {
            int wave = index % Math.min(2, mutable.size());
            int group = "RIFT_PRESSURE".equals(mode) ? index % 2 : -1;
            EnemySlot addition = symbol(index % 2 == 0 ? "C" : "F", group);
            normalize(new Wave(0, List.of(addition), false), enemies);
            mutable.get(wave).add(addition);
        }
        if (separate > 0) {
            List<EnemySlot> added = new ArrayList<>();
            for (int index = 0; index < separate; index++) {
                int group = "RIFT_PRESSURE".equals(mode) ? index % 2 : -1;
                added.add(symbol(index % 2 == 0 ? "C" : "F", group));
            }
            mutable.add(added);
        }
    }
}
