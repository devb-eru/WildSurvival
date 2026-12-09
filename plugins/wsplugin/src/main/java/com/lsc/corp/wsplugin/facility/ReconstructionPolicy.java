package com.lsc.corp.wsplugin.facility;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record ReconstructionPolicy(String revision, Map<String, Research> research,
                                   Map<String, Processing> processing, Map<String, Assembly> assembly,
                                   Stakes stakes, Map<String, Node> nodes, Map<String, FieldEvidence> fieldEvidence) {
    public static final String SYNTHESIS = "RS-D47-SYNTHESIS";
    public static final String CALIBRATION = "RS-D49-CALIBRATION";
    public static final Set<String> PURIFICATION_CONTEXTS = Set.of("WATER", "MINERAL", "BIOLOGICAL");
    private static final String RESOURCE = "season/reconstruction.json";

    public static ReconstructionPolicy standard() {
        return Loaded.POLICY;
    }

    private static final class Loaded {
        private static final ReconstructionPolicy POLICY = load();
    }

    private static ReconstructionPolicy load() {
        InputStream stream = ReconstructionPolicy.class.getClassLoader().getResourceAsStream(RESOURCE);
        if (stream == null) throw new IllegalStateException("재건 실행 데이터가 없습니다: " + RESOURCE);
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            ReconstructionPolicy policy = new Gson().fromJson(reader, ReconstructionPolicy.class);
            policy.validate();
            return policy;
        } catch (Exception error) {
            throw new IllegalStateException("재건 실행 데이터를 읽을 수 없습니다: " + RESOURCE, error);
        }
    }

    private void validate() {
        if (revision.isBlank() || research.size() != 6 || processing.size() != 4 || assembly.size() != 4
                || nodes.size() != 4 || fieldEvidence.size() != 2 || stakes.count() != 3 || !research.containsKey(SYNTHESIS)
                || !research.containsKey(CALIBRATION)) {
            throw new IllegalArgumentException("재건 순서 데이터 구성이 올바르지 않습니다.");
        }
        for (Research entry : research.values()) {
            if (entry.minimumDay() < 1 || !research.keySet().containsAll(entry.prerequisites())
                    || entry.observations().isEmpty() || entry.observations().values().stream().anyMatch(count -> count < 1)) {
                throw new IllegalArgumentException("잘못된 재건 연구 조건");
            }
        }
        for (Processing entry : processing.values()) {
            if (!research.containsKey(entry.research()) || !entry.stations().keySet().equals(Set.of("FAC-S01", "FAC-P01"))
                    || entry.stations().values().stream().anyMatch(seconds -> seconds < 1)) {
                throw new IllegalArgumentException("잘못된 재건 가공 작업대 조건");
            }
        }
        for (Assembly entry : assembly.values()) {
            if (!research.containsKey(entry.research()) || entry.test().isBlank() || entry.seconds() < 1) {
                throw new IllegalArgumentException("잘못된 재건 시험 조건");
            }
        }
        for (Node node : nodes.values()) {
            if (node.firstDay() > node.lastDay() || node.budget() < 1 || node.steps() < 1 || node.seconds() < 1
                    || node.item().isBlank()) {
                throw new IllegalArgumentException("잘못된 재건 대체 노드 조건");
            }
        }
        for (FieldEvidence event : fieldEvidence.values()) {
            if (event.firstDay() < 1 || event.steps() < 1 || event.requiredValidSeconds() < 1
                    || event.requiredValidSeconds() > event.seconds()) throw new IllegalArgumentException("잘못된 재건 사건 시간");
        }
    }

    public void validateAgainst(ProductionContentCatalog catalog) {
        for (String id : research.keySet()) require(id, catalog.researchById());
        for (String id : fieldEvidence.keySet()) require(id, catalog.eventsById());
        for (String id : assembly.keySet()) require(id, catalog.facilitiesById());
        for (Map.Entry<String, Processing> row : processing.entrySet()) {
            if (catalog.recipes().stream().noneMatch(recipe -> row.getKey().equals(recipe.id()))) {
                throw new IllegalArgumentException("재건 가공 데이터의 미등록 레시피: " + row.getKey());
            }
            for (String facility : row.getValue().stations().keySet()) require(facility, catalog.facilitiesById());
        }
        for (Node node : nodes.values()) {
            require(node.item(), catalog.materialsById());
            if (catalog.materialsById().get(node.item()).firstDay() != node.firstDay()) {
                throw new IllegalArgumentException("대체 노드와 결과 품목의 시작 Day 불일치: " + node.item());
            }
        }
    }

    private static void require(String id, Map<String, ?> reference) {
        if (!reference.containsKey(id)) throw new IllegalArgumentException("재건 데이터의 미등록 ID: " + id);
    }

    public boolean canAssemble(RunSnapshot run, String facilityId) {
        Assembly definition = assembly.get(facilityId);
        if (definition != null) {
            Research prerequisites = research.get(definition.research());
            return run.day >= prerequisites.minimumDay() && prerequisitesSatisfied(run, prerequisites)
                    && researchComplete(run, definition.research()) && evidenceSatisfied(run, prerequisites);
        }
        if ("FAC-R05".equals(facilityId)) {
            return run.day >= stakes.minimumDay() && run.discoveryIds.contains("C28")
                    && readyFacility(run, "FAC-R03") != null;
        }
        return true;
    }

    public static boolean prerequisitesSatisfied(RunSnapshot run, Research definition) {
        return run.discoveryIds.containsAll(definition.discoveries())
                && definition.prerequisites().stream().allMatch(id -> researchComplete(run, id));
    }

    public static boolean evidenceSatisfied(RunSnapshot run, Research definition) {
        return (definition.part().isEmpty() || run.reconstructionPartIds.contains(definition.part()))
                && definition.observations().entrySet().stream().allMatch(entry ->
                run.reconstruction.observationsOf(entry.getKey()) >= entry.getValue());
    }

    public static boolean researchComplete(RunSnapshot run, String id) {
        RunSnapshot.ResearchNodeState state = run.researchNodes.get(id);
        return state != null && Set.of("UNLOCKED", "MASTERED").contains(state.state);
    }

    public static RunSnapshot.FacilityInstanceState readyFacility(RunSnapshot run, String type) {
        return run.facilities.values().stream().filter(instance -> type.equals(instance.facilityType)
                && "READY".equals(instance.state) && instance.hp > 0.0).findFirst().orElse(null);
    }

    public String proofKey(String instanceId, String testId) {
        return "proof:" + instanceId + ":" + testId + ":" + revision;
    }

    public record Research(int minimumDay, List<String> discoveries, List<String> prerequisites, String part,
                           Map<String, Integer> observations) { }

    public record Processing(String research, Map<String, Integer> stations) { }

    public record Assembly(String discovery, String research, String test, int seconds) { }

    public record Stakes(int minimumDay, String test, int seconds, int count, int minimumDistance, int maximumDistance,
                         int maximumElevation, double sectorDegrees, int minimumSpacing, int networkDistance,
                         int minimumOffset, int maximumOffset) { }

    public record Node(int firstDay, int lastDay, String item, int budget, int steps, int seconds) { }

    public record FieldEvidence(int firstDay, int steps, int seconds, int requiredValidSeconds) { }
}
