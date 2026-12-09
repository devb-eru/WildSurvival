package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.status.StatusService;
import com.lsc.corp.wsplugin.world.DiscoveryService;
import com.lsc.corp.wsplugin.world.SurvivalProgressionRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** The pattern recorder verifies trial inputs without taking ownership of the materials. */
public final class SurvivalBenchTrials {
    private final RunService runs;
    private final ItemCodexService codex;
    private final DiscoveryService discoveries;
    private final StatusService statuses;
    private final BooleanSupplier combatActive;
    private final SurvivalProgressionRules rules = SurvivalProgressionRules.standard();
    private final Map<UUID, Trial> inProgress = new HashMap<>();

    public SurvivalBenchTrials(RunService runs, ItemCodexService codex, DiscoveryService discoveries,
                               StatusService statuses, BooleanSupplier combatActive) {
        this.runs = runs;
        this.codex = codex;
        this.discoveries = discoveries;
        this.statuses = statuses;
        this.combatActive = combatActive;
    }

    public void start(Player player, String facilityId, String discovery) {
        RunSnapshot run = runs.current().orElse(null);
        var rule = rules.benchTrials().get(discovery);
        if (rule == null || run == null || !eligible(run, player, facilityId, rule)) {
            player.sendMessage(ChatColor.YELLOW + "패턴 기록기의 가동 상태와 선행 발견, 시험 재료 보유량을 확인하세요.");
            return;
        }
        if (run.committedKeys.contains(rules.resonanceSuccessKey(discovery))) {
            player.sendMessage(ChatColor.GREEN + "이미 성공한 공진 시험입니다.");
            return;
        }
        if (inProgress.containsKey(player.getUniqueId())) return;
        inProgress.put(player.getUniqueId(), new Trial(run.runId, facilityId, discovery,
                player.getLocation(), player.getHealth(), runs.clockNowMillis() + rule.durationSeconds() * 1_000L));
        player.sendMessage(ChatColor.AQUA + "공진 시험을 시작했습니다. " + rule.durationSeconds() + "초 동안 위치와 재료를 유지하세요.");
    }

    public void tick() {
        if (inProgress.isEmpty()) return;
        RunSnapshot run = runs.current().orElse(null);
        for (var entry : new ArrayList<>(inProgress.entrySet())) {
            Trial trial = entry.getValue();
            Player player = Bukkit.getPlayer(entry.getKey());
            var rule = rules.benchTrials().get(trial.discovery());
            double movement = rule.movementLimitBlocks();
            if (run == null || !trial.runId().equals(run.runId) || player == null
                    || !eligible(run, player, trial.facilityId(), rule)
                    || !trial.start().getWorld().equals(player.getWorld())
                    || trial.start().distanceSquared(player.getLocation()) > movement * movement
                    || player.getHealth() < trial.health()) {
                inProgress.remove(entry.getKey());
                if (player != null) player.sendMessage(ChatColor.YELLOW + "공진 시험이 중단되었습니다.");
                continue;
            }
            if (runs.clockNowMillis() < trial.completesAt()) continue;
            discoveries.recordEvidence(trial.discovery(), rules.resonanceEvidenceId(trial.discovery()), player, true);
            inProgress.remove(entry.getKey());
            player.sendMessage(ChatColor.GREEN + "공진 시험에 성공했습니다. 재료는 그대로입니다.");
        }
    }

    private boolean eligible(RunSnapshot run, Player player, String facilityId, SurvivalProgressionRules.BenchTrial rule) {
        RunSnapshot.PlayerState actor = run.players.get(player.getUniqueId().toString());
        RunSnapshot.FacilityInstanceState station = FacilityStateAccess.instances(run).get(facilityId);
        if (!runs.isRunningMember(player) || actor == null || !"ACTIVE".equals(actor.lifeState)
                || run.day < rule.minimumDay() || !run.discoveryIds.containsAll(rule.prerequisites())
                || combatActive.getAsBoolean() || statuses.blocksMovement(player) || station == null
                || !rule.facilityId().equals(station.facilityType) || !"ACTIVE".equals(station.state) || station.hp <= 0
                || FacilityStateAccess.expired(station, runs.clockNowMillis())
                || !player.getWorld().getName().equals(station.world)) return false;
        Location position = new Location(player.getWorld(), station.x + .5, station.y + .5, station.z + .5);
        if (player.getLocation().distanceSquared(position) > 4.5 * 4.5) return false;
        boolean shared = FacilityStateAccess.active(run, "FAC-S16");
        return rule.items().entrySet().stream().allMatch(item -> codex.countItem(player, item.getKey())
                + (shared ? run.resources.getOrDefault(item.getKey(), 0) : 0) >= item.getValue());
    }

    private record Trial(String runId, String facilityId, String discovery, Location start, double health,
                         long completesAt) { }
}
