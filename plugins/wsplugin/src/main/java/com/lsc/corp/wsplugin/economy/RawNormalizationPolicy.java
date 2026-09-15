package com.lsc.corp.wsplugin.economy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Fixed, plugin-only registrations of vanilla raw items into personal WSR units. */
public final class RawNormalizationPolicy {
    private static final Set<String> STONE = Set.of("COBBLESTONE", "COBBLED_DEEPSLATE", "STONE", "DEEPSLATE");
    private static final Set<String> FIBER = Set.of("STRING", "COBWEB", "VINE");
    private static final Set<String> COAL = Set.of("COAL", "CHARCOAL");
    private static final Set<String> SAFE_FOOD = Set.of(
            "APPLE", "BREAD", "CARROT", "POTATO", "BAKED_POTATO", "COOKED_BEEF",
            "COOKED_PORKCHOP", "COOKED_CHICKEN", "COOKED_MUTTON", "COOKED_RABBIT",
            "COOKED_COD", "COOKED_SALMON", "SWEET_BERRIES", "GLOW_BERRIES",
            "MELON_SLICE", "PUMPKIN_PIE", "BEETROOT", "COOKIE", "DRIED_KELP");

    private static final List<Definition> DEFINITIONS = List.of(
            new Definition("WSN-RAW-WOOD", "WSR-WOOD", 1, 4, Set.of(), true, false),
            new Definition("WSN-RAW-STONE", "WSR-STONE", 1, 8, STONE, false, false),
            new Definition("WSN-RAW-FIBER", "WSR-FIBER", 1, 4, FIBER, false, false),
            new Definition("WSN-RAW-COAL", "WSR-COAL", 1, 2, COAL, false, false),
            new Definition("WSN-RAW-IRON", "WSR-IRON", 1, 1, Set.of("IRON_INGOT"), false, false),
            new Definition("WSN-RAW-COPPER", "WSR-COPPER", 4, 1, Set.of("COPPER_INGOT"), false, false),
            new Definition("WSN-RAW-GOLD", "WSR-GOLD", 5, 1, Set.of("GOLD_INGOT"), false, false),
            new Definition("WSN-RAW-REDSTONE", "WSR-REDSTONE", 4, 4, Set.of("REDSTONE"), false, false),
            new Definition("WSN-RAW-AMETHYST", "WSR-AMETHYST", 6, 4, Set.of("AMETHYST_SHARD"), false, false),
            new Definition("WSN-RAW-LEATHER", "WSR-LEATHER", 1, 1, Set.of("LEATHER"), false, false),
            new Definition("WSN-RAW-RATION", "WSR-RATION", 1, 12, SAFE_FOOD, false, true));

    private RawNormalizationPolicy() { }

    public static List<Definition> definitions() {
        return DEFINITIONS;
    }

    public static Definition definition(String id) {
        return DEFINITIONS.stream().filter(value -> value.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown raw normalization ID " + id));
    }

    public static Plan plan(Definition definition, List<InputStack> contents) {
        List<InputStack> eligible = contents.stream()
                .filter(stack -> stack.slot() >= 1 && stack.slot() <= 35)
                .filter(stack -> stack.amount() > 0 && stack.itemId() == null)
                .filter(definition::accepts)
                .sorted(Comparator.comparingInt(InputStack::slot)).toList();
        if (definition.food()) return foodPlan(definition, eligible);
        int remaining = definition.requiredValue();
        Map<Integer, Integer> taken = new LinkedHashMap<>();
        for (InputStack stack : eligible) {
            int quantity = Math.min(remaining, stack.amount());
            if (quantity > 0) taken.put(stack.slot(), quantity);
            remaining -= quantity;
            if (remaining == 0) break;
        }
        if (remaining > 0) return null;
        return assemble(definition, eligible, taken, definition.requiredValue());
    }

    private static Plan foodPlan(Definition definition, List<InputStack> eligible) {
        int maxNutrition = eligible.stream().mapToInt(InputStack::nutrition).max().orElse(0);
        if (maxNutrition <= 0) return null;
        int cap = definition.requiredValue() + maxNutrition - 1;
        Map<Integer, Map<Integer, Integer>> byValue = new LinkedHashMap<>();
        byValue.put(0, Map.of());
        for (InputStack stack : eligible) {
            Map<Integer, Map<Integer, Integer>> next = new LinkedHashMap<>(byValue);
            int maximum = Math.min(stack.amount(), cap / stack.nutrition());
            for (var previous : byValue.entrySet()) {
                for (int quantity = 1; quantity <= maximum; quantity++) {
                    int value = previous.getKey() + quantity * stack.nutrition();
                    if (value > cap) break;
                    Map<Integer, Integer> candidate = new LinkedHashMap<>(previous.getValue());
                    candidate.put(stack.slot(), quantity);
                    Map<Integer, Integer> old = next.get(value);
                    if (old == null || better(candidate, old)) next.put(value, candidate);
                }
            }
            byValue = next;
        }
        for (int value = definition.requiredValue(); value <= cap; value++) {
            Map<Integer, Integer> selected = byValue.get(value);
            if (selected != null) return assemble(definition, eligible, selected, value);
        }
        return null;
    }

    private static boolean better(Map<Integer, Integer> candidate, Map<Integer, Integer> old) {
        int candidateItems = candidate.values().stream().mapToInt(Integer::intValue).sum();
        int oldItems = old.values().stream().mapToInt(Integer::intValue).sum();
        if (candidateItems != oldItems) return candidateItems < oldItems;
        List<Integer> candidateSlots = expandedSlots(candidate);
        List<Integer> oldSlots = expandedSlots(old);
        for (int i = 0; i < candidateSlots.size(); i++) {
            int comparison = Integer.compare(candidateSlots.get(i), oldSlots.get(i));
            if (comparison != 0) return comparison < 0;
        }
        return false;
    }

    private static List<Integer> expandedSlots(Map<Integer, Integer> quantities) {
        List<Integer> slots = new ArrayList<>();
        quantities.forEach((slot, quantity) -> {
            for (int i = 0; i < quantity; i++) slots.add(slot);
        });
        slots.sort(Integer::compareTo);
        return slots;
    }

    private static Plan assemble(Definition definition, List<InputStack> eligible,
                                 Map<Integer, Integer> taken, int consumedValue) {
        Map<String, Integer> takenByMaterial = new LinkedHashMap<>();
        Map<String, Integer> targetByMaterial = new LinkedHashMap<>();
        for (InputStack stack : eligible) {
            targetByMaterial.merge(stack.material(), stack.amount(), Integer::sum);
            int quantity = taken.getOrDefault(stack.slot(), 0);
            if (quantity > 0) takenByMaterial.merge(stack.material(), quantity, Integer::sum);
        }
        takenByMaterial.forEach((material, quantity) -> targetByMaterial.merge(material, -quantity, Integer::sum));
        targetByMaterial.keySet().retainAll(takenByMaterial.keySet());
        return new Plan(definition.id(), definition.outputId(), Map.copyOf(taken),
                Map.copyOf(takenByMaterial), Map.copyOf(targetByMaterial), consumedValue);
    }

    public record Definition(String id, String outputId, int firstDay, int requiredValue,
                             Set<String> materials, boolean logs, boolean food) {
        boolean accepts(InputStack stack) {
            return ((logs && stack.logTagged()) || materials.contains(stack.material()))
                    && (!food || stack.nutrition() > 0);
        }
    }

    public record InputStack(int slot, String material, int amount, String itemId,
                             boolean logTagged, int nutrition) {
        public InputStack {
            if (slot < 0 || amount < 0 || nutrition < 0) throw new IllegalArgumentException("Invalid raw stack");
        }
    }

    public record Plan(String buttonId, String outputId, Map<Integer, Integer> takenBySlot,
                       Map<String, Integer> takenByMaterial, Map<String, Integer> targetByMaterial,
                       int consumedValue) { }
}
