package com.lsc.corp.wsplugin.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
}
