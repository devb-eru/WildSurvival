package com.lsc.corp.wsplugin.run;

import com.lsc.corp.wsplugin.content.PrototypeContent;
import com.lsc.corp.wsplugin.economy.ResourceLedger;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.world.PrototypeLoopService;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.potion.PotionEffectType;

public final class RunService {
    private final JavaPlugin plugin;
    private final RunRepository seasonRepository;
    private final RunRepository legacyPrototypeRepository;
    private final RunRepository testRepository;
    private final PrototypeContent content;
    private final SeasonRunRules seasonRules;
    private final String runtimeRevision;
    private final TelemetryService telemetry;
    private final Object serialQueue = new Object();
    private final AtomicBoolean acceptingCommands = new AtomicBoolean(true);
    private final TestTransactionPauseGate testTransactionPause = new TestTransactionPauseGate();
    private RunSnapshot current;
    private BukkitTask heartbeat;
    private PrototypeLoopService loop;
    private EquipmentService equipment;
    private GrowthService growth;
    private BiConsumer<String, Map<String, Integer>> personalResourceReconciler = (owner, balance) -> { };
    private int ticksUntilSave;

    public RunService(JavaPlugin plugin, RunRepository seasonRepository, RunRepository legacyPrototypeRepository,
                      RunRepository testRepository, PrototypeContent content, String runtimeRevision,
                      TelemetryService telemetry) {
        this.plugin = plugin;
        this.seasonRepository = seasonRepository;
        this.legacyPrototypeRepository = legacyPrototypeRepository;
        this.testRepository = testRepository;
        this.content = content;
        this.seasonRules = SeasonRunRules.load(plugin.getResource(SeasonRunRules.RESOURCE_PATH));
        this.runtimeRevision = runtimeRevision;
        this.telemetry = telemetry;
        this.ticksUntilSave = autosaveTicks();
        plugin.saveDefaultConfig();
    }

    public void attach(PrototypeLoopService loop, EquipmentService equipment, GrowthService growth) {
        this.loop = loop;
        this.equipment = equipment;
        this.growth = growth;
    }

    public void setPersonalResourceReconciler(
            BiConsumer<String, Map<String, Integer>> personalResourceReconciler) {
        this.personalResourceReconciler = java.util.Objects.requireNonNull(personalResourceReconciler);
    }

    public boolean realPartyEquipmentGrantEnabled() {
        return plugin.getConfig().getBoolean("test-lab.real-party-equipment-grant", false);
    }

    public void restore() throws IOException {
        synchronized (serialQueue) {
            RunSnapshot season = seasonRepository.load().orElse(null);
            RunSnapshot prototype = legacyPrototypeRepository.load().orElse(null);
            RunSnapshot test = testRepository.load().orElse(null);
            try {
                current = RunRecoveryPolicy.select(season, prototype, test);
            } catch (IllegalStateException exception) {
                throw new IOException(exception.getMessage(), exception);
            }
            if (current != null && "RUNNING".equals(current.state)) {
                if (current.dedicatedWorld) loop.restoreSeasonMap(current);
                boolean changed = PartyWipePolicy.resume(current, clockNowMillisLocked());
                if ("SEASON_1".equals(current.runType) && current.seasonDay != null
                        && current.seasonDay.pausedAtEpochMs == 0L) {
                    long lastActive = current.seasonDay.lastActiveAtEpochMs;
                    if (lastActive <= 0L) {
                        lastActive = Instant.now().toEpochMilli();
                        Bukkit.getLogger().warning("[WildSurvival] Restored legacy Day clock without a saved last-active "
                                + "timestamp; the prior offline gap cannot be proven paused for run " + current.runId);
                    }
                    DayClockPolicy.pause(current.seasonDay, lastActive);
                    changed = true;
                }
                if (changed) saveLocked();
                telemetry.event(current.runId, "RUN_RESTORED", "{\"version\":" + current.version + "}");
                Bukkit.getScheduler().runTask(plugin, () -> {
                    for (Player player : onlineMembers()) {
                        restorePlayer(player);
                    }
                    if (loop != null) {
                        loop.restoreWorldObjects();
                    }
                });
            } else if (current != null && ("FAILED".equals(current.state) || "COMPLETED".equals(current.state))
                    && loop != null) {
                loop.cleanupWorldObjects();
            }
        }
    }

    public RunSnapshot create(Collection<Player> players) throws IOException {
        if (!acceptingCommands.get()) {
            throw new IllegalStateException("Server is shutting down");
        }
        List<Player> roster = List.copyOf(players);
        seasonRules.validateRoster(roster.stream().map(Player::getUniqueId).toList());
        synchronized (serialQueue) {
            return createLocked(roster, "SEASON_1", runtimeRevision, "s1-", 0L, roster.size());
        }
    }

    public int maximumSeasonPlayers() {
        return seasonRules.maximumPlayers();
    }

    public RunSnapshot createTest(Player owner, long deterministicSeed, int virtualPartySize) throws IOException {
        if (!acceptingCommands.get()) {
            throw new IllegalStateException("Server is shutting down");
        }
        if (virtualPartySize < 1 || virtualPartySize > content.maximumPlayers()) {
            throw new IllegalArgumentException("Virtual party size must be 1 to " + content.maximumPlayers());
        }
        synchronized (serialQueue) {
            RunSnapshot snapshot = createLocked(List.of(owner), "TEST", runtimeRevision,
                    "test-", deterministicSeed, virtualPartySize);
            snapshot.test = new RunSnapshot.TestState();
            snapshot.test.ownerUuid = owner.getUniqueId().toString();
            snapshot.test.virtualPartySize = virtualPartySize;
            snapshot.test.deterministicSeed = deterministicSeed == 0L ? snapshot.seed : deterministicSeed;
            snapshot.test.logicalNowEpochMs = snapshot.createdAtEpochMs;
            snapshot.test.restorePending = true;
            saveLocked();
            return snapshot;
        }
    }

    private RunSnapshot createLocked(Collection<Player> players, String runType, String contentRevision, String idPrefix,
                                     long requestedSeed, int effectivePartySize) throws IOException {
        if (current != null && !RunSnapshot.isTerminalState(current.state)) {
            throw new IllegalStateException("A run already exists: " + current.runId);
        }
        RunSnapshot snapshot = new RunSnapshot();
        UUID id = UUID.randomUUID();
        snapshot.runId = idPrefix + id;
        snapshot.runType = runType;
        snapshot.contentRevision = contentRevision;
        if ("SEASON_1".equals(runType)) {
            RunSnapshot previousSeason = current != null && "SEASON_1".equals(current.runType)
                    ? current : seasonRepository.load().orElse(null);
            if (previousSeason != null) {
                snapshot.pendingOfflineDeathInventories.addAll(previousSeason.pendingOfflineDeathInventories);
            }
        }
        snapshot.createdAtEpochMs = Instant.now().toEpochMilli();
        snapshot.checkpointStartedAtEpochMs = snapshot.createdAtEpochMs;
        snapshot.seed = requestedSeed == 0L ? id.getMostSignificantBits() : requestedSeed;
        for (PrototypeContent.ResourceDefinition definition : content.resources()) {
            snapshot.resources.put(definition.id(), 0);
        }
        for (Player player : players) {
            String uuid = player.getUniqueId().toString();
            snapshot.registeredPlayers.add(uuid);
            RunSnapshot.PlayerState state = new RunSnapshot.PlayerState();
            state.uuid = uuid;
            state.lastKnownName = player.getName();
            state.personalResourcesInitialized = true;
            snapshot.players.put(uuid, state);
            captureLocation(state, player.getLocation());
        }
        current = snapshot;
        commitEventLocked("create:" + snapshot.runId, "RUN_CREATED", "{\"members\":" + players.size()
                + ",\"effectivePartySize\":" + effectivePartySize + ",\"runType\":\"" + runType + "\"}");
        saveLocked();
        return snapshot;
    }

    public void start() throws IOException {
        synchronized (serialQueue) {
            requireCurrent();
            List<Player> online = checkLobbyRoster();
            if ("SEASON_1".equals(current.runType)) {
                if (!current.dedicatedWorld) mutateAtomically(run -> run.dedicatedWorld = true);
                String runId = current.runId;
                loop.prepareSeasonStart(current, () -> startPreparedSeason(runId));
                return;
            }
            if (!"TEST".equals(current.runType)) current.startSite = loop.prepareStartSite();
            startLocked(online);
        }
    }

    private void startPreparedSeason(String runId) {
        synchronized (serialQueue) {
            if (current == null || !runId.equals(current.runId) || !acceptingCommands.get()) return;
            try {
                startLocked(checkLobbyRoster());
            } catch (IOException error) {
                throw new IllegalStateException("회차 시작 상태를 저장하지 못했습니다.", error);
            }
        }
    }

    private List<Player> checkLobbyRoster() {
        if (!"LOBBY".equals(current.state)) throw new IllegalStateException("Run is not in LOBBY");
        List<Player> online = onlineMembers();
        if (online.size() != current.registeredPlayers.size()) {
            throw new IllegalStateException("All registered players must be online to start");
        }
        if (!"TEST".equals(current.runType)) for (Player player : online) {
            String occupied = occupiedStartInventory(player);
            if (occupied != null) throw new IllegalStateException(player.getName()
                    + " must empty inventory before starting Season 1: " + occupied);
        }
        return online;
    }

    private void startLocked(List<Player> online) throws IOException {
        if (current.dedicatedWorld) {
            Location destination = loop.preparedStartLocation();
            commitOnceAtomically("start:" + current.runId, "RUN_STARTED", "{\"day\":1}", start -> {
                start.state = "RUNNING";
                start.startedAtEpochMs = clockNowMillisLocked();
                start.checkpointStartedAtEpochMs = start.startedAtEpochMs;
                for (Player player : online) {
                    captureLocation(start.players.get(player.getUniqueId().toString()), destination);
                }
            });
        } else {
            current.state = "RUNNING";
            current.startedAtEpochMs = clockNowMillisLocked();
            current.checkpointStartedAtEpochMs = current.startedAtEpochMs;
            commitEventLocked("start:" + current.runId, "RUN_STARTED", "{\"day\":1}");
            saveLocked();
        }
        for (Player player : online) {
            player.setLevel(1);
            player.setExp(0);
            equipment.syncAuthoritativeEquipment(player);
        }
        try {
            loop.startRunWorld();
        } catch (RuntimeException startFailure) {
            current.state = "ABORTED";
            current.endReason = "START_SITE_FAILED";
            commitEventLocked("start-failed:" + current.runId, "RUN_ENDED",
                    "{\"reason\":\"START_SITE_FAILED\"}");
            saveLocked();
            throw new IllegalStateException("Season 1 start site failed; run was safely aborted: "
                    + startFailure.getMessage(), startFailure);
        }
        for (Player player : online) captureLocation(current.players.get(player.getUniqueId().toString()),
                player.getLocation());
        saveLocked();
        broadcast(ChatColor.GOLD + "[WildSurvival] Season 1 회차가 시작되었습니다. Day 1");
    }

    public void refreshPartyWipeGrace(long now) {
        synchronized (serialQueue) {
            if (current == null || current.partyWipeDeadlineEpochMs
                    == PartyWipePolicy.deadline(current, now, seasonRules.partyWipeGraceMillis())) return;
            mutateAtomically(run -> updatePartyWipeGrace(run, now));
        }
    }

    public void updatePartyWipeGrace(RunSnapshot run, long now) {
        run.partyWipeDeadlineEpochMs = PartyWipePolicy.deadline(run, now, seasonRules.partyWipeGraceMillis());
    }

    public void suspendPartyWipeClock() {
        synchronized (serialQueue) {
            if (current == null || !PartyWipePolicy.applies(current) || current.partyWipeDeadlineEpochMs <= 0L) return;
            long now = Instant.now().toEpochMilli();
            mutateAtomically(run -> PartyWipePolicy.suspend(run, now));
        }
    }

    public void failWipedParty() {
        synchronized (serialQueue) {
            if (current == null || !PartyWipePolicy.shouldFail(current)) return;
            boolean committed = commitOnceAtomically("party-wiped:" + current.runId, "RUN_ENDED",
                    "{\"result\":\"FAILED\",\"reason\":\"PARTY_WIPED\"}", run -> {
                        run.state = "FAILED";
                        run.endReason = "PARTY_WIPED";
                        run.partyWipeDeadlineEpochMs = 0L;
                        run.partyWipePausedRemainingMillis = null;
                    });
            if (!committed) return;
            if (loop != null) loop.cleanupWorldObjects();
            telemetry.sessionReport(current);
            broadcast(ChatColor.RED + "[WildSurvival] 마지막 생존자가 사망하여 회차가 종료되었습니다.");
        }
    }

    public void stop(String reason, String actor) throws IOException {
        synchronized (serialQueue) {
            requireCurrent();
            if (RunSnapshot.isTerminalState(current.state)) {
                return;
            }
            current.state = "ABORTED";
            current.endReason = reason;
            if (loop != null) {
                loop.cleanupWorldObjects();
            }
            commitEventLocked("stop:" + current.runId, "RUN_ENDED", "{\"reason\":\"" + escape(reason) + "\"}");
            saveLocked();
            telemetry.audit(current.runId, actor, "season.stop", reason);
            telemetry.sessionReport(current);
            broadcast(ChatColor.RED + "[WildSurvival] 회차가 종료되었습니다: " + reason);
        }
    }

    public void completeFinal(String reason) {
        synchronized (serialQueue) {
            requireCurrent();
            if (!"RUNNING".equals(current.state)
                    && !com.lsc.corp.wsplugin.finale.FinalCompletionPolicy.oldCompletionNeedsRepair(current)) return;
            // This key also repairs saves made between the old TX-06 and the old RUN_ENDED write.
            String eventType = "ENDED".equals(current.state) ? "FINAL_COMPLETION_RECONCILED" : "RUN_ENDED";
            if (!commitOnceAtomically("final-run-commit:" + current.runId, eventType,
                    "{\"result\":\"SEASON_1_COMPLETE\"}", candidate ->
                            com.lsc.corp.wsplugin.finale.FinalCompletionPolicy.commit(candidate, reason, clockNowMillis()))) {
                return;
            }
            if (loop != null) {
                loop.cleanupWorldObjects();
            }
            telemetry.sessionReport(current);
            broadcast(ChatColor.GREEN + "[WildSurvival] Season 1 완주: " + reason);
        }
    }

    public boolean commitOnce(String idempotencyKey, String eventType, String payload, Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireCurrent();
            if (current.committedKeys.contains(idempotencyKey)) {
                return false;
            }
            mutation.accept(current);
            commitEventLocked(idempotencyKey, eventType, payload);
            saveUnchecked();
            return true;
        }
    }

    /** Commits an idempotent event on a detached candidate and adopts it only after the save wins. */
    public boolean commitOnceAtomically(String idempotencyKey, String eventType, String payload,
                                        Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireCurrent();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                if (candidate.committedKeys.contains(idempotencyKey)) return false;
                mutation.accept(candidate);
                appendEvent(candidate, idempotencyKey, eventType, payload);
                return true;
            }, Boolean.TRUE::equals);
            if (outcome.persisted()) {
                current = outcome.snapshot();
                telemetry.event(current.runId, eventType, payload);
            }
            return outcome.result();
        }
    }

    public void mutate(Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireCurrent();
            mutation.accept(current);
            saveUnchecked();
        }
    }

    /** Applies a persisted mutation on a detached snapshot and adopts it only after a successful save. */
    public void mutateAtomically(Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireCurrent();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                mutation.accept(candidate);
                return true;
            }, Boolean.TRUE::equals);
            current = outcome.snapshot();
        }
    }

    public boolean spendResources(String key, java.util.Map<String, Integer> costs) {
        synchronized (serialQueue) {
            requireRunning();
            if (current.committedKeys.contains(key)) {
                return true;
            }
            for (var entry : costs.entrySet()) {
                if (current.resources.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                    return false;
                }
            }
            for (var entry : costs.entrySet()) {
                current.resources.compute(entry.getKey(), (ignored, value) -> Math.max(0, value - entry.getValue()));
            }
            commitEventLocked(key, "LEDGER_COMMITTED", "{\"domain\":\"CRAFT_COST\"}");
            saveUnchecked();
            return true;
        }
    }

    public boolean transactResources(String key, java.util.Map<String, Integer> costs, String eventType,
                                     String payload, Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireRunning();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                if (!ResourceLedger.reserveAndMutate(candidate, key, costs, mutation)) {
                    return false;
                }
                commitEvent(candidate, key, eventType, payload);
                return true;
            }, Boolean.TRUE::equals);
            if (outcome.persisted()) {
                current = outcome.snapshot();
            }
            return outcome.result();
        }
    }

    public ResourceLedger.ReserveResult reserveResourceTransaction(String transactionId, String costId,
            String targetId, ResourceLedger.Scope scope, String ownerUuid, java.util.Map<String, Integer> costs) {
        return reserveResourceTransaction(transactionId, costId, targetId, scope, ownerUuid, costs, run -> { });
    }

    public ResourceLedger.ReserveResult reserveResourceTransaction(String transactionId, String costId,
            String targetId, ResourceLedger.Scope scope, String ownerUuid, java.util.Map<String, Integer> costs,
            Consumer<RunSnapshot> reservationMutation) {
        synchronized (serialQueue) {
            requireRunning();
            long now = clockNowMillisLocked();
            DurableRunMutation.Outcome<ResourceLedger.ReserveResult> outcome = persistCandidateLocked(candidate -> {
                ResourceLedger.ReserveResult result = ResourceLedger.reserve(candidate, transactionId, costId,
                        targetId, scope, ownerUuid, costs, now);
                if (result == ResourceLedger.ReserveResult.RESERVED) {
                    reservationMutation.accept(candidate);
                }
                return result;
            }, result -> result == ResourceLedger.ReserveResult.RESERVED);
            if (outcome.persisted()) {
                current = outcome.snapshot();
                testTransactionPause.checkpoint(transactionId, TestTransactionPauseGate.Phase.RESERVED);
                RunSnapshot.ResourceTransactionState transaction = current.resourceTransactions.get(transactionId);
                reconcilePersonalResources(transaction);
            }
            return outcome.result();
        }
    }

    public boolean beginResourceTransaction(String transactionId) {
        return beginResourceTransaction(transactionId, run -> { });
    }

    public boolean beginResourceTransaction(String transactionId, Consumer<RunSnapshot> processingMutation) {
        synchronized (serialQueue) {
            requireRunning();
            if (testTransactionPause.blocks(transactionId)) return false;
            long now = clockNowMillisLocked();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                boolean changed = ResourceLedger.beginProcessing(candidate, transactionId, now);
                if (changed) {
                    processingMutation.accept(candidate);
                }
                return changed;
            }, Boolean.TRUE::equals);
            if (outcome.persisted()) {
                current = outcome.snapshot();
                testTransactionPause.checkpoint(transactionId, TestTransactionPauseGate.Phase.PROCESSING);
            }
            return outcome.result();
        }
    }

    public boolean commitResourceTransaction(String transactionId, String eventType, String payload,
                                             Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireRunning();
            if (testTransactionPause.blocks(transactionId)) return false;
            long now = clockNowMillisLocked();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                boolean committed = ResourceLedger.commit(candidate, transactionId, now, mutation);
                if (committed) {
                    commitEvent(candidate, transactionId, eventType, payload);
                }
                return committed;
            }, Boolean.TRUE::equals);
            if (outcome.persisted()) {
                current = outcome.snapshot();
                testTransactionPause.checkpoint(transactionId, TestTransactionPauseGate.Phase.COMMITTED);
                RunSnapshot.ResourceTransactionState transaction = current.resourceTransactions.get(transactionId);
                reconcilePersonalResources(transaction);
            }
            return outcome.result();
        }
    }

    private void reconcilePersonalResources(RunSnapshot.ResourceTransactionState transaction) {
        if (transaction == null || !ResourceLedger.Scope.PERSONAL.name().equals(transaction.ledgerScope)
                || transaction.ownerUuid == null) return;
        RunSnapshot.PlayerState owner = current.players.get(transaction.ownerUuid);
        if (owner != null) {
            personalResourceReconciler.accept(transaction.ownerUuid,
                    java.util.Map.copyOf(owner.personalResources));
        }
    }

    public boolean cancelResourceReservation(String transactionId, String reason) {
        return cancelResourceReservation(transactionId, reason, run -> { });
    }

    public boolean cancelResourceReservation(String transactionId, String reason,
                                             Consumer<RunSnapshot> cancellationMutation) {
        synchronized (serialQueue) {
            requireRunning();
            DurableRunMutation.Outcome<Boolean> outcome = persistCandidateLocked(candidate -> {
                boolean cancelled = ResourceLedger.cancelReservation(candidate, transactionId, reason);
                if (cancelled) {
                    cancellationMutation.accept(candidate);
                }
                return cancelled;
            }, Boolean.TRUE::equals);
            if (outcome.persisted()) {
                current = outcome.snapshot();
                RunSnapshot.ResourceTransactionState transaction = current.resourceTransactions.get(transactionId);
                reconcilePersonalResources(transaction);
            }
            return outcome.result();
        }
    }

    public void armTestTransactionPause(String phase) {
        synchronized (serialQueue) {
            requireTestRun();
            testTransactionPause.arm(phase);
        }
    }

    public void clearTestTransactionPause() {
        synchronized (serialQueue) {
            requireTestRun();
            testTransactionPause.clear();
        }
    }

    public TestTransactionPauseGate.Status testTransactionPauseStatus() {
        synchronized (serialQueue) {
            requireTestRun();
            return testTransactionPause.status();
        }
    }

    public boolean isTestTransactionPaused(String transactionId) {
        synchronized (serialQueue) {
            return current != null && "TEST".equals(current.runType)
                    && testTransactionPause.blocks(transactionId);
        }
    }

    public boolean isTestCraftOutputPaused(String ownerUuid, String outputType,
                                           String outputId, String outputInstanceId) {
        synchronized (serialQueue) {
            return current != null && "TEST".equals(current.runType)
                    && CraftOutputPausePolicy.held(current.resourceTransactions, ownerUuid,
                            outputType, outputId, outputInstanceId, testTransactionPause::blocks);
        }
    }

    public int addResource(String key, String resourceId, int amount) {
        synchronized (serialQueue) {
            requireRunning();
            if (current.committedKeys.contains(key)) {
                return current.resources.getOrDefault(resourceId, 0);
            }
            int next = Math.max(0, current.resources.getOrDefault(resourceId, 0) + amount);
            current.resources.put(resourceId, next);
            commitEventLocked(key, "LEDGER_COMMITTED", "{\"resource\":\"" + resourceId + "\",\"delta\":" + amount + ",\"balance\":" + next + "}");
            saveUnchecked();
            return next;
        }
    }

    public boolean withdrawResource(String key, String resourceId, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        synchronized (serialQueue) {
            requireRunning();
            if (!current.sharedLedgerUnlocked || current.facility == null || !current.facility.active) {
                return false;
            }
            if (current.committedKeys.contains(key)) {
                return true;
            }
            int balance = current.resources.getOrDefault(resourceId, 0);
            if (balance < amount) {
                return false;
            }
            current.resources.put(resourceId, balance - amount);
            commitEventLocked(key, "LEDGER_COMMITTED", "{\"resource\":\"" + resourceId
                    + "\",\"delta\":" + (-amount) + ",\"balance\":" + (balance - amount) + "}");
            saveUnchecked();
            return true;
        }
    }

    public boolean consumeAp(Player player, double amount) {
        synchronized (serialQueue) {
            RunSnapshot.PlayerState state = playerState(player.getUniqueId()).orElse(null);
            double adjusted = effectiveApCostLocked(state, amount);
            if (state == null || state.ap + 1.0e-6 < adjusted || !"ACTIVE".equals(state.lifeState)) {
                return false;
            }
            state.ap = Math.max(0.0, state.ap - adjusted);
            return true;
        }
    }

    public double effectiveApCost(Player player, double amount) {
        synchronized (serialQueue) {
            return effectiveApCostLocked(playerState(player.getUniqueId()).orElse(null), amount);
        }
    }

    public boolean canConsumeAp(Player player, double amount) {
        synchronized (serialQueue) {
            RunSnapshot.PlayerState state = playerState(player.getUniqueId()).orElse(null);
            double adjusted = effectiveApCostLocked(state, amount);
            return state != null && "ACTIVE".equals(state.lifeState) && state.ap + 1.0e-6 >= adjusted;
        }
    }

    public Optional<RunSnapshot> current() {
        synchronized (serialQueue) {
            return Optional.ofNullable(current);
        }
    }

    public boolean isTestRun() {
        synchronized (serialQueue) {
            return current != null && "TEST".equals(current.runType);
        }
    }

    public int effectivePartySize() {
        synchronized (serialQueue) {
            if (current == null) {
                return 0;
            }
            if ("TEST".equals(current.runType) && current.test != null) {
                return Math.max(1, Math.min(content.maximumPlayers(), current.test.virtualPartySize));
            }
            return Math.max(1, activeSurvivorCount());
        }
    }

    public long clockNowMillis() {
        synchronized (serialQueue) {
            return clockNowMillisLocked();
        }
    }

    public long clockTick() {
        synchronized (serialQueue) {
            if (current != null && "TEST".equals(current.runType) && current.test != null) {
                return current.test.logicalTick;
            }
            return Bukkit.getCurrentTick();
        }
    }

    public void stepTestClock(long ticks) {
        if (ticks < 1 || ticks > 72_000L) {
            throw new IllegalArgumentException("Step ticks must be 1 to 72000");
        }
        synchronized (serialQueue) {
            requireTestRun();
            current.test.logicalTick += ticks;
            current.test.logicalNowEpochMs += ticks * 50L;
            saveUnchecked();
        }
    }

    public void replaceCurrentTest(RunSnapshot replacement) {
        synchronized (serialQueue) {
            requireTestRun();
            if (replacement == null || !"TEST".equals(replacement.runType)
                    || !current.runId.equals(replacement.runId)
                    || !current.contentRevision.equals(replacement.contentRevision)) {
                throw new IllegalArgumentException("Snapshot does not belong to the active Test Lab run");
            }
            current = replacement;
            saveUnchecked();
            for (Player player : onlineMembers()) {
                restorePlayer(player);
            }
            if (loop != null) {
                loop.restoreWorldObjects();
            }
        }
    }

    public void clearCurrentTest() throws IOException {
        synchronized (serialQueue) {
            requireTestRun();
            if (!RunSnapshot.isTerminalState(current.state)) {
                throw new IllegalStateException("Test run must be stopped before it is cleared");
            }
            boolean restorePending = current.test.restorePending;
            current.test.restorePending = false;
            try {
                testRepository.archiveAndClear(current);
                current = null;
            } catch (IOException | RuntimeException exception) {
                // The on-disk current snapshot was never rewritten with restorePending=false.
                // Roll memory back as well so the owner can retry recovery in this process.
                current.test.restorePending = restorePending;
                throw exception;
            }
        }
    }

    public Optional<RunSnapshot.PlayerState> playerState(UUID uuid) {
        synchronized (serialQueue) {
            if (current == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(current.players.get(uuid.toString()));
        }
    }

    public boolean isMember(Player player) {
        synchronized (serialQueue) {
            return current != null && current.registeredPlayers.contains(player.getUniqueId().toString());
        }
    }

    public boolean isRunningMember(Player player) {
        synchronized (serialQueue) {
            return current != null && "RUNNING".equals(current.state) && isMember(player);
        }
    }

    public List<Player> onlineMembers() {
        synchronized (serialQueue) {
            if (current == null) {
                return List.of();
            }
            List<Player> result = new ArrayList<>();
            for (String uuid : current.registeredPlayers) {
                Player player = Bukkit.getPlayer(UUID.fromString(uuid));
                if (player != null && player.isOnline()) {
                    result.add(player);
                }
            }
            return result;
        }
    }

    public int activeSurvivorCount() {
        synchronized (serialQueue) {
            if (current == null) {
                return 0;
            }
            return (int) current.players.values().stream().filter(state -> "ACTIVE".equals(state.lifeState)).count();
        }
    }

    public int survivableCount() {
        synchronized (serialQueue) {
            if (current == null) {
                return 0;
            }
            return (int) current.players.values().stream().filter(state -> Set.of(
                    "ACTIVE", "DOWNED_GRACE", "DOWNED", "BEING_REVIVED").contains(state.lifeState)).count();
        }
    }

    public void mutateTransient(Consumer<RunSnapshot> mutation) {
        synchronized (serialQueue) {
            requireCurrent();
            mutation.accept(current);
        }
    }

    public void savePlayer(Player player) {
        synchronized (serialQueue) {
            playerState(player.getUniqueId()).ifPresent(state -> {
                state.lastKnownName = player.getName();
                captureLocation(state, player.getLocation());
                saveUnchecked();
            });
        }
    }

    public void reconcileOfflineDeathInventory(Player player, Consumer<Player> clearInventory) {
        synchronized (serialQueue) {
            String uuid = player.getUniqueId().toString();
            boolean currentSeason = current != null && "SEASON_1".equals(current.runType);
            try {
                RunSnapshot season = currentSeason ? current : seasonRepository.load().orElse(null);
                if (season == null || !season.pendingOfflineDeathInventories.contains(uuid)) return;
                clearInventory.accept(player);
                player.saveData();
                if (currentSeason) {
                    mutateAtomically(run -> run.pendingOfflineDeathInventories.remove(uuid));
                } else {
                    season.pendingOfflineDeathInventories.remove(uuid);
                    seasonRepository.save(season);
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot reconcile offline death inventory", exception);
            }
        }
    }

    public void restorePlayer(Player player) {
        synchronized (serialQueue) {
            playerState(player.getUniqueId()).ifPresent(state -> {
                state.lastKnownName = player.getName();
                player.setLevel(state.level);
                player.setExp(levelProgress(state));
                if ("DEAD".equals(state.lifeState) || "DEAD_PENDING".equals(state.lifeState)) {
                    player.setGameMode(GameMode.SPECTATOR);
                } else if ("DOWNED".equals(state.lifeState) || "DOWNED_GRACE".equals(state.lifeState)
                        || "BEING_REVIVED".equals(state.lifeState)) {
                    player.setGameMode(GameMode.SURVIVAL);
                    player.setHealth(Math.max(1.0, Math.min(player.getHealth(), 1.0)));
                    if (state.injuryStacks <= 0) state.injuryStacks = 1;
                    if (state.downedMaxHp <= 0.0) {
                        double maximum = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null ? 20.0
                                : player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                        state.downedMaxHp = maximum * com.lsc.corp.wsplugin.combat.DeathRuntimePolicy
                                .downedHealthFraction(Math.min(3, state.injuryStacks));
                        state.downedHp = state.downedMaxHp;
                    }
                    player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                            PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false));
                }
                equipment.syncAuthoritativeEquipment(player);
            });
        }
    }

    public String inspect() {
        synchronized (serialQueue) {
            if (current == null) {
                return "No Season 1 run";
            }
            long undelivered = current.outbox.stream().filter(event -> !event.delivered).count();
            return "run=" + current.runId + " type=" + current.runType + " state=" + current.state + " day=" + current.day
                    + " members=" + current.registeredPlayers.size() + " effectiveParty=" + effectivePartySize()
                    + " survivors=" + activeSurvivorCount()
                    + (current.dedicatedWorld ? " world=" + (current.startSite == null ? "pending" : current.startSite.world)
                            + " preparedSessions=" + current.sessionMaps.keySet() : "")
                    + (current.startSite != null && current.startSite.templateSpawn != null
                            ? " templateSpawn=" + current.startSite.templateSpawn + "@" + current.startSite.x + ","
                                    + current.startSite.y + "," + current.startSite.z : "")
                    + " revision=" + current.contentRevision + " version=" + current.version
                    + " outboxPending=" + undelivered + " resources=" + current.resources;
        }
    }

    public void forceAdvance() {
        if (loop == null) {
            throw new IllegalStateException("Prototype loop is not attached");
        }
        loop.forceAdvance();
    }

    public void startHeartbeat() {
        if (heartbeat != null) {
            return;
        }
        heartbeat = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long started = System.nanoTime();
            synchronized (serialQueue) {
                if (current != null && "RUNNING".equals(current.state)) {
                    advanceTestClockLocked();
                    tickAp();
                    loop.tick();
                    equipment.tick();
                    growth.tick();
                    if (--ticksUntilSave <= 0) {
                        autosaveUnchecked();
                        ticksUntilSave = autosaveTicks();
                    }
                }
            }
            telemetry.tick(System.nanoTime() - started);
        }, 1L, 1L);
    }

    public void shutdown() {
        acceptingCommands.set(false);
        synchronized (serialQueue) {
            if (loop != null) loop.cleanupUi();
            long now = Instant.now().toEpochMilli();
            if (current != null) PartyWipePolicy.suspend(current, now);
            if (current != null && "RUNNING".equals(current.state)
                    && "SEASON_1".equals(current.runType) && current.seasonDay != null) {
                DayClockPolicy.pause(current.seasonDay, now);
            }
            if (heartbeat != null) {
                heartbeat.cancel();
                heartbeat = null;
            }
            if (current != null) {
                for (Player player : onlineMembers()) {
                    savePlayer(player);
                }
                saveUnchecked();
            }
        }
    }

    public void broadcast(String message) {
        for (Player player : onlineMembers()) {
            player.sendMessage(message);
        }
    }

    private void tickAp() {
        long now = Instant.now().toEpochMilli();
        for (RunSnapshot.PlayerState state : current.players.values()) {
            if (!"ACTIVE".equals(state.lifeState) || now < state.apRegenBlockedUntilEpochMs) {
                continue;
            }
            double perTick = loop != null && loop.isCombatActive() ? 5.0 / 20.0 : 12.0 / 20.0;
            if ("TEST".equals(current.runType)) {
                perTick *= clamp(state.testApRegenMultiplier, 0.0, 20.0);
            }
            if (growth != null) perTick += growth.apRegenBonusPerSecond(current, state, now) / 20.0;
            state.ap = Math.min(state.maxAp, state.ap + perTick);
        }
    }

    private float levelProgress(RunSnapshot.PlayerState state) {
        if (state.level >= 50) {
            return 1.0f;
        }
        int reached = GrowthService.cumulativeExpForLevel(state.level);
        int needed = GrowthService.nextLevelExp(state.level);
        return Math.max(0.0f, Math.min(1.0f, (state.exp - reached) / (float) needed));
    }

    private void commitEventLocked(String idempotencyKey, String type, String payload) {
        commitEvent(current, idempotencyKey, type, payload);
    }

    private void commitEvent(RunSnapshot snapshot, String idempotencyKey, String type, String payload) {
        appendEvent(snapshot, idempotencyKey, type, payload);
        telemetry.event(snapshot.runId, type, payload);
    }

    private static void appendEvent(RunSnapshot snapshot, String idempotencyKey, String type, String payload) {
        snapshot.committedKeys.add(idempotencyKey);
        RunSnapshot.OutboxEvent event = new RunSnapshot.OutboxEvent();
        event.eventId = UUID.nameUUIDFromBytes((snapshot.runId + ":" + idempotencyKey)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        event.type = type;
        event.payload = payload;
        event.createdAtEpochMs = Instant.now().toEpochMilli();
        snapshot.outbox.add(event);
        event.delivered = true;
    }

    private <T> DurableRunMutation.Outcome<T> persistCandidateLocked(Function<RunSnapshot, T> mutation,
                                                                      Predicate<T> shouldPersist) {
        try {
            return DurableRunMutation.execute(current, mutation, shouldPersist, activeRepositoryLocked()::save);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot persist run", exception);
        }
    }

    private void requireCurrent() {
        if (current == null) {
            throw new IllegalStateException("No run exists");
        }
    }

    private void requireRunning() {
        requireCurrent();
        if (!"RUNNING".equals(current.state)) {
            throw new IllegalStateException("Run is not running");
        }
    }

    private void requireTestRun() {
        requireCurrent();
        if (!"TEST".equals(current.runType) || current.test == null) {
            throw new IllegalStateException("An active Test Lab run is required");
        }
    }

    private void saveLocked() throws IOException {
        activeRepositoryLocked().save(current);
    }

    private void saveUnchecked() {
        try {
            activeRepositoryLocked().save(current);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot persist run", exception);
        }
    }

    private void autosaveUnchecked() {
        try {
            activeRepositoryLocked().saveIfChanged(current);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot persist run autosave", exception);
        }
    }

    private RunRepository activeRepositoryLocked() {
        if (current == null) throw new IllegalStateException("No run exists");
        return switch (current.runType) {
            case "SEASON_1" -> seasonRepository;
            case "PROTOTYPE" -> legacyPrototypeRepository;
            case "TEST" -> testRepository;
            default -> throw new IllegalStateException("Unsupported run type " + current.runType);
        };
    }

    private long clockNowMillisLocked() {
        if (current != null && "TEST".equals(current.runType) && current.test != null) {
            return current.test.logicalNowEpochMs;
        }
        return Instant.now().toEpochMilli();
    }

    private double effectiveApCostLocked(RunSnapshot.PlayerState state, double amount) {
        if (!Double.isFinite(amount) || amount < 0.0) {
            throw new IllegalArgumentException("AP cost must be finite and non-negative");
        }
        return state != null && current != null && "TEST".equals(current.runType)
                ? amount * clamp(state.testApCostMultiplier, 0.0, 10.0) : amount;
    }

    private void advanceTestClockLocked() {
        if (current == null || !"TEST".equals(current.runType) || current.test == null || current.test.timeFrozen) {
            return;
        }
        double scale = clamp(current.test.timeScale, 0.05, 100.0);
        current.test.logicalNowEpochMs += Math.max(1L, Math.round(50.0 * scale));
        current.test.logicalTick += Math.max(1L, Math.round(scale));
    }

    private int autosaveTicks() {
        return plugin.getConfig().getInt("season.autosave-ticks",
                plugin.getConfig().getInt("prototype.autosave-ticks", 100));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static void captureLocation(RunSnapshot.PlayerState state, Location location) {
        state.world = location.getWorld() == null ? null : location.getWorld().getName();
        state.x = location.getX();
        state.y = location.getY();
        state.z = location.getZ();
        state.yaw = location.getYaw();
        state.pitch = location.getPitch();
    }

    private static String occupiedStartInventory(Player player) {
        for (int slot = 0; slot <= 35; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != null && !item.getType().isAir()) return "slot " + slot + " " + item.getType();
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (offhand != null && !offhand.getType().isAir()) return "offhand " + offhand.getType();
        for (ItemStack armor : player.getInventory().getArmorContents())
            if (armor != null && !armor.getType().isAir()) return "armor " + armor.getType();
        return null;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
