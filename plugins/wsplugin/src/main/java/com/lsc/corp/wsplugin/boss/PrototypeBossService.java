package com.lsc.corp.wsplugin.boss;

import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.LootService;
import com.lsc.corp.wsplugin.entity.EntityPresentationService;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class PrototypeBossService implements Listener, CombatService.BossDamageHandler {
    private final JavaPlugin plugin;
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final CombatService combat;
    private final GrowthService growth;
    private final LootService loot;
    private final TelemetryService telemetry;
    private final NamespacedKey bossInstanceKey;
    private final NamespacedKey echoInstanceKey;
    private final NamespacedKey overloadCoreOwnerKey;
    private final NamespacedKey overloadCoreIndexKey;
    private final NamespacedKey overloadCoreHpKey;
    private final NamespacedKey overloadCoreBreakKey;
    private BossBar healthBar;
    private long nextPatternAtTick;
    private long channelEndsAtTick;
    private boolean cooperationChannelActive;
    private EntityPresentationService entityPresentations;
    private ArenaDeploymentService arenaDeployment;

    public PrototypeBossService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                                CombatService combat, GrowthService growth, LootService loot,
                                TelemetryService telemetry) {
        this.plugin = plugin;
        this.runs = runs;
        this.production = production;
        this.combat = combat;
        this.growth = growth;
        this.loot = loot;
        this.telemetry = telemetry;
        this.bossInstanceKey = new NamespacedKey(plugin, "boss_instance_id");
        this.echoInstanceKey = new NamespacedKey(plugin, "boss_echo_instance_id");
        this.overloadCoreOwnerKey = new NamespacedKey(plugin, "boss_overload_core_owner");
        this.overloadCoreIndexKey = new NamespacedKey(plugin, "boss_overload_core_index");
        this.overloadCoreHpKey = new NamespacedKey(plugin, "boss_overload_core_hp");
        this.overloadCoreBreakKey = new NamespacedKey(plugin, "boss_overload_core_break");
    }

    public void setEntityPresentations(EntityPresentationService presentations) {
        this.entityPresentations = Objects.requireNonNull(presentations);
    }

    public void setArenaDeployment(ArenaDeploymentService deployment) {
        this.arenaDeployment = java.util.Objects.requireNonNull(deployment);
    }

    void rollbackDeployment(String manifestId, String transactionId) {
        RunSnapshot.BossState failed = runs.current().map(run -> run.boss).orElse(null);
        if (failed != null && transactionId.equals(failed.callTransactionId) && "SPAWNING".equals(failed.state)) {
            findBossInstances(failed.instanceId).forEach(this::removeBossEntity);
            runs.mutateAtomically(run -> run.boss = null);
        }
        if (arenaDeployment != null) arenaDeployment.retire(manifestId);
    }

    void prepareDeploymentResume(String manifestId, Runnable ready, java.util.function.Consumer<Throwable> failed) {
        if (arenaDeployment == null || !runs.current().orElseThrow().arenaDeployments.containsKey(manifestId)) ready.run();
        else arenaDeployment.prepareResume(manifestId, ready, failed);
    }

    public LivingEntity spawn() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        ProductionContentCatalog.DayEntry day = production.daysByNumber().get(snapshot.day);
        if (!"RUNNING".equals(snapshot.state) || day == null || !day.bossDay()) {
            throw new IllegalStateException("An active Season 1 boss Day is required");
        }
        if (snapshot.boss != null && (Set.of("SPAWNING", "ACTIVE").contains(snapshot.boss.state)
                || snapshot.boss.rewardCommitted)) {
            throw new IllegalStateException("The Day boss is already active or completed");
        }
        ProductionContentCatalog.BossEntry definition = definition(day.bossId());
        Player anchor = runs.onlineMembers().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No online member"));
        Location location = safeSpawn(anchor.getLocation().clone()
                .add(anchor.getLocation().getDirection().setY(0).normalize().multiply(10)));
        return reserveAndMaterialize(definition, location, null, null);
    }

    public LivingEntity spawnFromCall(RunSnapshot.ArenaManifestState manifest, String transactionId) {
        if (manifest == null || transactionId == null || transactionId.isBlank()
                || !transactionId.equals(manifest.callTransactionId)
                || !Set.of("RESERVED", "ACTIVE").contains(manifest.state)) {
            throw new IllegalStateException("유효한 예약 상태의 전장 Manifest가 필요합니다.");
        }
        RunSnapshot snapshot = runs.current().orElseThrow();
        ProductionContentCatalog.DayEntry day = production.daysByNumber().get(snapshot.day);
        if (!"RUNNING".equals(snapshot.state) || day == null || !day.bossDay()
                || !manifest.bossId.equals(day.bossId())) {
            throw new IllegalStateException("현재 보스 Day와 전장 Manifest가 일치하지 않습니다.");
        }
        org.bukkit.World world = Bukkit.getWorld(manifest.world);
        if (world == null) throw new IllegalStateException("보스 전장 월드를 불러올 수 없습니다: " + manifest.world);
        if (snapshot.arenaDeployments.containsKey(manifest.manifestId)) {
            if (arenaDeployment == null) throw new IllegalStateException("Arena deployment is not wired");
            arenaDeployment.activate(manifest.manifestId);
        }
        return reserveAndMaterialize(definition(manifest.bossId),
                new Location(world, manifest.x, manifest.y, manifest.z), manifest.manifestId, transactionId);
    }

    private LivingEntity reserveAndMaterialize(ProductionContentCatalog.BossEntry definition, Location location,
                                                String manifestId, String transactionId) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (snapshot.boss != null && snapshot.boss.rewardCommitted) {
            throw new IllegalStateException("이 Day의 보스 보상은 이미 완료되었습니다.");
        }
        if (snapshot.boss != null && Set.of("SPAWNING", "ACTIVE").contains(snapshot.boss.state)) {
            if (transactionId != null && transactionId.equals(snapshot.boss.callTransactionId)) {
                return materializeReservedBoss(definition, snapshot.boss);
            }
            throw new IllegalStateException("다른 보스 인스턴스가 이미 활성 상태입니다.");
        }
        int players = Math.max(1, runs.effectivePartySize());
        double hpMultiplier = switch (players) { case 1 -> 0.72; case 3 -> 1.32; case 4 -> 1.60; default -> 1.0; };
        double breakMultiplier = switch (players) { case 1 -> 0.75; case 3 -> 1.25; case 4 -> 1.50; default -> 1.0; };
        double maxHp = definition.baseHp() * hpMultiplier;
        double maxBreak = definition.breakMax() * breakMultiplier;
        String instanceId = transactionId == null ? "boss-admin:" + UUID.randomUUID()
                : "boss:" + transactionId;
        String spawnKey = transactionId == null ? "boss-spawn:day" + snapshot.day : "boss-spawn:" + transactionId;
        boolean reserved = runs.commitOnceAtomically(spawnKey, "BOSS_SPAWN_RESERVED",
                "{\"bossId\":\"" + definition.id() + "\",\"players\":" + players + "}", run -> {
                    RunSnapshot.BossState state = new RunSnapshot.BossState();
                    state.instanceId = instanceId;
                    state.arenaManifestId = manifestId;
                    state.callTransactionId = transactionId;
                    state.bossId = definition.id();
                    state.state = "SPAWNING";
                    state.world = location.getWorld().getName();
                    state.x = location.getX();
                    state.y = location.getY();
                    state.z = location.getZ();
                    state.hp = maxHp;
                    state.maxHp = maxHp;
                    state.breakMax = maxBreak;
                    run.boss = state;
                    run.seasonDay.state = "PRESSURE";
                    run.seasonDay.pressureStartedAtEpochMs = runs.clockNowMillis();
                });
        RunSnapshot.BossState state = runs.current().orElseThrow().boss;
        if (!reserved && (state == null || !instanceId.equals(state.instanceId))) {
            throw new IllegalStateException("보스 생성 예약 키가 다른 인스턴스에 사용됐습니다.");
        }
        LivingEntity entity = materializeReservedBoss(definition, state);
        createHealthBar(entity, definition);
        nextPatternAtTick = runs.clockTick() + Math.max(40L, definition.telegraphTicks() + 20L);
        runs.broadcast(ChatColor.DARK_RED + "[Day " + snapshot.day + "] " + definition.name()
                + " 출현 — 전조, 브레이크, 협동 중단을 준비하세요.");
        return entity;
    }

    private LivingEntity materializeReservedBoss(ProductionContentCatalog.BossEntry definition,
                                                  RunSnapshot.BossState state) {
        List<LivingEntity> matches = findBossInstances(state.instanceId);
        LivingEntity entity;
        if (matches.isEmpty()) {
            org.bukkit.World world = Bukkit.getWorld(state.world);
            if (world == null) throw new IllegalStateException("Cannot restore boss world " + state.world);
            entity = spawnEntity(definition, new Location(world, state.x, state.y, state.z));
            entity.getPersistentDataContainer().set(bossInstanceKey, PersistentDataType.STRING, state.instanceId);
        } else {
            entity = matches.getFirst();
            matches.stream().skip(1).forEach(Entity::remove);
        }
        combat.tagCombatEntity(entity, definition.id(), state.hp, definition.defence(), state.breakMax);
        initializeVanillaHealth(entity);
        String entityUuid = entity.getUniqueId().toString();
        runs.mutateAtomically(run -> {
            run.boss.entityUuid = entityUuid;
            run.boss.state = "ACTIVE";
            run.boss.x = entity.getLocation().getX();
            run.boss.y = entity.getLocation().getY();
            run.boss.z = entity.getLocation().getZ();
            if (run.bossCallTransaction != null
                    && run.boss.callTransactionId != null
                    && run.boss.callTransactionId.equals(run.bossCallTransaction.transactionId)) {
                run.bossCallTransaction.state = "SPAWNED";
                run.bossCallTransaction.bossInstanceId = run.boss.instanceId;
                run.bossCallTransaction.spawnedAtEpochMs = runs.clockNowMillis();
            }
        });
        return entity;
    }

    public void restore() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.boss == null
                || !Set.of("SPAWNING", "ACTIVE").contains(snapshot.boss.state)) return;
        ProductionContentCatalog.BossEntry definition = definition(snapshot.boss.bossId);
        if ("SPAWNING".equals(snapshot.boss.state)) {
            RunSnapshot.ArenaDeploymentState field = snapshot.arenaDeployments.get(snapshot.boss.arenaManifestId);
            if (field != null && !"ACTIVE".equals(field.state)) return;
            LivingEntity entity = materializeReservedBoss(definition, snapshot.boss);
            createHealthBar(entity, definition);
            return;
        }
        Entity existing = findEntity(snapshot.boss.entityUuid);
        if (existing instanceof LivingEntity living) {
            beginResumeSync(living);
            createHealthBar(living, definition);
            restoreCooperationChannel(living, snapshot.boss);
            return;
        }
        org.bukkit.World world = Bukkit.getWorld(snapshot.boss.world);
        if (world == null) throw new IllegalStateException("Cannot restore boss world " + snapshot.boss.world);
        LivingEntity entity = materializeReservedBoss(definition, snapshot.boss);
        beginResumeSync(entity);
        createHealthBar(entity, definition);
        restoreCooperationChannel(entity, runs.current().orElseThrow().boss);
        nextPatternAtTick = runs.clockTick() + Math.max(40L, definition.telegraphTicks() + 20L);
    }

    public void tick() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && snapshot.boss != null && "DEFEATED".equals(snapshot.boss.state)
                && !snapshot.boss.rewardCommitted) {
            settleRewards(snapshot.day, definition(snapshot.boss.bossId));
            return;
        }
        if (snapshot == null || snapshot.boss == null || !"ACTIVE".equals(snapshot.boss.state)) return;
        Entity found = findEntity(snapshot.boss.entityUuid);
        if (!(found instanceof LivingEntity entity) || !entity.isValid()) {
            restore();
            return;
        }
        ProductionContentCatalog.BossEntry definition = definition(snapshot.boss.bossId);
        updateHealthBar(snapshot.boss, definition);
        recoverArenaPosition(entity, snapshot);
        long now = runs.clockNowMillis();
        if (now < snapshot.boss.resumeSyncUntilEpochMs || now < snapshot.boss.phaseTransitionUntilEpochMs) {
            entity.setAI(false);
            return;
        }
        if (!cooperationChannelActive && !entity.hasAI()) entity.setAI(true);
        if (cooperationChannelActive) {
            resolveCooperationChannel(entity, definition);
            return;
        }
        if (runs.clockTick() >= nextPatternAtTick) executeNextPattern(entity, definition, snapshot.boss);
    }

    @Override
    public void damage(Player attacker, LivingEntity entity, double damage, double breakDamage, String executionId) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (entity.getPersistentDataContainer().has(overloadCoreOwnerKey, PersistentDataType.STRING)) {
            damageOverloadCore(attacker, entity, damage, breakDamage, executionId);
            return;
        }
        if (snapshot.boss == null || !entity.getUniqueId().toString().equals(snapshot.boss.entityUuid)) return;
        long now = runs.clockNowMillis();
        if (now < snapshot.boss.resumeSyncUntilEpochMs || now < snapshot.boss.phaseTransitionUntilEpochMs) return;
        boolean committed = runs.commitOnce("boss-hit:" + executionId, "BOSS_DAMAGE_COMMITTED",
                "{\"damage\":" + round(damage) + ",\"break\":" + round(breakDamage) + "}", run -> {
                    run.boss.hp = Math.max(0.0, run.boss.hp - damage);
                    run.boss.x = entity.getLocation().getX();
                    run.boss.y = entity.getLocation().getY();
                    run.boss.z = entity.getLocation().getZ();
                });
        if (!committed) return;
        combat.applyBreak(entity, breakDamage);
        runs.mutate(run -> run.boss.breakCurrent = combat.currentBreak(entity));
        RunSnapshot.BossState state = runs.current().orElseThrow().boss;
        if (state.hp <= 0.0) {
            defeat(entity);
        } else if (state.phase == 1 && state.hp / state.maxHp <= 0.70) {
            enterPhaseTwo(entity, definition(state.bossId));
        } else if (state.phase == 2 && state.hp / state.maxHp <= 0.35) {
            enterPhaseThree(entity, definition(state.bossId));
        } else if (state.phase == 3 && state.hp / state.maxHp <= 0.10 && !state.finalPulseExecuted) {
            executeFinalPulse(entity, definition(state.bossId), state);
        }
    }

    @EventHandler
    public void onBossInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !cooperationChannelActive
                || !runs.isRunningMember(event.getPlayer())) return;
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.boss == null
                || !event.getRightClicked().getUniqueId().toString().equals(snapshot.boss.entityUuid)) return;
        if (!"B10-ANCHOR_SIPHON".equals(snapshot.boss.activePatternId)) return;
        RunSnapshot.ArenaDeploymentState field = activeField(snapshot);
        if (field != null && "ARENA-02".equals(field.variant)) return;
        event.setCancelled(true);
        runs.mutate(run -> run.boss.channelParticipants.add(event.getPlayer().getUniqueId().toString()));
        ActionBarService.notice(event.getPlayer(), Component.text("공명 고정 참여 완료", NamedTextColor.GREEN), 40);
    }

    @EventHandler
    public void onArenaInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null
                || !event.getAction().isRightClick() || !runs.isRunningMember(event.getPlayer())) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.boss == null || !"ACTIVE".equals(run.boss.state)) return;
        RunSnapshot.ArenaDeploymentState field = activeField(run);
        RunSnapshot.ArenaBlockState feature = ArenaDeploymentService.feature(field, event.getClickedBlock());
        if (feature == null) return;
        String role = feature.role;
        if ("ARENA-05".equals(field.variant) && Set.of("RIFT_0", "RIFT_1").contains(role)) {
            if (field.usedFeatures.stream().anyMatch(value -> value.startsWith("RIFT_"))) return;
            runs.mutateAtomically(next -> next.arenaDeployments.get(field.id).usedFeatures.add(role));
            arenaDeployment.removeFeature(field.id, role);
            runs.broadcast(ChatColor.GREEN + "균열 하나를 봉합했습니다. 남은 균열로 공명이 모입니다.");
        } else if (cooperationChannelActive && (role.startsWith("SIGNAL_")
                && "B10-ANCHOR_SIPHON".equals(run.boss.activePatternId)
                || role.startsWith("INTERRUPT_") && interruptionPattern(run.boss.activePatternId))) {
            if (run.boss.channelParticipants.contains(role)) return;
            runs.mutateAtomically(next -> next.boss.channelParticipants.add(role));
            event.getPlayer().sendMessage(ChatColor.AQUA + "전장 말뚝 " + (run.boss.channelParticipants.size() + 1) + "/3");
        }
    }

    private static boolean interruptionPattern(String pattern) {
        return pattern != null && Set.of("B40-RESONANCE_CHANNEL", "B40-ALTERNATE_CHANNEL", "B40-HALF_COLLAPSE").contains(pattern);
    }

    private static RunSnapshot.ArenaDeploymentState activeField(RunSnapshot run) {
        if (run.boss == null || run.boss.arenaManifestId == null) return null;
        RunSnapshot.ArenaDeploymentState field = run.arenaDeployments.get(run.boss.arenaManifestId);
        return field != null && "ACTIVE".equals(field.state) ? field : null;
    }

    @EventHandler
    public void onEchoDeath(EntityDeathEvent event) {
        if (!event.getEntity().getPersistentDataContainer().has(echoInstanceKey, PersistentDataType.STRING)) return;
        if (entityPresentations != null) entityPresentations.remove(event.getEntity());
        event.getDrops().clear();
        event.setDroppedExp(0);
    }

    @EventHandler
    public void onBossEntityLoad(EntitiesLoadEvent event) {
        if (entityPresentations == null || runs.current().map(run -> run.boss).isEmpty()) return;
        List<LivingEntity> living = event.getEntities().stream()
                .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList();
        if (living.isEmpty()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            RunSnapshot.BossState state = runs.current().map(run -> run.boss).orElse(null);
            if (state == null || !"ACTIVE".equals(state.state)) return;
            for (LivingEntity entity : living) {
                if (!entity.isValid() || entity.isDead()) continue;
                if (entity.getUniqueId().toString().equals(state.entityUuid)) {
                    entityPresentations.attach(entity, state.bossId);
                } else if ("BOSS-D10".equals(state.bossId)) {
                    attachExistingDay10Child(entity, state);
                }
            }
        });
    }

    public void forcePhaseTwoForTest() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!runs.isTestRun() || snapshot.boss == null || !"ACTIVE".equals(snapshot.boss.state)) {
            throw new IllegalStateException("An active Test Lab boss is required");
        }
        Entity found = findEntity(snapshot.boss.entityUuid);
        if (!(found instanceof LivingEntity entity)) throw new IllegalStateException("Test boss entity is not loaded");
        if (snapshot.boss.phase < 2) enterPhaseTwo(entity, definition(snapshot.boss.bossId));
    }

    public void simulateCooperationForTest(int contributors) {
        if (!runs.isTestRun() || contributors < 0 || contributors > 4) {
            throw new IllegalArgumentException("Test contributors must be 0 to 4");
        }
        runs.mutate(run -> {
            if (run.boss == null || !"ACTIVE".equals(run.boss.state)) {
                throw new IllegalStateException("An active Test Lab boss is required");
            }
            run.boss.channelParticipants.removeIf(value -> value.startsWith("virtual-test-"));
            for (int index = 1; index <= contributors; index++) {
                run.boss.channelParticipants.add("virtual-test-" + index);
            }
        });
    }

    public void forcePatternForTest() {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (!runs.isTestRun() || snapshot.boss == null || !"ACTIVE".equals(snapshot.boss.state)) {
            throw new IllegalStateException("An active Test Lab boss is required");
        }
        Entity found = findEntity(snapshot.boss.entityUuid);
        if (!(found instanceof LivingEntity entity)) throw new IllegalStateException("Test boss entity is not loaded");
        executeNextPattern(entity, definition(snapshot.boss.bossId), snapshot.boss);
    }

    public void cleanup() {
        cooperationChannelActive = false;
        if (healthBar != null) {
            healthBar.removeAll();
            healthBar = null;
        }
    }

    private void enterPhaseTwo(LivingEntity entity, ProductionContentCatalog.BossEntry definition) {
        long transitionEnds = runs.clockNowMillis() + BossPatternPolicy.PHASE_TRANSITION_MILLIS;
        runs.mutate(run -> {
            run.boss.phase = 2;
            run.boss.channelParticipants.clear();
            run.boss.activePatternId = "";
            run.boss.phaseTransitionUntilEpochMs = transitionEnds;
        });
        entity.setCustomName(ChatColor.DARK_PURPLE + definition.name() + ChatColor.GRAY + " [P2 적응]");
        entity.setAI(false);
        cooperationChannelActive = false;
        playPhasePresentation(entity, definition.id());
        runs.broadcast(ChatColor.LIGHT_PURPLE + "[보스 P2] 갑피 적응 — 2.5초 동안 위치를 재정비하세요.");
        for (Player player : runs.onlineMembers()) {
            player.sendTitle(ChatColor.LIGHT_PURPLE + "갑피 적응",
                    ChatColor.WHITE + "2.5초 전환 · 공격 불가", 5, 40, 5);
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 0.65f);
        }
        nextPatternAtTick = runs.clockTick() + 50L;
    }

    private void resolveCooperationChannel(LivingEntity entity, ProductionContentCatalog.BossEntry definition) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        RunSnapshot.BossState state = snapshot.boss;
        boolean coreOverload = "B10-CORE_OVERLOAD".equals(state.activePatternId);
        boolean interruption = interruptionPattern(state.activePatternId);
        RunSnapshot.ArenaDeploymentState field = activeField(snapshot);
        int required = coreOverload || interruption || field != null && "ARENA-02".equals(field.variant) ? 3
                : Math.min(2, Math.max(1, runs.effectivePartySize()));
        double cooperationBreak = interruption ? 2_800.0 : coreOverload ? 2_400.0 : 600.0;
        if (state.channelParticipants.size() >= required) {
            cooperationChannelActive = false;
            entity.setAI(true);
            combat.applyBreak(entity, cooperationBreak);
            runs.mutate(run -> {
                run.boss.phaseTwoChannelResolved = true;
                run.boss.breakCurrent = combat.currentBreak(entity);
                run.boss.activePatternId = "";
                run.boss.activePatternEndsAtEpochMs = 0L;
            });
            removeOverloadCores(state.instanceId);
            runs.broadcast(ChatColor.GREEN + "협동 중단 성공 — 고정 브레이크 +" + (int) cooperationBreak);
            nextPatternAtTick = runs.clockTick() + 80L;
            return;
        }
        if (runs.clockNowMillis() < state.activePatternEndsAtEpochMs) return;
        cooperationChannelActive = false;
        entity.setAI(true);
        runs.mutate(run -> {
            run.boss.phaseTwoChannelResolved = true;
            run.boss.activePatternId = "";
            run.boss.activePatternEndsAtEpochMs = 0L;
        });
        removeOverloadCores(state.instanceId);
        runs.broadcast(ChatColor.RED + "협동 중단 실패 — " + (coreOverload ? "핵 과부하" : "공명 파동"));
        double failureDamage = coreOverload ? 220.0 : 180.0;
        for (Player player : activePlayers()) if (player.getWorld().equals(entity.getWorld())) {
            combat.damagePlayerFromPattern(entity, player, failureDamage);
        }
        nextPatternAtTick = runs.clockTick() + 80L;
    }

    private void enterPhaseThree(LivingEntity entity, ProductionContentCatalog.BossEntry definition) {
        RunSnapshot.BossState prior = runs.current().orElseThrow().boss;
        cooperationChannelActive = false;
        removeOverloadCores(prior.instanceId);
        removeEchoes(prior.instanceId);
        entity.setAI(false);
        combat.setCombatEntityNumber(entity, "break", 0.0);
        long transitionEnds = runs.clockNowMillis() + BossPatternPolicy.PHASE_TRANSITION_MILLIS;
        runs.mutate(run -> {
            run.boss.phase = 3;
            run.boss.breakCurrent = 0.0;
            run.boss.activePatternId = "";
            run.boss.phaseTransitionUntilEpochMs = transitionEnds;
        });
        entity.setCustomName(ChatColor.DARK_RED + definition.name() + ChatColor.GRAY + " [P3 과부하]");
        playPhasePresentation(entity, definition.id());
        runs.broadcast(ChatColor.DARK_RED + "[보스 P3] 최종 패턴 풀 진입 — 위치 교대와 브레이크 집중");
        nextPatternAtTick = runs.clockTick() + 50L;
    }

    private void playPhasePresentation(LivingEntity entity, String bossId) {
        if (entityPresentations == null) return;
        switch (bossId) {
            case "BOSS-D20", "BOSS-D30" -> entityPresentations.play(entity, bossId, "phase_transition");
            case "BOSS-D40" -> entityPresentations.play(entity, bossId, "phase_armor_reconfigure");
            default -> { }
        }
    }

    private void restoreCooperationChannel(LivingEntity entity, RunSnapshot.BossState state) {
        if (!("B10-ANCHOR_SIPHON".equals(state.activePatternId) || "B10-CORE_OVERLOAD".equals(state.activePatternId)
                || interruptionPattern(state.activePatternId))
                || state.activePatternEndsAtEpochMs <= runs.clockNowMillis()) return;
        entity.setAI(false);
        cooperationChannelActive = true;
        if ("B10-CORE_OVERLOAD".equals(state.activePatternId)) restoreOverloadCores(entity, state);
        runs.broadcast(ChatColor.LIGHT_PURPLE + "[복구] 중단된 협동 패턴을 남은 시간부터 재개합니다.");
    }

    private void executeNextPattern(LivingEntity entity, ProductionContentCatalog.BossEntry definition,
                                    RunSnapshot.BossState state) {
        ProductionContentCatalog.ActionBundleEntry bundle = production.actionBundlesById().get(definition.actionBundleId());
        if (bundle == null || bundle.actions().isEmpty()) throw new IllegalStateException("Missing boss actions " + definition.id());
        int phaseOffset = Math.max(0, Math.min(2, state.phase - 1)) * 4;
        int phaseSize = state.phase == 3 ? 3 : Math.min(4, bundle.actions().size() - phaseOffset);
        ProductionContentCatalog.ActionEntry action = bundle.actions().get(phaseOffset
                + (int) Math.floorMod(state.patternSequence, phaseSize));
        runs.mutate(run -> run.boss.patternSequence++);
        executePattern(entity, definition, action);
        nextPatternAtTick = runs.clockTick() + Math.max(40L, action.cooldownTicks());
    }

    private void executePattern(LivingEntity entity, ProductionContentCatalog.BossEntry definition,
                                ProductionContentCatalog.ActionEntry action) {
        if (entityPresentations != null) entityPresentations.telegraph(entity, definition.id(), action.id());
        telegraph(entity, action);
        switch (action.id()) {
            case "B10-SWIPE" -> scheduleCone(entity, action, 130.0, 5.0);
            case "B10-CHARGE" -> scheduleLine(entity, action, 18.0, BossPatternPolicy.LINE_HALF_WIDTH, 0.0);
            case "B10-PULSE_MARK" -> scheduleTargetPulse(entity, action);
            case "B10-SHARD_VOLLEY" -> scheduleShardVolley(entity, action);
            case "B10-ANCHOR_SIPHON" -> startCooperationPattern(entity, action, false);
            case "B10-SPLIT_LANCE" -> scheduleSplitLance(entity, action);
            case "B10-ECHO_CALL" -> scheduleEchoCall(entity, action);
            case "B10-ADAPTIVE_CRASH" -> scheduleCone(entity, action, 100.0, 7.0);
            case "B10-TRIPLE_PURSUIT" -> scheduleTriplePursuit(entity, action);
            case "B10-COLLAPSE_RING" -> scheduleCollapseRing(entity, action);
            case "B10-CORE_OVERLOAD" -> startCooperationPattern(entity, action, true);
            case "B10-FINAL_PULSE" -> scheduleFinalQuadrants(entity, action);
            case "B20-SILENCE_CHORUS", "B20-NEURAL_FAN" -> scheduleMovingSafety(entity, action);
            case "B20-GRAFT_CULTURE" -> scheduleGrafts(entity, action);
            case "B30-TRIPLE_RIFT", "B30-RIFT_SPORE" -> scheduleFieldHazards(entity, action, "RIFT_", 5.0);
            case "B30-PURIFY_BACKFLOW" -> scheduleFieldHazards(entity, action, "POOL_", 4.0);
            case "B40-FRACTURE_SLAM" -> scheduleCoverWave(entity, action);
            case "B40-RESONANCE_CHANNEL", "B40-ALTERNATE_CHANNEL", "B40-HALF_COLLAPSE" -> {
                if (activeField(runs.current().orElseThrow()) != null) startCooperationPattern(entity, action, false);
                else scheduleRadius(entity, action, action.range());
            }
            default -> scheduleRadius(entity, action, action.range());
        }
    }

    private void telegraph(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        runs.broadcast(ChatColor.RED + "⚠ " + action.name() + " — 전조를 확인하세요.");
        entity.getWorld().spawnParticle(Particle.DUST_PLUME, entity.getLocation(), 18,
                Math.max(1.0, action.range()), 0.15, Math.max(1.0, action.range()), 0.0);
        int phase = runs.current().orElseThrow().boss.phase;
        for (Player player : activePlayers()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f,
                    phase == 1 ? 0.8f : phase == 2 ? 0.65f : 0.5f);
        }
    }

    private void scheduleCone(LivingEntity entity, ProductionContentCatalog.ActionEntry action,
                              double degrees, double range) {
        Location origin = entity.getLocation().clone();
        Vector facing = horizontal(entity.getLocation().getDirection());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            for (Player player : activePlayers()) {
                Location target = player.getLocation();
                if (sameWorld(origin, target) && BossPatternPolicy.inCone(origin.getX(), origin.getZ(),
                        facing.getX(), facing.getZ(), target.getX(), target.getZ(), range, degrees)) {
                    combat.damagePlayerFromPattern(entity, player, action.damage());
                }
            }
            impact(entity.getLocation());
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleLine(LivingEntity entity, ProductionContentCatalog.ActionEntry action,
                              double length, double halfWidth, double angleDegrees) {
        Location origin = entity.getLocation().clone();
        Vector direction = rotate(horizontal(entity.getLocation().getDirection()), angleDegrees);
        drawLine(origin, direction, length, Particle.ELECTRIC_SPARK);
        Bukkit.getScheduler().runTaskLater(plugin, () -> resolveLine(entity, action, origin, direction,
                length, halfWidth, 1.0), Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleTargetPulse(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Player target = nearestActive(entity.getLocation());
        if (target == null) return;
        Location center = target.getLocation().clone();
        drawRing(center, 5.0, Particle.END_ROD);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            for (Player player : activePlayers()) {
                if (sameWorld(center, player.getLocation())
                        && player.getLocation().distanceSquared(center) <= 25.0) {
                    combat.damagePlayerFromPattern(entity, player, action.damage());
                }
            }
            impact(center);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleShardVolley(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Location origin = entity.getLocation().clone();
        Vector facing = horizontal(entity.getLocation().getDirection());
        double[] angles = {-32.0, -16.0, 0.0, 16.0, 32.0};
        for (double angle : angles) {
            Vector lane = rotate(facing, angle);
            drawLine(origin, lane, 14.0, Particle.CRIT);
            if (entityPresentations != null && !lane.isZero()) {
                Location shard = origin.clone().add(lane.clone().multiply(1.5)).add(0.0, 0.8, 0.0);
                shard.setDirection(lane);
                entityPresentations.flash(shard, "ENT-B10-SHARD", "orient_and_release",
                        Math.max(1, action.telegraphTicks()));
            }
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            Map<UUID, Integer> hits = new HashMap<>();
            for (double angle : angles) {
                Vector lane = rotate(facing, angle);
                for (Player player : activePlayers()) {
                    int count = hits.getOrDefault(player.getUniqueId(), 0);
                    if (count >= 2 || !sameWorld(origin, player.getLocation())) continue;
                    Location target = player.getLocation();
                    if (BossPatternPolicy.inLine(origin.getX(), origin.getZ(), lane.getX(), lane.getZ(),
                            target.getX(), target.getZ(), 14.0, 0.85) && !blockedByCover(entity, player)) {
                        combat.damagePlayerFromPattern(entity, player, action.damage());
                        hits.put(player.getUniqueId(), count + 1);
                    }
                }
            }
            impact(origin);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void startCooperationPattern(LivingEntity entity, ProductionContentCatalog.ActionEntry action,
                                         boolean coreOverload) {
        cooperationChannelActive = true;
        entity.setAI(false);
        RunSnapshot.ArenaDeploymentState field = activeField(runs.current().orElseThrow());
        boolean useStakes = !coreOverload && field != null && ("ARENA-02".equals(field.variant)
                || interruptionPattern(action.id()));
        long duration = coreOverload ? 5_000L : useStakes && runs.effectivePartySize() == 1 ? 12_000L : 6_000L;
        long endsAt = runs.clockNowMillis() + duration;
        runs.mutate(run -> {
            run.boss.activePatternId = action.id();
            run.boss.activePatternEndsAtEpochMs = endsAt;
            run.boss.phaseTwoChannelResolved = false;
            run.boss.channelParticipants.clear();
        });
        int required = coreOverload ? 3
                : Math.min(2, Math.max(1, runs.effectivePartySize()));
        runs.broadcast(ChatColor.LIGHT_PURPLE + (coreOverload ? "[핵 과부하] " : "[닻 흡수] ")
                + (coreOverload ? "노출된 공명핵 3개를 공격해 파괴하세요."
                : useStakes ? "전장 말뚝 세 곳을 차례대로 우클릭하세요."
                : "보스를 우클릭해 " + required + "명이 공명을 끊으세요."));
        if (coreOverload) spawnOverloadCores(entity);
        channelEndsAtTick = runs.clockTick() + duration / 50L;
    }

    private void spawnOverloadCores(LivingEntity boss) {
        removeOverloadCores(runs.current().orElseThrow().boss.instanceId);
        for (int index = 0; index < 3; index++) spawnOverloadCore(boss, index);
    }

    private void restoreOverloadCores(LivingEntity boss, RunSnapshot.BossState state) {
        Set<Integer> existing = Bukkit.getWorlds().stream().flatMap(world -> world.getLivingEntities().stream())
                .filter(entity -> state.instanceId.equals(entity.getPersistentDataContainer()
                        .get(overloadCoreOwnerKey, PersistentDataType.STRING)))
                .map(entity -> entity.getPersistentDataContainer().get(overloadCoreIndexKey, PersistentDataType.INTEGER))
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        for (int index = 0; index < 3; index++) {
            if (!existing.contains(index) && !state.channelParticipants.contains("core:" + index)) {
                spawnOverloadCore(boss, index);
            }
        }
    }

    private void spawnOverloadCore(LivingEntity boss, int index) {
        double angle = Math.PI * 2.0 * index / 3.0;
        Location location = boss.getLocation().clone().add(Math.cos(angle) * 4.0, 0.5, Math.sin(angle) * 4.0);
        Slime core = (Slime) location.getWorld().spawnEntity(location, EntityType.SLIME);
        core.setSize(1);
        core.setAI(false);
        core.setRemoveWhenFarAway(false);
        core.setCustomName(ChatColor.LIGHT_PURPLE + "과부하 공명핵 " + (index + 1) + "/3");
        core.setCustomNameVisible(true);
        String owner = runs.current().orElseThrow().boss.instanceId;
        core.getPersistentDataContainer().set(overloadCoreOwnerKey, PersistentDataType.STRING, owner);
        core.getPersistentDataContainer().set(overloadCoreIndexKey, PersistentDataType.INTEGER, index);
        core.getPersistentDataContainer().set(overloadCoreHpKey, PersistentDataType.DOUBLE, 1_000.0);
        core.getPersistentDataContainer().set(overloadCoreBreakKey, PersistentDataType.DOUBLE, 0.0);
        combat.tagCombatEntity(core, "BOSS-D10-OVERLOAD-CORE", 1_000.0, 0.0, 800.0);
        if (entityPresentations != null) {
            entityPresentations.attach(core, "ENT-B10-CORE");
            entityPresentations.play(core, "ENT-B10-CORE", "overload_channel");
        }
        core.getWorld().spawnParticle(Particle.END_ROD, core.getLocation(), 20, 0.8, 0.8, 0.8, 0.04);
    }

    private void damageOverloadCore(Player attacker, LivingEntity core, double damage, double breakDamage,
                                    String executionId) {
        RunSnapshot snapshot = runs.current().orElse(null);
        String owner = core.getPersistentDataContainer().get(overloadCoreOwnerKey, PersistentDataType.STRING);
        Integer index = core.getPersistentDataContainer().get(overloadCoreIndexKey, PersistentDataType.INTEGER);
        if (snapshot == null || snapshot.boss == null || index == null || !snapshot.boss.instanceId.equals(owner)
                || !"B10-CORE_OVERLOAD".equals(snapshot.boss.activePatternId)
                || runs.clockNowMillis() < snapshot.boss.resumeSyncUntilEpochMs) return;
        if (!runs.commitOnce("boss-core-hit:" + executionId, "BOSS_OVERLOAD_CORE_HIT",
                "{\"core\":" + index + ",\"damage\":" + round(damage)
                        + ",\"break\":" + round(breakDamage) + "}", run -> { })) return;
        double hp = Math.max(0.0, core.getPersistentDataContainer()
                .getOrDefault(overloadCoreHpKey, PersistentDataType.DOUBLE, 1_000.0) - damage);
        double broken = Math.max(0.0, core.getPersistentDataContainer()
                .getOrDefault(overloadCoreBreakKey, PersistentDataType.DOUBLE, 0.0) + breakDamage);
        core.getPersistentDataContainer().set(overloadCoreHpKey, PersistentDataType.DOUBLE, hp);
        core.getPersistentDataContainer().set(overloadCoreBreakKey, PersistentDataType.DOUBLE, broken);
        core.setCustomName(ChatColor.LIGHT_PURPLE + "과부하 공명핵 " + (index + 1) + "/3 "
                + ChatColor.GREEN + Math.ceil(hp) + " HP");
        if (hp > 0.0 && broken < 800.0) return;
        boolean destroyed = runs.commitOnce("boss-core-destroyed:" + owner + ":" + index,
                "BOSS_OVERLOAD_CORE_DESTROYED", "{\"core\":" + index + ",\"player\":\""
                        + attacker.getUniqueId() + "\"}", run -> run.boss.channelParticipants.add("core:" + index));
        if (destroyed) {
            core.getWorld().playSound(core.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1.0f, 0.6f);
            core.getWorld().spawnParticle(Particle.EXPLOSION, core.getLocation(), 2, 0.3, 0.3, 0.3, 0.0);
            if (entityPresentations != null) {
                entityPresentations.flash(core.getLocation(), "ENT-B10-CORE", "overload_interrupted", 16);
            }
        }
        if (entityPresentations != null) entityPresentations.remove(core);
        core.remove();
    }

    private void removeOverloadCores(String instanceId) {
        if (instanceId == null) return;
        Bukkit.getWorlds().stream().flatMap(world -> world.getLivingEntities().stream())
                .filter(entity -> instanceId.equals(entity.getPersistentDataContainer()
                        .get(overloadCoreOwnerKey, PersistentDataType.STRING))).forEach(this::removeBossEntity);
    }

    private void removeEchoes(String instanceId) {
        if (instanceId == null) return;
        Bukkit.getWorlds().stream().flatMap(world -> world.getLivingEntities().stream())
                .filter(entity -> instanceId.equals(entity.getPersistentDataContainer()
                        .get(echoInstanceKey, PersistentDataType.STRING))).forEach(this::removeBossEntity);
    }

    private void removeBossEntity(Entity entity) {
        if (entityPresentations != null) entityPresentations.remove(entity);
        entity.remove();
    }

    private void scheduleSplitLance(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        int lanes = runs.effectivePartySize() >= 3 ? 3 : 2;
        double[] angles = lanes == 3 ? new double[]{-24.0, 0.0, 24.0} : new double[]{-18.0, 18.0};
        Location origin = entity.getLocation().clone();
        Vector facing = horizontal(entity.getLocation().getDirection());
        for (double angle : angles) drawLine(origin, rotate(facing, angle), 18.0, Particle.END_ROD);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            Set<UUID> hit = new java.util.HashSet<>();
            for (double angle : angles) {
                Vector lane = rotate(facing, angle);
                for (Player player : activePlayers()) {
                    if (hit.contains(player.getUniqueId()) || !sameWorld(origin, player.getLocation())) continue;
                    Location target = player.getLocation();
                    if (BossPatternPolicy.inLine(origin.getX(), origin.getZ(), lane.getX(), lane.getZ(),
                            target.getX(), target.getZ(), 18.0, 1.2)) {
                        combat.damagePlayerFromPattern(entity, player, action.damage());
                        hit.add(player.getUniqueId());
                    }
                }
            }
            impact(origin);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleEchoCall(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            Vector side = horizontal(entity.getLocation().getDirection()).rotateAroundY(Math.PI / 2.0);
            for (int sign : new int[]{-1, 1}) {
                Location spawn = safeSpawn(entity.getLocation().clone().add(side.clone().multiply(sign * 4.0)));
                LivingEntity echo = (LivingEntity) spawn.getWorld().spawnEntity(spawn, EntityType.ZOMBIE);
                echo.setCustomName(ChatColor.DARK_PURPLE + "공명 잔향 " + ChatColor.GRAY + "[보상 없음]");
                echo.setCustomNameVisible(true);
                echo.setRemoveWhenFarAway(false);
                echo.getPersistentDataContainer().set(echoInstanceKey, PersistentDataType.STRING,
                        runs.current().orElseThrow().boss.instanceId);
                if (entityPresentations != null) {
                    entityPresentations.attach(echo, "ENT-B10-ECHO");
                    entityPresentations.play(echo, "ENT-B10-ECHO", "manifest");
                }
            }
            entity.getWorld().playSound(entity.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1.0f, 0.8f);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleTriplePursuit(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Map<UUID, Integer> hitCounts = new HashMap<>();
        for (int repeat = 0; repeat < 3; repeat++) {
            int index = repeat;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!mayResolve(entity)) return;
                Player target = nearestActive(entity.getLocation());
                if (target == null) return;
                Location origin = entity.getLocation().clone();
                Vector direction = horizontal(target.getLocation().toVector().subtract(origin.toVector()));
                drawLine(origin, direction, 16.0, Particle.SONIC_BOOM);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!mayResolve(entity)) return;
                    for (Player player : activePlayers()) {
                        Location location = player.getLocation();
                        if (!sameWorld(origin, location) || !BossPatternPolicy.inLine(origin.getX(), origin.getZ(),
                                direction.getX(), direction.getZ(), location.getX(), location.getZ(),
                                16.0, 1.8)) continue;
                        int prior = hitCounts.getOrDefault(player.getUniqueId(), 0);
                        combat.damagePlayerFromPattern(entity, player, action.damage() * (prior == 0 ? 1.0 : 0.6));
                        hitCounts.put(player.getUniqueId(), prior + 1);
                    }
                    impact(origin);
                }, Math.max(1L, action.telegraphTicks()));
            }, index * 26L);
        }
    }

    private void scheduleCollapseRing(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Location center = arenaCenter(entity);
        for (int repeat = 0; repeat < 2; repeat++) {
            boolean damageOuter = repeat == 0;
            long delay = repeat * 36L;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                drawRing(center, 5.0, Particle.WITCH);
                drawRing(center, 11.0, Particle.WITCH);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!mayResolve(entity)) return;
                    for (Player player : activePlayers()) {
                        if (!sameWorld(center, player.getLocation())) continue;
                        double distance = Math.sqrt(player.getLocation().distanceSquared(center));
                        boolean hit = damageOuter ? distance >= 5.0 && distance <= 11.0 : distance < 5.0;
                        if (hit) combat.damagePlayerFromPattern(entity, player, action.damage());
                    }
                    impact(center);
                }, Math.max(1L, action.telegraphTicks()));
            }, delay);
        }
    }

    private void executeFinalPulse(LivingEntity entity, ProductionContentCatalog.BossEntry definition,
                                   RunSnapshot.BossState state) {
        ProductionContentCatalog.ActionBundleEntry bundle = production.actionBundlesById().get(definition.actionBundleId());
        ProductionContentCatalog.ActionEntry action = bundle.actions().stream()
                .filter(entry -> "B10-FINAL_PULSE".equals(entry.id())).findFirst().orElseThrow();
        runs.mutate(run -> run.boss.finalPulseExecuted = true);
        executePattern(entity, definition, action);
        nextPatternAtTick = runs.clockTick() + Math.max(80L, action.cooldownTicks());
    }

    private void scheduleFinalQuadrants(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        Location center = arenaCenter(entity);
        int safeQuadrant = (int) Math.floorMod(runs.current().orElseThrow().boss.patternSequence, 4L);
        runs.broadcast(ChatColor.GOLD + "최종 파동 — 밝게 표시되지 않은 한 구역만 안전합니다.");
        for (int quadrant = 0; quadrant < 4; quadrant++) {
            if (quadrant == safeQuadrant) continue;
            drawQuadrant(center, quadrant, Particle.FLAME);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            for (Player player : activePlayers()) {
                if (!sameWorld(center, player.getLocation())) continue;
                if (!BossPatternPolicy.inQuadrant(center.getX(), center.getZ(), player.getX(), player.getZ(),
                        safeQuadrant)) combat.damagePlayerFromPattern(entity, player, action.damage());
            }
            impact(center);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleRadius(LivingEntity entity, ProductionContentCatalog.ActionEntry action, double radius) {
        Location center = entity.getLocation().clone();
        drawRing(center, radius, Particle.DUST_PLUME);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            for (Player player : activePlayers()) {
                if (sameWorld(center, player.getLocation())
                        && player.getLocation().distanceSquared(center) <= radius * radius) {
                    combat.damagePlayerFromPattern(entity, player, action.damage());
                }
            }
            impact(center);
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleMovingSafety(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.ArenaDeploymentState field = activeField(run);
        List<Location> points = fieldPoints(field, entity, "SAFE_");
        if (points.size() < 2) {
            scheduleRadius(entity, action, action.range());
            return;
        }
        int from = Math.floorMod(run.boss.patternSequence, points.size());
        Location start = points.get(from), next = points.get((from + 1) % points.size());
        int ticks = Math.max(1, action.telegraphTicks());
        runs.broadcast(ChatColor.AQUA + "안전대 이동 " + start.getBlockX() + "," + start.getBlockZ()
                + " → " + next.getBlockX() + "," + next.getBlockZ());
        for (int pulse = 1; pulse <= 2; pulse++) {
            double progress = pulse / 2.0;
            Location safe = start.clone().add(next.toVector().subtract(start.toVector()).multiply(progress));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!mayResolve(entity)) return;
                Location center = arenaCenter(entity);
                for (Player player : activePlayers()) {
                    Location position = player.getLocation();
                    if (sameWorld(center, position) && position.distanceSquared(center) <= field.radius * field.radius
                            && position.distanceSquared(safe) > 25.0) {
                        combat.damagePlayerFromPattern(entity, player, action.damage() / 2.0);
                    }
                }
            }, Math.max(1L, (long) (ticks * progress)));
        }
    }

    private void scheduleFieldHazards(LivingEntity entity, ProductionContentCatalog.ActionEntry action,
                                      String role, double radius) {
        if (activeField(runs.current().orElseThrow()) == null) {
            scheduleRadius(entity, action, action.range());
            return;
        }
        runs.broadcast(ChatColor.RED + ("RIFT_".equals(role) ? "열린 균열" : "오염 웅덩이") + " 주변이 위험합니다.");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            List<Location> danger = fieldPoints(activeField(runs.current().orElseThrow()), entity, role);
            for (Player player : activePlayers()) {
                Location position = player.getLocation();
                if (danger.stream().anyMatch(point -> sameWorld(point, position)
                        && point.distanceSquared(position) <= radius * radius)) {
                    combat.damagePlayerFromPattern(entity, player, action.damage());
                }
            }
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleGrafts(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.ArenaDeploymentState field = activeField(run);
        if (field == null || field.spawnPoints.isEmpty()) {
            scheduleRadius(entity, action, action.range());
            return;
        }
        int sequence = Math.floorMod(run.boss.patternSequence, field.spawnPoints.size());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            World world = entity.getWorld();
            int present = (int) world.getLivingEntities().stream().filter(child -> run.boss.instanceId.equals(
                    child.getPersistentDataContainer().get(echoInstanceKey, PersistentDataType.STRING))).count();
            for (int index = 0; index < 2 - present; index++) {
                RunSnapshot.ArenaPosition position = field.spawnPoints.get((sequence + index) % field.spawnPoints.size());
                if (!world.isChunkLoaded(position.x() >> 4, position.z() >> 4)
                        || !world.getBlockAt(position.x(), position.y(), position.z()).isPassable()) continue;
                String enemy = "EN-D20-A0" + ((sequence + index) % 4 + 1);
                LivingEntity child = combat.spawnProductionEnemy(enemy,
                        new Location(world, position.x() + 0.5, position.y(), position.z() + 0.5), 1.0);
                child.getPersistentDataContainer().set(echoInstanceKey, PersistentDataType.STRING, run.boss.instanceId);
            }
        }, Math.max(1L, action.telegraphTicks()));
    }

    private void scheduleCoverWave(LivingEntity entity, ProductionContentCatalog.ActionEntry action) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.ArenaDeploymentState field = activeField(run);
        if (field == null || arenaDeployment == null) {
            scheduleRadius(entity, action, action.range());
            return;
        }
        int shown = Math.floorMod(run.boss.patternSequence, 2);
        if (arenaDeployment.restoreFeature(field.id, "COVER_" + shown)) {
            arenaDeployment.removeFeature(field.id, "COVER_" + (1 - shown));
            runs.broadcast(ChatColor.GOLD + "공진 차폐 위치가 바뀌었습니다.");
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!mayResolve(entity)) return;
            Location center = arenaCenter(entity);
            for (Player player : activePlayers()) {
                if (sameWorld(center, player.getLocation()) && player.getLocation().distanceSquared(center) <= 18 * 18
                        && !blockedByCover(entity, player)) combat.damagePlayerFromPattern(entity, player, action.damage());
            }
        }, Math.max(1L, action.telegraphTicks()));
    }

    private boolean blockedByCover(LivingEntity boss, Player target) {
        return activeField(runs.current().orElseThrow()) != null && !boss.hasLineOfSight(target);
    }

    private static List<Location> fieldPoints(RunSnapshot.ArenaDeploymentState field, LivingEntity entity, String role) {
        if (field == null || !field.world.equals(entity.getWorld().getName())) return List.of();
        return field.blocks.stream().filter(point -> point.enabled && point.role.startsWith(role)
                        && !field.usedFeatures.contains(point.role))
                .map(point -> new Location(entity.getWorld(), point.x + 0.5, point.y, point.z + 0.5)).toList();
    }

    private void resolveLine(LivingEntity entity, ProductionContentCatalog.ActionEntry action,
                             Location origin, Vector direction, double length, double halfWidth,
                             double damageMultiplier) {
        if (!mayResolve(entity)) return;
        for (Player player : activePlayers()) {
            Location target = player.getLocation();
            if (sameWorld(origin, target) && BossPatternPolicy.inLine(origin.getX(), origin.getZ(),
                    direction.getX(), direction.getZ(), target.getX(), target.getZ(), length, halfWidth)
                    && !blockedByCover(entity, player)) {
                combat.damagePlayerFromPattern(entity, player, action.damage() * damageMultiplier);
            }
        }
        impact(origin);
    }

    private void beginResumeSync(LivingEntity entity) {
        long until = runs.clockNowMillis() + BossPatternPolicy.RESUME_SYNC_MILLIS;
        entity.setAI(false);
        runs.mutate(run -> run.boss.resumeSyncUntilEpochMs = until);
        runs.broadcast(ChatColor.AQUA + "[보스 복구] 3초 위치 동기화 — 상호 공격이 잠시 차단됩니다.");
    }

    private void recoverArenaPosition(LivingEntity entity, RunSnapshot snapshot) {
        if (snapshot.arenaManifest == null || snapshot.boss.arenaManifestId == null
                || !snapshot.boss.arenaManifestId.equals(snapshot.arenaManifest.manifestId)
                || !snapshot.arenaManifest.world.equals(entity.getWorld().getName())) return;
        RunSnapshot.ArenaManifestState arena = snapshot.arenaManifest;
        Location location = entity.getLocation();
        if (!BossPatternPolicy.outsideRecoveryRadius(arena.x, arena.z, location.getX(), location.getZ(),
                Math.max(1, arena.recoveryRadius))) return;
        Location center = new Location(entity.getWorld(), arena.x, arena.y, arena.z);
        entity.teleport(center);
        runs.mutate(run -> {
            run.boss.x = center.getX();
            run.boss.y = center.getY();
            run.boss.z = center.getZ();
        });
        runs.broadcast(ChatColor.YELLOW + "공명 추적체가 전장 경계를 벗어나 중심으로 복구되었습니다.");
    }

    private Location arenaCenter(LivingEntity entity) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (snapshot.arenaManifest != null && snapshot.boss != null
                && snapshot.boss.arenaManifestId != null
                && snapshot.boss.arenaManifestId.equals(snapshot.arenaManifest.manifestId)
                && snapshot.arenaManifest.world.equals(entity.getWorld().getName())) {
            return new Location(entity.getWorld(), snapshot.arenaManifest.x,
                    snapshot.arenaManifest.y, snapshot.arenaManifest.z);
        }
        return entity.getLocation().clone();
    }

    private boolean mayResolve(LivingEntity entity) {
        RunSnapshot snapshot = runs.current().orElse(null);
        return entity.isValid() && snapshot != null && snapshot.boss != null
                && "ACTIVE".equals(snapshot.boss.state)
                && entity.getUniqueId().toString().equals(snapshot.boss.entityUuid)
                && runs.clockNowMillis() >= snapshot.boss.resumeSyncUntilEpochMs
                && runs.clockNowMillis() >= snapshot.boss.phaseTransitionUntilEpochMs;
    }

    private Player nearestActive(Location origin) {
        return activePlayers().stream().filter(player -> sameWorld(origin, player.getLocation()))
                .min(java.util.Comparator.comparingDouble(player -> player.getLocation().distanceSquared(origin)))
                .orElse(null);
    }

    private static Vector horizontal(Vector vector) {
        Vector result = vector.clone().setY(0.0);
        return result.lengthSquared() < 0.0001 ? new Vector(1.0, 0.0, 0.0) : result.normalize();
    }

    private static Vector rotate(Vector vector, double degrees) {
        return vector.clone().rotateAroundY(Math.toRadians(degrees));
    }

    private static boolean sameWorld(Location first, Location second) {
        return first.getWorld() != null && first.getWorld().equals(second.getWorld());
    }

    private void drawLine(Location origin, Vector direction, double length, Particle particle) {
        Vector normalized = horizontal(direction);
        for (double distance = 1.0; distance <= length; distance += 1.0) {
            origin.getWorld().spawnParticle(particle, origin.clone().add(normalized.clone().multiply(distance))
                    .add(0.0, 0.15, 0.0), 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void drawRing(Location center, double radius, Particle particle) {
        for (int step = 0; step < 32; step++) {
            double angle = Math.PI * 2.0 * step / 32.0;
            center.getWorld().spawnParticle(particle, center.clone().add(Math.cos(angle) * radius,
                    0.15, Math.sin(angle) * radius), 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void drawQuadrant(Location center, int quadrant, Particle particle) {
        double start = -Math.PI / 2.0 + quadrant * Math.PI / 2.0;
        for (double radius = 2.0; radius <= 12.0; radius += 2.0) {
            for (int step = 0; step <= 8; step++) {
                double angle = start + step * (Math.PI / 2.0) / 8.0;
                center.getWorld().spawnParticle(particle, center.clone().add(Math.cos(angle) * radius,
                        0.15, Math.sin(angle) * radius), 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private void impact(Location location) {
        location.getWorld().playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 0.7f);
        location.getWorld().spawnParticle(Particle.EXPLOSION, location, 2, 0.5, 0.2, 0.5, 0.0);
    }

    private void defeat(LivingEntity entity) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        int dayNumber = snapshot.day;
        ProductionContentCatalog.BossEntry definition = definition(snapshot.boss.bossId);
        removeOverloadCores(snapshot.boss.instanceId);
        removeEchoes(snapshot.boss.instanceId);
        removeBossEntity(entity);
        cleanup();
        if (arenaDeployment != null) arenaDeployment.retire(snapshot.boss.arenaManifestId);
        boolean committed = runs.commitOnceAtomically("boss-defeat:day" + dayNumber, "BOSS_DEFEATED",
                "{\"bossId\":\"" + definition.id() + "\"}", run -> {
                    run.boss.state = "DEFEATED";
                });
        if (!committed) return;
        settleRewards(dayNumber, definition);
    }

    private void settleRewards(int dayNumber, ProductionContentCatalog.BossEntry definition) {
        loot.rewardBoss("boss-day-" + dayNumber, definition, runs.onlineMembers());
        int defeatExperience = BossRewardPolicy.experience(dayNumber).defeatExperience();
        if (defeatExperience > 0) growth.awardEligibleSeasonExp(defeatExperience, "boss-day-" + dayNumber);
        boolean committed = runs.commitOnceAtomically("boss-reward:day" + dayNumber, "BOSS_REWARD_COMMITTED",
                "{\"bossId\":\"" + definition.id() + "\"}", run -> {
                    run.boss.rewardCommitted = true;
                    run.defeatedBossIds.add(definition.id());
                    if (run.arenaManifest != null && definition.id().equals(run.arenaManifest.bossId)) {
                        run.arenaManifest.state = "SETTLED";
                    }
                });
        if (!committed) return;
        runs.broadcast(ChatColor.GOLD + definition.name() + " 격파. 재건 증명과 부품이 정산되었습니다.");
        telemetry.event(runs.current().orElseThrow().runId, "BOSS_REWARD_COMMITTED",
                "{\"day\":" + dayNumber + "}");
    }

    private void createHealthBar(LivingEntity entity, ProductionContentCatalog.BossEntry definition) {
        cleanup();
        healthBar = Bukkit.createBossBar("Day " + definition.firstDay() + " — " + definition.name(),
                BarColor.RED, BarStyle.SEGMENTED_10);
        runs.onlineMembers().forEach(healthBar::addPlayer);
        healthBar.setVisible(true);
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && snapshot.boss != null) updateHealthBar(snapshot.boss, definition);
        if (entityPresentations != null) {
            entityPresentations.attach(entity, definition.id());
            if (snapshot != null && snapshot.boss != null
                    && "BOSS-D10".equals(definition.id()) && snapshot.boss.instanceId != null) {
                attachExistingDay10Children(entity, snapshot.boss);
            }
        }
    }

    private void attachExistingDay10Children(LivingEntity owner, RunSnapshot.BossState state) {
        for (LivingEntity child : owner.getWorld().getLivingEntities()) {
            if (child.isValid() && !child.isDead()) attachExistingDay10Child(child, state);
        }
    }

    private void attachExistingDay10Child(LivingEntity child, RunSnapshot.BossState state) {
        if (state.instanceId == null) return;
        var tags = child.getPersistentDataContainer();
        if (state.instanceId.equals(tags.get(echoInstanceKey, PersistentDataType.STRING))) {
            entityPresentations.attach(child, "ENT-B10-ECHO");
        } else if ("B10-CORE_OVERLOAD".equals(state.activePatternId)
                && state.activePatternEndsAtEpochMs > runs.clockNowMillis()
                && state.instanceId.equals(tags.get(overloadCoreOwnerKey, PersistentDataType.STRING))) {
            entityPresentations.attach(child, "ENT-B10-CORE");
        }
    }

    private void updateHealthBar(RunSnapshot.BossState state, ProductionContentCatalog.BossEntry definition) {
        if (healthBar == null) return;
        healthBar.setProgress(Math.max(0.0, Math.min(1.0, state.hp / state.maxHp)));
        healthBar.setTitle("Day " + definition.firstDay() + " — " + definition.name() + " P" + state.phase
                + "  " + Math.round(state.hp) + "/" + Math.round(state.maxHp));
    }

    private LivingEntity spawnEntity(ProductionContentCatalog.BossEntry definition, Location location) {
        EntityType type = EntityType.valueOf(definition.bukkitType());
        if (!type.isAlive()) throw new IllegalArgumentException("Boss entity type is not living " + type);
        LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, type);
        entity.setCustomName(ChatColor.DARK_RED + definition.name() + ChatColor.GRAY + " [P1]");
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);
        return entity;
    }

    private void initializeVanillaHealth(LivingEntity entity) {
        if (entity.getAttribute(Attribute.MAX_HEALTH) == null) return;
        entity.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40.0);
        entity.setHealth(40.0);
    }

    private ProductionContentCatalog.BossEntry definition(String id) {
        ProductionContentCatalog.BossEntry result = production.bossesById().get(id);
        if (result == null) throw new IllegalArgumentException("Unknown Season 1 boss " + id);
        return result;
    }

    private List<Player> activePlayers() {
        return runs.onlineMembers().stream().filter(player -> runs.playerState(player.getUniqueId())
                .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)).toList();
    }

    private Location safeSpawn(Location requested) {
        Location result = requested.clone();
        result.setY(requested.getWorld().getHighestBlockYAt(requested) + 1.0);
        return result;
    }

    private Entity findEntity(String uuid) {
        if (uuid == null) return null;
        UUID id = UUID.fromString(uuid);
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            Entity entity = world.getEntity(id);
            if (entity != null) return entity;
        }
        return null;
    }

    private List<LivingEntity> findBossInstances(String instanceId) {
        if (instanceId == null || instanceId.isBlank()) return List.of();
        return Bukkit.getWorlds().stream().flatMap(world -> world.getLivingEntities().stream())
                .filter(entity -> instanceId.equals(entity.getPersistentDataContainer()
                        .get(bossInstanceKey, PersistentDataType.STRING)))
                .sorted(java.util.Comparator.comparing(entity -> entity.getUniqueId().toString())).toList();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
