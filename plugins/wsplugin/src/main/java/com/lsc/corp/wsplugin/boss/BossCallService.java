package com.lsc.corp.wsplugin.boss;

import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.world.DiscoveryService;
import com.lsc.corp.wsplugin.world.SeasonSessionMaps;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey;
import com.lsc.corp.wsplugin.world.StartGuidancePolicy;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class BossCallService implements Listener {
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final ItemCodexService codex;
    private final CombatService combat;
    private final PrototypeBossService boss;
    private final TelemetryService telemetry;
    private final DiscoveryService discoveries;

    public BossCallService(RunService runs, ProductionContentCatalog production, ItemCodexService codex,
                           CombatService combat, PrototypeBossService boss, TelemetryService telemetry,
                           DiscoveryService discoveries) {
        this.runs = runs;
        this.production = production;
        this.codex = codex;
        this.combat = combat;
        this.boss = boss;
        this.telemetry = telemetry;
        this.discoveries = discoveries;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onUseCallItem(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !runs.isRunningMember(event.getPlayer())) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String itemId = codex.itemId(event.getItem());
        if (itemId == null || !itemId.startsWith("WSI-CALL-D")) return;
        event.setCancelled(true);
        activate(event.getPlayer(), itemId);
    }

    public void restore() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.bossCallTransaction == null) return;
        RunSnapshot.BossCallTransactionState transaction = run.bossCallTransaction;
        BossCallRecoveryPolicy.Action action = BossCallRecoveryPolicy.action(transaction.state);
        if (action == BossCallRecoveryPolicy.Action.COMPLETE
                || action == BossCallRecoveryPolicy.Action.WAIT_FOR_PLAYER_RETRY) return;
        if (action == BossCallRecoveryPolicy.Action.ADMIN_RECOVERY_REQUIRED) {
            freezeRecovery("INVALID_CALL_TRANSACTION_STATE:" + transaction.state);
            return;
        }
        if (run.arenaManifest == null || !transaction.manifestId.equals(run.arenaManifest.manifestId)) {
            freezeRecovery("MISSING_ARENA_MANIFEST");
            return;
        }
        try {
            boss.prepareDeploymentResume(transaction.manifestId, () -> resume(run.runId, transaction), failure -> {
                RunSnapshot current = runs.current().orElse(null);
                if (current != null && run.runId.equals(current.runId) && current.bossCallTransaction != null
                        && transaction.transactionId.equals(current.bossCallTransaction.transactionId)) recoveryFailed(failure);
            });
        } catch (RuntimeException exception) {
            recoveryFailed(exception);
        }
    }

    private void resume(String runId, RunSnapshot.BossCallTransactionState transaction) {
        RunSnapshot current = runs.current().orElse(null);
        if (current == null || !runId.equals(current.runId) || !"RUNNING".equals(current.state)
                || current.bossCallTransaction == null
                || !transaction.transactionId.equals(current.bossCallTransaction.transactionId)) return;
        try {
            boss.spawnFromCall(current.arenaManifest, transaction.transactionId);
            commitCall(transaction.transactionId);
        } catch (RuntimeException exception) {
            recoveryFailed(exception);
        }
    }

    private void recoveryFailed(Throwable exception) {
        Bukkit.getLogger().severe("[WildSurvival] 보스 호출 복구 실패: " + exception.getMessage());
        freezeRecovery("BOSS_RESTORE_FAILED");
    }

    private void activate(Player player, String callItemId) {
        RunSnapshot run = runs.current().orElseThrow();
        ProductionContentCatalog.ItemEntry registered = production.nonEquipmentItemsById().get(callItemId);
        if (registered == null || !"CALL".equals(registered.category())
                || !"BOSS_CALL_TRANSACTION".equals(registered.usePolicy())) {
            player.sendMessage(ChatColor.RED + "등록된 보스 호출품이 아닙니다.");
            return;
        }
        int callDay = callDay(callItemId);
        List<ArenaManifestPolicy.Stake> stakes = FacilityStateAccess.instances(run).values().stream()
                .filter(value -> "FAC-P06".equals(value.facilityType))
                .map(value -> new ArenaManifestPolicy.Stake(value.instanceId, value.world,
                        value.x + 0.5, value.y, value.z + 0.5, value.state)).toList();
        ArenaManifestPolicy.Selection geometry = ArenaManifestPolicy.select(callItemId, stakes);
        boolean combatActive = combat.hasActiveEnemies() || run.encounters.values().stream()
                .anyMatch(value -> Set.of("ACTIVE", "SPAWNING", "RESIDUAL").contains(value.state));
        int living = (int) run.players.values().stream()
                .filter(value -> !Set.of("DEAD", "DEAD_PENDING").contains(value.lifeState)).count();
        BossCallPolicy.Decision precondition = BossCallPolicy.validate(new BossCallPolicy.Input(
                run.state, run.day, callDay, run.discoveryIds, BossCallPolicy.requiredPreflightDiscoveries(callDay),
                living, combatActive, run.boss != null && Set.of("SPAWNING", "ACTIVE").contains(run.boss.state),
                run.boss != null && run.boss.rewardCommitted, codex.countItem(player, callItemId),
                geometry.accepted(), geometry.reason()));
        if (!precondition.accepted()) {
            player.sendMessage(ChatColor.RED + failureMessage(precondition.reason()));
            return;
        }
        if (run.bossCallTransaction != null && Set.of("RESERVED", "SPAWNED", "ADMIN_RECOVERY_REQUIRED")
                .contains(run.bossCallTransaction.state)) {
            player.sendMessage(ChatColor.RED + "이전 보스 호출 거래의 복구가 진행 중입니다.");
            return;
        }
        World world = Bukkit.getWorld(geometry.candidate().world());
        String phaseId = run.runId + ":day" + run.day;
        String prefix = "arena:" + phaseId + ":";
        long attempt = 1 + run.arenaDeployments.keySet().stream().filter(id -> id.startsWith(prefix)).count();
        String manifestId = prefix + attempt + ":" + geometry.candidate().fingerprint();
        String transactionId = "boss-call:" + phaseId + ":" + attempt;
        ArenaFieldPlanner.MiddlePlan plan = ArenaFieldPlanner.middle(run, world, geometry.candidate(), stakes,
                List.copyOf(FacilityStateAccess.instances(run).values()), manifestId);
        if (plan == null) {
            player.sendMessage(ChatColor.RED + failureMessage("NO_SAFE_TERRAIN_CANDIDATE"));
            player.sendMessage(ChatColor.YELLOW + "호출 세트는 소비되지 않았습니다. 말뚝을 재배치할 수 있습니다.");
            Location origin = player.getLocation();
            SeasonSessionMaps.sites(run, SessionTerrainSurvey.Kind.ARENA, origin, 0, 0).stream()
                    .min(Comparator.comparingDouble(origin::distanceSquared))
                    .ifPresent(site -> player.sendMessage(ChatColor.YELLOW + "확인한 전장 후보 "
                            + StartGuidancePolicy.direction(origin.getX(), origin.getZ(),
                                    site.getBlockX(), site.getBlockZ()) + " "
                            + StartGuidancePolicy.distanceBlocks(origin.getX(), origin.getZ(),
                                    site.getBlockX(), site.getBlockZ()) + "블록"));
            return;
        }
        discoveries.recordEvidence("C07", "ARENA_PREFLIGHT:" + geometry.candidate().fingerprint(),
                player, true);
        run = runs.current().orElseThrow();
        BossCallPolicy.Decision discoveryGate = BossCallPolicy.validate(new BossCallPolicy.Input(
                run.state, run.day, callDay, run.discoveryIds, BossCallPolicy.requiredDiscoveries(callDay),
                living, combatActive, run.boss != null && Set.of("SPAWNING", "ACTIVE").contains(run.boss.state),
                run.boss != null && run.boss.rewardCommitted, codex.countItem(player, callItemId),
                true, "OK"));
        if (!discoveryGate.accepted()) {
            player.sendMessage(ChatColor.RED + failureMessage(discoveryGate.reason()));
            return;
        }
        persistManifest(player, callItemId, transactionId, manifestId, geometry.candidate(), plan);
        int expectedPhysical = codex.countItem(player, callItemId) - 1;
        boolean reserved = codex.takeRegisteredItemWithRunMutation(player, callItemId, 1, snapshot -> {
            RunSnapshot.BossCallTransactionState transaction = snapshot.bossCallTransaction;
            transaction.state = "RESERVED";
            transaction.expectedPhysicalCount = expectedPhysical;
            transaction.reservedAtEpochMs = runs.clockNowMillis();
            snapshot.arenaManifest.state = "RESERVED";
        });
        if (!reserved) {
            rollbackBeforeDebit(transactionId, "CALL_ITEM_DEBIT_FAILED");
            player.sendMessage(ChatColor.RED + "호출 세트를 예약하지 못했습니다. 아이템 수량을 다시 확인하세요.");
            return;
        }
        try {
            boss.spawnFromCall(runs.current().orElseThrow().arenaManifest, transactionId);
        } catch (RuntimeException exception) {
            if ("SPAWNED".equals(runs.current().orElseThrow().bossCallTransaction.state)) {
                Bukkit.getLogger().severe("[WildSurvival] 보스 소환 후 상태 전달 실패: " + exception.getMessage());
                return;
            }
            rollbackAfterDebit(player, callItemId, transactionId, expectedPhysical,
                    "BOSS_SPAWN_FAILED:" + exception.getClass().getSimpleName());
            boss.rollbackDeployment(manifestId, transactionId);
            player.sendMessage(ChatColor.RED + "보스 생성에 실패해 호출 세트를 100% 반환했습니다.");
            return;
        }
        commitCall(transactionId);
        player.sendMessage(ChatColor.GOLD + "전장과 호출 거래가 확정되었습니다.");
    }

    private void persistManifest(Player player, String callItemId, String transactionId, String manifestId,
                                 ArenaManifestPolicy.Candidate candidate,
                                 ArenaFieldPlanner.MiddlePlan plan) {
        ArenaTerrainScanner.ScanResult terrain = plan.terrain();
        boolean committed = runs.commitOnceAtomically("boss-manifest:" + manifestId,
                "ARENA_MANIFEST_COMMITTED", "{\"manifestId\":\"" + manifestId + "\"}", run -> {
                    RunSnapshot.ArenaManifestState manifest = new RunSnapshot.ArenaManifestState();
                    manifest.manifestId = manifestId;
                    manifest.callTransactionId = transactionId;
                    manifest.callItemId = callItemId;
                    manifest.bossId = candidate.bossId();
                    manifest.state = "MANIFESTED";
                    manifest.world = candidate.world();
                    manifest.x = terrain.x();
                    manifest.y = terrain.y();
                    manifest.z = terrain.z();
                    manifest.arenaRadius = candidate.arenaRadius();
                    manifest.recoveryRadius = candidate.recoveryRadius();
                    manifest.candidateFingerprint = candidate.fingerprint();
                    manifest.stakeInstanceIds.addAll(candidate.stakeInstanceIds());
                    manifest.platformRatio = terrain.metrics().platformRatio();
                    manifest.connectedStakePaths = terrain.metrics().connectedStakePaths();
                    manifest.maximumStepHeight = terrain.metrics().maximumStepHeight();
                    manifest.heightRange = terrain.metrics().heightRange();
                    manifest.liquidRatio = terrain.metrics().liquidRatio();
                    manifest.lavaRatio = terrain.metrics().lavaRatio();
                    manifest.bodyPassage = terrain.metrics().bodyPassage();
                    manifest.protectedOverlap = terrain.metrics().protectedOverlap();
                    manifest.coverCount = terrain.metrics().coverCount();
                    manifest.terrainProfile = terrain.terrainProfile();
                    manifest.createdAtEpochMs = runs.clockNowMillis();
                    run.arenaManifest = manifest;
                    run.arenaDeployments.put(manifestId, plan.field());

                    RunSnapshot.BossCallTransactionState transaction = new RunSnapshot.BossCallTransactionState();
                    transaction.transactionId = transactionId;
                    transaction.callItemId = callItemId;
                    transaction.ownerUuid = player.getUniqueId().toString();
                    transaction.manifestId = manifestId;
                    transaction.state = "MANIFESTED";
                    transaction.validatedAtEpochMs = runs.clockNowMillis();
                    transaction.manifestedAtEpochMs = runs.clockNowMillis();
                    run.bossCallTransaction = transaction;
                });
        if (!committed) {
            RunSnapshot current = runs.current().orElseThrow();
            if (current.bossCallTransaction == null
                    || !transactionId.equals(current.bossCallTransaction.transactionId)) {
                throw new IllegalStateException("Day 보스 전장 Manifest가 이미 다른 거래에 잠겨 있습니다.");
            }
        }
    }

    private void commitCall(String transactionId) {
        runs.commitOnceAtomically("boss-call-commit:" + transactionId, "BOSS_CALL_COMMITTED",
                "{\"transactionId\":\"" + transactionId + "\"}", run -> {
                    RunSnapshot.BossCallTransactionState transaction = run.bossCallTransaction;
                    transaction.state = "COMMITTED";
                    transaction.spawnedAtEpochMs = transaction.spawnedAtEpochMs == 0L
                            ? runs.clockNowMillis() : transaction.spawnedAtEpochMs;
                    transaction.committedAtEpochMs = runs.clockNowMillis();
                    transaction.bossInstanceId = run.boss == null ? null : run.boss.instanceId;
                    run.arenaManifest.state = "ACTIVE";
                });
    }

    private void rollbackBeforeDebit(String transactionId, String reason) {
        runs.mutateAtomically(run -> {
            if (run.bossCallTransaction == null || !transactionId.equals(run.bossCallTransaction.transactionId)) return;
            run.bossCallTransaction.state = "ROLLED_BACK";
            run.bossCallTransaction.failureReason = reason;
            run.bossCallTransaction.rolledBackAtEpochMs = runs.clockNowMillis();
            if (run.arenaManifest != null) run.arenaManifest.state = "ROLLED_BACK";
        });
    }

    private void rollbackAfterDebit(Player player, String callItemId, String transactionId,
                                    int expectedPhysical, String reason) {
        runs.mutateAtomically(run -> {
            RunSnapshot.BossCallTransactionState transaction = run.bossCallTransaction;
            transaction.state = "ROLLED_BACK";
            transaction.failureReason = reason;
            transaction.rolledBackAtEpochMs = runs.clockNowMillis();
            if (run.arenaManifest != null) run.arenaManifest.state = "ROLLED_BACK";
            RunSnapshot.PlayerState owner = run.players.get(player.getUniqueId().toString());
            ItemCodexService.queueRegisteredDelivery(owner, callItemId, 1, expectedPhysical + 1);
        });
        codex.flushPending(player);
        telemetry.event(runs.current().orElseThrow().runId, "BOSS_CALL_ROLLED_BACK",
                "{\"transactionId\":\"" + transactionId + "\",\"reason\":\"" + reason + "\"}");
    }

    private void freezeRecovery(String reason) {
        runs.mutateAtomically(run -> {
            if (run.bossCallTransaction != null) {
                run.bossCallTransaction.state = "ADMIN_RECOVERY_REQUIRED";
                run.bossCallTransaction.failureReason = reason;
            }
        });
    }

    private static int callDay(String itemId) {
        try {
            return Integer.parseInt(itemId.substring("WSI-CALL-D".length()));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("등록되지 않은 보스 호출품입니다: " + itemId, exception);
        }
    }

    private static String failureMessage(String reason) {
        return switch (reason) {
            case "WRONG_DAY" -> "현재 Day와 호출 세트가 일치하지 않습니다.";
            case "DISCOVERY_INCOMPLETE" -> "필수 발견 C05·C06·C07을 먼저 완료해야 합니다.";
            case "ACTIVE_COMBAT" -> "활성 전투나 잔존 공세가 있어 보스를 호출할 수 없습니다.";
            case "BOSS_ALREADY_ACTIVE" -> "이미 활성 보스가 있습니다.";
            case "BOSS_ALREADY_DEFEATED" -> "이 Day의 보스 보상은 이미 완료되었습니다.";
            case "CALL_ITEM_MISSING" -> "호출 세트를 찾을 수 없습니다.";
            case "INSUFFICIENT_STAKES", "NO_VALID_STAKE_TRIANGLE" -> "거리 조건을 만족하는 활성 신호 말뚝 3개가 필요합니다.";
            case "NO_SAFE_TERRAIN_CANDIDATE" -> "말뚝 중심과 8·16블록 오프셋에서 안전한 전장을 찾지 못했습니다.";
            default -> "보스 호출 조건을 충족하지 못했습니다: " + reason;
        };
    }
}
