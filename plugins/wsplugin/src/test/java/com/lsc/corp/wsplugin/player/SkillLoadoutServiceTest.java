package com.lsc.corp.wsplugin.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkillLoadoutServiceTest {
    @Test
    void emptyEquippedSlotDoesNotLookUpNullInImmutableCatalog() {
        assertNull(SkillLoadoutPolicy.lookup(Map.of(), null));
        assertNull(SkillLoadoutPolicy.lookup(Map.of("AXE-SKILL", "Axe"), null));
    }

    @Test
    void staleSkillIdRendersAsEmptyInsteadOfCrashing() {
        Map<String, String> catalog = Map.of("AXE-SKILL", "Axe");
        assertNull(SkillLoadoutPolicy.lookup(catalog, "REMOVED-SKILL"));
        assertEquals("Axe", SkillLoadoutPolicy.lookup(catalog, "AXE-SKILL"));
    }

    @Test
    void initializesDefaultsWithoutMovingAlreadyEquippedSkills() {
        Map<Integer, String> loadout = new LinkedHashMap<>(Map.of(2, "second", 8, "first", 3, "removed"));
        SkillLoadoutPolicy.normalize(loadout, List.of("first", "second", "third"), 3, true);
        assertEquals(Map.of(1, "first", 2, "second", 3, "third"), loadout);
    }

    @Test
    void leavesAnInitializedEmptySlotUnoccupied() {
        Map<Integer, String> loadout = new LinkedHashMap<>(Map.of(2, "second", 3, "removed"));
        SkillLoadoutPolicy.normalize(loadout, List.of("first", "second", "third"), 3, false);
        assertEquals(Map.of(2, "second"), loadout);
    }
}
