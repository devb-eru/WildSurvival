package com.lsc.corp.wsplugin.facility;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.research.ResearchPolicy;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ReconstructionPolicyTest {
    private final ReconstructionPolicy policy = ReconstructionPolicy.standard();

    @Test
    void distinctPreAssemblyEvidenceMakesResearchReadyWithoutCompletedFacilityDiscovery() {
        RunSnapshot run = new RunSnapshot();
        String id = "RS-D42-REBUILD-B";
        var rule = policy.research().get(id);
        run.day = 41;
        run.discoveryIds.add("C27");
        run.reconstructionPartIds.add("B");
        assertEquals("HIDDEN", ResearchPolicy.reconstructionAvailability(run, rule));
        run.day = 42;
        assertTrue(run.reconstruction.observe("POWER_OUTPUT_TEST", "temporary-frame:1"));
        assertFalse(run.reconstruction.observe("POWER_OUTPUT_TEST", "temporary-frame:1"));
        assertTrue(run.reconstruction.observe("POWER_OUTPUT_TEST", "temporary-frame:2"));
        assertEquals("HYPOTHESIZED", ResearchPolicy.reconstructionAvailability(run, rule));
        run.reconstruction.observe("POWER_OUTPUT_TEST", "temporary-frame:3");
        assertEquals("READY", ResearchPolicy.reconstructionAvailability(run, rule));
        assertFalse(policy.canAssemble(run, "FAC-R02"));
        completeResearch(run, id);
        assertTrue(policy.canAssemble(run, "FAC-R02"));
    }

    @Test
    void synthesisCanStartBeforeFacilitiesAreCommissionedAndStakesRequireTheAggregate() {
        RunSnapshot run = new RunSnapshot();
        run.day = 47;
        run.discoveryIds.add("C27");
        var synthesis = policy.research().get(ReconstructionPolicy.SYNTHESIS);
        synthesis.prerequisites().forEach(id -> completeResearch(run, id));
        assertEquals("HYPOTHESIZED", ResearchPolicy.reconstructionAvailability(run, synthesis));
        run.reconstruction.observe("PORTABLE_FALLBACK_SUCCESS", "relay:day47");
        assertEquals("READY", ResearchPolicy.reconstructionAvailability(run, synthesis));
        var lens = new RunSnapshot.FacilityInstanceState();
        lens.facilityType = "FAC-R03";
        lens.state = "READY";
        lens.hp = 100;
        run.facilities.put("lens", lens);
        run.discoveryIds.addAll(Set.of("C28-A", "C28-B", "C28-C", "C28-D"));
        assertFalse(policy.canAssemble(run, "FAC-R05"));
        run.discoveryIds.add("C28");
        assertTrue(policy.canAssemble(run, "FAC-R05"));
    }

    @Test
    void stationTimesAndRiskNodeBudgetsComeFromTheExecutionData() {
        assertEquals(Map.of("FAC-S01", 140, "FAC-P01", 210), policy.processing().get("WSRCP-D50-P11").stations());
        assertEquals(Map.of("FAC-S01", 150, "FAC-P01", 225), policy.processing().get("WSRCP-D50-P14").stations());
        assertEquals(8, policy.nodes().get("NODE-D50-POWER-RIFT").budget());
        assertEquals(8, policy.nodes().get("NODE-D50-CALIBRATION").budget());
        assertEquals(9, policy.nodes().get("NODE-D50-PURIFY-TRIAD").budget());
        assertEquals(9, policy.nodes().get("NODE-D50-FRAME-RECOVERY").budget());
    }

    @Test
    void productionBundleStillProvidesTheFrozenInputsAndEventIds() throws Exception {
        var bundles = new ContentBundleService(getClass().getClassLoader());
        bundles.loadAndValidate();
        var published = bundles.productionCatalog();
        policy.validateAgainst(published);
        var frame = published.recipes().stream().filter(recipe -> "WSRCP-D50-P14".equals(recipe.id())).findFirst().orElseThrow();
        assertEquals(1, frame.outputAmount());
        assertEquals(3, frame.ingredients().get(0).amount());
        assertEquals(4, frame.ingredients().get(1).amount());
        assertFalse(frame.ingredients().get(2).consume());
        assertEquals(45, policy.fieldEvidence().get("EV50-D42-POWER-TEST").requiredValidSeconds());
    }

    @Test
    void savedEvidenceAndElapsedWorkSurviveSnapshotSerialization() {
        RunSnapshot saved = new RunSnapshot();
        saved.reconstruction.observe("POWER_OUTPUT_TEST", "point-1");
        var work = new ReconstructionState.TimedCraft();
        work.stationId = "portable-1";
        work.stationType = "FAC-P01";
        work.durationMillis = 225_000;
        work.processedMillis = 89_000;
        saved.reconstruction.crafting.put("craft-a", work);
        Gson gson = new Gson();
        RunSnapshot recovered = gson.fromJson(gson.toJson(saved), RunSnapshot.class);
        assertEquals(1, recovered.reconstruction.observationsOf("POWER_OUTPUT_TEST"));
        assertEquals(89_000, recovered.reconstruction.crafting.get("craft-a").processedMillis);
        assertEquals("portable-1", recovered.reconstruction.crafting.get("craft-a").stationId);
    }

    private static void completeResearch(RunSnapshot run, String id) {
        var node = new RunSnapshot.ResearchNodeState();
        node.researchId = id;
        node.state = "UNLOCKED";
        run.researchNodes.put(id, node);
    }
}
