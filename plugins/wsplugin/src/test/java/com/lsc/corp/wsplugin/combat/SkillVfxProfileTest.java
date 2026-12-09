package com.lsc.corp.wsplugin.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.SkillEntry;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SkillVfxProfileTest {
    @Test
    void coversEveryPlayerSkillInTheProductionBundle() throws Exception {
        ContentBundleService bundle = new ContentBundleService(getClass().getClassLoader());
        bundle.loadAndValidate();
        var skills = bundle.productionCatalog().skills();
        var counts = skills.stream().collect(Collectors.groupingBy(SkillEntry::kind, Collectors.counting()));
        assertEquals(Map.of("BASIC", 10L, "WEAPON_ACTIVE", 40L, "COMMON_ACTIVE", 10L, "CONTEXT", 4L), counts);

        var profiles = skills.stream().collect(Collectors.toMap(SkillEntry::id, SkillVfxProfile::from));
        assertEquals(bundle.productionCatalog().skillsById().keySet(), profiles.keySet());
        assertEquals(Set.of(SkillVfxProfile.Shape.values()), profiles.values().stream()
                .map(SkillVfxProfile::shape).collect(Collectors.toSet()));
        assertEquals(new SkillVfxProfile(SkillVfxProfile.Shape.ARC, SkillVfxProfile.Tone.BLOOD),
                profiles.get(SkillVfx.GUARD_CUT));
        assertEquals(SkillVfxProfile.Shape.LINK, profiles.get(SkillVfx.RESCUE).shape());
        assertEquals(SkillVfxProfile.Shape.SELF, profiles.get(SkillVfx.FIELD_REPAIR).shape());
        assertEquals(SkillVfxProfile.Shape.LINK, profiles.get(SkillVfx.SAMPLE).shape());
        assertEquals(SkillVfxProfile.Shape.LINK, profiles.get(SkillVfx.AMMO_SHARE).shape());
    }
}
