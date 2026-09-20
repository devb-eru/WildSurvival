package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.boss.PrototypeBossService;
import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.combat.DeathRuntimePolicy;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.death.GraveService;
import com.lsc.corp.wsplugin.economy.EconomyService;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.PlayerStatService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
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
    private Location corruptionCenter;
    private int tickCounter;

    public PrototypeLoopService(JavaPlugin plugin, RunService runs,
                                ProductionContentCatalog production, EconomyService economy,
                                CombatService combat, GraveService graves, PrototypeBossService boss, GrowthService growth,
                                PlayerStatService stats, TelemetryService telemetry, StartSiteService startSite) {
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
    }

    public RunSnapshot.StartSiteState prepareStartSite() {
        return startSite.select();
    }

    public void startRunWorld() {
        combat.cleanupForeignCombatEntities();
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!"TEST".equals(snapshot.runType) && snapshot.startSite != null) {
            Location location = startSite.location(snapshot.startSite);
            for (Player player : runs.onlineMembers()) {
                if (!player.teleport(location)) throw new IllegalStateException("Cannot teleport team to shared start site");
            }
            startSite.restoreCache();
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
        if (snapshot.seasonDay == null || snapshot.seasonDay.day != snapshot.day) {
            beginDay(snapshot.day);
        }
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
                if (snapshot.seasonDay != null && snapshot.seasonDay.pausedAtEpochMs == 0L) {
                    runs.mutate(run -> DayClockPolicy.pause(run.seasonDay, wallNow));
                    telemetry.event(snapshot.runId, "DAY_CLOCK_PAUSED", "{\"day\":" + snapshot.day + "}");
                }
                syncSeasonWorldTime(runs.current().orElseThrow(), wallNow);
                startSite.clearGuidance();
                return;
            }
            if (snapshot.seasonDay != null && snapshot.seasonDay.pausedAtEpochMs > 0L) {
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
        ProductionContentCatalog.DayEntry day = requireDay(snapshot.day);
        long now = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
        syncSeasonWorldTime(snapshot, runs.clockNowMillis());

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
        snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        if ("COMPLETED".equals(snapshot.seasonDay.state) && snapshot.day < 50
                && now >= snapshot.seasonDay.startedAtEpochMs + dayDurationMillis(snapshot)) {
            beginDay(snapshot.day + 1);
        }
        if (++tickCounter % 10 == 0) tickCorruption();
    }

    public void forceAdvance() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!"RUNNING".equals(snapshot.state)) throw new IllegalStateException("Run is not running");
        ProductionContentCatalog.DayEntry day = requireDay(snapshot.day);
        if ("PREPARING".equals(snapshot.seasonDay.state)) {
            startPressure(day);
            return;
        }
        if ("COMPLETED".equals(snapshot.seasonDay.state)) {
            if (snapshot.day >= 50) throw new IllegalStateException("Day 50 requires the Final objective");
            beginDay(snapshot.day + 1);
            return;
        }
        if (day.bossDay() && snapshot.boss == null) {
            boss.spawn();
            return;
        }
        if (isCombatActive()) throw new IllegalStateException("Active combat must be resolved before advancing");
        if (!day.bossDay()) tickEncounter(snapshot, day);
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
        int lockedPartySize = runs.effectivePartySize();
        int threat = "SEASON_1".equals(before.runType) && EarlyPressurePolicy.authoritativeDay(dayNumber)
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
        growth.awardSeasonExp(day.progressExp(), "day-" + dayNumber + "-progress", false);
        runs.mutate(run -> run.seasonDay.progressionExpCommitted = true);
        announceDay(day);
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
        lockPressureMode(snapshot, day);
        snapshot = runs.current().orElseThrow();
        if (day.bossDay()) {
            boss.spawn();
            return;
        }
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
        int cap = SeasonDayPolicy.activeCap(day.day(), pressurePartySize);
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
                        if (run.seasonDay.firstPressureTelegraphed) encounter.telegraphedWaveIndices.add(0);
                    }
                    encounter.waveCount = earlyPlan == null ? (plan.size() + cap - 1) / cap
                            : earlyPlan.waves().size();
                    encounter.startedAtEpochMs = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
                    run.encounters.put(encounterId, encounter);
                    run.seasonDay.state = "PRESSURE";
                });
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
        if (snapshot.seasonDay.pressureEndsAtEpochMs > 0L
                && logicalNow >= snapshot.seasonDay.pressureEndsAtEpochMs) {
            if (encounter.nextEnemyIndex >= encounter.plannedEnemyIds.size()
                    && encounter.spawnedEntityUuids.isEmpty()
                    && PressureResidualPolicy.allIssuedSlotsDefeated(encounter)) resolveEncounter(encounterId, day);
            else closePressureWithResidual(encounterId, day);
            return;
        }
        int cap = SeasonDayPolicy.activeCap(day.day(), encounter.scheduledWaveEnds.isEmpty()
                ? runs.effectivePartySize() : Math.max(1, snapshot.seasonDay.lockedPressurePartySize));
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
        resolveEncounter(encounterId, day);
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
        resolveEncounter(encounterId, requireDay(encounter.day));
    }

    private void closePressureWithResidual(String encounterId, ProductionContentCatalog.DayEntry day) {
        runs.commitOnce("pressure-residual:day" + day.day(), "PRESSURE_RESIDUAL_PENDING",
                "{\"day\":" + day.day() + "}", run -> {
                    RunSnapshot.EncounterState encounter = run.encounters.get(encounterId);
                    for (int index = encounter.nextEnemyIndex;
                         index < encounter.plannedEnemyIds.size(); index++) {
                        encounter.unspawnedResidualSlots.add(index);
                    }
                    encounter.state = "RESIDUAL";
                    encounter.resolvedAtEpochMs = run.seasonDay.pressureEndsAtEpochMs;
                    run.seasonDay.state = "COMPLETED";
                    run.seasonDay.resolvedAtEpochMs = run.seasonDay.pressureEndsAtEpochMs;
                });
        runs.broadcast(ChatColor.YELLOW + "Day " + day.day()
                + " 압박 90초 생존 — 잔존 적/미처리 예산의 보상은 해결 전까지 보류됩니다.");
    }

    private void tickResidualEncounters() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) return;
        for (RunSnapshot.EncounterState encounter : run.encounters.values()) {
            if (!"RESIDUAL".equals(encounter.state) || encounter.day >= run.day) continue;
            String encounterId = encounter.encounterId;
            if (encounter.pendingWaveEndIndex > encounter.pendingWaveFromIndex) {
                if (!"PRESSURE".equals(run.seasonDay.state)) continue;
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
                if ("PRESSURE".equals(run.seasonDay.state)) {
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
            boolean committed = runs.commitOnce("residual-reward:day" + day.day(), "PRESSURE_RESIDUAL_RESOLVED",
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
                    : scheduledEncounterLocation(pressureAnchor, encounter.pressureMode,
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
            if (encounter.defeatedSpawnSlots.contains(index)) {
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
                    if (day.day() == 50) run.finalObjective.state = "AVAILABLE";
                });
        if (!committed) return;
        runs.broadcast(day.day() == 50 ? ChatColor.LIGHT_PURPLE
                + "Day 50 일일 압박 해소 — 인류 재건을 위한 첫 신호를 활성화할 수 있습니다."
                : ChatColor.GREEN + "Day " + day.day() + " 사건 해결");
        telemetry.event(runs.current().orElseThrow().runId, "DAY_RESOLVED", "{\"day\":" + day.day() + "}");
    }

    private void tickBossDay(RunSnapshot snapshot, ProductionContentCatalog.DayEntry day) {
        if (snapshot.boss == null || !snapshot.boss.rewardCommitted) return;
        if (!growth.partyAugmentSelected()) {
            growth.startPartyVoteWhenReady();
            return;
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

    private Location encounterLocation(Player anchor, int index, int count) {
        double angle = Math.PI * 2.0 * index / Math.max(1, count);
        int radius = plugin.getConfig().getInt("season.spawn-radius",
                plugin.getConfig().getInt("prototype.spawn-radius", 10));
        Location result = anchor.getLocation().clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
        result.setY(result.getWorld().getHighestBlockYAt(result) + 1.0);
        return result;
    }

    private Location scheduledEncounterLocation(Location anchor, String mode, int index, int count, int waveIndex,
                                                Set<String> usedSpawnBlocks) {
        double sector = Math.PI / 4.0 + waveIndex * Math.PI / 2.0;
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
        for (int radius : radii) {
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
        if (result == null) throw new IllegalArgumentException("Unknown Season 1 Day " + day);
        return result;
    }
}
