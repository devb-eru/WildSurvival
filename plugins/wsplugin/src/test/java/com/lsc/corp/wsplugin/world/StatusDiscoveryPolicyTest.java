package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.lsc.corp.wsplugin.world.StatusDiscoveryPolicy.*;
import static org.junit.jupiter.api.Assertions.*;

class StatusDiscoveryPolicyTest {
    private static ProductionContentCatalog catalog;
    private final StatusDiscoveryRules rules = StatusDiscoveryRules.S1;
    private final StatusDiscoveryPolicy policy = new StatusDiscoveryPolicy(rules);

    @BeforeAll
    static void loadLockedBundle() throws Exception {
        var bundles = new ContentBundleService(StatusDiscoveryPolicyTest.class.getClassLoader());
        bundles.loadAndValidate();
        catalog = bundles.productionCatalog();
    }

    @Test
    void usesLockedCataloguePrerequisitesAndReachableSamples() {
        assertDoesNotThrow(() -> rules.verify(catalog));
        var run = season(12);
        assertFalse(available(run, "C08"));
        run.discoveryIds.add("C07");
        assertTrue(available(run, "C08"));
        assertFalse(available(run, "C09"));
        run.discoveryIds.add("C08");
        assertTrue(available(run, "C09"));
        assertEquals(List.of("C08"), catalog.discoveriesById().get("C10").prerequisiteIds());
        assertEquals(List.of("C09", "C10", "C11"), catalog.discoveriesById().get("C13").prerequisiteIds());
        run.discoveryIds.add("C09");
        assertFalse(available(run, "C11"));
        run.day = 15;
        assertTrue(available(run, "C11"));
        run.runType = "TEST_LAB";
        assertFalse(available(run, "C11"));
    }

    @Test
    void c08RequiresDistinctSurvivedStatusesOrDistinctVerifiedSamples() {
        var run = season(13);
        evidence(run, "C08", SURVIVED, "POISON", "POISON", "BURN");
        assertNull(policy.conclusion(run, "C08"));
        evidence(run, "C08", SURVIVED, "BLEED");
        assertEquals("SURVIVED_HARMFUL_STATUSES", policy.conclusion(run, "C08"));

        var alternate = season(13);
        evidence(alternate, "C08", ANALYZED, "WSR-TOXIN_SAMPLE", "REWRITTEN_BOGUS_SAMPLE");
        assertNull(policy.conclusion(alternate, "C08"));
        evidence(alternate, "C08", ANALYZED, "WSR-THERMAL_SAMPLE");
        assertEquals("ANALYZED_MEDICAL_SAMPLES", policy.conclusion(alternate, "C08"));
    }

    @Test
    void c09NeedsTwoStatusKindsAndTwoMethodsOrThreeDistinctExperimentCategories() {
        var run = season(13);
        evidence(run, "C09", NEUTRALIZED, "POISON:ANTIDOTE", "POISON:HONEY", "BURN:ANTIDOTE");
        assertEquals(2, policy.neutralizations(run));
        assertEquals("NEUTRALIZED_DISTINCT_STATUSES", policy.conclusion(run, "C09"));

        var alternate = season(12);
        evidence(alternate, "C09", NEUTRALIZED, "BURN:PURIFICATION", "POISON:PURIFICATION");
        assertEquals(1, policy.neutralizations(alternate));
        assertNull(policy.conclusion(alternate, "C09"));
        assertNull(policy.combination(Set.of("HONEY", "MILK", "UNSUPPORTED")));
        evidence(alternate, "C09", COMBINATION, "HONEY+MILK+MILK");
        assertNull(policy.conclusion(alternate, "C09"));
        evidence(alternate, "C09", COMBINATION, policy.combination(Set.of("HONEY", "MILK", "HERB")));
        assertEquals("TESTED_REMEDY_CATEGORIES", policy.conclusion(alternate, "C09"));
    }

    @Test
    void c11PortableTwoAtATimeCountsThreeDifferentComparisonsOrFiveDistinctCombatEvents() {
        var run = season(15);
        Set<String> held = Set.of("WSR-TOXIN_SAMPLE", "WSR-THERMAL_SAMPLE", "WSR-HEMATIC_SAMPLE");
        var batch = policy.newSamples(run, "C11", COMPARED, held, rules.portableSampleCapacity());
        assertEquals(2, batch.size());
        evidence(run, "C11", COMPARED, batch.toArray(String[]::new));
        assertNull(policy.conclusion(run, "C11"));
        batch = policy.newSamples(run, "C11", COMPARED, held, rules.portableSampleCapacity());
        assertEquals(1, batch.size());
        evidence(run, "C11", COMPARED, batch.toArray(String[]::new));
        assertEquals("COMPARED_STATUS_SAMPLES", policy.conclusion(run, "C11"));

        var alternate = season(15);
        evidence(alternate, "C11", COMBAT, "RESIST:a", "RESIST:a", "CLEANSE:b", "RESCUE:c", "RESIST:d");
        assertNull(policy.conclusion(alternate, "C11"));
        evidence(alternate, "C11", COMBAT, "CLEANSE:e");
        assertEquals("CONFIRMED_COMBAT_RESPONSES", policy.conclusion(alternate, "C11"));
    }

    private boolean available(RunSnapshot run, String node) {
        return policy.available(run, catalog.discoveriesById().get(node));
    }

    private static RunSnapshot season(int day) {
        var run = new RunSnapshot();
        run.state = "RUNNING";
        run.runType = "SEASON_1";
        run.day = day;
        return run;
    }

    private static void evidence(RunSnapshot run, String node, String kind, String... values) {
        var discovery = run.discoveryNodes.computeIfAbsent(node, ignored -> new RunSnapshot.DiscoveryNodeState());
        for (String value : values) discovery.evidence.add("EVIDENCE:" + kind + value);
    }
}
