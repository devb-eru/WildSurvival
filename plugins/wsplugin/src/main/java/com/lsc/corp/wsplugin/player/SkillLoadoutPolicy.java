package com.lsc.corp.wsplugin.player;

import java.util.List;
import java.util.Map;

final class SkillLoadoutPolicy {
    private SkillLoadoutPolicy() {}

    static <T> T lookup(Map<String, T> values, String id) {
        return id == null ? null : values.get(id);
    }

    static void normalize(Map<Integer, String> loadout, List<String> candidates, int slots,
                          boolean initialize) {
        loadout.entrySet().removeIf(entry -> entry.getKey() == null || entry.getKey() < 1
                || entry.getKey() > slots || entry.getValue() == null || !candidates.contains(entry.getValue()));
        if (!initialize) return;

        for (String id : candidates) {
            if (loadout.size() >= slots) break;
            if (loadout.containsValue(id)) continue;
            for (int slot = 1; slot <= slots; slot++) {
                if (loadout.putIfAbsent(slot, id) == null) break;
            }
        }
    }
}
