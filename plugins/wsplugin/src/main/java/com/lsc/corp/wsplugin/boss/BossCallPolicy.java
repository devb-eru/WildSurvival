package com.lsc.corp.wsplugin.boss;

import java.util.Set;

public final class BossCallPolicy {
    private static final Set<String> REQUIRED_D10_DISCOVERIES = Set.of("C05", "C06", "C07");

    private BossCallPolicy() {
    }

    public static Decision validate(Input input) {
        if (!"RUNNING".equals(input.runState())) return Decision.rejected("RUN_NOT_ACTIVE");
        if (input.day() != input.requiredDay()) return Decision.rejected("WRONG_DAY");
        if (!input.discoveryIds().containsAll(input.requiredDiscoveries())) {
            return Decision.rejected("DISCOVERY_INCOMPLETE");
        }
        if (input.livingPlayers() < 1) return Decision.rejected("NO_LIVING_PLAYER");
        if (input.activeCombat()) return Decision.rejected("ACTIVE_COMBAT");
        if (input.bossActive()) return Decision.rejected("BOSS_ALREADY_ACTIVE");
        if (input.bossRewardCommitted()) return Decision.rejected("BOSS_ALREADY_DEFEATED");
        if (input.callItemCount() < 1) return Decision.rejected("CALL_ITEM_MISSING");
        if (!input.arenaCandidateAccepted()) return Decision.rejected(input.arenaFailureReason());
        return new Decision(true, "OK");
    }

    public static Set<String> requiredDiscoveries(int day) {
        return day == 10 ? REQUIRED_D10_DISCOVERIES : Set.of();
    }

    public static Set<String> requiredPreflightDiscoveries(int day) {
        return day == 10 ? Set.of("C05", "C06") : Set.of();
    }

    public record Input(String runState, int day, int requiredDay, Set<String> discoveryIds,
                        Set<String> requiredDiscoveries, int livingPlayers, boolean activeCombat,
                        boolean bossActive, boolean bossRewardCommitted, int callItemCount,
                        boolean arenaCandidateAccepted, String arenaFailureReason) {
        public Input {
            discoveryIds = discoveryIds == null ? Set.of() : Set.copyOf(discoveryIds);
            requiredDiscoveries = requiredDiscoveries == null ? Set.of() : Set.copyOf(requiredDiscoveries);
            arenaFailureReason = arenaFailureReason == null || arenaFailureReason.isBlank()
                    ? "ARENA_CANDIDATE_MISSING" : arenaFailureReason;
        }
    }

    public record Decision(boolean accepted, String reason) {
        private static Decision rejected(String reason) {
            return new Decision(false, reason);
        }
    }
}
