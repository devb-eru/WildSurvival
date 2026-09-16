package com.lsc.corp.wsplugin.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Warning-time mode and target lock; no live inputs are consulted after this decision. */
public final class PressureModePolicy {
    private PressureModePolicy() { }

    public record Member(String uuid, String world, double x, double y, double z) { }
    public record Facility(String instanceId, String networkId, int threat, double hp,
                           double maxHp, long lastUsedAtEpochMs) { }
    public record Cluster(String world, double x, double y, double z, List<String> memberUuids) {
        public Cluster { memberUuids = List.copyOf(memberUuids); }
    }
    public record Lock(String mode, String targetNetworkId, List<Cluster> clusters) {
        public Lock { clusters = List.copyOf(clusters); }
    }

    public static Lock choose(List<Member> members, List<Facility> activeFacilities, long nowEpochMs) {
        List<Cluster> clusters = clusters(members);
        String target = activeFacilities.stream()
                .filter(facility -> facility.threat() > 0)
                .collect(java.util.stream.Collectors.groupingBy(facility ->
                        facility.networkId() == null || facility.networkId().isBlank()
                                ? facility.instanceId() : facility.networkId()))
                .entrySet().stream()
                .map(entry -> new NetworkThreat(entry.getKey(), entry.getValue().stream()
                        .mapToDouble(facility -> weightedThreat(facility, nowEpochMs)).sum()))
                .filter(entry -> entry.threat() > 0.0)
                .sorted(Comparator.comparingDouble(NetworkThreat::threat).reversed()
                        .thenComparing(NetworkThreat::networkId))
                .map(NetworkThreat::networkId).findFirst().orElse(null);
        if (target != null) return new Lock("SETTLEMENT_ASSAULT", target, clusters);
        if (clusters.size() > 1) return new Lock("RIFT_PRESSURE", null, clusters);
        return new Lock("PURSUIT", null, clusters);
    }

    private static double weightedThreat(Facility facility, long nowEpochMs) {
        double healthFraction = facility.maxHp() <= 0.0 ? 1.0
                : Math.max(0.0, facility.hp() / facility.maxHp());
        double healthFactor = healthFraction >= 0.75 ? 1.0 : healthFraction >= 0.25 ? 0.75 : 0.35;
        double useFactor = facility.lastUsedAtEpochMs > 0L
                && nowEpochMs - facility.lastUsedAtEpochMs >= 2L * 420_000L ? 0.60 : 1.0;
        return facility.threat() * healthFactor * useFactor;
    }

    private static List<Cluster> clusters(List<Member> members) {
        List<Member> sorted = members.stream().sorted(Comparator.comparing(Member::uuid)).toList();
        Set<String> visited = new HashSet<>();
        List<Cluster> result = new ArrayList<>();
        for (Member seed : sorted) {
            if (!visited.add(seed.uuid())) continue;
            List<Member> connected = new ArrayList<>();
            connected.add(seed);
            for (int index = 0; index < connected.size(); index++) {
                Member current = connected.get(index);
                for (Member candidate : sorted) {
                    if (!visited.contains(candidate.uuid()) && near(current, candidate)) {
                        visited.add(candidate.uuid());
                        connected.add(candidate);
                    }
                }
            }
            result.add(new Cluster(seed.world(),
                    connected.stream().mapToDouble(Member::x).average().orElse(seed.x()),
                    connected.stream().mapToDouble(Member::y).average().orElse(seed.y()),
                    connected.stream().mapToDouble(Member::z).average().orElse(seed.z()),
                    connected.stream().map(Member::uuid).sorted().toList()));
        }
        return List.copyOf(result);
    }

    private static boolean near(Member a, Member b) {
        if (!a.world().equals(b.world())) return false;
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        double dz = a.z() - b.z();
        return dx * dx + dy * dy + dz * dz <= 32.0 * 32.0;
    }

    private record NetworkThreat(String networkId, double threat) { }
}
