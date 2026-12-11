package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.economy.ResourceLedger;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/** Commits an immediate facility effect and its exact personal resource bill in one save. */
public final class FacilityPayments {
    private FacilityPayments() { }

    public static boolean spend(RunService runs, ItemCodexService codex, Player player, String facilityId,
                                String operation, Map<String, Integer> cost, Consumer<RunSnapshot> effect) {
        if (!runs.isRunningMember(player)) return false;
        String owner = player.getUniqueId().toString();
        RunSnapshot original = runs.current().orElseThrow();
        RunSnapshot.PlayerState member = original.players.get(owner);
        if (member == null || !"ACTIVE".equals(member.lifeState)) return false;
        if (cost.entrySet().stream().anyMatch(entry -> member.personalResources.getOrDefault(entry.getKey(), 0) < entry.getValue())) {
            return false;
        }
        String receipt = "facility-action:" + original.runId + ":" + UUID.randomUUID();
        long now = runs.clockNowMillis();
        boolean spent = runs.commitOnceAtomically(receipt, operation, "{}", candidate -> {
            if (ResourceLedger.reserve(candidate, receipt, operation, facilityId, ResourceLedger.Scope.PERSONAL,
                    owner, cost, now) != ResourceLedger.ReserveResult.RESERVED
                    || !ResourceLedger.beginProcessing(candidate, receipt, now)
                    || !ResourceLedger.commit(candidate, receipt, now, effect)) {
                throw new IllegalStateException("시설 비용을 확정할 수 없습니다.");
            }
        });
        if (spent) runs.playerState(player.getUniqueId())
                .ifPresent(state -> codex.reconcilePersonalResources(owner, Map.copyOf(state.personalResources)));
        return spent;
    }
}
