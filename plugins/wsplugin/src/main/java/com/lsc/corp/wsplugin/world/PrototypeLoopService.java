package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.boss.PrototypeBossService;
import com.lsc.corp.wsplugin.boss.BossRewardPolicy;
import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.combat.DeathRuntimePolicy;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.finale.FinalKeyService;
import com.lsc.corp.wsplugin.finale.FinalProgressionRules;
import com.lsc.corp.wsplugin.death.GraveService;
import com.lsc.corp.wsplugin.economy.EconomyService;
import com.lsc.corp.wsplugin.facility.FacilityPolicy;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.PlayerStatService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.status.StatusService;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class PrototypeLoopService implements Listener {
    private final JavaPlugin plugin;
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final EconomyService economy;
    private final CombatService combat;
    private final GraveService graves;
    private final PrototypeBossService boss;
    private final GrowthService growth;
    private final PlayerStatService stats;
    private final TelemetryService telemetry;
    private final StartSiteService startSite;
    private final SeasonSessionMaps sessionMaps;
    private final StatusService statuses;
    private final NamespacedKey riftEncounterKey;
    private final NamespacedKey riftGroupKey;
    private final NamespacedKey pressureEncounterKey;
    private final NamespacedKey enemyRunIdKey;
    private final Map<UUID, RiftChannel> riftChannels = new HashMap<>();
    private EarlyActivityService activities;
    private ResourceNodeService resourceNodes;
    private Location corruptionCenter;
    private int tickCounter;

    public PrototypeLoopService(JavaPlugin plugin, RunService runs,
                                ProductionContentCatalog production, EconomyService economy,
                                CombatService combat, GraveService graves, PrototypeBossService boss, GrowthService growth,
                                PlayerStatService stats, TelemetryService telemetry, StartSiteService startSite,
                                StatusService statuses) {
        this.plugin = plugin;
        this.runs = runs;
        this.production = production;
        this.economy = economy;
        this.combat = combat;
        this.graves = graves;
        this.boss = boss;
        this.growth = growth;
        this.stats = stats;
        this.telemetry = telemetry;
        this.startSite = startSite;
        this.sessionMaps = new SeasonSessionMaps(plugin, runs, startSite);
        this.statuses = statuses;
        this.riftEncounterKey = new NamespacedKey(plugin, "pressure_rift_encounter");
        this.riftGroupKey = new NamespacedKey(plugin, "pressure_rift_group");
        this.pressureEncounterKey = new NamespacedKey(plugin, "pressure_encounter");
        this.enemyRunIdKey = new NamespacedKey(plugin, "enemy_run_id");
    }

    public void setActivityService(EarlyActivityService activities) {
        this.activities = java.util.Objects.requireNonNull(activities);
    }

    public void setResourceNodeService(ResourceNodeService resourceNodes) {
        this.resourceNodes = java.util.Objects.requireNonNull(resourceNodes);
    }

    private Runnable finalRecoveryTick = () -> { };

    public void setFinalRecoveryTick(Runnable recoveryTick) {
        this.finalRecoveryTick = java.util.Objects.requireNonNull(recoveryTick);
    }

    public RunSnapshot.StartSiteState prepareStartSite() {
        return startSite.select();
    }

    public void prepareSeasonStart(RunSnapshot run, Runnable start) {
        sessionMaps.prepareOpening(run, start);
    }

    public Location preparedStartLocation() {
        startSite.prepareCache();
        return startSite.location(runs.current().orElseThrow().startSite);
    }

    public void restoreSeasonMap(RunSnapshot run) {
        sessionMaps.restore(run);
    }

    public void startRunWorld() {
        combat.cleanupForeignCombatEntities();
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!"TEST".equals(snapshot.runType) && snapshot.startSite != null) {
            Location location = startSite.location(snapshot.startSite);
            for (Player player : runs.onlineMembers()) {
                if (!player.teleport(location)) throw new IllegalStateException("Cannot teleport team to shared start site");
            }
            if (!snapshot.dedicatedWorld) startSite.restoreCache();
        }
        for (Player player : runs.onlineMembers()) {
            player.setGameMode(GameMode.SURVIVAL);
            stats.apply(player);
            player.setHealth(player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue());
            player.setFoodLevel(20);
            economy.grantPersonalItem(player, "SURVIVAL-CLOCK", 1);
        }
        beginDay(1);
        if ("SEASON_1".equals(snapshot.runType)) runs.broadcast(ChatColor.YELLOW
                + "Day 1 준비: 한 명은 회수함 원자재, 한 명은 원목 4개로 Shift+F → Craft 해금. "
                + "등록 탭과 3×3으로 급조 곡괭이·돌날 전투 도끼를 만드세요.");
    }

    public void restoreWorldObjects() {
        startSite.restoreCache();
        economy.restoreFacility();
        boss.restore();
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        if (snapshot.day >= 6) corruptionCenter = facilityOrAnchor();
        if (snapshot.seasonDay == null || snapshot.seasonDay.day != snapshot.day
                || (snapshot.dedicatedWorld && !snapshot.committedKeys.contains("season-day-start:" + snapshot.day))) {
            beginDay(snapshot.day);
        }
        snapshot.encounters.values().stream()
                .filter(encounter -> "RIFT_PRESSURE".equals(encounter.pressureMode)
                        && Set.of("SPAWNING", "ACTIVE", "RESIDUAL").contains(encounter.state))
                .forEach(encounter -> restoreRiftMarkers(encounter.encounterId));
        snapshot.encounters.values().stream()
                .filter(encounter -> PressureResidualPolicy.closedDuringDayTenPrep(snapshot, encounter))
                .forEach(this::withdrawDayTenResidual);
        syncSeasonWorldTime(runs.current().orElseThrow(), runs.clockNowMillis());
    }

    public void tick() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        if ("SEASON_1".equals(snapshot.runType)) {
            long wallNow = runs.clockNowMillis();
            boolean activeOnline = runs.onlineMembers().stream().anyMatch(player ->
                    runs.playerState(player.getUniqueId()).map(state -> "ACTIVE".equals(state.lifeState)).orElse(false));
            if (!activeOnline) {
                combat.processLifeStates(wallNow);
                snapshot = runs.current().orElseThrow();
                if (!"RUNNING".equals(snapshot.state)) return;
                if (snapshot.seasonDay != null && snapshot.seasonDay.pausedAtEpochMs == 0L) {
                    runs.mutate(run -> DayClockPolicy.pause(run.seasonDay, wallNow));
                    telemetry.event(snapshot.runId, "DAY_CLOCK_PAUSED", "{\"day\":" + snapshot.day + "}");
                }
                syncSeasonWorldTime(runs.current().orElseThrow(), wallNow);
                startSite.clearGuidance();
                return;
            }
            if (snapshot.seasonDay != null && snapshot.seasonDay.pausedAtEpochMs > 0L
                    && !FinalKeyService.active(snapshot.finalObjective.state)) {
                long pausedMillis = Math.max(0L, wallNow - snapshot.seasonDay.pausedAtEpochMs);
                runs.mutate(run -> DayClockPolicy.resume(run.seasonDay, wallNow));
                runs.broadcast(ChatColor.GREEN + "Day 시계 재개 — 접속자 0명 동안의 "
                        + pausedMillis / 1000L + "초는 진행되지 않았습니다.");
                telemetry.event(snapshot.runId, "DAY_CLOCK_RESUMED", "{\"pausedMillis\":"
                        + pausedMillis + "}");
            }
            runs.mutateTransient(run -> run.seasonDay.lastActiveAtEpochMs = wallNow);
        }
        combat.tick();
        boss.tick();
        startSite.tickGuidance();
        snapshot = runs.current().orElseThrow();
        if (!"RUNNING".equals(snapshot.state)) return;
        if (FinalKeyService.active(snapshot.finalObjective.state)) return;
        finalRecoveryTick.run();
        snapshot = runs.current().orElseThrow();
        ProductionContentCatalog.DayEntry day = requireDay(snapshot.day);
        long now = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
        syncSeasonWorldTime(snapshot, runs.clockNowMillis());
        tickRiftChannels(now);

        if ("PREPARING".equals(snapshot.seasonDay.state)
                && snapshot.seasonDay.warningStartedAtEpochMs > 0L
                && !snapshot.seasonDay.warningAnnounced
                && now >= snapshot.seasonDay.warningStartedAtEpochMs) {
            lockPressureMode(snapshot, day);
            runs.mutate(run -> run.seasonDay.warningAnnounced = true);
            runs.broadcast(ChatColor.GOLD + "Day " + day.day()
                    + " 경고 단계 — 90초 후 "
                    + runs.current().orElseThrow().seasonDay.lockedPressureMode
                    + " 압박이 시작됩니다. 시설과 이동 경로를 점검하세요.");
            snapshot = runs.current().orElseThrow();
        }

        if ("PREPARING".equals(snapshot.seasonDay.state)
                && "SEASON_1".equals(snapshot.runType) && EarlyPressurePolicy.authoritativeDay(day.day())
                && !snapshot.seasonDay.firstPressureTelegraphed
                && now >= snapshot.seasonDay.pressureStartedAtEpochMs - 2000L) {
            pressureCue(1, 0);
            runs.mutate(run -> {
                run.seasonDay.firstPressureTelegraphed = true;
                if (now > run.seasonDay.pressureStartedAtEpochMs - 2000L) {
                    long original = run.seasonDay.pressureStartedAtEpochMs;
                    run.seasonDay.pressureStartedAtEpochMs = Math.max(
                            run.seasonDay.pressureStartedAtEpochMs, now + 2000L);
                    if (run.seasonDay.pressureEndsAtEpochMs > 0L) {
                        run.seasonDay.pressureEndsAtEpochMs +=
                                run.seasonDay.pressureStartedAtEpochMs - original;
                    }
                }
            });
            snapshot = runs.current().orElseThrow();
        }

        if ("PREPARING".equals(snapshot.seasonDay.state)
                && now >= snapshot.seasonDay.pressureStartedAtEpochMs) {
            startPressure(day);
            snapshot = runs.current().orElseThrow();
        }
        if (day.bossDay()) {
            tickBossDay(snapshot, day);
        } else {
            tickEncounter(snapshot, day);
        }
        tickResidualEncounters();
        finalRecoveryTick.run();
        snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        if ("COMPLETED".equals(snapshot.seasonDay.state) && canAdvance(snapshot)
                && now >= snapshot.seasonDay.startedAtEpochMs + dayDurationMillis(snapshot)) {
            checkpointEndlessRotation(snapshot);
            beginDay(snapshot.day + 1);
        }
        if (++tickCounter % 10 == 0) tickCorruption();
    }

    public void forceAdvance() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!"RUNNING".equals(snapshot.state)) throw new IllegalStateException("Run is not running");
        if (FinalKeyService.active(snapshot.finalObjective.state)) throw new IllegalStateException("Final is active");
        ProductionContentCatalog.DayEntry day = requireDay(snapshot.day);
        if ("PREPARING".equals(snapshot.seasonDay.state)) {
            startPressure(day);
            return;
        }
        if ("COMPLETED".equals(snapshot.seasonDay.state)) {
            if (!canAdvance(snapshot)) throw new IllegalStateException("The test Day is at its final boundary");
            checkpointEndlessRotation(snapshot);
            beginDay(snapshot.day + 1);
            return;
        }
        if (day.bossDay() && snapshot.boss == null) {
            throw new IllegalStateException("보스 호출 세트와 유효한 전장 Manifest가 필요합니다.");
        }
        if (isCombatActive()) throw new IllegalStateException("Active combat must be resolved before advancing");
        if (!day.bossDay()) tickEncounter(snapshot, day);
    }

    private static boolean canAdvance(RunSnapshot run) {
        return run.day < Integer.MAX_VALUE && (run.day < FinalProgressionRules.S1.finalDay()
                || "SEASON_1".equals(run.runType));
    }

    private void checkpointEndlessRotation(RunSnapshot run) {
        if (run.day <= FinalProgressionRules.S1.finalDay() || run.day % 5 != 0) return;
        runs.commitOnceAtomically("endless-checkpoint:" + run.day, "ENDLESS_ROTATION_CHECKPOINT",
                "{\"day\":" + run.day + "}", snapshot -> snapshot.finalObjective.lastEndlessCheckpointDay = run.day);
    }

    public boolean isCombatActive() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return false;
        if (snapshot.boss != null && "ACTIVE".equals(snapshot.boss.state)) return true;
        return snapshot.encounters.values().stream().anyMatch(encounter -> encounter.day == snapshot.day
                && Set.of("ACTIVE", "SPAWNING").contains(encounter.state)
                && (!encounter.spawnedEntityUuids.isEmpty()
                || (!encounter.scheduledWaveEnds.isEmpty()
                && encounter.waveIndex < encounter.scheduledWaveEnds.size()))) || combat.hasActiveEnemies();
    }

    public void cleanupWorldObjects() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && snapshot.daylightRulesBeforeRun != null) {
            snapshot.daylightRulesBeforeRun.forEach((name, previous) -> {
                World world = Bukkit.getWorld(name);
                if (world != null && previous != null) world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, previous);
            });
        }
        startSite.clearGuidance();
        boss.cleanup();
        cleanupRiftMarkers();
        economy.removeFacility();
        combat.cleanupCombatEntities();
        graves.cleanup();
        corruptionCenter = null;
    }

    public void cleanupUi() {
        startSite.clearGuidance();
    }

    private void beginDay(int dayNumber) {
        ProductionContentCatalog.DayEntry day = requireDay(dayNumber);
        RunSnapshot before = runs.current().orElseThrow();
        if (SeasonSessionMaps.requiresPreparation(before, dayNumber)) {
            sessionMaps.prepareNext(before, dayNumber, facilityOrAnchor(), () -> beginDay(dayNumber));
            return;
        }
        int lockedPartySize = runs.effectivePartySize();
        int threat = dayNumber > FinalProgressionRules.S1.finalDay() ? day.threatBudget3()
                : "SEASON_1".equals(before.runType) && EarlyPressurePolicy.authoritativeDay(dayNumber)
                ? EarlyPressurePolicy.plan(dayNumber, lockedPartySize, production.enemiesById()).budget()
                : SeasonDayPolicy.threatForParty(day, production.eventsById(), lockedPartySize);
        long now = runs.clockNowMillis();
        boolean earlySeason = "SEASON_1".equals(before.runType);
        EarlyDaySchedulePolicy.Timeline timeline = earlySeason
                ? EarlyDaySchedulePolicy.timeline(now, activityMillis(), warningMillis(), pressureMillis()) : null;
        long warningAt = earlySeason ? timeline.warningAt() : 0L;
        long pressureAt = earlySeason ? timeline.pressureAt() : now + preparationMillis(dayNumber);
        long pressureEndsAt = earlySeason ? timeline.pressureEndsAt() : 0L;
        boolean committed = runs.commitOnce("season-day-start:" + dayNumber, "DAY_STARTED",
                "{\"day\":" + dayNumber + ",\"threat\":" + threat + "}", run -> {
                    run.day = dayNumber;
                    run.boss = null;
                    RunSnapshot.DayState state = new RunSnapshot.DayState();
                    state.day = dayNumber;
                    state.dayId = day.id();
                    state.state = "PREPARING";
                    state.lockedBudgetProfileId = "STD-BALANCED";
                    state.lockedThreatBudget3 = threat;
                    state.lockedPressurePartySize = lockedPartySize;
                    state.lockedResourceBudgets.addAll(day.resourceBudgetTotals());
                    state.eventQueue.addAll(day.eventIds());
                    state.activeEventId = day.eventIds().isEmpty() ? null : day.eventIds().getFirst();
                    state.startedAtEpochMs = now;
                    state.warningStartedAtEpochMs = warningAt;
                    state.pressureStartedAtEpochMs = pressureAt;
                    state.pressureEndsAtEpochMs = pressureEndsAt;
                    state.lastActiveAtEpochMs = now;
                    state.sequence = before.seasonDay == null ? 1L : before.seasonDay.sequence + 1L;
                    run.seasonDay = state;
                });
        if (!committed) return;
        syncSeasonWorldTime(runs.current().orElseThrow(), now);
        if (day.progressExp() > 0 && !(day.bossDay() && day.day() == 10)) {
            growth.awardSeasonExp(day.progressExp(), "day-" + dayNumber + "-progress", false);
            runs.mutate(run -> run.seasonDay.progressionExpCommitted = true);
        }
        announceDay(day);
        if (activities != null) activities.beginDay(day);
        if (resourceNodes != null) resourceNodes.beginDay(day);
        if (dayNumber >= 6) corruptionCenter = facilityOrAnchor();
    }

    private void announceDay(ProductionContentCatalog.DayEntry day) {
        runs.broadcast(ChatColor.GOLD + "[WildSurvival] Day " + day.day() + " — " + day.milestoneText());
        for (String eventId : day.eventIds()) {
            ProductionContentCatalog.EventEntry event = production.eventsById().get(eventId);
            if (event == null) continue;
            String message = !event.telegraphText().isBlank() ? event.telegraphText() : event.objectiveText();
            if (!message.isBlank()) runs.broadcast(ChatColor.YELLOW + "[사건] " + message);
        }
        if (day.bossDay()) {
            ProductionContentCatalog.BossEntry definition = production.bossesById().get(day.bossId());
            runs.broadcast(ChatColor.DARK_RED + "보스 신호 감지: " + definition.name());
        }
    }

    private void startPressure(ProductionContentCatalog.DayEntry day) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!"PREPARING".equals(snapshot.seasonDay.state)) return;
        if (day.bossDay()) {
            long openedAt = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
            runs.commitOnceAtomically("boss-call-window:day" + day.day(), "BOSS_CALL_WINDOW_OPENED",
                    "{\"day\":" + day.day() + "}", run -> {
                        run.seasonDay.state = "PRESSURE";
                        if (PressureResidualPolicy.isDayTenPrepDay(day.day())) {
                            run.seasonDay.pressureStartedAtEpochMs = openedAt;
                        }
                    });
            runs.broadcast(ChatColor.DARK_RED + "[Day " + day.day()
                    + "] 일반 공세가 중지되었습니다. 신호 말뚝 3개와 호출 세트를 사용해 보스를 호출하세요.");
            if (PressureResidualPolicy.isDayTenPrepDay(day.day()) && snapshot.encounters.values().stream()
                    .anyMatch(encounter -> "RESIDUAL".equals(encounter.state)
                            && PressureResidualPolicy.isDayTenResidual(encounter))) {
                runs.broadcast(ChatColor.YELLOW + "Day 9 잔존 정리 시간 "
                        + PressureResidualPolicy.dayTenPrepCleanupSeconds() + "초. 정리하면서 보스 호출을 준비할 수 있습니다.");
            }
            return;
        }
        lockPressureMode(snapshot, day);
        snapshot = runs.current().orElseThrow();
        String encounterId = "DAY-" + day.day() + "-ENCOUNTER";
        EarlyPressurePolicy.Plan earlyPlan = "SEASON_1".equals(snapshot.runType)
                && EarlyPressurePolicy.authoritativeDay(day.day())
                ? EarlyPressurePolicy.plan(day.day(), snapshot.seasonDay.lockedPressureMode,
                snapshot.seasonDay.lockedPressurePartySize > 0
                ? snapshot.seasonDay.lockedPressurePartySize : runs.effectivePartySize(),
                production.enemiesById(), snapshot.seed) : null;
        int pressurePartySize = earlyPlan == null ? runs.effectivePartySize()
                : snapshot.seasonDay.lockedPressurePartySize > 0
                ? snapshot.seasonDay.lockedPressurePartySize : runs.effectivePartySize();
        if (earlyPlan != null && snapshot.seasonDay.lockedPressurePartySize == 0) {
            runs.mutate(run -> run.seasonDay.lockedPressurePartySize = pressurePartySize);
        }
        List<String> plan = earlyPlan == null
                ? SeasonDayPolicy.enemyPlan(production.enemiesById(), day.day(),
                snapshot.seasonDay.lockedThreatBudget3, snapshot.seed)
                : earlyPlan.flattenedEnemyIds();
        int cap = waveCap(day.day(), pressurePartySize, plan.size());
        PartyCentroid initialCentroid = activePartyCentroid();
        org.bukkit.util.Vector initialHeading = activePartyHeading();
        runs.commitOnce("encounter-plan:day" + day.day(), "ENCOUNTER_PLANNED",
                "{\"day\":" + day.day() + ",\"count\":" + plan.size() + "}", run -> {
                    RunSnapshot.EncounterState encounter = new RunSnapshot.EncounterState();
                    encounter.encounterId = encounterId;
                    encounter.eventId = run.seasonDay.activeEventId;
                    encounter.day = day.day();
                    encounter.executionOpcode = "RUN_PRESSURE_WAVES";
                    encounter.state = "SPAWNING";
                    encounter.budgetProfileId = run.seasonDay.lockedBudgetProfileId;
                    encounter.threatBudget = run.seasonDay.lockedThreatBudget3;
                    encounter.plannedEnemyIds.addAll(plan);
                    if (earlyPlan != null) {
                        encounter.plannedEnemyBudgetCosts.addAll(earlyPlan.flattenedSlots().stream()
                                .map(EarlyPressurePolicy.EnemySlot::budgetCost).toList());
                        encounter.plannedEnemyVariants.addAll(earlyPlan.flattenedSlots().stream()
                                .map(EarlyPressurePolicy.EnemySlot::variant).toList());
                        encounter.plannedEnemyGroups.addAll(earlyPlan.flattenedSlots().stream()
                                .map(EarlyPressurePolicy.EnemySlot::group).toList());
                        int boundary = 0;
                        for (EarlyPressurePolicy.Wave wave : earlyPlan.waves()) {
                            boundary += wave.enemyIds().size();
                            encounter.scheduledWaveEnds.add(boundary);
                            encounter.scheduledWaveOffsetsSeconds.add(wave.offsetSeconds());
                        }
                        encounter.pressureMode = earlyPlan.mode();
                        encounter.pressureTargetNetworkId = run.seasonDay.lockedPressureTargetNetworkId;
                        if ("PURSUIT".equals(earlyPlan.mode()) && initialCentroid != null) {
                            encounter.pursuitWorld = initialCentroid.world();
                            encounter.pursuitLastCentroidX = initialCentroid.x();
                            encounter.pursuitLastCentroidZ = initialCentroid.z();
                            encounter.pursuitLastMovedAtEpochMs = DayClockPolicy.effectiveNow(
                                    run.seasonDay, runs.clockNowMillis());
                            encounter.pursuitCentroidInitialized = true;
                            encounter.pursuitDirectionX = initialHeading.getX();
                            encounter.pursuitDirectionZ = initialHeading.getZ();
                        }
                        if (run.seasonDay.firstPressureTelegraphed) encounter.telegraphedWaveIndices.add(0);
                    }
                    encounter.waveCount = earlyPlan == null ? (plan.size() + cap - 1) / cap
                            : earlyPlan.waves().size();
                    encounter.startedAtEpochMs = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
                    run.encounters.put(encounterId, encounter);
                    run.seasonDay.state = "PRESSURE";
                });
        restoreRiftMarkers(encounterId);
        spawnNextWave(encounterId, cap);
    }

    private void lockPressureMode(RunSnapshot snapshot, ProductionContentCatalog.DayEntry day) {
        if (!"SEASON_1".equals(snapshot.runType) || day.bossDay() || day.day() > 9
                || !snapshot.seasonDay.lockedPressureMode.isBlank()) return;
        List<PressureModePolicy.Member> members = runs.onlineMembers().stream()
                .filter(player -> runs.playerState(player.getUniqueId())
                        .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false))
                .map(player -> new PressureModePolicy.Member(player.getUniqueId().toString(),
                        player.getWorld().getName(), player.getX(), player.getY(), player.getZ()))
                .toList();
        long now = runs.clockNowMillis();
        List<PressureModePolicy.Facility> facilities = FacilityStateAccess.instances(snapshot).values().stream()
                .filter(instance -> "ACTIVE".equals(instance.state)
                        && !FacilityStateAccess.expired(instance, now))
                .map(instance -> {
                    ProductionContentCatalog.FacilityEntry definition =
                            production.facilitiesById().get(instance.facilityType);
                    return definition == null ? null : new PressureModePolicy.Facility(
                            instance.instanceId, instance.networkId, definition.threatValue(),
                            instance.hp, instance.maxHp, instance.lastUsedAtEpochMs);
                }).filter(java.util.Objects::nonNull).toList();
        PressureModePolicy.Lock lock = PressureModePolicy.choose(members, facilities, now);
        runs.commitOnce("pressure-mode:day" + day.day(), "PRESSURE_MODE_LOCKED",
                "{\"day\":" + day.day() + ",\"mode\":\"" + lock.mode() + "\"}", run -> {
                    run.seasonDay.lockedPressureMode = lock.mode();
                    run.seasonDay.lockedPressureTargetNetworkId = lock.targetNetworkId();
                    run.seasonDay.lockedPressureClusters.clear();
                    for (PressureModePolicy.Cluster cluster : lock.clusters()) {
                        RunSnapshot.PressureClusterState stored = new RunSnapshot.PressureClusterState();
                        stored.world = cluster.world();
                        stored.x = cluster.x();
                        stored.y = cluster.y();
                        stored.z = cluster.z();
                        if ("RIFT_PRESSURE".equals(lock.mode())) {
                            World world = Bukkit.getWorld(cluster.world());
                            if (world != null) {
                                Location center = new Location(world, cluster.x(), cluster.y(), cluster.z());
                                for (Location candidate : SeasonSessionMaps.sites(run, SessionTerrainSurvey.Kind.ANOMALY,
                                        center, 24, run.seasonDay.lockedPressureClusters.size())) {
                                    if (run.seasonDay.lockedPressureClusters.stream().anyMatch(existing ->
                                            existing.world.equals(cluster.world())
                                                    && Math.hypot(existing.x - candidate.getX(),
                                                            existing.z - candidate.getZ()) < 8)) continue;
                                    stored.x = candidate.getX();
                                    stored.y = candidate.getY();
                                    stored.z = candidate.getZ();
                                    break;
                                }
                            }
                        }
                        stored.memberUuids.addAll(cluster.memberUuids());
                        run.seasonDay.lockedPressureClusters.add(stored);
                    }
                });
    }

    private void tickEncounter(RunSnapshot snapshot, ProductionContentCatalog.DayEntry day) {
        if ("PREPARING".equals(snapshot.seasonDay.state) || "COMPLETED".equals(snapshot.seasonDay.state)) return;
        String encounterId = "DAY-" + day.day() + "-ENCOUNTER";
        RunSnapshot.EncounterState encounter = snapshot.encounters.get(encounterId);
        if (encounter == null) return;
        if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) {
            resumePendingWave(encounterId);
            encounter = runs.current().orElseThrow().encounters.get(encounterId);
            if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) return;
        }
        Set<String> live = encounter.spawnedEntityUuids.stream().filter(this::isLiveEntity)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        if (!live.equals(encounter.spawnedEntityUuids)) {
            runs.mutate(run -> {
                RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                stored.spawnedEntityUuids.clear();
                stored.spawnedEntityUuids.addAll(live);
            });
            encounter = runs.current().orElseThrow().encounters.get(encounterId);
        }
        long logicalNow = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
        if (objectivePressureMode(encounter.pressureMode)) {
            updatePressureObjectiveProgress(encounterId, logicalNow);
            snapshot = runs.current().orElseThrow();
            encounter = snapshot.encounters.get(encounterId);
            PressureObjectivePolicy.Evaluation objective = pressureObjective(snapshot, encounter, logicalNow);
            if (objective.outcome() == PressureObjectivePolicy.Outcome.FULL_CLEAR) {
                resolveFullClear(encounterId, day);
                return;
            }
            if (objective.outcome() == PressureObjectivePolicy.Outcome.FACILITY_BREACH) {
                closePressureWithResidual(encounterId, day, "FACILITY_BREACH");
                return;
            }
            if (objective.outcome() == PressureObjectivePolicy.Outcome.SURVIVED_RESIDUAL) {
                closePressureWithResidual(encounterId, day, "SURVIVED_RESIDUAL");
                return;
            }
        } else if (snapshot.seasonDay.pressureEndsAtEpochMs > 0L
                && logicalNow >= snapshot.seasonDay.pressureEndsAtEpochMs) {
            if (encounter.nextEnemyIndex >= encounter.plannedEnemyIds.size()
                    && encounter.spawnedEntityUuids.isEmpty()
                    && PressureResidualPolicy.allIssuedSlotsDefeated(encounter)) resolveEncounter(encounterId, day);
            else closePressureWithResidual(encounterId, day, "SURVIVED_RESIDUAL");
            return;
        }
        int cap = waveCap(day.day(), encounter.scheduledWaveEnds.isEmpty()
                ? runs.effectivePartySize() : Math.max(1, snapshot.seasonDay.lockedPressurePartySize),
                encounter.plannedEnemyIds.size());
        if (!encounter.scheduledWaveEnds.isEmpty()) {
            tickScheduledWave(encounterId, encounter, cap, snapshot.seasonDay);
            return;
        }
        if (!encounter.spawnedEntityUuids.isEmpty()) return;
        if (encounter.nextEnemyIndex < encounter.plannedEnemyIds.size()) {
            spawnNextWave(encounterId, cap);
            return;
        }
        if (combat.hasActiveEnemies() || !PressureResidualPolicy.allIssuedSlotsDefeated(encounter)) return;
        if (objectivePressureMode(encounter.pressureMode)) resolveFullClear(encounterId, day);
        else resolveEncounter(encounterId, day);
    }

    private void tickScheduledWave(String encounterId, RunSnapshot.EncounterState encounter, int cap,
                                   RunSnapshot.DayState dayState) {
        if (encounter.waveIndex < encounter.scheduledWaveEnds.size()) {
            int wave = encounter.waveIndex;
            long now = DayClockPolicy.effectiveNow(dayState, runs.clockNowMillis());
            long scheduledAt = encounter.startedAtEpochMs
                    + encounter.scheduledWaveOffsetsSeconds.get(wave) * 1000L;
            if (!encounter.telegraphedWaveIndices.contains(wave) && now >= scheduledAt - 2000L) {
                pressureCue(wave + 1, encounter.scheduledWaveOffsetsSeconds.get(wave));
                runs.mutate(run -> {
                    RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                    stored.telegraphedWaveIndices.add(wave);
                    stored.waveReleaseNotBeforeEpochMs = Math.max(scheduledAt, now + 2000L);
                });
                return;
            }
            if (now < Math.max(scheduledAt, encounter.waveReleaseNotBeforeEpochMs)) return;
            int incoming = encounter.scheduledWaveEnds.get(wave) - encounter.nextEnemyIndex;
            if (encounter.spawnedEntityUuids.size() + incoming > cap && now < scheduledAt + 10000L) return;
            spawnNextWave(encounterId, cap);
            return;
        }
        if (!encounter.spawnedEntityUuids.isEmpty()) return;
        if (!PressureResidualPolicy.allIssuedSlotsDefeated(encounter)) return;
        if (!objectivePressureMode(encounter.pressureMode)) {
            resolveEncounter(encounterId, requireDay(encounter.day));
        }
    }

    private void closePressureWithResidual(String encounterId, ProductionContentCatalog.DayEntry day,
                                           String outcome) {
        runs.commitOnce("pressure-residual:day" + day.day(), "PRESSURE_RESIDUAL_PENDING",
                "{\"day\":" + day.day() + ",\"outcome\":\"" + outcome + "\"}", run -> {
                    RunSnapshot.EncounterState encounter = run.encounters.get(encounterId);
                    for (int index = encounter.nextEnemyIndex;
                         index < encounter.plannedEnemyIds.size(); index++) {
                        encounter.unspawnedResidualSlots.add(index);
                    }
                    encounter.state = "RESIDUAL";
                    encounter.pressureOutcome = outcome;
                    encounter.resolvedAtEpochMs = run.seasonDay.pressureEndsAtEpochMs;
                    run.seasonDay.state = "COMPLETED";
                    run.seasonDay.resolvedAtEpochMs = run.seasonDay.pressureEndsAtEpochMs;
                });
        runs.broadcast("FACILITY_BREACH".equals(outcome)
                ? ChatColor.RED + "Day " + day.day() + " 시설망 기능 정지 — 잔존 적이 추적으로 전환됩니다."
                : ChatColor.YELLOW + "Day " + day.day()
                + " 압박 90초 생존 — 잔존 적/미처리 예산의 보상은 해결 전까지 보류됩니다.");
    }

    private void updatePressureObjectiveProgress(String encounterId, long logicalNow) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        RunSnapshot.EncounterState encounter = snapshot.encounters.get(encounterId);
        if (encounter == null) return;
        if ("PURSUIT".equals(encounter.pressureMode)) {
            PartyCentroid centroid = activePartyCentroid();
            if (centroid != null) {
                runs.mutateTransient(run -> {
                    RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                    if (!stored.pursuitCentroidInitialized || !centroid.world().equals(stored.pursuitWorld)) {
                        stored.pursuitWorld = centroid.world();
                        stored.pursuitLastCentroidX = centroid.x();
                        stored.pursuitLastCentroidZ = centroid.z();
                        stored.pursuitLastMovedAtEpochMs = logicalNow;
                        stored.pursuitCentroidInitialized = true;
                        return;
                    }
                    double dx = centroid.x() - stored.pursuitLastCentroidX;
                    double dz = centroid.z() - stored.pursuitLastCentroidZ;
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    // 순간이동은 추적 이탈 거리로 인정하지 않는다.
                    if (distance >= 0.25 && distance <= 4.0) {
                        stored.pursuitTravelDistance += distance;
                        stored.pursuitDirectionX = dx / distance;
                        stored.pursuitDirectionZ = dz / distance;
                        stored.pursuitLastMovedAtEpochMs = logicalNow;
                    }
                    stored.pursuitLastCentroidX = centroid.x();
                    stored.pursuitLastCentroidZ = centroid.z();
                });
                encounter = runs.current().orElseThrow().encounters.get(encounterId);
                if (logicalNow - encounter.pursuitLastMovedAtEpochMs >= 12_000L) {
                    int closerSlot = nextChaserSlot(encounter);
                    if (closerSlot >= 0 && !encounter.closerChaserSpawnSlots.contains(closerSlot)) {
                        int savedSlot = closerSlot;
                        runs.mutate(run -> {
                            RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                            stored.closerChaserSpawnSlots.add(savedSlot);
                            stored.pursuitLastMovedAtEpochMs = logicalNow;
                        });
                    }
                }
            }
            updatePursuitRouteState(encounterId, encounter, logicalNow);
            encounter = runs.current().orElseThrow().encounters.get(encounterId);
        }
        if ("SETTLEMENT_ASSAULT".equals(encounter.pressureMode)) {
            updateSettlementAssault(encounterId, encounter, logicalNow);
            encounter = runs.current().orElseThrow().encounters.get(encounterId);
        }
        if ("RIFT_PRESSURE".equals(encounter.pressureMode)) {
            Set<Integer> groups = encounter.plannedEnemyGroups.stream().filter(group -> group >= 0)
                    .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
            for (int group : groups) {
                boolean linkedWaveDefeated = true;
                boolean hasLinkedSlot = false;
                for (int index = 0; index < encounter.plannedEnemyGroups.size(); index++) {
                    if (encounter.plannedEnemyGroups.get(index) != group) continue;
                    hasLinkedSlot = true;
                    if (!encounter.defeatedSpawnSlots.contains(index)) {
                        linkedWaveDefeated = false;
                        break;
                    }
                }
                if (hasLinkedSlot && linkedWaveDefeated && !encounter.stabilizedRiftGroups.contains(group)) {
                    int savedGroup = group;
                    runs.mutate(run -> run.encounters.get(encounterId).stabilizedRiftGroups.add(savedGroup));
                    removeRiftMarker(encounterId, savedGroup);
                    runs.broadcast(ChatColor.AQUA + "균열 " + (group + 1) + " 연결 파동 제거 · 안정화 완료");
                }
            }
        }
        updateControlledPressureSlots(encounterId, encounter, logicalNow);
    }

    private void updatePursuitRouteState(String encounterId, RunSnapshot.EncounterState encounter,
                                         long logicalNow) {
        if (encounter.pursuitRouteBlocked || !encounter.pursuitCentroidInitialized) return;
        World world = Bukkit.getWorld(encounter.pursuitWorld);
        if (world == null) return;
        double length = Math.hypot(encounter.pursuitDirectionX, encounter.pursuitDirectionZ);
        if (length < 0.25) return;
        boolean anyRouteOpen = false;
        for (double offset : new double[]{-Math.PI / 4.0, 0.0, Math.PI / 4.0}) {
            double base = Math.atan2(encounter.pursuitDirectionZ, encounter.pursuitDirectionX) + offset;
            if (walkablePursuitPath(world, encounter.pursuitLastCentroidX,
                    encounter.pursuitLastCentroidZ, Math.cos(base), Math.sin(base))) {
                anyRouteOpen = true;
                break;
            }
        }
        PursuitRoutePolicy.Decision decision = PursuitRoutePolicy.evaluate(logicalNow, anyRouteOpen,
                encounter.pursuitBlockedProbeStartedAtEpochMs, encounter.pursuitRouteBlocked);
        if (decision.blockedProbeStartedAt() == encounter.pursuitBlockedProbeStartedAtEpochMs
                && decision.blocked() == encounter.pursuitRouteBlocked) return;
        runs.mutate(run -> {
            RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
            stored.pursuitBlockedProbeStartedAtEpochMs = decision.blockedProbeStartedAt();
            stored.pursuitRouteBlocked = decision.blocked();
        });
        if (decision.blocked()) runs.broadcast(ChatColor.YELLOW
                + "추적 이동 경로가 막혔습니다. 목표가 70초 생존과 예산 70% 대응으로 전환됩니다.");
    }

    private boolean walkablePursuitPath(World world, double x, double z, double directionX,
                                        double directionZ) {
        Integer previousY = null;
        for (int distance = 2; distance <= 14; distance += 2) {
            int blockX = (int) Math.floor(x + directionX * distance);
            int blockZ = (int) Math.floor(z + directionZ * distance);
            int y = world.getHighestBlockYAt(blockX, blockZ, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            if (previousY != null && Math.abs(y - previousY) > 2) return false;
            Block feet = world.getBlockAt(blockX, y, blockZ);
            Block head = world.getBlockAt(blockX, y + 1, blockZ);
            if (!feet.isPassable() || !head.isPassable()) return false;
            previousY = y;
        }
        return true;
    }

    private void updateControlledPressureSlots(String encounterId, RunSnapshot.EncounterState encounter,
                                               long logicalNow) {
        for (Map.Entry<Integer, RunSnapshot.PressureSpawnSlotState> entry
                : encounter.pressureSpawnSlots.entrySet()) {
            int slot = entry.getKey();
            if (encounter.defeatedSpawnSlots.contains(slot) || encounter.controlledSpawnSlots.contains(slot)
                    || encounter.sealedSpawnSlots.contains(slot)) continue;
            Entity raw = findEntity(entry.getValue().entityUuid);
            boolean controlled = raw instanceof LivingEntity living && statuses.hardControlled(living);
            long startedAt = encounter.controlStartedAtBySlot.getOrDefault(slot, 0L);
            PressureControlPolicy.Decision decision = PressureControlPolicy.evaluate(
                    logicalNow, controlled, startedAt);
            if (decision.completed()) {
                runs.mutate(run -> {
                    RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                    stored.controlStartedAtBySlot.remove(slot);
                    stored.controlledSpawnSlots.add(slot);
                    if (entry.getValue().entityUuid != null) {
                        stored.spawnedEntityUuids.remove(entry.getValue().entityUuid);
                    }
                });
                if (raw != null) raw.remove();
                telemetry.event(runs.current().orElseThrow().runId, "PRESSURE_SLOT_CONTROLLED",
                        "{\"encounterId\":\"" + encounterId + "\",\"slot\":" + slot + "}");
            } else if (decision.startedAt() != startedAt) {
                runs.mutateTransient(run -> {
                    RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
                    if (decision.startedAt() == 0L) stored.controlStartedAtBySlot.remove(slot);
                    else stored.controlStartedAtBySlot.put(slot, decision.startedAt());
                });
            }
        }
    }

    private void updateSettlementAssault(String encounterId, RunSnapshot.EncounterState encounter,
                                         long logicalNow) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        List<RunSnapshot.FacilityInstanceState> targets = targetNetworkFacilities(snapshot,
                encounter.pressureTargetNetworkId);
        boolean activeEnemy = !encounter.spawnedEntityUuids.isEmpty();
        boolean defender = targets.stream().anyMatch(this::hasActiveDefenderNear);
        SettlementAssaultPolicy.Decision decision = SettlementAssaultPolicy.evaluate(logicalNow,
                activeEnemy, defender, encounter.settlementUnattendedSinceEpochMs,
                encounter.settlementLastDamageAtEpochMs);
        if (decision.unattendedSince() != encounter.settlementUnattendedSinceEpochMs) {
            runs.mutate(run -> run.encounters.get(encounterId).settlementUnattendedSinceEpochMs
                    = decision.unattendedSince());
        }
        if (!decision.damage()) return;
        RunSnapshot.FacilityInstanceState target = targets.stream()
                .filter(instance -> Set.of("ACTIVE", "DEGRADED").contains(instance.state))
                .sorted(java.util.Comparator
                        .comparingInt((RunSnapshot.FacilityInstanceState instance) -> {
                            ProductionContentCatalog.FacilityEntry profile = production.facilitiesById()
                                    .get(instance.facilityType);
                            return profile == null ? 0 : profile.threatValue();
                        }).reversed().thenComparing(instance -> instance.instanceId))
                .findFirst().orElse(null);
        if (target == null) return;
        double damage = SettlementAssaultPolicy.damage(target.maxHp);
        String previousState = target.state;
        runs.mutate(run -> {
            RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
            stored.settlementLastDamageAtEpochMs = logicalNow;
            RunSnapshot.FacilityInstanceState storedTarget = FacilityStateAccess.instances(run)
                    .get(target.instanceId);
            if (storedTarget == null || !Set.of("ACTIVE", "DEGRADED").contains(storedTarget.state)) return;
            storedTarget.hp = Math.max(0.0, storedTarget.hp - damage);
            storedTarget.state = FacilityPolicy.healthState(storedTarget.hp, storedTarget.maxHp);
        });
        RunSnapshot.FacilityInstanceState updated = FacilityStateAccess.instances(runs.current().orElseThrow())
                .get(target.instanceId);
        if (updated == null) return;
        showSettlementDamage(updated, damage);
        telemetry.event(snapshot.runId, "SETTLEMENT_FACILITY_DAMAGED", "{\"encounterId\":\""
                + encounterId + "\",\"instanceId\":\"" + updated.instanceId + "\",\"damage\":"
                + damage + ",\"hp\":" + updated.hp + "}");
        if (!previousState.equals(updated.state)) {
            runs.broadcast("DISABLED".equals(updated.state)
                    ? ChatColor.RED + "시설 기능 정지: " + updated.facilityType
                    : ChatColor.GOLD + "시설 성능 저하: " + updated.facilityType);
        }
    }

    private List<RunSnapshot.FacilityInstanceState> targetNetworkFacilities(RunSnapshot snapshot,
                                                                              String networkId) {
        if (networkId == null || networkId.isBlank()) return List.of();
        long now = runs.clockNowMillis();
        return FacilityStateAccess.instances(snapshot).values().stream()
                .filter(instance -> networkId.equals(facilityNetworkId(instance)))
                .filter(instance -> instance.hp > 0.0 && !FacilityStateAccess.expired(instance, now))
                .toList();
    }

    private boolean hasActiveDefenderNear(RunSnapshot.FacilityInstanceState facility) {
        World world = Bukkit.getWorld(facility.world);
        if (world == null) return false;
        double radiusSquared = SettlementAssaultPolicy.DEFENDER_RADIUS
                * SettlementAssaultPolicy.DEFENDER_RADIUS;
        return runs.onlineMembers().stream()
                .filter(player -> player.getWorld().equals(world))
                .filter(player -> runs.playerState(player.getUniqueId())
                        .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false))
                .anyMatch(player -> player.getLocation().distanceSquared(new Location(world,
                        facility.x + 0.5, facility.y + 0.5, facility.z + 0.5)) <= radiusSquared);
    }

    private void showSettlementDamage(RunSnapshot.FacilityInstanceState facility, double damage) {
        World world = Bukkit.getWorld(facility.world);
        if (world != null) {
            Location location = new Location(world, facility.x + 0.5, facility.y + 1.0, facility.z + 0.5);
            world.spawnParticle(Particle.BLOCK, location, 12, 0.45, 0.5, 0.45, 0.05,
                    Material.CRACKED_STONE_BRICKS.createBlockData());
            world.playSound(location, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 0.8f, 0.8f);
        }
        double hpRatio = facility.maxHp <= 0.0 ? 0.0 : facility.hp / facility.maxHp;
        for (Player player : runs.onlineMembers()) {
            ActionBarService.notice(player, Component.text("시설 공성 피해 -"
                    + Math.round(damage) + " · 내구 " + Math.round(hpRatio * 100.0) + "%",
                    NamedTextColor.RED), 35);
        }
    }

    private static String facilityNetworkId(RunSnapshot.FacilityInstanceState instance) {
        return instance.networkId == null || instance.networkId.isBlank()
                ? instance.instanceId : instance.networkId;
    }

    private PressureObjectivePolicy.Evaluation pressureObjective(RunSnapshot snapshot,
                                                                 RunSnapshot.EncounterState encounter,
                                                                 long logicalNow) {
        List<Integer> costs = pressureSlotCosts(encounter);
        int total = costs.stream().mapToInt(Integer::intValue).sum();
        int handled = PressureObjectivePolicy.handledBudget(costs, encounter.defeatedSpawnSlots,
                encounter.controlledSpawnSlots, encounter.sealedSpawnSlots);
        int riftCount = (int) encounter.plannedEnemyGroups.stream().filter(group -> group >= 0).distinct().count();
        int cores = activeTargetCoreFacilities(snapshot, encounter.pressureTargetNetworkId);
        int survivors = (int) snapshot.players.values().stream()
                .filter(player -> Set.of("ACTIVE", "DOWNED_GRACE", "DOWNED", "BEING_REVIVED")
                        .contains(player.lifeState)).count();
        long elapsed = Math.max(0L, (logicalNow - encounter.startedAtEpochMs) / 1000L);
        return PressureObjectivePolicy.evaluate(new PressureObjectivePolicy.Input(
                encounter.pressureMode, total, handled, encounter.pursuitTravelDistance,
                encounter.pursuitRouteBlocked, elapsed, cores, riftCount,
                encounter.stabilizedRiftGroups.size(), survivors));
    }

    private boolean objectivePressureMode(String mode) {
        return Set.of("PURSUIT", "SETTLEMENT_ASSAULT", "RIFT_PRESSURE").contains(mode);
    }

    private List<Integer> pressureSlotCosts(RunSnapshot.EncounterState encounter) {
        List<Integer> result = new ArrayList<>();
        for (int index = 0; index < encounter.plannedEnemyIds.size(); index++) {
            int stored = index < encounter.plannedEnemyBudgetCosts.size()
                    ? encounter.plannedEnemyBudgetCosts.get(index) : 0;
            ProductionContentCatalog.EnemyEntry enemy = production.enemiesById()
                    .get(encounter.plannedEnemyIds.get(index));
            result.add(stored > 0 ? stored : enemy == null ? 0 : enemy.budgetCost());
        }
        return result;
    }

    private int activeTargetCoreFacilities(RunSnapshot snapshot, String targetNetworkId) {
        if (targetNetworkId == null || targetNetworkId.isBlank()) return 0;
        long now = runs.clockNowMillis();
        return (int) FacilityStateAccess.instances(snapshot).values().stream()
                .filter(instance -> targetNetworkId.equals(facilityNetworkId(instance)))
                .filter(instance -> Set.of("ACTIVE", "DEGRADED").contains(instance.state) && instance.hp > 0.0
                        && !FacilityStateAccess.expired(instance, now)).count();
    }

    private int nextChaserSlot(RunSnapshot.EncounterState encounter) {
        for (int index = encounter.nextEnemyIndex; index < encounter.plannedEnemyIds.size(); index++) {
            ProductionContentCatalog.EnemyEntry enemy = production.enemiesById()
                    .get(encounter.plannedEnemyIds.get(index));
            if (enemy != null && "CHASER".equals(enemy.role())) return index;
        }
        return -1;
    }

    private PartyCentroid activePartyCentroid() {
        List<Player> active = runs.onlineMembers().stream()
                .filter(player -> runs.playerState(player.getUniqueId())
                        .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)).toList();
        if (active.isEmpty()) return null;
        String world = active.stream().collect(java.util.stream.Collectors.groupingBy(
                        player -> player.getWorld().getName(), java.util.LinkedHashMap::new,
                        java.util.stream.Collectors.counting()))
                .entrySet().stream().max(java.util.Map.Entry.comparingByValue())
                .orElseThrow().getKey();
        List<Player> sameWorld = active.stream().filter(player -> world.equals(player.getWorld().getName())).toList();
        double x = sameWorld.stream().mapToDouble(Player::getX).average().orElse(0.0);
        double z = sameWorld.stream().mapToDouble(Player::getZ).average().orElse(0.0);
        return new PartyCentroid(world, x, z);
    }

    private org.bukkit.util.Vector activePartyHeading() {
        org.bukkit.util.Vector heading = new org.bukkit.util.Vector();
        int count = 0;
        for (Player player : runs.onlineMembers()) {
            if (!runs.playerState(player.getUniqueId())
                    .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)) continue;
            org.bukkit.util.Vector direction = player.getLocation().getDirection().setY(0.0);
            if (direction.lengthSquared() < 0.001) continue;
            heading.add(direction.normalize());
            count++;
        }
        if (count == 0 || heading.lengthSquared() < 0.001) return new org.bukkit.util.Vector(1.0, 0.0, 0.0);
        return heading.normalize();
    }

    private void resolveFullClear(String encounterId, ProductionContentCatalog.DayEntry day) {
        int withdrawn = combat.withdrawPressureEncounter(encounterId);
        runs.mutateAtomically(run -> {
            RunSnapshot.EncounterState encounter = run.encounters.get(encounterId);
            encounter.pressureOutcome = "FULL_CLEAR";
            encounter.nextEnemyIndex = encounter.plannedEnemyIds.size();
            encounter.pendingWaveFromIndex = 0;
            encounter.pendingWaveEndIndex = 0;
            encounter.spawnedEntityUuids.clear();
        });
        if (withdrawn > 0) telemetry.event(runs.current().orElseThrow().runId,
                "PRESSURE_ENEMIES_WITHDREW", "{\"day\":" + day.day() + ",\"count\":" + withdrawn + "}");
        resolveEncounter(encounterId, day);
    }

    private record PartyCentroid(String world, double x, double z) { }

    private void restoreRiftMarkers(String encounterId) {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null) return;
        RunSnapshot.EncounterState encounter = snapshot.encounters.get(encounterId);
        if (encounter == null || !"RIFT_PRESSURE".equals(encounter.pressureMode)) return;
        Set<Integer> groups = encounter.plannedEnemyGroups.stream().filter(group -> group >= 0)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        for (int group : groups) {
            if (encounter.stabilizedRiftGroups.contains(group)) {
                removeRiftMarker(encounterId, group);
                continue;
            }
            String storedUuid = encounter.riftMarkerUuids.get(group);
            Entity existing = findEntity(storedUuid);
            if (existing instanceof ArmorStand && existing.isValid()) continue;
            if (snapshot.seasonDay.lockedPressureClusters.isEmpty()) continue;
            RunSnapshot.PressureClusterState cluster = snapshot.seasonDay.lockedPressureClusters.get(
                    Math.floorMod(group, snapshot.seasonDay.lockedPressureClusters.size()));
            World world = Bukkit.getWorld(cluster.world);
            if (world == null) continue;
            Location location = new Location(world, cluster.x, cluster.y + 0.2, cluster.z);
            ArmorStand marker = world.spawn(location, ArmorStand.class, stand -> {
                stand.setVisible(false);
                stand.setMarker(false);
                stand.setSmall(true);
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setPersistent(true);
                stand.setCustomName(ChatColor.LIGHT_PURPLE + "균열 " + (group + 1)
                        + ChatColor.GRAY + " · 우클릭 후 4초 유지");
                stand.setCustomNameVisible(true);
                if (stand.getEquipment() != null) {
                    stand.getEquipment().setHelmet(new ItemStack(Material.ENDER_EYE));
                }
                stand.getPersistentDataContainer().set(riftEncounterKey, PersistentDataType.STRING, encounterId);
                stand.getPersistentDataContainer().set(riftGroupKey, PersistentDataType.INTEGER, group);
            });
            runs.mutate(run -> run.encounters.get(encounterId).riftMarkerUuids
                    .put(group, marker.getUniqueId().toString()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRiftInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        String encounterId = event.getRightClicked().getPersistentDataContainer()
                .get(riftEncounterKey, PersistentDataType.STRING);
        Integer group = event.getRightClicked().getPersistentDataContainer()
                .get(riftGroupKey, PersistentDataType.INTEGER);
        if (encounterId == null || group == null) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        RunSnapshot snapshot = runs.current().orElse(null);
        RunSnapshot.EncounterState encounter = snapshot == null ? null : snapshot.encounters.get(encounterId);
        if (encounter == null || !Set.of("SPAWNING", "ACTIVE", "RESIDUAL").contains(encounter.state)
                || !runs.playerState(player.getUniqueId())
                .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)) return;
        if (encounter.stabilizedRiftGroups.contains(group)) {
            ActionBarService.notice(player, Component.text("이미 안정화된 균열입니다.", NamedTextColor.AQUA), 30);
            return;
        }
        if (riftChannels.containsKey(player.getUniqueId())) {
            ActionBarService.notice(player, Component.text("이미 균열을 안정화하고 있습니다.",
                    NamedTextColor.YELLOW), 30);
            return;
        }
        long now = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
        riftChannels.put(player.getUniqueId(), new RiftChannel(encounterId, group,
                event.getRightClicked().getUniqueId(), now, player.getLocation().clone(), player.getHealth()));
        ActionBarService.critical(player,
                Component.text("균열 안정화 시작 · 4초 동안 움직이거나 피해를 받지 마세요.",
                        NamedTextColor.LIGHT_PURPLE), 40);
    }

    private void tickRiftChannels(long logicalNow) {
        for (Map.Entry<UUID, RiftChannel> entry : new ArrayList<>(riftChannels.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            RiftChannel channel = entry.getValue();
            RunSnapshot snapshot = runs.current().orElse(null);
            RunSnapshot.EncounterState encounter = snapshot == null ? null
                    : snapshot.encounters.get(channel.encounterId());
            Entity marker = findEntity(channel.markerUuid().toString());
            boolean interrupted = player == null || !player.isOnline() || encounter == null || marker == null
                    || encounter.stabilizedRiftGroups.contains(channel.group())
                    || !player.getWorld().equals(marker.getWorld())
                    || player.getLocation().distanceSquared(marker.getLocation()) > 3.0 * 3.0
                    || !player.getWorld().equals(channel.startLocation().getWorld())
                    || player.getLocation().distanceSquared(channel.startLocation()) > 0.75 * 0.75
                    || player.getHealth() + 0.001 < channel.startHealth();
            if (interrupted) {
                riftChannels.remove(entry.getKey());
                if (player != null && player.isOnline()) ActionBarService.critical(player,
                        Component.text("균열 안정화가 중단되었습니다.", NamedTextColor.RED), 35);
                continue;
            }
            long elapsed = Math.max(0L, logicalNow - channel.startedAtEpochMs());
            if (elapsed < 4_000L) {
                int percent = (int) Math.min(99L, elapsed * 100L / 4_000L);
                ActionBarService.notice(player, Component.text("균열 안정화 " + percent + "%",
                        NamedTextColor.LIGHT_PURPLE), 10);
                continue;
            }
            int before = encounter.riftChannelCompletions.getOrDefault(channel.group(), 0);
            String key = "rift-channel:" + channel.encounterId() + ":" + channel.group() + ":" + (before + 1);
            boolean committed = runs.commitOnce(key, "RIFT_CHANNEL_COMPLETED",
                    "{\"encounterId\":\"" + channel.encounterId() + "\",\"group\":"
                            + channel.group() + ",\"player\":\"" + player.getUniqueId() + "\"}", run -> {
                        RunSnapshot.EncounterState stored = run.encounters.get(channel.encounterId());
                        int completed = Math.min(2,
                                stored.riftChannelCompletions.getOrDefault(channel.group(), 0) + 1);
                        stored.riftChannelCompletions.put(channel.group(), completed);
                        if (completed >= 2) {
                            stored.stabilizedRiftGroups.add(channel.group());
                            for (int index = stored.nextEnemyIndex;
                                 index < stored.plannedEnemyGroups.size(); index++) {
                                if (stored.plannedEnemyGroups.get(index) == channel.group()
                                        && !stored.pressureSpawnSlots.containsKey(index)) {
                                    stored.sealedSpawnSlots.add(index);
                                    stored.unspawnedResidualSlots.remove(index);
                                }
                            }
                            while (stored.nextEnemyIndex < stored.plannedEnemyIds.size()
                                    && stored.sealedSpawnSlots.contains(stored.nextEnemyIndex)) {
                                stored.nextEnemyIndex++;
                            }
                            while (stored.waveIndex < stored.scheduledWaveEnds.size()
                                    && stored.nextEnemyIndex >= stored.scheduledWaveEnds.get(stored.waveIndex)) {
                                stored.waveIndex++;
                            }
                        }
                    });
            riftChannels.remove(entry.getKey());
            RunSnapshot.EncounterState updated = runs.current().orElseThrow().encounters.get(channel.encounterId());
            int completed = updated.riftChannelCompletions.getOrDefault(channel.group(), before);
            if (!committed) continue;
            if (completed >= 2) {
                removeRiftMarker(channel.encounterId(), channel.group());
                runs.broadcast(ChatColor.AQUA + player.getName() + "님이 균열 "
                        + (channel.group() + 1) + "을 안정화했습니다.");
            } else {
                ActionBarService.notice(player, Component.text("안정화 1/2 완료 · 한 번 더 채널링하세요.",
                        NamedTextColor.AQUA), 60);
            }
        }
    }

    private void removeRiftMarker(String encounterId, int group) {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null) return;
        RunSnapshot.EncounterState encounter = snapshot.encounters.get(encounterId);
        if (encounter == null) return;
        Entity entity = findEntity(encounter.riftMarkerUuids.get(group));
        if (entity != null) entity.remove();
        runs.mutate(run -> run.encounters.get(encounterId).riftMarkerUuids.remove(group));
    }

    private void cleanupRiftMarkers() {
        riftChannels.clear();
        for (World world : Bukkit.getWorlds()) {
            for (ArmorStand stand : world.getEntitiesByClass(ArmorStand.class)) {
                if (stand.getPersistentDataContainer().has(riftEncounterKey, PersistentDataType.STRING)) {
                    stand.remove();
                }
            }
        }
    }

    private Entity findEntity(String uuidText) {
        if (uuidText == null || uuidText.isBlank()) return null;
        try {
            UUID uuid = UUID.fromString(uuidText);
            for (World world : Bukkit.getWorlds()) {
                Entity entity = world.getEntity(uuid);
                if (entity != null) return entity;
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return null;
    }

    private record RiftChannel(String encounterId, int group, UUID markerUuid,
                               long startedAtEpochMs, Location startLocation, double startHealth) { }

    private void tickResidualEncounters() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) return;
        boolean dayTenPrepDay = PressureResidualPolicy.isDayTenPrepDay(run.day);
        for (RunSnapshot.EncounterState encounter : run.encounters.values()) {
            if (!"RESIDUAL".equals(encounter.state) || encounter.day >= run.day) continue;
            if (dayTenPrepDay && PressureResidualPolicy.isDayTenResidual(encounter)) {
                tickDayTenResidual(run, encounter);
                continue;
            }
            String encounterId = encounter.encounterId;
            if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) {
                if (dayTenPrepDay || !"PRESSURE".equals(run.seasonDay.state)) continue;
                resumePendingWave(encounterId);
                encounter = runs.current().orElseThrow().encounters.get(encounterId);
                if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) continue;
            }
            Set<String> live = encounter.spawnedEntityUuids.stream().filter(this::isLiveEntity)
                    .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
            if (!live.equals(encounter.spawnedEntityUuids)) {
                runs.mutate(snapshot -> {
                    RunSnapshot.EncounterState stored = snapshot.encounters.get(encounterId);
                    stored.spawnedEntityUuids.clear();
                    stored.spawnedEntityUuids.addAll(live);
                });
            }
            if (encounter.nextEnemyIndex < encounter.plannedEnemyIds.size()) {
                if (!dayTenPrepDay && "PRESSURE".equals(run.seasonDay.state)) {
                    int partySize = Math.max(1, run.seasonDay.lockedPressurePartySize);
                    int cap = SeasonDayPolicy.activeCap(run.day, partySize);
                    int active = runs.current().orElseThrow().encounters.values().stream()
                            .mapToInt(value -> value.spawnedEntityUuids.size()).sum();
                    int incoming = encounter.scheduledWaveEnds.isEmpty()
                            ? Math.min(cap, encounter.plannedEnemyIds.size() - encounter.nextEnemyIndex)
                            : encounter.scheduledWaveEnds.get(encounter.waveIndex) - encounter.nextEnemyIndex;
                    if (PressureResidualPolicy.canReleaseCarriedWave(
                            run.seasonDay.state, active, incoming, cap)) {
                        long logicalNow = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
                        if (encounter.waveReleaseNotBeforeEpochMs == 0L
                                || encounter.waveReleaseNotBeforeEpochMs < run.seasonDay.pressureStartedAtEpochMs) {
                            pressureCue(encounter.waveIndex + 1, 0);
                            runs.mutate(snapshot -> snapshot.encounters.get(encounterId)
                                    .waveReleaseNotBeforeEpochMs = logicalNow + 2000L);
                        } else if (logicalNow >= encounter.waveReleaseNotBeforeEpochMs) {
                            spawnNextWave(encounterId, cap);
                        }
                    }
                }
                continue;
            }
            if (!PressureResidualPolicy.readyForReward(encounter, !live.isEmpty())) continue;
            ProductionContentCatalog.DayEntry day = requireDay(encounter.day);
            boolean committed = runs.commitOnce(PressureResidualPolicy.rewardKey(day.day()), "PRESSURE_RESIDUAL_RESOLVED",
                    "{\"day\":" + day.day() + "}", snapshot -> {
                        RunSnapshot.EncounterState stored = snapshot.encounters.get(encounterId);
                        stored.state = "RESOLVED";
                        stored.rewardCommitted = true;
                    });
            if (committed) {
                runs.broadcast(ChatColor.GREEN + "Day " + day.day() + " 잔존 압박 해결 · 보상 확정");
            }
        }
    }

    private void tickDayTenResidual(RunSnapshot run, RunSnapshot.EncounterState encounter) {
        if (!PressureResidualPolicy.isDayTenPrepOpen(run.seasonDay)) return;
        long logicalNow = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        boolean expired = PressureResidualPolicy.dayTenPrepExpired(run.seasonDay, logicalNow);
        boolean completed = false;
        if (!expired) {
            updateControlledPressureSlots(encounter.encounterId, encounter, logicalNow);
            run = runs.current().orElseThrow();
            encounter = run.encounters.get(encounter.encounterId);
            if (objectivePressureMode(encounter.pressureMode)) {
                completed = pressureObjective(run, encounter, logicalNow).outcome()
                        == PressureObjectivePolicy.Outcome.FULL_CLEAR;
            } else {
                boolean live = encounter.spawnedEntityUuids.stream().anyMatch(this::isLiveEntity);
                completed = PressureResidualPolicy.readyForReward(encounter, live);
            }
            if (!completed) return;
        }
        closeDayTenResidual(encounter, logicalNow, completed);
    }

    private void closeDayTenResidual(RunSnapshot.EncounterState encounter, long logicalNow, boolean completed) {
        String encounterId = encounter.encounterId;
        String key = completed ? PressureResidualPolicy.rewardKey(encounter.day)
                : PressureResidualPolicy.dayTenPrepExpiryKey(encounterId);
        String event = completed ? "PRESSURE_RESIDUAL_RESOLVED" : "PRESSURE_RESIDUAL_EXPIRED";
        boolean committed = runs.commitOnceAtomically(key, event,
                "{\"day\":" + encounter.day + ",\"encounterId\":\"" + encounterId + "\"}",
                snapshot -> PressureResidualPolicy.finishDayTenPrep(snapshot.encounters.get(encounterId),
                        logicalNow, completed));
        if (!committed) return;
        withdrawDayTenResidual(runs.current().orElseThrow().encounters.get(encounterId));
        runs.broadcast(completed ? ChatColor.GREEN + "Day 9 잔존 압박 해결 · 보상 확정"
                : ChatColor.YELLOW + "Day 9 잔존 정리 시간이 끝났습니다. Day 10 보스 호출을 계속할 수 있습니다.");
    }

    private void withdrawDayTenResidual(RunSnapshot.EncounterState encounter) {
        combat.withdrawPressureEncounter(encounter.encounterId);
        riftChannels.values().removeIf(channel -> encounter.encounterId.equals(channel.encounterId()));
        encounter.riftMarkerUuids.values().stream().map(this::findEntity)
                .filter(java.util.Objects::nonNull).forEach(Entity::remove);
    }

    @EventHandler
    public void onRetiredDayTenResidualEntitiesLoad(EntitiesLoadEvent event) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.day < 10) return;
        for (RunSnapshot.EncounterState encounter : run.encounters.values()) {
            if (!PressureResidualPolicy.closedDuringDayTenPrep(run, encounter)) continue;
            for (Entity entity : event.getEntities()) {
                var data = entity.getPersistentDataContainer();
                boolean isPressureEnemy = run.runId.equals(data.get(enemyRunIdKey, PersistentDataType.STRING))
                        && encounter.encounterId.equals(data.get(pressureEncounterKey, PersistentDataType.STRING));
                boolean isRiftMarker = encounter.riftMarkerUuids.containsValue(entity.getUniqueId().toString());
                if (isPressureEnemy || isRiftMarker) entity.remove();
            }
        }
    }

    private void pressureCue(int waveNumber, int offsetSeconds) {
        double angle = Math.PI / 4.0 + (waveNumber - 1) * Math.PI / 2.0;
        int dx = (int) Math.round(Math.cos(angle) * 20.0);
        int dz = (int) Math.round(Math.sin(angle) * 20.0);
        String arrow = switch ((waveNumber - 1) % 4) {
            case 0 -> "↘";
            case 1 -> "↙";
            case 2 -> "↖";
            default -> "↗";
        };
        for (Player player : runs.onlineMembers()) {
            player.playSound(player.getLocation().clone().add(dx, 0, dz), Sound.ENTITY_ZOMBIE_AMBIENT,
                    1.1f, 0.7f);
            ActionBarService.critical(player, Component.text(arrow + " 공세 " + waveNumber
                    + " 접근 · 2초 후", NamedTextColor.RED), 40);
        }
        telemetry.event(runs.current().orElseThrow().runId, "PRESSURE_WAVE_TELEGRAPHED",
                "{\"wave\":" + waveNumber + ",\"offsetSeconds\":" + offsetSeconds + "}");
    }

    private void spawnNextWave(String encounterId, int cap) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        RunSnapshot.EncounterState encounter = snapshot.encounters.get(encounterId);
        if (encounter == null || (encounter.scheduledWaveEnds.isEmpty()
                && !encounter.spawnedEntityUuids.isEmpty())) return;
        if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) {
            resumePendingWave(encounterId);
            return;
        }
        int from = encounter.nextEnemyIndex;
        int to = encounter.scheduledWaveEnds.isEmpty()
                ? Math.min(encounter.plannedEnemyIds.size(), from + cap)
                : encounter.scheduledWaveEnds.get(encounter.waveIndex);
        if (from >= to) return;
        List<Player> members = runs.onlineMembers();
        if (members.isEmpty()) return;
        java.util.Map<Integer, RunSnapshot.PressureSpawnSlotState> reserved = new java.util.LinkedHashMap<>();
        Set<String> usedSpawnBlocks = new HashSet<>();
        for (int index = from; index < to; index++) {
            Player anchor = members.get((index - from) % members.size());
            Location pressureAnchor = pressureAnchor(snapshot, encounter, index, anchor);
            Location location = encounter.scheduledWaveEnds.isEmpty()
                    ? encounterLocation(anchor, index - from, to - from)
                    : scheduledEncounterLocation(pressureAnchor, encounter, index,
                    index - from, to - from, encounter.waveIndex, usedSpawnBlocks);
            if (location == null) {
                long retryAt = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis()) + 2000L;
                runs.mutate(run -> run.encounters.get(encounterId).waveReleaseNotBeforeEpochMs = retryAt);
                return;
            }
            usedSpawnBlocks.add(location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ());
            RunSnapshot.PressureSpawnSlotState slot = new RunSnapshot.PressureSpawnSlotState();
            slot.world = location.getWorld().getName();
            slot.x = location.getX();
            slot.y = location.getY();
            slot.z = location.getZ();
            reserved.put(index, slot);
        }
        runs.mutateAtomically(run -> {
            RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
            stored.pendingWaveFromIndex = from;
            stored.pendingWaveEndIndex = to;
            stored.pressureSpawnSlots.putAll(reserved);
            if (!"RESIDUAL".equals(stored.state)) stored.state = "SPAWNING";
        });
        resumePendingWave(encounterId);
    }

    private void resumePendingWave(String encounterId) {
        RunSnapshot.EncounterState encounter = runs.current().orElseThrow().encounters.get(encounterId);
        if (encounter == null || encounter.pendingWaveEndIndex <= encounter.pendingWaveFromIndex) return;
        int from = encounter.pendingWaveFromIndex;
        int to = encounter.pendingWaveEndIndex;
        List<String> active = new ArrayList<>();
        for (int index = from; index < to; index++) {
            RunSnapshot.PressureSpawnSlotState slot = encounter.pressureSpawnSlots.get(index);
            if (slot == null) throw new IllegalStateException("Missing reserved pressure slot " + index);
            org.bukkit.World world = Bukkit.getWorld(slot.world);
            if (world == null) return;
            Location location = new Location(world, slot.x, slot.y, slot.z);
            LivingEntity entity = combat.findPressureSpawn(encounterId, index, location);
            if (encounter.defeatedSpawnSlots.contains(index) || encounter.sealedSpawnSlots.contains(index)) {
                if (entity != null) entity.remove();
                continue;
            }
            if (entity == null) {
                String variant = index < encounter.plannedEnemyVariants.size()
                        ? encounter.plannedEnemyVariants.get(index) : "";
                entity = combat.spawnProductionEnemy(encounter.plannedEnemyIds.get(index), location,
                        1.0, encounterId, index, variant);
            }
            String entityUuid = entity.getUniqueId().toString();
            active.add(entityUuid);
            if (!entityUuid.equals(slot.entityUuid)) {
                int savedIndex = index;
                runs.mutateAtomically(run -> run.encounters.get(encounterId)
                        .pressureSpawnSlots.get(savedIndex).entityUuid = entityUuid);
                encounter = runs.current().orElseThrow().encounters.get(encounterId);
            }
        }
        int issuedCount = to - from;
        int currentWave = encounter.waveIndex;
        runs.mutateAtomically(run -> {
            RunSnapshot.EncounterState stored = run.encounters.get(encounterId);
            stored.spawnedEntityUuids.addAll(active);
            stored.nextEnemyIndex = to;
            stored.waveIndex++;
            for (int index = from; index < to; index++) stored.unspawnedResidualSlots.remove(index);
            stored.pendingWaveFromIndex = 0;
            stored.pendingWaveEndIndex = 0;
            stored.waveReleaseNotBeforeEpochMs = 0L;
            if (!"RESIDUAL".equals(stored.state)) stored.state = "ACTIVE";
        });
        runs.broadcast(ChatColor.RED + "[공세 " + (currentWave + 1) + "/" + encounter.waveCount
                + "] 적 " + issuedCount + "체 접근");
    }

    private void resolveEncounter(String encounterId, ProductionContentCatalog.DayEntry day) {
        boolean committed = runs.commitOnce("encounter-reward:day" + day.day(), "ENCOUNTER_RESOLVED",
                "{\"day\":" + day.day() + "}", run -> {
                    RunSnapshot.EncounterState encounter = run.encounters.get(encounterId);
                    encounter.state = "RESOLVED";
                    encounter.resolvedAtEpochMs = runs.clockNowMillis();
                    encounter.rewardCommitted = true;
                    run.seasonDay.state = "COMPLETED";
                    run.seasonDay.resolvedAtEpochMs = runs.clockNowMillis();
                    run.players.values().stream()
                            .filter(player -> Set.of("ACTIVE", "DOWNED_GRACE", "DOWNED", "BEING_REVIVED")
                                    .contains(player.lifeState))
                            .forEach(player -> player.injuryStacks = DeathRuntimePolicy.injuryAfterDayEnd(
                                    player.injuryStacks, false, false));
                });
        if (!committed) return;
        runs.broadcast(ChatColor.GREEN + "Day " + day.day() + " 사건 해결");
        telemetry.event(runs.current().orElseThrow().runId, "DAY_RESOLVED", "{\"day\":" + day.day() + "}");
    }

    private void tickBossDay(RunSnapshot snapshot, ProductionContentCatalog.DayEntry day) {
        if (snapshot.boss == null || !snapshot.boss.rewardCommitted) return;
        if (!growth.partyAugmentSelected()) {
            growth.startPartyVoteWhenReady();
            return;
        }
        if (day.day() == 10) {
            if (!snapshot.seasonDay.progressionExpCommitted) {
                growth.awardEligibleSeasonExp(BossRewardPolicy.experience(day.day()).dayCompletionExperience(),
                        "day-10-completion");
                runs.mutate(run -> run.seasonDay.progressionExpCommitted = true);
            }
        }
        runs.commitOnce("boss-day-resolved:" + day.day(), "DAY_RESOLVED",
                "{\"day\":" + day.day() + "}", run -> {
                    run.seasonDay.state = "COMPLETED";
                    run.seasonDay.resolvedAtEpochMs = runs.clockNowMillis();
                });
    }

    private void tickCorruption() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.day < 6 || corruptionCenter == null || corruptionCenter.getWorld() == null) return;
        double radius = Math.min(8.0, 3.0 + snapshot.day / 12.0);
        corruptionCenter.getWorld().spawnParticle(Particle.WITCH, corruptionCenter.clone().add(0, 1, 0),
                14, radius, 0.7, radius, 0.02);
        for (Player player : runs.onlineMembers()) {
            if (player.getWorld().equals(corruptionCenter.getWorld())
                    && player.getLocation().distanceSquared(corruptionCenter) <= radius * radius) {
                if (FacilityStateAccess.corruptionProtected(snapshot, player.getWorld().getName(),
                        player.getX(), player.getY(), player.getZ())) {
                    player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0),
                            3, 0.4, 0.7, 0.4, 0.01);
                    continue;
                }
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 0, true, true));
                if (tickCounter % 40 == 0) {
                    player.playSound(player.getLocation(), Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 0.25f, 1.5f);
                    ActionBarService.notice(player, Component.text("☣ 오염 지대 — 이동 둔화",
                            NamedTextColor.LIGHT_PURPLE), 30);
                }
            }
        }
    }

    private long preparationMillis(int day) {
        int seconds = day == 1
                ? plugin.getConfig().getInt("season.day-1-grace-seconds",
                        plugin.getConfig().getInt("prototype.day-1-grace-seconds", 90))
                : plugin.getConfig().getInt("season.preparation-seconds", 30);
        return Math.max(0L, seconds) * 1000L;
    }

    private long activityMillis() {
        return Math.max(1L, plugin.getConfig().getLong("season.activity-seconds", 240L)) * 1000L;
    }

    private long warningMillis() {
        return Math.max(1L, plugin.getConfig().getLong("season.warning-seconds", 90L)) * 1000L;
    }

    private long pressureMillis() {
        return Math.max(1L, plugin.getConfig().getLong("season.pressure-seconds", 90L)) * 1000L;
    }

    private long dayDurationMillis(RunSnapshot snapshot) {
        if ("SEASON_1".equals(snapshot.runType)
                && snapshot.seasonDay.pressureEndsAtEpochMs > snapshot.seasonDay.startedAtEpochMs) {
            return snapshot.seasonDay.pressureEndsAtEpochMs - snapshot.seasonDay.startedAtEpochMs;
        }
        return Math.max(60L, plugin.getConfig().getLong("season.day-duration-seconds", 1200L)) * 1000L;
    }

    private void syncSeasonWorldTime(RunSnapshot snapshot, long wallNow) {
        if (!"SEASON_1".equals(snapshot.runType) || snapshot.seasonDay == null) return;
        long time = SeasonWorldTimePolicy.minecraftTime(snapshot.seasonDay, wallNow);
        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;
            if (snapshot.dedicatedWorld && !world.getKey().equals(SeasonRunWorlds.key(snapshot.runId))) continue;
            if (!snapshot.daylightRulesBeforeRun.containsKey(world.getName())) {
                Boolean previous = world.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE);
                runs.mutate(run -> run.daylightRulesBeforeRun.putIfAbsent(world.getName(), previous));
            }
            if (Boolean.TRUE.equals(world.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE))) {
                world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            }
            world.setTime(time);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSeasonPortal(PlayerPortalEvent event) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !run.dedicatedWorld || !"RUNNING".equals(run.state)
                || !runs.isRunningMember(event.getPlayer())
                || !SeasonRunWorlds.key(run.runId).equals(event.getFrom().getWorld().getKey())) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(ChatColor.RED + "이 회차에서는 포탈 이동이 아직 열리지 않았습니다.");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSeasonRespawn(PlayerRespawnEvent event) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !run.dedicatedWorld || !"RUNNING".equals(run.state)
                || !run.players.containsKey(event.getPlayer().getUniqueId().toString())
                || SeasonRunWorlds.key(run.runId).equals(event.getRespawnLocation().getWorld().getKey())) return;
        event.setRespawnLocation(startSite.location(run.startSite));
    }

    private Location encounterLocation(Player anchor, int index, int count) {
        double angle = Math.PI * 2.0 * index / Math.max(1, count);
        int radius = plugin.getConfig().getInt("season.spawn-radius",
                plugin.getConfig().getInt("prototype.spawn-radius", 10));
        Location result = anchor.getLocation().clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
        result.setY(result.getWorld().getHighestBlockYAt(result) + 1.0);
        return result;
    }

    private Location scheduledEncounterLocation(Location anchor, RunSnapshot.EncounterState encounter,
                                                int planSlotIndex, int index, int count, int waveIndex,
                                                Set<String> usedSpawnBlocks) {
        String mode = encounter.pressureMode;
        double sector;
        if ("PURSUIT".equals(mode)
                && encounter.pursuitDirectionX * encounter.pursuitDirectionX
                + encounter.pursuitDirectionZ * encounter.pursuitDirectionZ > 0.25) {
            double rear = Math.atan2(-encounter.pursuitDirectionZ, -encounter.pursuitDirectionX);
            sector = rear + switch (Math.floorMod(waveIndex, 3)) {
                case 1 -> Math.PI / 3.0;
                case 2 -> -Math.PI / 3.0;
                default -> 0.0;
            };
        } else {
            sector = Math.PI / 4.0 + waveIndex * Math.PI / 2.0;
        }
        double spread = (index - (count - 1) / 2.0) * Math.PI / 18.0;
        double[] angleAdjustments = {0.0, Math.PI / 18.0, -Math.PI / 18.0,
                Math.PI / 9.0, -Math.PI / 9.0, Math.PI / 6.0, -Math.PI / 6.0};
        int[] radii = switch (mode) {
            case "SETTLEMENT_ASSAULT" -> new int[]{28, 32, 24, 36, 40};
            case "RIFT_PRESSURE" -> new int[]{18, 20, 16, 22, 24};
            default -> new int[]{22, 20, 24, 18, 26, 28, 30};
        };
        World world = anchor.getWorld();
        if (world == null) return null;
        boolean closerChaser = encounter.closerChaserSpawnSlots.contains(planSlotIndex);
        for (int configuredRadius : radii) {
            int radius = closerChaser ? Math.max(8, configuredRadius - 8) : configuredRadius;
            for (double adjustment : angleAdjustments) {
                double angle = sector + spread + adjustment;
                int x = (int) Math.floor(anchor.getX() + Math.cos(angle) * radius);
                int z = (int) Math.floor(anchor.getZ() + Math.sin(angle) * radius);
                int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
                String key = x + ":" + y + ":" + z;
                if (usedSpawnBlocks.contains(key)
                        || !PressureSpawnSurfacePolicy.safeHeight(anchor.getY(), y, radius)
                        || !safePressureSurface(world, x, y, z)) continue;
                return new Location(world, x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    private Location pressureAnchor(RunSnapshot snapshot, RunSnapshot.EncounterState encounter,
                                    int slotIndex, Player fallback) {
        if ("SETTLEMENT_ASSAULT".equals(encounter.pressureMode)
                && encounter.pressureTargetNetworkId != null) {
            return FacilityStateAccess.instances(snapshot).values().stream()
                    .filter(instance -> encounter.pressureTargetNetworkId.equals(
                            instance.networkId == null || instance.networkId.isBlank()
                                    ? instance.instanceId : instance.networkId))
                    .sorted(java.util.Comparator.comparing(instance -> instance.instanceId))
                    .map(instance -> {
                        World world = Bukkit.getWorld(instance.world);
                        return world == null ? null : new Location(world,
                                instance.x + 0.5, instance.y + 0.5, instance.z + 0.5);
                    }).filter(java.util.Objects::nonNull).findFirst().orElse(fallback.getLocation());
        }
        if ("RIFT_PRESSURE".equals(encounter.pressureMode)
                && !snapshot.seasonDay.lockedPressureClusters.isEmpty()) {
            int group = slotIndex < encounter.plannedEnemyGroups.size()
                    ? encounter.plannedEnemyGroups.get(slotIndex) : -1;
            int clusterIndex = group >= 0 ? group : slotIndex;
            RunSnapshot.PressureClusterState cluster = snapshot.seasonDay.lockedPressureClusters.get(
                    Math.floorMod(clusterIndex, snapshot.seasonDay.lockedPressureClusters.size()));
            World world = Bukkit.getWorld(cluster.world);
            if (world != null) return new Location(world, cluster.x, cluster.y, cluster.z);
        }
        return fallback.getLocation();
    }

    private boolean safePressureSurface(World world, int x, int y, int z) {
        if (y < world.getMinHeight() + 1 || y >= world.getMaxHeight() - 2) return false;
        Block ground = world.getBlockAt(x, y - 1, z);
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Material surface = ground.getType();
        return surface.isSolid() && !surface.name().endsWith("_LEAVES")
                && !Set.of(Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE,
                        Material.SOUL_CAMPFIRE, Material.POWDER_SNOW).contains(surface)
                && feet.isPassable() && head.isPassable()
                && !feet.isLiquid() && !head.isLiquid()
                && !Set.of(Material.FIRE, Material.SOUL_FIRE, Material.COBWEB,
                        Material.SWEET_BERRY_BUSH, Material.POWDER_SNOW).contains(feet.getType())
                && !Set.of(Material.FIRE, Material.SOUL_FIRE, Material.COBWEB,
                        Material.POWDER_SNOW).contains(head.getType());
    }

    private boolean isLiveEntity(String uuidText) {
        try {
            UUID uuid = UUID.fromString(uuidText);
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                Entity entity = world.getEntity(uuid);
                if (entity != null) return entity.isValid() && !entity.isDead();
            }
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        return false;
    }

    private Location facilityOrAnchor() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (snapshot.facility != null && snapshot.facility.active) {
            org.bukkit.World world = Bukkit.getWorld(snapshot.facility.world);
            if (world != null) return new Location(world, snapshot.facility.x + 0.5,
                    snapshot.facility.y, snapshot.facility.z + 0.5);
        }
        return runs.onlineMembers().stream().findFirst().map(Player::getLocation).orElse(null);
    }

    private ProductionContentCatalog.DayEntry requireDay(int day) {
        ProductionContentCatalog.DayEntry result = production.daysByNumber().get(day);
        if (result == null && day > FinalProgressionRules.S1.finalDay()) {
            FinalProgressionRules rules = FinalProgressionRules.S1;
            FinalProgressionRules.EndlessProfile profile = rules.profile(day);
            ProductionContentCatalog.DayEntry last = production.daysByNumber().get(rules.finalDay());
            return new ProductionContentCatalog.DayEntry("DAY-" + day, "CONTENT-DATA-D50-001", day,
                    0, 0, 0, last.cumulativeExp(), 50, last.endLevelText(), rules.threatBudget(day),
                    last.resourceBudgetAuthority(), last.resourceBudgetTotals(), List.of(profile.eventId()), "",
                    profile.name(), true, true, last.stateMachine());
        }
        if (result == null) throw new IllegalArgumentException("Unknown Season 1 Day " + day);
        return result;
    }

    private static int waveCap(int day, int partySize, int planSize) {
        int cap = SeasonDayPolicy.activeCap(day, partySize);
        if (day <= FinalProgressionRules.S1.finalDay()) return cap;
        return Math.min(cap, Math.max(1, planSize / FinalProgressionRules.S1.minimumEndlessWaves()));
    }
}
