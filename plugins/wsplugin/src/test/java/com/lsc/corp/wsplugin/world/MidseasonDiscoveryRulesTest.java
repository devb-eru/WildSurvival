package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.junit.jupiter.api.Test;
import java.util.LinkedHashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MidseasonDiscoveryRulesTest {
    private final MidseasonDiscoveryRules rules = MidseasonDiscoveryRules.load();

    @Test
    void countsDistinctCombatPatternsWithoutRepeatedEnemyHitsOrUnknownVariants() {
        Set<String> evidence = new LinkedHashSet<>();
        for (String variant : Set.of("MUT_SKITTER", "MUT_CARAPACE", "EAUG-S-01", "FAKE_VARIANT")) {
            rules.observations(variant, null, null).forEach(pattern -> evidence.add("EVIDENCE:" + pattern));
        }
        for (int repeated = 0; repeated < 5; repeated++) {
            rules.observations("MUT_SKITTER", "status-attack", "SLOW")
                    .forEach(pattern -> evidence.add("EVIDENCE:" + pattern));
        }
        evidence.add("COMPLETE:OTHER_SOURCE");
        assertEquals(5, evidence.size());
        assertFalse(rules.sufficientCombatPatterns(evidence));
        rules.observations(null, "other-attack", "CORRUPTION").forEach(pattern -> evidence.add("EVIDENCE:" + pattern));
        assertTrue(rules.sufficientCombatPatterns(evidence));
    }

    @Test
    void onlyOpensScheduledRiftOnDay27OrAnApprovedReplay() {
        var run = new RunSnapshot();
        run.day = 26;
        run.seasonDay.eventQueue.add(rules.riftEventId());
        assertFalse(rules.riftCanOpen(run));
        run.day = 27;
        assertTrue(rules.riftCanOpen(run));
        run.seasonDay.eventQueue.clear();
        assertFalse(rules.riftCanOpen(run));
        run.day = 28;
        assertFalse(rules.riftCanOpen(run));
        run.discoveryIds.add("C04");
        assertTrue(rules.riftCanOpen(run));
        run.discoveryIds.add("C19");
        assertFalse(rules.riftCanOpen(run));
    }

    @Test
    void requiresThreeDifferentSitesAndRestoresCompletedSitesInAnyOrder() {
        RunSnapshot run = new RunSnapshot();
        run.midseasonRift = new MidseasonRiftState();
        for (int index = 1; index <= 3; index++) {
            var site = new MidseasonRiftState.Site();
            site.x = index * 10;
            run.midseasonRift.sites.put(Integer.toString(index), site);
        }
        run.midseasonRift.sites.get("3").stabilized = true;
        run.midseasonRift.sites.get("1").stabilized = true;
        run.midseasonRift.sites.get("3").stabilized = true;
        assertFalse(rules.riftComplete(run.midseasonRift));
        Gson gson = new Gson();
        RunSnapshot restored = gson.fromJson(gson.toJson(run), RunSnapshot.class);
        restored.midseasonRift.sites.get("2").stabilized = true;
        assertTrue(rules.riftComplete(restored.midseasonRift));
        restored.midseasonRift.sites.get("2").x = restored.midseasonRift.sites.get("1").x;
        assertFalse(rules.riftComplete(restored.midseasonRift));
    }

    @Test
    void resolvedDiscoveriesUseThePublishedPrerequisitesThroughC25() throws Exception {
        var bundles = new ContentBundleService(getClass().getClassLoader());
        bundles.loadAndValidate();
        var published = bundles.productionCatalog();
        rules.validateAgainst(published);
        RunSnapshot run = new RunSnapshot();
        Set<String> proof = Set.of("COMPLETE:VALID_RUNTIME_EVIDENCE");
        var c18 = published.discoveriesById().get("C18");
        var c19 = published.discoveriesById().get("C19");
        var c25 = published.discoveriesById().get("C25");
        Set<String> authoredCombatPatterns = new LinkedHashSet<>();
        published.enemiesById().values().stream().filter(enemy -> enemy.firstDay() <= c18.recommendedDayMin())
                .map(enemy -> published.actionBundlesById().get(enemy.actionBundleId()))
                .filter(java.util.Objects::nonNull).flatMap(bundle -> bundle.actions().stream())
                .filter(action -> published.statusesById().containsKey(action.statusId()))
                .forEach(action -> rules.observations(null, action.id(), action.statusId())
                        .forEach(pattern -> authoredCombatPatterns.add("EVIDENCE:" + pattern)));
        assertTrue(rules.sufficientCombatPatterns(authoredCombatPatterns));
        run.day = 26;
        assertFalse(DiscoveryPolicy.mayComplete(c18, run, proof));
        run.discoveryIds.add("C14");
        assertTrue(DiscoveryPolicy.mayComplete(c18, run, proof));
        run.discoveryIds.add("C18");
        run.day = 27;
        assertFalse(DiscoveryPolicy.mayComplete(c19, run, proof));
        run.discoveryIds.add("C15");
        assertTrue(DiscoveryPolicy.mayComplete(c19, run, proof));
        run.day = 37;
        run.discoveryIds.add("C22");
        assertFalse(DiscoveryPolicy.mayComplete(c25, run, proof));
        run.discoveryIds.add("C19");
        assertTrue(DiscoveryPolicy.mayComplete(c25, run, proof));
    }
}
