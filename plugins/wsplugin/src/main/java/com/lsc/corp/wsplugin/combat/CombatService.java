package com.lsc.corp.wsplugin.combat;

import com.lsc.corp.wsplugin.content.PrototypeContent;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.entity.EntityPresentationService;
import com.lsc.corp.wsplugin.facility.FacilityService;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.player.PlayerStatPolicy;
import com.lsc.corp.wsplugin.player.SkillLoadoutService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.PartyWipePolicy;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.status.StatusService;
import com.lsc.corp.wsplugin.status.StatusRuntimePolicy;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import com.lsc.corp.wsplugin.ui.HudTheme;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Consumer;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class CombatService implements Listener {
    private static final double PLAYER_HP_SCALE = 5.0;
    private static final double REVIVE_RANGE_SQUARED = 2.5 * 2.5;
    private final JavaPlugin plugin;
    private final RunService runs;
    private final PrototypeContent content;
    private final ProductionContentCatalog production;
    private final EquipmentService equipment;
    private final GrowthService growth;
    private final SkillLoadoutService skills;
    private final TelemetryService telemetry;
    private final StatusService statuses;
    private final SkillVfx skillVfx;
    private SwordSlashVfx swordSlashVfx;
    private EntityPresentationService entityPresentations;
    private final NamespacedKey enemyIdKey;
    private final NamespacedKey enemyRunIdKey;
    private final NamespacedKey pressureEncounterKey;
    private final NamespacedKey pressureSlotKey;
    private final NamespacedKey naturalOriginKey;
    private final NamespacedKey naturalSpawnDayKey;
    private final NamespacedKey enemyVariantKey;
    private final NamespacedKey enemyAugmentKey;
    private final NamespacedKey enemyMutationKey;
    private final NamespacedKey carapaceLastAxisKey;
    private final NamespacedKey carapaceHitsKey;
    private final NamespacedKey carapaceResistedAxisKey;
    private final NamespacedKey carapaceResistedUntilKey;
    private final NamespacedKey skitterReadyTickKey;
    private final NamespacedKey customHpKey;
    private final NamespacedKey customMaxHpKey;
    private final NamespacedKey defenceKey;
    private final NamespacedKey breakKey;
    private final NamespacedKey breakMaxKey;
    private final NamespacedKey groggyUntilKey;
    private final NamespacedKey attackDamageOverrideKey;
    private final NamespacedKey testInvulnerableKey;
    private final NamespacedKey projectileOwnerKey;
    private final NamespacedKey projectileWeaponKey;
    private final Map<UUID, ComboState> combos = new HashMap<>();
    private final Map<UUID, Long> attackReadyAtNanos = new HashMap<>();
    private final Map<String, Long> skillReadyAtNanos = new HashMap<>();
    private Predicate<Player> detailedHudVisible = viewer -> false;
    private final Map<UUID, Long> lastLeftInputTick = new HashMap<>();
    private final Map<UUID, CombatInputPolicy.LeftDisposition> lastLeftDisposition = new HashMap<>();
    private final Map<UUID, Long> invulnerableUntilEpochMs = new HashMap<>();
    private final Map<UUID, Long> lastSneakAtEpochMs = new HashMap<>();
    private final Set<UUID> lifeMovementProfiles = new HashSet<>();
    private final Set<UUID> permittedRestrictedTeleports = new HashSet<>();
    private final Map<UUID, ReviveSession> reviveSessions = new HashMap<>();
    private final Map<UUID, BossBar> breakBars = new HashMap<>();
    private final Set<UUID> activeCombatEntities = new HashSet<>();
    private final Map<UUID, Long> tridentHitCooldown = new HashMap<>();
    private final Map<UUID, CoverField> coverFields = new HashMap<>();
    private final Map<UUID, Map<UUID, Double>> enemyContributions = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> enemyContributionAt = new HashMap<>();
    private final Map<UUID, EnemyActionState> productionActionStates = new HashMap<>();
    private final Map<UUID, ArmedTestProductionAction> armedTestProductionActions = new HashMap<>();
    private final Map<EnemyHitPermit, EnemyHitContext> permittedEnemyHits = new HashMap<>();
    private final Map<PlayerMobHitPermit, Double> permittedNaturalMobHits = new HashMap<>();
    private final Map<UUID, QuickUseChannel> quickUseChannels = new HashMap<>();
    private final Map<UUID, ShortGuardPolicy.State> shortGuards = new HashMap<>();
    private final Map<UUID, CounterWindow> counterWindows = new HashMap<>();
    private final Map<UUID, InterruptPractice> interruptPractice = new HashMap<>();
    private java.util.function.Predicate<Player> ritualAction = ignored -> false;
    private java.util.function.ObjDoubleConsumer<Player> ritualDamage = (ignored, amount) -> { };
    private final Map<UUID, Long> parryReadyAtTicks = new HashMap<>();
    private long guardInputSequence;
    private BossDamageHandler bossDamageHandler;
    private ProductionLootHandler productionLootHandler = (transactionId, enemy, contributors) -> { };
    private Consumer<Player> menuOpener = player -> { };
    private ItemRewardHandler itemRewardHandler = (player, resourceId, amount) -> { };
    private DamageNumberService damageNumbers;
    private FacilityService facilityService;
    private AmmoService ammoService;
    private DeathHandler deathHandler = (player, reason) -> false;
    private com.lsc.corp.wsplugin.world.MidseasonDiscoveryService midseasonDiscovery;
    private com.lsc.corp.wsplugin.world.EarlyPurificationTrials earlyPurificationTrials;
    private BiPredicate<UUID, String> offlineDeathHandler = (id, reason) -> false;
    private Function<Player, RunSnapshot.DownedInventoryState> downedInventoryCapture = player -> null;
    private boolean scannedPersistedEntities;
    private int hudTick;

    public CombatService(JavaPlugin plugin, RunService runs, PrototypeContent content,
                         ProductionContentCatalog production, EquipmentService equipment,
                         GrowthService growth, SkillLoadoutService skills, TelemetryService telemetry,
                         StatusService statuses) {
        this.plugin = plugin;
        this.runs = runs;
        this.content = content;
        this.production = production;
        this.equipment = equipment;
        this.growth = growth;
        this.skills = skills;
        this.telemetry = telemetry;
        this.statuses = statuses;
        this.skillVfx = new SkillVfx(production);
        this.enemyIdKey = new NamespacedKey(plugin, "enemy_id");
        this.enemyRunIdKey = new NamespacedKey(plugin, "enemy_run_id");
        this.pressureEncounterKey = new NamespacedKey(plugin, "pressure_encounter");
        this.pressureSlotKey = new NamespacedKey(plugin, "pressure_spawn_slot");
        this.naturalOriginKey = new NamespacedKey(plugin, "natural_origin");
        this.naturalSpawnDayKey = new NamespacedKey(plugin, "natural_spawn_day");
        this.enemyVariantKey = new NamespacedKey(plugin, "enemy_variant");
        this.enemyAugmentKey = new NamespacedKey(plugin, "enemy_augment");
        this.enemyMutationKey = new NamespacedKey(plugin, "enemy_mutation");
        this.carapaceLastAxisKey = new NamespacedKey(plugin, "carapace_last_axis");
        this.carapaceHitsKey = new NamespacedKey(plugin, "carapace_hits");
        this.carapaceResistedAxisKey = new NamespacedKey(plugin, "carapace_resisted_axis");
        this.carapaceResistedUntilKey = new NamespacedKey(plugin, "carapace_resisted_until");
        this.skitterReadyTickKey = new NamespacedKey(plugin, "skitter_ready_tick");
        this.customHpKey = new NamespacedKey(plugin, "custom_hp");
        this.customMaxHpKey = new NamespacedKey(plugin, "custom_max_hp");
        this.defenceKey = new NamespacedKey(plugin, "defence");
        this.breakKey = new NamespacedKey(plugin, "break_current");
        this.breakMaxKey = new NamespacedKey(plugin, "break_max");
        this.groggyUntilKey = new NamespacedKey(plugin, "groggy_until");
        this.attackDamageOverrideKey = new NamespacedKey(plugin, "test_attack_damage");
        this.testInvulnerableKey = new NamespacedKey(plugin, "test_invulnerable");
        this.projectileOwnerKey = new NamespacedKey(plugin, "projectile_owner");
        this.projectileWeaponKey = new NamespacedKey(plugin, "projectile_weapon");
    }

    public void setBossDamageHandler(BossDamageHandler bossDamageHandler) {
        this.bossDamageHandler = bossDamageHandler;
    }

    public void setRevivalRitual(java.util.function.Predicate<Player> action,
                                java.util.function.ObjDoubleConsumer<Player> damage) {
        ritualAction = Objects.requireNonNull(action);
        ritualDamage = Objects.requireNonNull(damage);
    }

    public void setProductionLootHandler(ProductionLootHandler productionLootHandler) {
        this.productionLootHandler = java.util.Objects.requireNonNull(productionLootHandler);
    }

    public void setMidseasonDiscovery(com.lsc.corp.wsplugin.world.MidseasonDiscoveryService midseasonDiscovery) {
        this.midseasonDiscovery = java.util.Objects.requireNonNull(midseasonDiscovery);
    }

    public void setEarlyPurificationTrials(com.lsc.corp.wsplugin.world.EarlyPurificationTrials trials) {
        earlyPurificationTrials = java.util.Objects.requireNonNull(trials);
    }

    public void setFacilityService(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    public void setAmmoService(AmmoService ammoService) {
        this.ammoService = java.util.Objects.requireNonNull(ammoService);
    }

    public void setDeathHandlers(DeathHandler deathHandler, BiPredicate<UUID, String> offlineDeathHandler,
                                 Function<Player, RunSnapshot.DownedInventoryState> downedInventoryCapture) {
        this.deathHandler = java.util.Objects.requireNonNull(deathHandler);
        this.offlineDeathHandler = java.util.Objects.requireNonNull(offlineDeathHandler);
        this.downedInventoryCapture = java.util.Objects.requireNonNull(downedInventoryCapture);
    }

    public void setMenuOpener(Consumer<Player> menuOpener) {
        this.menuOpener = menuOpener;
    }

    public void setItemRewardHandler(ItemRewardHandler itemRewardHandler) {
        this.itemRewardHandler = itemRewardHandler;
    }

    public void setDamageNumbers(DamageNumberService damageNumbers) {
        this.damageNumbers = damageNumbers;
    }

    public SkillVfx skillVfx() {
        return skillVfx;
    }

    public boolean allowsContextAction(Player player) {
        return runs.isRunningMember(player) && !isActionRestricted(player);
    }

    public void setEntityPresentations(EntityPresentationService presentations) {
        this.entityPresentations = Objects.requireNonNull(presentations);
    }

    public void setDetailedHudVisible(Predicate<Player> detailedHudVisible) {
        this.detailedHudVisible = Objects.requireNonNull(detailedHudVisible);
    }

    public void setSwordSlashVfx(SwordSlashVfx swordSlashVfx) {
        this.swordSlashVfx = Objects.requireNonNull(swordSlashVfx);
    }

    public LivingEntity spawnEnemy(PrototypeContent.EnemyDefinition definition, Location location) {
        EntityType type;
        try {
            type = EntityType.valueOf(definition.entityType());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid living entity type " + definition.entityType());
        }
        if (!type.isAlive()) {
            throw new IllegalArgumentException("Entity type is not living " + definition.entityType());
        }
        LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, type);
        tagCombatEntity(entity, definition.id(), definition.hp(), definition.defence(), definition.breakMax());
        entity.setCustomName(ChatColor.RED + definition.name() + ChatColor.GRAY + " [" + definition.role() + "]");
        entity.setCustomNameVisible(true);
        var maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(Math.max(1.0, Math.min(maxHealth.getBaseValue(), 40.0)));
            entity.setHealth(maxHealth.getBaseValue());
        }
        attachEnemyPresentation(entity);
        return entity;
    }

    public LivingEntity spawnProductionEnemy(String rawId, Location location, double combatScale) {
        return spawnProductionEnemy(rawId, location, combatScale, null, -1);
    }

    public LivingEntity spawnProductionEnemy(String rawId, Location location, double combatScale,
                                             String encounterId, int spawnSlot) {
        return spawnProductionEnemy(rawId, location, combatScale, encounterId, spawnSlot, "");
    }

    public LivingEntity spawnProductionEnemy(String rawId, Location location, double combatScale,
                                             String encounterId, int spawnSlot, String requestedVariant) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        ProductionContentCatalog.EnemyEntry definition = production.enemiesById().get(id);
        if (definition == null) throw new IllegalArgumentException("Unknown production enemy " + rawId);
        EntityType type;
        try {
            type = EntityType.valueOf(definition.bukkitType());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid production living entity type " + definition.bukkitType(), exception);
        }
        if (!type.isAlive()) throw new IllegalArgumentException("Production entity type is not living " + type);
        double scale = clamp(combatScale, 0.1, 10.0);
        String variant = resolveEnemyVariant(requestedVariant, encounterId, spawnSlot);
        if ("EAUG-S-01".equals(variant)) scale *= 1.08;
        LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, type);
        tagCombatEntity(entity, definition.id(), definition.baseHp() * scale,
                definition.defence(), definition.breakMax() * Math.max(0.5, scale));
        if (encounterId != null && !encounterId.isBlank() && spawnSlot >= 0) {
            entity.getPersistentDataContainer().set(pressureEncounterKey, PersistentDataType.STRING, encounterId);
            entity.getPersistentDataContainer().set(pressureSlotKey, PersistentDataType.INTEGER, spawnSlot);
            if (entity instanceof org.bukkit.entity.Zombie zombie) zombie.setShouldBurnInDay(false);
            if (entity instanceof org.bukkit.entity.AbstractSkeleton skeleton) skeleton.setShouldBurnInDay(false);
        }
        if (!variant.isBlank()) {
            entity.getPersistentDataContainer().set(enemyVariantKey, PersistentDataType.STRING, variant);
            if (variant.startsWith("EAUG-")) {
                entity.getPersistentDataContainer().set(enemyAugmentKey, PersistentDataType.STRING, variant);
            } else if (variant.startsWith("MUT_")) {
                entity.getPersistentDataContainer().set(enemyMutationKey, PersistentDataType.STRING, variant);
            }
        }
        entity.setCustomName(ChatColor.RED + definition.name() + ChatColor.GRAY + " [" + definition.role()
                + (variant.isBlank() ? "" : " · " + variant) + "]");
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);
        var maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(Math.max(1.0, Math.min(maxHealth.getBaseValue(), 40.0)));
            entity.setHealth(maxHealth.getBaseValue());
        }
        attachEnemyPresentation(entity);
        return entity;
    }

    private void attachEnemyPresentation(LivingEntity entity) {
        if (entityPresentations == null) return;
        String id = enemyId(entity);
        if (id == null || !id.startsWith("EN-")) return;
        // A wall-cling pose is meaningful only when the dedicated cling action actually runs.
        if (!"EN-D18-E01".equals(id)) entityPresentations.attach(entity, id);
        String mutation = entity.getPersistentDataContainer().get(enemyMutationKey, PersistentDataType.STRING);
        if ("MUT_CARAPACE".equals(mutation)) entityPresentations.attach(entity, mutation);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCombatEntitiesLoad(EntitiesLoadEvent event) {
        if (entityPresentations == null) return;
        List<LivingEntity> enemies = event.getEntities().stream()
                .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast)
                .filter(this::isCombatEntity).toList();
        if (enemies.isEmpty()) return;
        Bukkit.getScheduler().runTask(plugin, () -> enemies.forEach(entity -> {
            if (entity.isValid() && !entity.isDead() && isCombatEntity(entity)) attachEnemyPresentation(entity);
        }));
    }

    private String resolveEnemyVariant(String requested, String encounterId, int spawnSlot) {
        if (requested == null || requested.isBlank()) return "";
        RunSnapshot snapshot = runs.current().orElseThrow();
        String selected = EnemyVariantPolicy.resolve(requested, snapshot.seed, encounterId, spawnSlot,
                snapshot.pressureMutationByDay.getOrDefault(8, ""));
        if (requested.startsWith("MUTATION_")) {
            int day = "MUTATION_POOL_D8".equals(requested) ? 8 : 9;
            runs.commitOnce("pressure-mutation:day" + day, "PRESSURE_MUTATION_LOCKED",
                    "{\"day\":" + day + ",\"mutation\":\"" + selected + "\"}", run ->
                            run.pressureMutationByDay.put(day, selected));
            return runs.current().orElseThrow().pressureMutationByDay.getOrDefault(day, selected);
        }
        return selected;
    }

    /** Loads the reserved origin chunk, then looks for the same durable wave slot before respawning. */
    public LivingEntity findPressureSpawn(String encounterId, int spawnSlot, Location origin) {
        origin.getChunk().load();
        String runId = runs.current().map(run -> run.runId).orElse("");
        for (LivingEntity entity : origin.getWorld().getLivingEntities()) {
            PersistentDataContainer pdc = entity.getPersistentDataContainer();
            if (encounterId.equals(pdc.get(pressureEncounterKey, PersistentDataType.STRING))
                    && Integer.valueOf(spawnSlot).equals(pdc.get(pressureSlotKey, PersistentDataType.INTEGER))
                    && runId.equals(pdc.get(enemyRunIdKey, PersistentDataType.STRING))) return entity;
        }
        return null;
    }

    /** 목표를 달성한 공세의 남은 개체를 보상 없이 전장에서 이탈시킨다. */
    public int withdrawPressureEncounter(String encounterId) {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity entity : world.getLivingEntities()) {
                String taggedEncounter = entity.getPersistentDataContainer().get(
                        pressureEncounterKey, PersistentDataType.STRING);
                if (!encounterId.equals(taggedEncounter)) continue;
                activeCombatEntities.remove(entity.getUniqueId());
                productionActionStates.remove(entity.getUniqueId());
                entity.remove();
                removed++;
            }
        }
        return removed;
    }

    public void tagCombatEntity(LivingEntity entity, String id, double hp, double defence, double breakMax) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(enemyIdKey, PersistentDataType.STRING, id);
        pdc.set(enemyRunIdKey, PersistentDataType.STRING, runs.current().orElseThrow().runId);
        pdc.set(customHpKey, PersistentDataType.DOUBLE, hp);
        pdc.set(customMaxHpKey, PersistentDataType.DOUBLE, hp);
        pdc.set(defenceKey, PersistentDataType.DOUBLE, defence);
        pdc.set(breakKey, PersistentDataType.DOUBLE, 0.0);
        pdc.set(breakMaxKey, PersistentDataType.DOUBLE, breakMax);
        activeCombatEntities.add(entity.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onNaturalHostileSpawn(CreatureSpawnEvent event) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"SEASON_1".equals(run.runType) || !"RUNNING".equals(run.state)) return;
        LivingEntity entity = event.getEntity();
        boolean nearMember = runs.onlineMembers().stream()
                .filter(player -> runs.playerState(player.getUniqueId())
                        .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false))
                .anyMatch(player -> player.getWorld().equals(entity.getWorld())
                        && player.getLocation().distanceSquared(entity.getLocation()) <= 64.0 * 64.0);
        if (!nearMember) return;
        int nearbyConverted = (int) entity.getNearbyEntities(48.0, 32.0, 48.0).stream()
                .filter(other -> other.getPersistentDataContainer().has(naturalOriginKey,
                        PersistentDataType.BYTE)).count();
        boolean activity = run.seasonDay != null
                && run.seasonDay.warningStartedAtEpochMs > run.seasonDay.startedAtEpochMs
                && DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis())
                < run.seasonDay.warningStartedAtEpochMs;
        int spawnSequence = run.naturalEnemySpawnSequenceByDay.getOrDefault(run.day, 0);
        NaturalEnemySpawnPolicy.Decision decision = NaturalEnemySpawnPolicy.decide(
                true, true, event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL,
                entity instanceof Monster, activity, run.day, spawnSequence,
                nearbyConverted, production.enemiesById());
        if (decision.action() == NaturalEnemySpawnPolicy.Action.IGNORE) return;
        if (decision.action() == NaturalEnemySpawnPolicy.Action.CANCEL) {
            event.setCancelled(true);
            return;
        }
        ProductionContentCatalog.EnemyEntry definition = production.enemiesById().get(decision.templateId());
        String conversionKey = "natural-convert:" + run.runId + ":" + entity.getUniqueId();
        int spawnDay = run.day;
        Location spawnLocation = entity.getLocation().clone();
        boolean committed = runs.commitOnce(conversionKey, "NATURAL_ENEMY_CONVERTED",
                "{\"day\":" + spawnDay + ",\"enemyId\":\"" + definition.id() + "\"}", snapshot ->
                        snapshot.naturalEnemySpawnSequenceByDay.merge(spawnDay, 1, Integer::sum));
        event.setCancelled(true);
        if (!committed) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            RunSnapshot current = runs.current().orElse(null);
            if (current == null || !run.runId.equals(current.runId) || !"RUNNING".equals(current.state)) return;
            LivingEntity converted = spawnProductionEnemy(definition.id(), spawnLocation, 1.0);
            converted.getPersistentDataContainer().set(naturalOriginKey, PersistentDataType.BYTE, (byte) 1);
            converted.getPersistentDataContainer().set(naturalSpawnDayKey, PersistentDataType.INTEGER, spawnDay);
            if (converted instanceof org.bukkit.entity.Zombie zombie) zombie.setShouldBurnInDay(false);
            if (converted instanceof org.bukkit.entity.AbstractSkeleton skeleton) skeleton.setShouldBurnInDay(false);
            converted.setRemoveWhenFarAway(true);
            updateNaturalEnemyName(converted, definition);
        });
    }

    private void updateNaturalEnemyName(LivingEntity entity,
                                        ProductionContentCatalog.EnemyEntry definition) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (!pdc.has(naturalOriginKey, PersistentDataType.BYTE)) return;
        double current = pdc.getOrDefault(customHpKey, PersistentDataType.DOUBLE, definition.baseHp());
        double maximum = pdc.getOrDefault(customMaxHpKey, PersistentDataType.DOUBLE, definition.baseHp());
        int spawnDay = pdc.getOrDefault(naturalSpawnDayKey, PersistentDataType.INTEGER, definition.firstDay());
        entity.setCustomName(ChatColor.RED + definition.name() + ChatColor.GRAY + " [Day " + spawnDay
                + "] " + ChatColor.GREEN + Math.ceil(current) + "/" + Math.ceil(maximum) + " HP");
        entity.setCustomNameVisible(true);
    }

    public void damagePlayerFromPattern(LivingEntity attacker, Player target, double rawDamage) {
        damagePlayerFromPattern(attacker, target, rawDamage, 0.0, List.of(), List.of(), "LEGACY");
    }

    private HitOutcome damagePlayerFromPattern(LivingEntity attacker, Player target, double rawDamage,
                                               double guardImpact, List<String> tags,
                                               List<String> responseTags, String executionId) {
        if (!isCombatEntity(attacker) || rawDamage <= 0.0 || !runs.isRunningMember(target)) {
            return HitOutcome.REJECTED;
        }
        EnemyHitPermit permit = new EnemyHitPermit(attacker.getUniqueId(), target.getUniqueId());
        EnemyHitContext context = new EnemyHitContext(rawDamage, guardImpact, tags, responseTags, executionId);
        permittedEnemyHits.put(permit, context);
        try {
            target.damage(Math.max(0.1, rawDamage / PLAYER_HP_SCALE), attacker);
        } finally {
            permittedEnemyHits.remove(permit);
        }
        telemetry.event(runs.current().orElseThrow().runId, "ENEMY_HIT_RESOLVED",
                "{\"player\":\"" + target.getUniqueId() + "\",\"enemy\":\""
                        + attacker.getUniqueId() + "\",\"executionId\":\"" + executionId
                        + "\",\"outcome\":\"" + context.outcome + "\"}");
        return context.outcome;
    }

    public void tick() {
        long now = Instant.now().toEpochMilli();
        processApStimPulses();
        processShortGuards();
        processQuickUseChannels();
        processProductionEnemyActions();
        tickInterruptPractice();
        processRevives(now);
        processLifeStates(now);
        processTridents(now);
        hudTick++;
        if (hudTick % 5 == 0) synchronizeLifeMovement();
        if (hudTick % 10 == 0) enforceSpectatorBoundaries();
        if (hudTick % 20 == 0) trackLastSafeLocations(now);
        if (hudTick % 10 == 0) {
            updateHud();
            refreshBreakBars();
        }
    }

    public boolean hasActiveEnemies() {
        if (!scannedPersistedEntities) {
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                world.getLivingEntities().stream().filter(this::isCombatEntity).forEach(entity -> {
                    activeCombatEntities.add(entity.getUniqueId());
                    attachEnemyPresentation(entity);
                });
            }
            scannedPersistedEntities = true;
        }
        activeCombatEntities.removeIf(uuid -> findEntity(uuid.toString()) == null);
        return activeCombatEntities.stream().map(uuid -> findEntity(uuid.toString()))
                .anyMatch(entity -> entity != null && !entity.getPersistentDataContainer()
                        .has(naturalOriginKey, PersistentDataType.BYTE));
    }

    public void cleanupForeignCombatEntities() {
        String currentRunId = runs.current().map(run -> run.runId).orElse("");
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            for (LivingEntity entity : world.getLivingEntities()) {
                PersistentDataContainer pdc = entity.getPersistentDataContainer();
                String taggedRun = pdc.get(enemyRunIdKey, PersistentDataType.STRING);
                if (pdc.has(enemyIdKey, PersistentDataType.STRING) && taggedRun != null && !taggedRun.equals(currentRunId)) {
                    entity.remove();
                }
            }
        }
    }

    public void cleanupCombatEntities() {
        for (UUID uuid : new HashSet<>(activeCombatEntities)) {
            Entity entity = findEntity(uuid.toString());
            if (entity != null) {
                entity.remove();
            }
        }
        activeCombatEntities.clear();
        enemyContributions.clear();
        enemyContributionAt.clear();
        productionActionStates.clear();
        armedTestProductionActions.clear();
        permittedEnemyHits.clear();
        permittedNaturalMobHits.clear();
        shortGuards.clear();
        parryReadyAtTicks.clear();
        counterWindows.clear();
        interruptPractice.clear();
        breakBars.values().forEach(BossBar::removeAll);
        breakBars.clear();
    }

    public double damageCombatEntity(Player attacker, LivingEntity target, double rawAttack, double breakDamage, String executionId) {
        InterruptPractice practice = interruptPractice.get(target.getUniqueId());
        if (practice != null) {
            if (attacker == null || !practice.caster().equals(attacker.getUniqueId())) return 0.0;
            applyBreak(target, breakDamage);
            return rawAttack;
        }
        boolean registeredEnemy = isCombatEntity(target);
        if (!registeredEnemy && !isNaturalMobTarget(target)) {
            return 0.0;
        }
        UUID tauntTarget = statuses.tauntTarget(attacker).orElse(null);
        if (!StatusRuntimePolicy.tauntAllows(tauntTarget, target.getUniqueId())) {
            ActionBarService.notice(attacker, Component.text("도발 대상 외에는 공격할 수 없습니다.", NamedTextColor.RED), 24);
            return 0.0;
        }
        String id = registeredEnemy ? enemyId(target) : "VANILLA_" + target.getType().name();
        PersistentDataContainer pdc = target.getPersistentDataContainer();
        double defence = Math.max(0.0, pdc.getOrDefault(defenceKey, PersistentDataType.DOUBLE, 0.0)
                - statuses.strength(target, "ARMOR_BREAK"));
        long groggyUntil = pdc.getOrDefault(groggyUntilKey, PersistentDataType.LONG, 0L);
        double groggyMultiplier = groggyUntil > Instant.now().toEpochMilli() ? 1.15 : 1.0;
        RunSnapshot.PlayerState attackerState = runs.playerState(attacker.getUniqueId()).orElse(null);
        double testDamageMultiplier = runs.isTestRun() && attackerState != null
                ? clamp(attackerState.testDamageDealtMultiplier, 0.0, 100.0) : 1.0;
        double testBreakMultiplier = runs.isTestRun() && attackerState != null
                ? clamp(attackerState.testBreakMultiplier, 0.0, 100.0) : 1.0;
        EquipmentService.ActiveEquipmentStats equipmentStats = equipment.activeStats(attacker);
        double equipmentAttack = equipmentStats.value("ATK");
        GrowthService.ReactiveAttackModifier reactive = growth.reactiveAttackModifier(attacker, executionId);
        double effectiveDefence = Math.max(0.0,
                defence * (1.0 - reactive.defenceIgnoreFraction()) - equipmentStats.value("PEN"));
        double vulnerableMultiplier = 1.0 + Math.max(0.0, statuses.strength(target, "VULNERABLE"));
        double weaknessMultiplier = Math.max(0.10, 1.0 - Math.max(0.0, statuses.strength(attacker, "WEAKNESS")));
        boolean targetHasDot = hasDamageOverTime(target);
        double finalDamage = CombatMath.outgoingDamage(rawAttack + equipmentAttack, effectiveDefence,
                growth.attackMultiplier(attacker) * reactive.damageMultiplier() * weaknessMultiplier,
                groggyMultiplier * vulnerableMultiplier, testDamageMultiplier);
        if ("MUT_CARAPACE".equals(pdc.get(enemyMutationKey, PersistentDataType.STRING))) {
            EnemyVariantPolicy.CarapaceState previous = new EnemyVariantPolicy.CarapaceState(
                    pdc.getOrDefault(carapaceLastAxisKey, PersistentDataType.STRING, ""),
                    pdc.getOrDefault(carapaceHitsKey, PersistentDataType.INTEGER, 0),
                    pdc.getOrDefault(carapaceResistedAxisKey, PersistentDataType.STRING, ""),
                    pdc.getOrDefault(carapaceResistedUntilKey, PersistentDataType.LONG, 0L));
            EnemyVariantPolicy.CarapaceResult result = EnemyVariantPolicy.carapace(previous,
                    damageAxis(attacker), Instant.now().toEpochMilli());
            finalDamage *= result.damageMultiplier();
            pdc.set(carapaceLastAxisKey, PersistentDataType.STRING, result.next().lastAxis());
            pdc.set(carapaceHitsKey, PersistentDataType.INTEGER, result.next().consecutiveHits());
            pdc.set(carapaceResistedAxisKey, PersistentDataType.STRING, result.next().resistedAxis());
            pdc.set(carapaceResistedUntilKey, PersistentDataType.LONG, result.next().resistedUntilEpochMs());
            if (entityPresentations != null && (previous.resistedUntilEpochMs() != result.next().resistedUntilEpochMs()
                    || !previous.resistedAxis().equals(result.next().resistedAxis()))) {
                String clip = switch (result.next().resistedAxis()) {
                    case "PHYSICAL" -> "adapt_melee";
                    case "PROJECTILE" -> "adapt_projectile";
                    case "ARCANE" -> "adapt_magic";
                    default -> "neutral_ash";
                };
                entityPresentations.play(target, "MUT_CARAPACE", clip);
            }
            if (result.damageMultiplier() < 1.0) {
                target.getWorld().spawnParticle(Particle.ASH, target.getEyeLocation(),
                        8, 0.35, 0.35, 0.35, 0.01);
            }
        }
        double breakCallMultiplier = statusActive(target, "break_call") ? 1.06 : 1.0;
        double finalBreak = Math.max(0.0, breakDamage * growth.breakMultiplier(attacker) * reactive.breakMultiplier()
                * growth.targetBreakMultiplier(attacker, targetHasDot)
                * testBreakMultiplier * breakCallMultiplier * (1.0 + equipmentStats.value("BREAK_DAMAGE") / 100.0));
        if (!registeredEnemy) return damageNaturalMob(attacker, target, finalDamage, executionId);
        if (pdc.getOrDefault(testInvulnerableKey, PersistentDataType.BYTE, (byte) 0) == (byte) 1) {
            finalDamage = 0.0;
            finalBreak = 0.0;
        }
        if (id.startsWith("BOSS-") && bossDamageHandler != null) {
            bossDamageHandler.damage(attacker, target, finalDamage, finalBreak, executionId);
            if (damageNumbers != null) damageNumbers.show(attacker, target, finalDamage);
            return finalDamage;
        }
        if (finalDamage > 0.0 && production.enemiesById().containsKey(id)) {
            enemyContributions.computeIfAbsent(target.getUniqueId(), ignored -> new HashMap<>())
                    .merge(attacker.getUniqueId(), finalDamage, Double::sum);
            enemyContributionAt.computeIfAbsent(target.getUniqueId(), ignored -> new HashMap<>())
                    .put(attacker.getUniqueId(), Instant.now().toEpochMilli());
        }
        if (finalDamage > 0.0) statuses.remove(target, "SLEEP", 64);
        double hp = pdc.getOrDefault(customHpKey, PersistentDataType.DOUBLE, 1.0) - finalDamage;
        pdc.set(customHpKey, PersistentDataType.DOUBLE, Math.max(0.0, hp));
        if (finalDamage > 0.0 && midseasonDiscovery != null && production.enemiesById().containsKey(id)) {
            midseasonDiscovery.recordCombatObservation(attacker, target, null, null);
        }
        ProductionContentCatalog.EnemyEntry naturalDefinition = production.enemiesById().get(id);
        if (naturalDefinition != null) updateNaturalEnemyName(target, naturalDefinition);
        applyBreak(target, finalBreak);
        target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, target.getLocation().add(0, 1, 0), 2, 0.3, 0.3, 0.3, 0.0);
        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.35f, 1.2f);
        if (damageNumbers != null) damageNumbers.show(attacker, target, finalDamage);
        if (hp <= 0.0) {
            defeatEnemy(attacker, target, id);
        }
        telemetry.event(runs.current().orElseThrow().runId, "COMBAT_RESULT",
                "{\"executionId\":\"" + executionId + "\",\"targetId\":\"" + id + "\",\"damage\":" + round(finalDamage) + ",\"break\":" + round(finalBreak) + "}");
        return finalDamage;
    }

    private String damageAxis(Player attacker) {
        String weapon = equipment.resolveWeaponId(attacker);
        if (weapon == null) return "PHYSICAL";
        String normalized = weapon.toUpperCase(java.util.Locale.ROOT);
        if (normalized.contains("BOW") || normalized.contains("TRIDENT")) return "PROJECTILE";
        if (normalized.contains("STAFF") || normalized.contains("WAND")) return "ARCANE";
        return "PHYSICAL";
    }

    public void applyBreak(LivingEntity target, double amount) {
        PersistentDataContainer pdc = target.getPersistentDataContainer();
        double max = pdc.getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0);
        if (max <= 0.0 || amount <= 0.0) {
            return;
        }
        double current = Math.min(max, pdc.getOrDefault(breakKey, PersistentDataType.DOUBLE, 0.0) + amount);
        pdc.set(breakKey, PersistentDataType.DOUBLE, current);
        updateBreakBar(target, current, max);
        if (current >= max) {
            pdc.set(breakKey, PersistentDataType.DOUBLE, 0.0);
            interruptProductionChannel(target);
            if (interruptPractice.containsKey(target.getUniqueId())) return;
            pdc.set(groggyUntilKey, PersistentDataType.LONG, Instant.now().plusMillis(5000).toEpochMilli());
            target.setAI(false);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (target.isValid() && !target.isDead()) {
                    target.setAI(true);
                }
            }, 100L);
            runs.broadcast(ChatColor.GOLD + "[BREAK] " + (target.getCustomName() == null ? "대상" : target.getCustomName()) + " 그로기 5초");
            runs.mutate(run -> run.players.values().forEach(state -> state.ap = Math.min(state.maxAp, state.ap + state.maxAp * 0.20)));
        }
    }

    public double currentBreak(LivingEntity target) {
        return target.getPersistentDataContainer().getOrDefault(breakKey, PersistentDataType.DOUBLE, 0.0);
    }

    public java.util.Optional<LivingEntity> targetedCombatEntity(Player player, double range) {
        RayTraceResult result = player.getWorld().rayTraceEntities(player.getEyeLocation(),
                player.getEyeLocation().getDirection(), range, 0.5,
                entity -> entity instanceof LivingEntity living && isCombatEntity(living));
        return result != null && result.getHitEntity() instanceof LivingEntity living
                ? java.util.Optional.of(living) : java.util.Optional.empty();
    }

    public TestProductionActionView armTestProductionEnemyAction(LivingEntity enemy, Player target,
                                                                  String rawMode) {
        ProductionEnemyTestActionPolicy.Plan plan = ProductionEnemyTestActionPolicy.plan(rawMode);
        ProductionContentCatalog.ActionEntry action = productionAction(enemy);
        if (!runs.isRunningMember(target) || !target.getWorld().equals(enemy.getWorld())) {
            throw new IllegalStateException("Target player is not an active member in the enemy world");
        }
        if (target.getLocation().distanceSquared(enemy.getLocation()) > action.range() * action.range()
                || !enemy.hasLineOfSight(target)) {
            throw new IllegalStateException("Move within " + action.range()
                    + " blocks of the looked-at enemy with clear line of sight");
        }
        if (plan.waitsForGuardInput()) {
            restoreArmedTestProductionAction(armedTestProductionActions.remove(target.getUniqueId()));
            boolean restoreAi = enemy.hasAI();
            enemy.setAI(false);
            armedTestProductionActions.put(target.getUniqueId(),
                    new ArmedTestProductionAction(enemy.getUniqueId(), plan, restoreAi));
        } else {
            scheduleTestProductionAction(enemy, target, action, plan, enemy.hasAI());
        }
        telemetry.event(runs.current().orElseThrow().runId, "TEST_ENEMY_ACTION_ARMED",
                "{\"enemyId\":\"" + enemyId(enemy) + "\",\"actionId\":\"" + action.id()
                        + "\",\"target\":\"" + target.getUniqueId() + "\",\"mode\":\""
                        + plan.mode() + "\",\"waitsForGuardInput\":" + plan.waitsForGuardInput() + "}");
        return new TestProductionActionView(enemyId(enemy), action.id(), plan.mode().name(),
                plan.offsetTicks(), plan.waitsForGuardInput());
    }

    public boolean isManagedCombatEntity(Entity entity) {
        return isCombatEntity(entity);
    }

    public CombatEntityView inspectCombatEntity(LivingEntity target) {
        if (!isCombatEntity(target)) {
            throw new IllegalArgumentException("Target is not a WildSurvival combat entity");
        }
        PersistentDataContainer pdc = target.getPersistentDataContainer();
        List<String> statuses = pdc.getKeys().stream()
                .filter(key -> key.getKey().startsWith("status_") || key.getKey().startsWith("test_status_"))
                .map(NamespacedKey::asString).sorted().toList();
        return new CombatEntityView(target.getUniqueId().toString(), enemyId(target), target.getType().name(),
                pdc.getOrDefault(customHpKey, PersistentDataType.DOUBLE, 0.0),
                pdc.getOrDefault(customMaxHpKey, PersistentDataType.DOUBLE, 0.0),
                pdc.getOrDefault(defenceKey, PersistentDataType.DOUBLE, 0.0),
                pdc.getOrDefault(breakKey, PersistentDataType.DOUBLE, 0.0),
                pdc.getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0),
                enemyAttackDamage(target), target.hasAI(),
                pdc.getOrDefault(testInvulnerableKey, PersistentDataType.BYTE, (byte) 0) == (byte) 1,
                statuses);
    }

    public void setCombatEntityNumber(LivingEntity target, String stat, double value) {
        if (!isCombatEntity(target) || !Double.isFinite(value)) {
            throw new IllegalArgumentException("A managed target and finite value are required");
        }
        PersistentDataContainer pdc = target.getPersistentDataContainer();
        switch (stat.toLowerCase(java.util.Locale.ROOT).replace('_', '-')) {
            case "health", "hp" -> {
                double maximum = pdc.getOrDefault(customMaxHpKey, PersistentDataType.DOUBLE, 1.0);
                pdc.set(customHpKey, PersistentDataType.DOUBLE, clamp(value, 0.0, maximum));
                syncBossNumber(target, "health", clamp(value, 0.0, maximum));
            }
            case "max-health", "max-hp" -> {
                double maximum = clamp(value, 1.0, 100_000_000.0);
                pdc.set(customMaxHpKey, PersistentDataType.DOUBLE, maximum);
                pdc.set(customHpKey, PersistentDataType.DOUBLE,
                        Math.min(maximum, pdc.getOrDefault(customHpKey, PersistentDataType.DOUBLE, maximum)));
                syncBossNumber(target, "max-health", maximum);
            }
            case "defence", "defense" -> pdc.set(defenceKey, PersistentDataType.DOUBLE, clamp(value, 0.0, 100_000.0));
            case "break" -> pdc.set(breakKey, PersistentDataType.DOUBLE,
                    clamp(value, 0.0, pdc.getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0)));
            case "break-max" -> {
                double maximum = clamp(value, 0.0, 100_000_000.0);
                pdc.set(breakMaxKey, PersistentDataType.DOUBLE, maximum);
                pdc.set(breakKey, PersistentDataType.DOUBLE,
                        Math.min(maximum, pdc.getOrDefault(breakKey, PersistentDataType.DOUBLE, 0.0)));
            }
            case "attack", "attack-damage" -> pdc.set(attackDamageOverrideKey, PersistentDataType.DOUBLE,
                    clamp(value, 0.0, 100_000.0));
            default -> throw new IllegalArgumentException("Unknown entity stat " + stat);
        }
    }

    public void setCombatEntityFlag(LivingEntity target, String flag, boolean value) {
        if (!isCombatEntity(target)) {
            throw new IllegalArgumentException("Target is not a WildSurvival combat entity");
        }
        switch (flag.toLowerCase(java.util.Locale.ROOT).replace('_', '-')) {
            case "ai" -> target.setAI(value);
            case "invulnerable" -> target.getPersistentDataContainer().set(testInvulnerableKey,
                    PersistentDataType.BYTE, value ? (byte) 1 : (byte) 0);
            case "glowing" -> target.setGlowing(value);
            default -> throw new IllegalArgumentException("Unknown entity flag " + flag);
        }
    }

    public void applyTestStatus(LivingEntity target, String statusId, int durationTicks, int amplifier) {
        if (!isCombatEntity(target)) {
            throw new IllegalArgumentException("Target is not a WildSurvival combat entity");
        }
        if (durationTicks < 1 || durationTicks > 1_728_000 || amplifier < 0 || amplifier > 255) {
            throw new IllegalArgumentException("Status duration or amplifier is outside the test boundary");
        }
        String id = statusId.toUpperCase(java.util.Locale.ROOT).replace('-', '_');
        StatusService.ApplyResult runtime = statuses.applyTestOverride(target, id, durationTicks / 20.0,
                Math.max(0.0, amplifier + 1.0), "test-status:" + UUID.randomUUID());
        if (runtime.applied() || runtime.convertedToBreak()) return;
        NamespacedKey key = new NamespacedKey(plugin, "test_status_" + id.toLowerCase(java.util.Locale.ROOT));
        target.getPersistentDataContainer().set(key, PersistentDataType.LONG,
                Instant.now().plusMillis(durationTicks * 50L).toEpochMilli());
        switch (id) {
            case "MARK" -> target.setGlowing(true);
            case "SLOW", "SLOWNESS" -> target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                    durationTicks, amplifier, true, true));
            case "WEAKNESS" -> target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS,
                    durationTicks, amplifier, true, true));
            case "POISON" -> target.addPotionEffect(new PotionEffect(PotionEffectType.POISON,
                    durationTicks, amplifier, true, true));
            case "GLOWING" -> target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING,
                    durationTicks, amplifier, true, true));
            case "GROGGY" -> {
                target.getPersistentDataContainer().set(groggyUntilKey, PersistentDataType.LONG,
                        Instant.now().plusMillis(durationTicks * 50L).toEpochMilli());
                target.setAI(false);
            }
            default -> {
                PotionEffectType type = PotionEffectType.getByKey(NamespacedKey.minecraft(id.toLowerCase(java.util.Locale.ROOT)));
                if (type != null) {
                    target.addPotionEffect(new PotionEffect(type, durationTicks, amplifier, true, true));
                }
            }
        }
    }

    public void clearTestStatuses(LivingEntity target) {
        if (!isCombatEntity(target)) {
            throw new IllegalArgumentException("Target is not a WildSurvival combat entity");
        }
        statuses.clearAll(target);
        List<NamespacedKey> keys = new ArrayList<>(target.getPersistentDataContainer().getKeys());
        keys.stream().filter(key -> key.getKey().startsWith("status_") || key.getKey().startsWith("test_status_"))
                .forEach(target.getPersistentDataContainer()::remove);
        target.getPersistentDataContainer().remove(groggyUntilKey);
        target.getActivePotionEffects().forEach(effect -> target.removePotionEffect(effect.getType()));
        target.setGlowing(false);
        target.setAI(true);
    }

    public DamagePreview previewDamage(Player attacker, LivingEntity target, double rawDamage, double rawBreak) {
        CombatEntityView view = inspectCombatEntity(target);
        RunSnapshot.PlayerState state = runs.playerState(attacker.getUniqueId()).orElseThrow();
        EquipmentService.ActiveEquipmentStats equipmentStats = equipment.activeStats(attacker);
        double effectiveDefence = Math.max(0.0, view.defence() - equipmentStats.value("PEN"));
        double defenceFactor = 100.0 / (100.0 + effectiveDefence);
        double augmentDamage = growth.attackMultiplier(attacker);
        double augmentBreak = growth.breakMultiplier(attacker);
        double testDamage = runs.isTestRun() ? clamp(state.testDamageDealtMultiplier, 0.0, 100.0) : 1.0;
        double testBreak = runs.isTestRun() ? clamp(state.testBreakMultiplier, 0.0, 100.0) : 1.0;
        return new DamagePreview(rawDamage, defenceFactor, augmentDamage, testDamage,
                Math.max(0.0, (rawDamage + equipmentStats.value("ATK")) * defenceFactor
                        * augmentDamage * testDamage), rawBreak,
                augmentBreak, testBreak, Math.max(0.0, rawBreak * augmentBreak * testBreak
                        * (1.0 + equipmentStats.value("BREAK_DAMAGE") / 100.0)));
    }

    private void syncBossNumber(LivingEntity target, String stat, double value) {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.boss == null
                || !target.getUniqueId().toString().equals(snapshot.boss.entityUuid)) {
            return;
        }
        runs.mutate(run -> {
            if ("health".equals(stat)) {
                run.boss.hp = value;
            } else if ("max-health".equals(stat)) {
                run.boss.maxHp = value;
                run.boss.hp = Math.min(run.boss.hp, value);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onVanillaPlayerDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && runs.isRunningMember(player)) {
            if (ritualAction.test(player) || ritualReturnProtected(player)) {
                event.setCancelled(true);
                return;
            }
            if (rejoinProtected(player)) {
                event.setCancelled(true);
                return;
            }
            boolean naturalMob = event.getEntity() instanceof LivingEntity living && isNaturalMobTarget(living);
            boolean skillPermit = naturalMob && permittedNaturalMobHits.containsKey(
                    new PlayerMobHitPermit(player.getUniqueId(), event.getEntity().getUniqueId()));
            boolean managedWeapon = equipment.weaponId(player.getInventory().getItemInMainHand()) != null;
            if (!NaturalMobCombatPolicy.allowNativePlayerHit(naturalMob, inCombatStance(player),
                    managedWeapon, skillPermit)) event.setCancelled(true);
        }
        if (event.getDamager() instanceof Arrow arrow && arrow.getPersistentDataContainer().has(projectileOwnerKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
        if (event.getDamager() instanceof Trident trident && trident.getPersistentDataContainer().has(projectileOwnerKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
        if (event.getEntity() instanceof Player victim && event.getDamager() instanceof Player attacker
                && runs.isMember(victim) && runs.isMember(attacker)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNaturalMobHitReceipt(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && event.getEntity() instanceof LivingEntity target) {
            PlayerMobHitPermit permit = new PlayerMobHitPermit(player.getUniqueId(), target.getUniqueId());
            if (permittedNaturalMobHits.containsKey(permit))
                permittedNaturalMobHits.put(permit, Math.max(0.0, event.getFinalDamage()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !runs.isRunningMember(player)) {
            return;
        }
        RunSnapshot.PlayerState playerState = runs.playerState(player.getUniqueId()).orElse(null);
        if (playerState == null) {
            event.setCancelled(true);
            return;
        }
        if (RejoinProtectionPolicy.active(playerState.rejoinProtectionUntilEpochMs,
                Instant.now().toEpochMilli())) {
            event.setCancelled(true);
            return;
        }
        LivingEntity combatAttacker = null;
        EnemyHitContext hitContext = null;
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            if (byEntity.getDamager() instanceof Projectile && protectedByCover(player)) {
                event.setCancelled(true);
                player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0),
                        12, 0.6, 0.8, 0.6, Material.COBBLESTONE.createBlockData());
                return;
            }
            LivingEntity attacker = combatAttacker(byEntity);
            if (attacker != null) {
                combatAttacker = attacker;
                if (isCombatEntity(attacker)) markCombatAction(player);
                EnemyHitPermit permit = new EnemyHitPermit(attacker.getUniqueId(), player.getUniqueId());
                EnemyHitContext permitted = permittedEnemyHits.get(permit);
                ProductionContentCatalog.EnemyEntry productionEnemy = production.enemiesById().get(enemyId(attacker));
                if (permitted != null) {
                    hitContext = permitted;
                    event.setDamage(permitted.rawDamage / PLAYER_HP_SCALE);
                } else if (productionEnemy != null) {
                    event.setCancelled(true);
                    return;
                } else {
                    event.setDamage(enemyAttackDamage(attacker) / PLAYER_HP_SCALE);
                    hitContext = new EnemyHitContext(enemyAttackDamage(attacker), 0.0,
                            byEntity.getDamager() instanceof Projectile ? List.of("PROJECTILE") : List.of("MELEE"),
                            List.of(), "VANILLA_COMBAT_ENTITY");
                }
            } else if (naturalMobAttacker(byEntity) instanceof LivingEntity natural) {
                combatAttacker = natural;
                markCombatAction(player);
                hitContext = new EnemyHitContext(event.getDamage() * PLAYER_HP_SCALE, 0.0,
                        byEntity.getDamager() instanceof Projectile ? List.of("PROJECTILE") : List.of("MELEE"),
                        List.of(), "VANILLA_" + natural.getType().name());
            }
        }
        if (runs.isTestRun() && playerState != null) {
            if (playerState.testInvulnerable) {
                event.setCancelled(true);
                return;
            }
            double multiplier = clamp(playerState.testDamageTakenMultiplier, 0.0, 100.0);
            double reduction = clamp(playerState.testDamageReductionRate, 0.0, 0.95);
            event.setDamage(CombatMath.incomingDamage(event.getDamage(), multiplier, reduction));
        }
        double equipmentDefence = equipment.activeStat(player, "DEF") + growth.bonusDefence(player);
        event.setDamage(event.getDamage() * PlayerStatPolicy.incomingDamageMultiplier(playerState.investedStats)
                * (100.0 / (100.0 + Math.max(0.0, equipmentDefence)))
                * (1.0 + Math.max(0.0, statuses.strength(player, "VULNERABLE"))));
        long now = Instant.now().toEpochMilli();
        if (playerState.ritualProtectionUntilEpochMs > now && event.getCause() != EntityDamageEvent.DamageCause.VOID) {
            if (isDamageOverTime(event.getCause())) {
                event.setCancelled(true);
                return;
            }
            event.setDamage(event.getDamage() * 0.20);
        }
        if ("DOWNED_GRACE".equals(playerState.lifeState)) {
            event.setCancelled(true);
            return;
        }
        if ("DOWNED".equals(playerState.lifeState) || "BEING_REVIVED".equals(playerState.lifeState)) {
            event.setCancelled(true);
            applyDownedDamage(player, event.getFinalDamage(), downedDamageMultiplier(event));
            return;
        }
        if (applyShortGuard(player, combatAttacker, hitContext, event)) return;
        if (now < playerState.reviveProtectionUntilEpochMs && isDamageOverTime(event.getCause())) {
            event.setCancelled(true);
            return;
        }
        if (invulnerableUntilEpochMs.getOrDefault(player.getUniqueId(), 0L) >= now) {
            event.setCancelled(true);
            player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 8, 0.4, 0.2, 0.4, 0.02);
            double augmentRefund = growth.onPreciseDodge(player);
            runs.mutate(run -> {
                RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                state.ap = Math.min(state.maxAp, state.ap + 10.0 + augmentRefund);
            });
            telemetry.event(runs.current().orElseThrow().runId, "DODGE_SUCCESS",
                    "{\"refund\":" + round(10.0 + augmentRefund) + "}");
            return;
        }
        event.setDamage(event.getDamage() * growth.reactiveIncomingDamageMultiplier(player));
        event.setDamage(event.getDamage() * DeathRuntimePolicy.recoveryDamageMultiplier(now,
                playerState.reviveProtectionUntilEpochMs, playerState.reviveTailProtectionUntilEpochMs));
        if (reviveProtected(player)) event.setDamage(event.getDamage() * 0.50);
        interruptReviveContributionOnDamage(player, event.getFinalDamage());
        ritualDamage.accept(player, event.getFinalDamage() * PLAYER_HP_SCALE);
        growth.onIncomingDamage(player, event.getFinalDamage());
        switch (PlayerLifePolicy.evaluate(playerState.lifeState, player.getHealth(), event.getFinalDamage())) {
            case BLOCK -> event.setCancelled(true);
            case ENTER_DOWNED -> {
                event.setCancelled(true);
                if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
                    if (playerState.voidRescueUsed) {
                        completeDeath(player, "VOID_RESCUE_EXHAUSTED");
                        break;
                    }
                    rescueFromVoid(player, now);
                }
                enterDowned(player);
            }
            case ALLOW -> {
                if (event.getFinalDamage() > 0.0) {
                    statuses.remove(player, "SLEEP", 64);
                    runs.mutate(run -> {
                        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                        state.lastDamageAtEpochMs = now;
                        state.apRegenBlockedUntilEpochMs = now + 1500L;
                    });
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBowShoot(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player && runs.isRunningMember(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAnimation(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING || !runs.isRunningMember(event.getPlayer())
                || !inCombatStance(event.getPlayer())) {
            return;
        }
        routeLeft(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!runs.isRunningMember(player)) {
            return;
        }
        if (isActionRestricted(player)) {
            event.setCancelled(true);
            showRestrictedAction(player);
            return;
        }
        if (!inCombatStance(player)) {
            return;
        }
        Action action = event.getAction();
        if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            CombatInputPolicy.LeftDisposition disposition = routeLeft(player);
            if (action == Action.LEFT_CLICK_BLOCK && disposition.cancelsBlockDamage()) event.setCancelled(true);
            return;
        }
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            executeWeaponActive(player, player.isSneaking() ? 3 : 1);
            returnToCombatStance(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedBlockBreak(BlockBreakEvent event) {
        if (runs.isRunningMember(event.getPlayer()) && isActionRestricted(event.getPlayer())) {
            event.setCancelled(true);
            showRestrictedAction(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedBlockPlace(BlockPlaceEvent event) {
        if (runs.isRunningMember(event.getPlayer()) && isActionRestricted(event.getPlayer())) {
            event.setCancelled(true);
            showRestrictedAction(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && runs.isRunningMember(player) && isActionRestricted(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedDrop(PlayerDropItemEvent event) {
        if (runs.isRunningMember(event.getPlayer()) && isActionRestricted(event.getPlayer())) {
            event.setCancelled(true);
            showRestrictedAction(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player && runs.isRunningMember(player) && isActionRestricted(player)) {
            event.setCancelled(true);
            showRestrictedAction(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && runs.isRunningMember(player) && isActionRestricted(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player && runs.isRunningMember(player) && isActionRestricted(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedSprint(PlayerToggleSprintEvent event) {
        if (event.isSprinting() && runs.isRunningMember(event.getPlayer())
                && (isMovementRestricted(event.getPlayer()) || hasShortGuard(event.getPlayer()))) {
            event.setCancelled(true);
            event.getPlayer().setSprinting(false);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRestrictedJump(PlayerJumpEvent event) {
        if (runs.isRunningMember(event.getPlayer())
                && (isMovementRestricted(event.getPlayer()) || hasShortGuard(event.getPlayer()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLifeStateMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!runs.isRunningMember(player) || !event.hasChangedPosition() || event.getTo() == null) return;
        if (event instanceof PlayerTeleportEvent && permittedRestrictedTeleports.contains(player.getUniqueId())) return;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if ("DOWNED_GRACE".equals(state.lifeState)) {
            Location locked = from.clone();
            locked.setYaw(to.getYaw());
            locked.setPitch(to.getPitch());
            event.setTo(locked);
            return;
        }
        if (!("DOWNED".equals(state.lifeState) || "BEING_REVIVED".equals(state.lifeState))) return;
        if ((player.isClimbing() && to.getY() > from.getY())
                || (player.isSwimming() && to.getY() < from.getY())) {
            Location limited = to.clone();
            limited.setY(from.getY());
            event.setTo(limited);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRestrictedTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (!runs.isRunningMember(player) || permittedRestrictedTeleports.contains(player.getUniqueId())) return;
        if (runs.playerState(player.getUniqueId()).map(state -> isDowned(state.lifeState)).orElse(false)) {
            event.setCancelled(true);
            showRestrictedAction(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRestrictedMount(EntityMountEvent event) {
        if (event.getEntity() instanceof Player player && runs.isRunningMember(player) && isActionRestricted(player)) {
            event.setCancelled(true);
            showRestrictedAction(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDownedKnockback(EntityKnockbackEvent event) {
        if (!(event.getEntity() instanceof Player player) || !runs.isRunningMember(player)) return;
        String lifeState = runs.playerState(player.getUniqueId()).map(state -> state.lifeState).orElse("");
        double fraction = DeathRuntimePolicy.knockbackFraction(lifeState);
        if (fraction < 1.0) event.setKnockback(event.getKnockback().clone().multiply(fraction));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (!runs.isRunningMember(event.getPlayer())) {
            return;
        }
        Player player = event.getPlayer();
        if (isActionRestricted(player)) {
            event.setCancelled(true);
            showRestrictedAction(player);
            return;
        }
        int originalSlot = player.getInventory().getHeldItemSlot();
        CombatInputPolicy.SwapHandDisposition disposition =
                CombatInputPolicy.swapHand(originalSlot, player.isSneaking());
        event.setCancelled(true);
        telemetry.event(runs.current().orElseThrow().runId, "F_INPUT_ROUTED",
                "{\"player\":\"" + player.getUniqueId() + "\",\"heldSlot\":"
                        + originalSlot + ",\"route\":\"" + disposition + "\"}");
        switch (disposition) {
            case PLAYER_MENU -> {
                cancelShortGuard(player);
                menuOpener.accept(player);
            }
            case SHORT_GUARD -> startShortGuard(player);
            case FIXED_OFFHAND_REJECTED -> ActionBarService.notice(player,
                    Component.text("보조무기는 고정 슬롯입니다. F 손 교환을 사용할 수 없습니다.",
                            NamedTextColor.GRAY), 30);
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            equipment.syncAuthoritativeEquipment(player);
            player.getInventory().setHeldItemSlot(originalSlot);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHeldSlot(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!runs.isRunningMember(player)) {
            return;
        }
        int slot = event.getNewSlot();
        CombatInputPolicy.SlotChangeDisposition disposition = CombatInputPolicy.slotChange(
                event.getPreviousSlot(), slot, player.isSneaking());
        switch (disposition) {
            case COMMON_ACTIVE -> {
                event.setCancelled(true);
                executeCommonActive(player, slot);
            }
            case QUICK_ITEM -> {
                event.setCancelled(true);
                executeQuickItem(player, slot - 4);
            }
            case VANILLA -> {
                if (slot != 0) cancelShortGuard(player);
                return;
            }
        }
        if (disposition.returnsToCombatStance()) returnToCombatStance(player);
    }

    @EventHandler
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || !runs.isRunningMember(player)) {
            return;
        }
        RunSnapshot.PlayerState life = runs.playerState(player.getUniqueId()).orElse(null);
        if (life != null && ("DOWNED".equals(life.lifeState) || "BEING_REVIVED".equals(life.lifeState))) {
            requestHelp(player, life);
            return;
        }
        if (!inCombatStance(player) || !requireActiveAction(player)) return;
        long now = Instant.now().toEpochMilli();
        long previous = lastSneakAtEpochMs.getOrDefault(player.getUniqueId(), 0L);
        lastSneakAtEpochMs.put(player.getUniqueId(), now);
        if (now - previous <= 300L) {
            executeDodge(player);
            lastSneakAtEpochMs.put(player.getUniqueId(), 0L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"SEASON_1".equals(run.runType) || !runs.isRunningMember(player)) return;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        long now = Instant.now().toEpochMilli();
        if (state == null || !RejoinProtectionPolicy.canActivate(state.lifeState,
                state.lastRejoinProtectionAtEpochMs, now)) return;
        runs.mutate(snapshot -> {
            RunSnapshot.PlayerState current = snapshot.players.get(player.getUniqueId().toString());
            current.lastRejoinProtectionAtEpochMs = now;
            current.rejoinProtectionUntilEpochMs = now + RejoinProtectionPolicy.DURATION_MILLIS;
        });
        player.sendMessage(ChatColor.YELLOW + "재접속 안전 시간 5초 — 피해 면역, 전투·아이템·블록 행동 금지, 이동 가능. "
                + "재발동은 60초 후 가능합니다.");
        ActionBarService.critical(player, Component.text("재접속 보호 5초 · 안전한 곳으로 이동",
                NamedTextColor.YELLOW), 80);
        telemetry.event(run.runId, "REJOIN_PROTECTION_STARTED", "{\"player\":\""
                + player.getUniqueId() + "\",\"until\":"
                + (now + RejoinProtectionPolicy.DURATION_MILLIS) + "}");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (entityPresentations != null) entityPresentations.downed(player, false);
        cancelQuickUse(player, "접속 종료로 사용 취소");
        cancelShortGuard(player);
        restoreArmedTestProductionAction(armedTestProductionActions.remove(player.getUniqueId()));
        parryReadyAtTicks.remove(player.getUniqueId());
        cancelAllReviveParticipation(player.getUniqueId(), "접속 종료로 구조 중단");
        RunSnapshot run = runs.current().orElse(null);
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (run == null || state == null || !"RUNNING".equals(run.state) || !isDowned(state.lifeState)) return;
        if ("SEASON_1".equals(run.runType)) {
            RunSnapshot.DownedInventoryState inventory = downedInventoryCapture.apply(player);
            runs.mutateAtomically(snapshot -> snapshot.players.get(state.uuid).downedInventory = inventory);
            if (!PartyWipePolicy.hasRegisteredAlive(run)) return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) return;
            RunSnapshot activeRun = runs.current().orElse(null);
            if (activeRun == null || !run.runId.equals(activeRun.runId) || !"RUNNING".equals(activeRun.state)) return;
            RunSnapshot.PlayerState current = runs.playerState(player.getUniqueId()).orElse(null);
            if (current != null && isDowned(current.lifeState)) {
                if ("SEASON_1".equals(activeRun.runType)) {
                    if (PartyWipePolicy.hasRegisteredAlive(activeRun)) {
                        completeOfflineDeath(player.getUniqueId(), "DOWNED_DISCONNECT");
                    }
                } else {
                    completeDeath(player, "DOWNED_DISCONNECT");
                }
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onProjectileHit(ProjectileHitEvent event) {
        Entity projectile = event.getEntity();
        PersistentDataContainer pdc = projectile.getPersistentDataContainer();
        String ownerId = pdc.get(projectileOwnerKey, PersistentDataType.STRING);
        String weaponId = pdc.get(projectileWeaponKey, PersistentDataType.STRING);
        if (ownerId == null || weaponId == null) {
            return;
        }
        Player player = Bukkit.getPlayer(UUID.fromString(ownerId));
        if (player == null) {
            return;
        }
        PrototypeContent.SkillDefinition basic = skills.basicAttack(weaponId);
        String skillId = projectile instanceof Trident ? "ws.trident.cast_recall.v1"
                : basic == null ? null : basic.id();
        if (event.getHitEntity() instanceof LivingEntity target && isPlayerAttackTarget(target)) {
            PrototypeContent.WeaponDefinition weapon = contentWeapon(player, weaponId);
            Location hit = skillEffectPoint(target);
            double damage = damageCombatEntity(player, target,
                    100.0 * weapon.attackCoefficients().get(0), weapon.breakDamage().get(0),
                    "projectile:" + projectile.getUniqueId());
            if (damage > 0.0 && skillId != null) skillVfx.impact(skillId, hit);
        } else if (event.getHitBlock() != null && skillId != null) {
            skillVfx.impact(skillId, projectile.getLocation());
        }
        if (projectile instanceof Trident) {
            storeThrownTrident(player, projectile.getLocation(), projectile.getUniqueId());
            projectile.setVelocity(new Vector());
            projectile.setGravity(false);
        } else {
            projectile.remove();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVanillaDeath(EntityDeathEvent event) {
        if (isCombatEntity(event.getEntity())) {
            if (entityPresentations != null) entityPresentations.remove(event.getEntity());
            event.getDrops().clear();
            event.setDroppedExp(0);
            recordPressureDefeat(event.getEntity());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onNaturalEnemyVanillaDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof LivingEntity living && isCombatEntity(living)
                && living.getPersistentDataContainer().has(naturalOriginKey, PersistentDataType.BYTE)) {
            // Registered HP is authoritative; fire, falls and unregistered hits cannot bypass it.
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPressureZombieTransform(EntityTransformEvent event) {
        if (event.getTransformReason() != EntityTransformEvent.TransformReason.DROWNED
                || !(event.getEntity() instanceof org.bukkit.entity.Zombie zombie)) return;
        PersistentDataContainer pdc = zombie.getPersistentDataContainer();
        String encounterId = pdc.get(pressureEncounterKey, PersistentDataType.STRING);
        String taggedRun = pdc.get(enemyRunIdKey, PersistentDataType.STRING);
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !run.runId.equals(taggedRun)) return;
        if (encounterId == null && !pdc.has(naturalOriginKey, PersistentDataType.BYTE)) return;
        if (encounterId != null && !run.encounters.containsKey(encounterId)) return;
        event.setCancelled(true);
        zombie.stopDrowning();
    }

    @EventHandler
    public void onReviveInteract(PlayerInteractEntityEvent event) {
        Player reviver = event.getPlayer();
        if (runs.isRunningMember(reviver) && isActionRestricted(reviver)) {
            event.setCancelled(true);
            showRestrictedAction(reviver);
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!(event.getRightClicked() instanceof Player target)
                || !runs.isRunningMember(reviver) || !runs.isRunningMember(target)) {
            return;
        }
        RunSnapshot.PlayerState targetState = runs.playerState(target.getUniqueId()).orElseThrow();
        if (!("DOWNED".equals(targetState.lifeState) || "BEING_REVIVED".equals(targetState.lifeState))) {
            return;
        }
        if (!reviver.isSneaking() || !validReviveGeometry(reviver, target)) {
            return;
        }
        event.setCancelled(true);
        if (runs.playerState(reviver.getUniqueId()).map(state -> state.ap < 5.0).orElse(true)) {
            ActionBarService.notice(reviver, Component.text("구조 시작에는 AP 5 이상이 필요합니다.", NamedTextColor.RED), 40);
            return;
        }
        long now = Instant.now().toEpochMilli();
        ReviveSession session = reviveSessions.computeIfAbsent(target.getUniqueId(),
                ignored -> new ReviveSession(target.getUniqueId(), now));
        if (!session.contributors.containsKey(reviver.getUniqueId()) && session.contributors.size() >= 2) {
            ActionBarService.notice(reviver, Component.text("이 대상은 이미 2명이 구조 중입니다.", NamedTextColor.RED), 40);
            return;
        }
        boolean newContributor = !session.contributors.containsKey(reviver.getUniqueId());
        session.contributors.computeIfAbsent(reviver.getUniqueId(), ignored ->
                new ReviveContributor(reviver.getUniqueId(), now, reviver.getLocation().clone()));
        runs.mutate(run -> {
            RunSnapshot.PlayerState state = run.players.get(target.getUniqueId().toString());
            state.lifeState = "BEING_REVIVED";
            state.reviveLastContributionAtEpochMs = now;
            state.reviveContributions.putIfAbsent(reviver.getUniqueId().toString(), 0.0);
        });
        if (newContributor) {
            skillVfx.context(SkillVfx.RESCUE, skillEffectPoint(reviver), skillEffectPoint(target));
        }
        reviver.sendMessage(ChatColor.YELLOW + target.getName() + " 구조 참여 — " + session.contributors.size() + "/2명");
        ActionBarService.critical(reviver, Component.text(target.getName() + " 구조 시작", NamedTextColor.YELLOW), 30);
        ActionBarService.critical(target, Component.text(reviver.getName() + "이(가) 구조 중", NamedTextColor.YELLOW), 30);
    }

    private CombatInputPolicy.LeftDisposition routeLeft(Player player) {
        if (!inCombatStance(player)) return CombatInputPolicy.LeftDisposition.VANILLA;
        long tick = Bukkit.getCurrentTick();
        if (cancelQuickUse(player, "좌클릭으로 사용 취소")) {
            lastLeftInputTick.put(player.getUniqueId(), tick);
            lastLeftDisposition.put(player.getUniqueId(), CombatInputPolicy.LeftDisposition.QUICK_ITEM_CANCELLED);
            return CombatInputPolicy.LeftDisposition.QUICK_ITEM_CANCELLED;
        }
        if (lastLeftInputTick.getOrDefault(player.getUniqueId(), Long.MIN_VALUE) == tick) {
            return lastLeftDisposition.getOrDefault(player.getUniqueId(), CombatInputPolicy.LeftDisposition.BASIC_ATTACK);
        }
        lastLeftInputTick.put(player.getUniqueId(), tick);
        cancelShortGuard(player);
        String weaponId = equipment.resolveWeaponId(player);
        double targetRange = content.weapon(weaponId).range();
        CombatInputPolicy.LeftDisposition disposition = CombatInputPolicy.leftClick(
                player.getInventory().getHeldItemSlot(), isActionRestricted(player), player.isSneaking(), weaponId,
                nearestTarget(player, targetRange).isPresent(), player.getTargetBlockExact(4) != null);
        lastLeftDisposition.put(player.getUniqueId(), disposition);
        switch (disposition) {
            case BASIC_ATTACK -> executeBasicAttack(player);
            case WEAPON_SKILL -> executeWeaponActive(player, 2);
            case RESTRICTED -> showRestrictedAction(player);
            case QUICK_ITEM_CANCELLED -> { }
            case VANILLA, VANILLA_MINING -> { }
        }
        if (disposition != CombatInputPolicy.LeftDisposition.VANILLA
                && disposition != CombatInputPolicy.LeftDisposition.VANILLA_MINING) returnToCombatStance(player);
        return disposition;
    }

    private boolean executeBasicAttack(Player player) {
        if (statuses.blocksWeaponAttack(player)) {
            showControlRestriction(player, "제어/무장 해제 — 무기 공격 불가");
            return false;
        }
        String weaponId = equipment.resolveWeaponId(player);
        if (!requireUsableWeapon(player)) return false;
        PrototypeContent.WeaponDefinition weapon = contentWeapon(player, weaponId);
        PrototypeContent.SkillDefinition basic = skills.basicAttack(weaponId);
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        if ("TRIDENT".equals(weaponId) && !"HELD".equals(state.tridentState)) {
            ActionBarService.notice(player, Component.text("삼지창을 먼저 회수하세요 (Shift+R)", NamedTextColor.RED), 40);
            return false;
        }
        long now = System.nanoTime();
        if (attackReadyAtNanos.getOrDefault(player.getUniqueId(), 0L) > now) {
            return false;
        }
        double apCost = growth.basicAttackApCost(player, weaponId, basic == null ? 0.0 : basic.apCost());
        boolean ranged = usesArrowAmmo(weaponId);
        boolean conserveAmmo = ranged
                && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < growth.ammoConserveChance(player);
        if (!commitWeaponCost(player, weaponId, apCost, ranged ? 1 : 0,
                "CROSSBOW".equals(weaponId), conserveAmmo, 0, false, 1, "BASIC_ATTACK")) return false;
        double cooldownMultiplier = runs.isTestRun()
                ? clamp(state.testCooldownMultiplier, 0.05, 10.0) : 1.0;
        int intervalTicks = basic == null ? weapon.intervalTicks() : skills.cooldownTicks(basic.id());
        attackReadyAtNanos.put(player.getUniqueId(), now
                + CombatMath.cooldownTicks(intervalTicks, cooldownMultiplier) * 50_000_000L);
        ComboState combo = combos.computeIfAbsent(player.getUniqueId(), ignored -> new ComboState());
        if (!weaponId.equals(combo.weaponId) || Instant.now().toEpochMilli() - combo.lastAttackAtEpochMs > 1250L) {
            combo.weaponId = weaponId;
            combo.stage = 0;
        }
        int stage = combo.stage % weapon.attackCoefficients().size();
        combo.stage = (stage + 1) % weapon.attackCoefficients().size();
        combo.lastAttackAtEpochMs = Instant.now().toEpochMilli();
        String executionId = UUID.randomUUID().toString();
        if (ranged) {
            float velocity = "CROSSBOW".equals(weaponId) ? 3.4f : 2.8f;
            Arrow arrow = player.getWorld().spawnArrow(player.getEyeLocation(), player.getEyeLocation().getDirection(), velocity, 0.0f);
            arrow.setShooter(player);
            arrow.setDamage(0.0);
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            arrow.getPersistentDataContainer().set(projectileOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            arrow.getPersistentDataContainer().set(projectileWeaponKey, PersistentDataType.STRING, weaponId);
            if (basic != null) skillVfx.projectileLaunch(basic.id(), player.getEyeLocation());
            return true;
        }
        List<LivingEntity> targets = coneTargets(player, weapon.range(), weapon.arcDegrees(), "UNARMED".equals(weaponId) ? 2 : 3);
        Location castOrigin = player.getLocation().add(0, 1.1, 0);
        Location endpoint = targets.isEmpty() ? null : skillEffectPoint(targets.getFirst());
        if (basic != null) skillVfx.cast(basic.id(), castOrigin, weapon.range(), weapon.arcDegrees(), endpoint);
        for (LivingEntity target : targets) {
            double raw = 100.0 * weapon.attackCoefficients().get(stage);
            double breakDamage = weapon.breakDamage().get(Math.min(stage, weapon.breakDamage().size() - 1));
            Location hit = skillEffectPoint(target);
            double damage = damageCombatEntity(player, target, raw, breakDamage, executionId + ":" + target.getUniqueId());
            if (damage > 0.0 && basic != null) skillVfx.impact(basic.id(), hit);
            applyWeaponStatus(player, target, weapon, stage, executionId);
        }
        return !targets.isEmpty();
    }

    private boolean executeWeaponActive(Player player, int slot) {
        cancelShortGuard(player);
        if (!requireActiveAction(player) || !requireUsableWeapon(player)) return false;
        if (statuses.blocksWeaponSkill(player)) {
            showControlRestriction(player, "제어/무장 해제/침묵 — 무기 스킬 불가");
            return false;
        }
        String weaponId = equipment.resolveWeaponId(player);
        PrototypeContent.SkillDefinition skill = skills.resolve(player, slot);
        if (skill == null) {
            ActionBarService.notice(player, Component.text("W" + slot + " 스킬이 비어 있습니다. Shift+F → 스킬에서 장착하세요.", NamedTextColor.RED), 50);
            return false;
        }
        if (!requireSkillReady(player, skill)) return false;
        double apCost = growth.skillApCost(player, skill.id(), skill.apCost());
        Location castOrigin = player.getLocation().add(0, 1.1, 0);
        if ("TRIDENT_TOGGLE".equals(skill.effect())) {
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
            boolean throwing = "HELD".equals(state.tridentState);
            Entity thrownTrident = throwing ? null : findEntity(state.tridentEntityUuid);
            boolean success = throwing
                    ? throwTrident(player, apCost, skill.id())
                    : recallTrident(player, growth.skillApCost(player, skill.id(), Math.min(20.0, skill.apCost())), skill.id());
            if (success) {
                startSkillCooldown(player, skill);
                if (throwing) skillVfx.projectileLaunch(skill.id(), castOrigin);
                else skillVfx.context(skill.id(), castOrigin, thrownTrident == null ? null : thrownTrident.getLocation());
            }
            return success;
        }
        if ("RELOAD".equals(skill.effect())) {
            if (!commitWeaponCost(player, weaponId, apCost, 2,
                    false, false, 2, false, 0, "SKILL:" + skill.id())) return false;
            startSkillCooldown(player, skill);
            skillVfx.cast(skill.id(), castOrigin, 0, 0, null);
            ActionBarService.notice(player, Component.text("순간 장전 · 탄창 +2", NamedTextColor.AQUA), 30);
            return true;
        }
        boolean ranged = usesArrowAmmo(weaponId);
        boolean conserveAmmo = ranged
                && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < growth.ammoConserveChance(player);
        if (!commitWeaponCost(player, weaponId, apCost, ranged ? 1 : 0,
                "CROSSBOW".equals(weaponId), conserveAmmo, 0, true, 1, "SKILL:" + skill.id())) return false;
        startSkillCooldown(player, skill);
        List<LivingEntity> targets = coneTargets(player, skill.range(), skill.arcDegrees(), skill.maxTargets());
        Location endpoint = targets.isEmpty() ? null : skillEffectPoint(targets.getFirst());
        boolean isGuardCut = SkillVfx.GUARD_CUT.equals(skill.id());
        List<LivingEntity> slashHits = isGuardCut && swordSlashVfx != null ? new ArrayList<>() : null;
        String executionId = "skill:" + skill.id() + ":" + UUID.randomUUID();
        CounterWindow counter = counterWindows.get(player.getUniqueId());
        boolean guardCounter = isGuardCut && counter != null
                && counter.runId().equals(runs.current().orElseThrow().runId)
                && runs.clockTick() <= counter.expiresAtTick();
        for (LivingEntity target : targets) {
            Location hit = skillEffectPoint(target);
            double damage = damageCombatEntity(player, target,
                    100.0 * skill.damageCoefficient() * (guardCounter ? 1.20 : 1.0), skill.breakDamage(),
                    executionId + ":" + target.getUniqueId());
            if (damage > 0.0) {
                skillVfx.impact(skill.id(), hit);
                if (slashHits != null) slashHits.add(target);
            }
            if (guardCounter && damage > 0.0 && skill.breakDamage() > 0.0) {
                recordInterruptMethod("COUNTER", target);
                counterWindows.remove(player.getUniqueId());
            }
            applySkillEffect(player, target, skill, executionId);
        }
        applyCasterSkillEffect(player, skill, targets);
        if ("ws.dagger.fading_feint.v1".equals(skill.id())) {
            castOrigin.setYaw(castOrigin.getYaw() + 180);
            castOrigin.setPitch(0);
            endpoint = null;
        }
        double visualRange = "ws.staff.purifying_field.v1".equals(skill.id()) ? 5.0 : skill.range();
        if (isGuardCut) {
            if (slashHits != null) {
                swordSlashVfx.play(player, castOrigin, castOrigin.getDirection(), skill.range(), skill.arcDegrees(), slashHits);
            }
            skillVfx.guardCut(castOrigin);
        } else {
            skillVfx.cast(skill.id(), castOrigin, visualRange, skill.arcDegrees(), endpoint);
        }
        ActionBarService.notice(player, Component.text("W" + slot + " " + skill.name() + " / AP -" + Math.round(apCost), NamedTextColor.AQUA), 30);
        return true;
    }

    private void executeCommonActive(Player player, int slot) {
        cancelShortGuard(player);
        if (!requireActiveAction(player)) return;
        if (statuses.blocksCommonSkill(player)) {
            showControlRestriction(player, "제어/침묵 — 공용 액티브 불가");
            return;
        }
        PrototypeContent.SkillDefinition skill = skills.resolveCommon(player, slot);
        if (skill == null) {
            ActionBarService.notice(player, Component.text("C" + slot + " 공용 액티브가 비어 있습니다.", NamedTextColor.RED), 40);
            return;
        }
        if (!requireSkillReady(player, skill)) return;
        boolean enemyTargetRequired = "MARK".equals(skill.effect()) || skill.id().contains("break_call");
        LivingEntity target = enemyTargetRequired ? nearestTarget(player, skill.range()).orElse(null)
                : "RESCUE_PULL".equals(skill.effect()) ? nearestDowned(player).orElse(null) : null;
        if (enemyTargetRequired && target == null) {
            ActionBarService.notice(player, Component.text("사거리 안에 대상이 없습니다", NamedTextColor.RED), 30);
            return;
        }
        if ("RESCUE_PULL".equals(skill.effect()) && target == null) {
            ActionBarService.notice(player, Component.text("8블록 안에 빈사 파티원이 없습니다", NamedTextColor.GRAY), 30);
            return;
        }
        String consumableId = skills.consumableId(skill.id());
        if (!consumableId.isBlank() && !equipment.hasRegisteredItem(player, consumableId)) {
            ActionBarService.notice(player, Component.text("필요 소모품이 없습니다: " + consumableId, NamedTextColor.RED), 40);
            return;
        }
        if (!consumableId.isBlank() && !canApplyQuickItem(player, consumableId)) return;
        if (!consumableId.isBlank() && !canUseLimitedConsumable(player, consumableId)) return;
        double apCost = growth.skillApCost(player, skill.id(), skill.apCost());
        double effectiveApCost = runs.effectiveApCost(player, apCost);
        boolean apStimTransaction = "AP_STIM".equals(skill.effect())
                && "WSI-CONS-AP_STIM".equals(consumableId);
        if (!runs.canConsumeAp(player, apCost)) {
            apFailure(player, apCost);
            return;
        }
        if (consumableId.isBlank()) {
            if (!runs.consumeAp(player, apCost)) {
                apFailure(player, apCost);
                return;
            }
        } else {
            String useScope = combatUseScope(player, true);
            if (!equipment.consumeQuickItem(player, consumableId, state -> {
                QuickConsumableMutation.commitUseCost(state, consumableId, useScope, effectiveApCost);
                if (apStimTransaction) QuickConsumableMutation.applyDirectDurableEffect(state, consumableId);
            })) return;
        }
        markCombatAction(player);
        startSkillCooldown(player, skill);
        Location castOrigin = player.getLocation().add(0, 1.1, 0);
        Location endpoint = target == null ? null : skillEffectPoint(target);
        if (!apStimTransaction) executeCommonEffect(player, skill, target);
        skillVfx.cast(skill.id(), castOrigin, skill.range(), skill.arcDegrees(), endpoint);
        ActionBarService.notice(player, Component.text("C" + slot + " " + skill.name()
                + " / AP -" + Math.round(apCost), NamedTextColor.LIGHT_PURPLE), 35);
    }

    private void executeQuickItem(Player player, int slot) {
        cancelShortGuard(player);
        if (!requireActiveAction(player)) return;
        String bound = equipment.quickBinding(player, slot);
        if (bound == null || !equipment.hasRegisteredItem(player, bound)) {
            ActionBarService.notice(player, Component.text("Q" + slot + " 소모품 없음", NamedTextColor.RED), 30);
            return;
        }
        if (!quickEffectSupported(bound)) {
            ActionBarService.notice(player, Component.text("아직 직접 사용할 수 없는 소모품입니다: " + bound, NamedTextColor.RED), 40);
            return;
        }
        String repairInstanceId = "WSI-CONS-REPAIR_KIT".equals(bound)
                ? equipment.mostDamagedEquippedInstanceId(player) : null;
        if ("WSI-CONS-REPAIR_KIT".equals(bound) && repairInstanceId == null) {
            ActionBarService.notice(player, Component.text("수리가 필요한 장착 장비가 없습니다", NamedTextColor.GRAY), 35);
            return;
        }
        String purifierInstanceId = "WSI-CONS-PORTABLE_PURIFIER_CHARGE".equals(bound) && facilityService != null
                ? facilityService.activePortablePurifierInstanceId(player) : null;
        if ("WSI-CONS-PORTABLE_PURIFIER_CHARGE".equals(bound) && purifierInstanceId == null) {
            ActionBarService.notice(player, Component.text("가동할 FAC-P05 휴대 정화기가 없습니다", NamedTextColor.RED), 40);
            return;
        }
        if (!canApplyQuickItem(player, bound)) return;
        if ("WSI-CONS-RATION_PACK".equals(bound)) {
            beginRationUse(player, slot, bound);
            return;
        }
        if (!canUseLimitedConsumable(player, bound)) return;
        boolean productionConsumable = bound.startsWith("WSI-CONS-");
        String useScope = productionConsumable ? combatUseScope(player, true) : null;
        long transactionNow = runs.clockNowMillis();
        boolean consumed = productionConsumable
                ? equipment.consumeQuickItemWithRunMutation(player, bound, run -> {
                    RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                    QuickConsumableMutation.commitUseCost(state, bound, useScope, 0.0);
                    QuickConsumableMutation.applyDirectDurableEffect(state, bound);
                    if (repairInstanceId != null && !equipment.applyQuickRepair(state, repairInstanceId)) {
                        throw new IllegalStateException("Repair target disappeared: " + repairInstanceId);
                    }
                    if (purifierInstanceId != null) {
                        facilityService.extendPortablePurifier(run, purifierInstanceId, 60_000L, transactionNow);
                    }
                }) : equipment.consumeQuickItem(player, bound);
        if (!consumed) return;
        var discovery = statuses.discoveryObservations();
        Set<String> priorStatuses = discovery == null ? Set.of() : discoveryStatusesBeforeQuickUse(player, bound);
        boolean duringCombat = !priorStatuses.isEmpty() && discovery.combatActive();
        if (repairInstanceId != null) equipment.finishQuickRepair(player, repairInstanceId);
        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                : player.getAttribute(Attribute.MAX_HEALTH).getValue();
        String result;
        switch (bound) {
            case "RATION" -> {
                player.setHealth(Math.min(maxHealth, player.getHealth() + 8.0));
                runs.mutateTransient(run -> {
                    RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                    state.ap = Math.min(state.maxAp, state.ap + 20.0);
                });
                result = "체력 +8 / AP +20";
            }
            case "BANDAGE" -> {
                player.setHealth(Math.min(maxHealth, player.getHealth() + 12.0));
                result = "체력 +12";
            }
            case "ANTIDOTE" -> {
                player.removePotionEffect(PotionEffectType.POISON);
                player.removePotionEffect(PotionEffectType.WITHER);
                player.removePotionEffect(PotionEffectType.WEAKNESS);
                player.removePotionEffect(PotionEffectType.SLOWNESS);
                result = "독·위더·약화·둔화 제거";
            }
            case "WSI-CONS-RATION_PACK" -> {
                player.setFoodLevel(Math.min(20, player.getFoodLevel() + 8));
                player.setSaturation(Math.min(20.0f, player.getSaturation() + 6.0f));
                result = "허기 +8 / 포화 +6";
            }
            case "WSI-CONS-BANDAGE" -> { removePlayerStatus(player, "bleed", 1); result = "BLEED 1중첩 제거"; }
            case "WSI-CONS-REPAIR_KIT" -> {
                result = "가장 손상된 장착 장비 40% 수리";
            }
            case "WSI-CONS-PURIFY_AMPOULE" -> {
                cleanseWeakEffects(player); result = "개인 오염 감소 / 약한 상태 정화";
            }
            case "WSI-CONS-AP_STIM" -> {
                result = "AP +10 / 5초간 초당 +3";
            }
            case "WSI-CONS-RESCUE_BRACE" -> {
                result = "다음 구조 중단 임계 +10%";
            }
            case "WSI-CONS-PORTABLE_PURIFIER_CHARGE" -> {
                result = "FAC-P05 가동시간 +60초";
            }
            case "WSI-CONS-ANTIDOTE_INJECTION" -> {
                int removed = statuses.remove(player, "POISON",
                        ConsumableRuntimePolicy.removableStacks(bound));
                if (removed == 0) player.removePotionEffect(PotionEffectType.POISON);
                result = "POISON " + Math.max(1, removed) + "중첩 제거";
            }
            case "WSI-CONS-COOLING_SALVE" -> {
                int removed = statuses.remove(player, "BURN",
                        ConsumableRuntimePolicy.removableStacks(bound));
                if (removed == 0) player.setFireTicks(0);
                statuses.reduceBurnDuration(player, ConsumableRuntimePolicy.COOLING_BURN_DURATION_MULTIPLIER,
                        ConsumableRuntimePolicy.COOLING_PROTECTION_MILLIS);
                result = "BURN " + removed + "중첩 제거 / 5초 지속시간 -25%";
            }
            case "WSI-CONS-TOURNIQUET" -> { removePlayerStatus(player, "bleed", 2); result = "BLEED 2중첩 제거"; }
            case "WSI-CONS-NEURAL_STABILIZER" -> {
                String removed = ConsumableRuntimePolicy.neuralCleansePriority().stream()
                        .filter(id -> statuses.active(player, id)).findFirst().orElseThrow();
                statuses.remove(player, removed, 1);
                result = removed + " 1개 제거";
            }
            case "WSI-CONS-REINFORCED_RESCUE_BRACE" -> {
                result = "다음 구조 중단 임계 +25%";
            }
            case "WSI-CONS-BIO_SHIELD_AMPOULE" -> {
                double shield = maxHealth * ConsumableRuntimePolicy.BIO_SHIELD_MAX_HP_FRACTION;
                double granted = Math.max(0.0, shield - player.getAbsorptionAmount());
                player.setAbsorptionAmount(player.getAbsorptionAmount() + granted);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline() && granted > 0.0) {
                        player.setAbsorptionAmount(Math.max(0.0, player.getAbsorptionAmount() - granted));
                    }
                }, ConsumableRuntimePolicy.BIO_SHIELD_DURATION_TICKS);
                result = "최대 HP 8% 보호막";
            }
            default -> { ActionBarService.notice(player, Component.text("지원하지 않는 Q 아이템 " + bound, NamedTextColor.RED), 40); return; }
        }
        if (discovery != null) {
            String useId = bound + ":" + transactionNow;
            for (String status : priorStatuses) {
                if (!discoveryStatusActive(player, status)) discovery.cleared(player, status, bound, useId, duringCombat);
            }
        }
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EAT, 0.8f, 1.0f);
        ProductionContentCatalog.ItemEntry definition = production.nonEquipmentItemsById().get(bound);
        String name = definition == null ? content.item(bound).name() : definition.name();
        ActionBarService.notice(player, Component.text("Q" + slot + " " + name + ": " + result, NamedTextColor.GREEN), 40);
    }

    private Set<String> discoveryStatusesBeforeQuickUse(Player player, String item) {
        Set<String> candidates = switch (item) {
            case "ANTIDOTE", "WSI-CONS-ANTIDOTE_INJECTION" -> Set.of("POISON");
            case "WSI-CONS-COOLING_SALVE" -> Set.of("BURN");
            case "WSI-CONS-BANDAGE", "WSI-CONS-TOURNIQUET" -> Set.of("BLEED");
            case "WSI-CONS-PURIFY_AMPOULE" -> Set.of("POISON", "BURN", "BLEED", "WEAKNESS", "SLOW", "VULNERABLE");
            case "WSI-CONS-NEURAL_STABILIZER" -> Set.of("ROOT", "SILENCE", "DISARM");
            default -> Set.of();
        };
        return candidates.stream().filter(status -> discoveryStatusActive(player, status))
                .collect(java.util.stream.Collectors.toSet());
    }

    private boolean discoveryStatusActive(Player player, String status) {
        return statuses.active(player, status) || ("POISON".equals(status) && player.hasPotionEffect(PotionEffectType.POISON))
                || ("BURN".equals(status) && player.getFireTicks() > 0);
    }

    private boolean quickEffectSupported(String id) {
        return Set.of("RATION", "BANDAGE", "ANTIDOTE", "WSI-CONS-RATION_PACK", "WSI-CONS-BANDAGE",
                "WSI-CONS-REPAIR_KIT", "WSI-CONS-PURIFY_AMPOULE", "WSI-CONS-AP_STIM",
                "WSI-CONS-RESCUE_BRACE", "WSI-CONS-PORTABLE_PURIFIER_CHARGE",
                "WSI-CONS-ANTIDOTE_INJECTION", "WSI-CONS-COOLING_SALVE", "WSI-CONS-TOURNIQUET",
                "WSI-CONS-NEURAL_STABILIZER", "WSI-CONS-REINFORCED_RESCUE_BRACE",
                "WSI-CONS-BIO_SHIELD_AMPOULE").contains(id);
    }

    private void beginRationUse(Player player, int slot, String itemId) {
        if (quickUseChannels.containsKey(player.getUniqueId())) {
            ActionBarService.notice(player, Component.text("이미 소모품을 사용 중입니다", NamedTextColor.RED), 30);
            return;
        }
        boolean inCombat = CombatUseScopePolicy.sharedScope(runs.current().orElseThrow()).isPresent()
                || runs.playerState(player.getUniqueId()).map(state ->
                state.personalCombatScopeExpiresAtEpochMs >= runs.clockNowMillis()).orElse(false);
        long durationTicks = ConsumableRuntimePolicy.rationUseTicks(inCombat);
        long startedTick = Bukkit.getCurrentTick();
        quickUseChannels.put(player.getUniqueId(), new QuickUseChannel(itemId, slot, startedTick,
                startedTick + durationTicks));
        ActionBarService.critical(player, Component.text("Q" + slot + " 야전 배급팩 섭취 시작 · "
                + durationTicks / 20 + "초 · 완료 시 1개 소비 · 좌클릭 취소", NamedTextColor.YELLOW), 40);
    }

    private void processQuickUseChannels() {
        if (quickUseChannels.isEmpty()) return;
        long tick = Bukkit.getCurrentTick();
        for (Map.Entry<UUID, QuickUseChannel> entry : new ArrayList<>(quickUseChannels.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            QuickUseChannel channel = entry.getValue();
            if (player == null || !player.isOnline()) {
                quickUseChannels.remove(entry.getKey());
                continue;
            }
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
            if (!runs.isRunningMember(player) || state == null || !"ACTIVE".equals(state.lifeState)) {
                cancelQuickUse(player, "행동 불가로 사용 취소");
                continue;
            }
            if (tick >= channel.completesAtTick) {
                quickUseChannels.remove(player.getUniqueId());
                if (!canApplyQuickItem(player, channel.itemId)) {
                    continue;
                }
                String useScope = combatUseScope(player, true);
                if (!equipment.consumeQuickItem(player, channel.itemId, mutable ->
                        QuickConsumableMutation.commitUseCost(mutable, channel.itemId, useScope, 0.0))) {
                    ActionBarService.critical(player, Component.text("야전 배급팩이 없어 섭취가 취소되었습니다",
                            NamedTextColor.RED), 35);
                    continue;
                }
                player.setFoodLevel(Math.min(20, player.getFoodLevel() + 8));
                player.setSaturation(Math.min(20.0f, player.getSaturation() + 6.0f));
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EAT, 0.8f, 1.0f);
                ActionBarService.critical(player, Component.text("Q" + channel.slot
                        + " 야전 배급팩: 허기 +8 / 포화 +6", NamedTextColor.GREEN), 40);
                continue;
            }
            if ((tick - channel.startedAtTick) % 10L == 0L) {
                long elapsed = tick - channel.startedAtTick;
                long total = channel.completesAtTick - channel.startedAtTick;
                int percent = (int) Math.min(99L, elapsed * 100L / Math.max(1L, total));
                ActionBarService.critical(player, Component.text("야전 배급팩 섭취 " + percent
                        + "% · 좌클릭 취소", NamedTextColor.YELLOW), 12);
            }
        }
    }

    private boolean cancelQuickUse(Player player, String reason) {
        QuickUseChannel cancelled = quickUseChannels.remove(player.getUniqueId());
        if (cancelled == null) return false;
        ActionBarService.critical(player, Component.text(reason + " · 아이템 미소비", NamedTextColor.RED), 35);
        return true;
    }

    public void shutdown() {
        runs.suspendPartyWipeClock();
        for (UUID playerId : new HashSet<>(quickUseChannels.keySet())) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) cancelQuickUse(player, "서버 종료로 사용 취소");
        }
        quickUseChannels.clear();
        shortGuards.clear();
        parryReadyAtTicks.clear();
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && "SEASON_1".equals(snapshot.runType) && "RUNNING".equals(snapshot.state)) {
            Map<String, RunSnapshot.DownedInventoryState> inventories = new LinkedHashMap<>();
            for (Player player : runs.onlineMembers()) {
                RunSnapshot.PlayerState state = snapshot.players.get(player.getUniqueId().toString());
                if (state.remainsId == null && (isDowned(state.lifeState) || "DEAD_PENDING".equals(state.lifeState))) {
                    inventories.put(state.uuid, downedInventoryCapture.apply(player));
                }
            }
            if (!inventories.isEmpty()) {
                runs.mutateAtomically(run -> inventories.forEach((id, inventory) ->
                        run.players.get(id).downedInventory = inventory));
            }
        }
    }

    private boolean canUseLimitedConsumable(Player player, String id) {
        int limit = ConsumableRuntimePolicy.combatLimit(id);
        if (limit == Integer.MAX_VALUE) return true;
        String scope = combatUseScope(player, false);
        int used = runs.playerState(player.getUniqueId()).map(state -> state.quickItemUsesByCombat == null ? 0
                : state.quickItemUsesByCombat.getOrDefault(scope + ":" + id, 0)).orElse(0);
        if (used < limit) return true;
        ActionBarService.notice(player, Component.text("현재 전투 사용 한도에 도달했습니다: " + id,
                NamedTextColor.RED), 40);
        return false;
    }

    private boolean canApplyQuickItem(Player player, String id) {
        boolean allowed = switch (id) {
            case "WSI-CONS-RATION_PACK" -> player.getFoodLevel() < 20;
            case "WSI-CONS-BANDAGE", "WSI-CONS-TOURNIQUET" -> statuses.active(player, "BLEED");
            case "WSI-CONS-ANTIDOTE_INJECTION" -> statuses.active(player, "POISON")
                    || player.hasPotionEffect(PotionEffectType.POISON);
            case "WSI-CONS-NEURAL_STABILIZER" -> {
                if (!ConsumableRuntimePolicy.neuralSelfUseAllowed(statuses.hardControlled(player))) {
                    ActionBarService.notice(player, Component.text("HARD_CC 중에는 자신에게 사용할 수 없습니다",
                            NamedTextColor.RED), 40);
                    yield false;
                }
                yield ConsumableRuntimePolicy.neuralCleansePriority().stream()
                        .anyMatch(status -> statuses.active(player, status));
            }
            case "WSI-CONS-AP_STIM" -> runs.playerState(player.getUniqueId())
                    .map(state -> state.apStimPulsesRemaining == 0).orElse(false);
            case "WSI-CONS-RESCUE_BRACE" -> runs.playerState(player.getUniqueId())
                    .map(state -> state.rescueInterruptThresholdBonus
                            < ConsumableRuntimePolicy.BASE_RESCUE_BRACE_THRESHOLD_BONUS).orElse(false);
            case "WSI-CONS-REINFORCED_RESCUE_BRACE" -> runs.playerState(player.getUniqueId())
                    .map(state -> state.rescueInterruptThresholdBonus
                            < ConsumableRuntimePolicy.REINFORCED_RESCUE_BRACE_THRESHOLD_BONUS).orElse(false);
            default -> true;
        };
        if (!allowed && !"WSI-CONS-NEURAL_STABILIZER".equals(id)) {
            ActionBarService.notice(player, Component.text("현재 적용할 수 없는 소모품입니다", NamedTextColor.GRAY), 35);
        } else if (!allowed && !statuses.hardControlled(player)) {
            ActionBarService.notice(player, Component.text("제거할 ROOT·SILENCE·DISARM이 없습니다",
                    NamedTextColor.GRAY), 35);
        }
        return allowed;
    }

    private String combatUseScope(Player player, boolean commitPersonalScope) {
        RunSnapshot run = runs.current().orElseThrow();
        java.util.Optional<String> shared = CombatUseScopePolicy.sharedScope(run);
        if (shared.isPresent()) return shared.get();
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        CombatUseScopePolicy.PersonalScope scope = CombatUseScopePolicy.personalScope(
                state.personalCombatSequence, state.personalCombatScopeExpiresAtEpochMs, runs.clockNowMillis());
        if (commitPersonalScope && scope.newlyOpened()) {
            runs.mutate(snapshot -> {
                RunSnapshot.PlayerState mutable = snapshot.players.get(player.getUniqueId().toString());
                mutable.personalCombatSequence = scope.sequence();
                mutable.personalCombatScopeExpiresAtEpochMs = scope.expiresAtEpochMs();
            });
        }
        return scope.key(run.runId);
    }

    private void markCombatAction(Player player) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || CombatUseScopePolicy.sharedScope(run).isPresent()) return;
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        if (state == null) return;
        long now = runs.clockNowMillis();
        runs.mutate(snapshot -> applyCombatActionScope(snapshot,
                snapshot.players.get(player.getUniqueId().toString()), now));
    }

    private static void applyCombatActionScope(RunSnapshot run, RunSnapshot.PlayerState state, long nowEpochMs) {
        if (state == null || CombatUseScopePolicy.sharedScope(run).isPresent()) return;
        CombatUseScopePolicy.PersonalScope scope = CombatUseScopePolicy.onCombatAction(
                state.personalCombatSequence, state.personalCombatScopeExpiresAtEpochMs, nowEpochMs);
        state.personalCombatSequence = scope.sequence();
        state.personalCombatScopeExpiresAtEpochMs = scope.expiresAtEpochMs();
    }

    private void removePlayerStatus(Player player, String id, int maximumStacks) {
        statuses.remove(player, id, maximumStacks);
        player.getPersistentDataContainer().remove(new NamespacedKey(plugin, "status_" + id));
    }

    private void executeDodge(Player player) {
        cancelShortGuard(player);
        if (statuses.blocksDodge(player)) {
            showControlRestriction(player, "제어 상태 — 회피 불가");
            return;
        }
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        double equipmentEvasion = Math.max(0.0, equipment.activeStat(player, "EVA"));
        double equipmentAdjustedCost = Math.max(10.0,
                PlayerStatPolicy.dodgeCost(state.investedStats) - Math.floor(equipmentEvasion / 3.0));
        double cost = growth.dodgeCost(player, equipmentAdjustedCost);
        if (!runs.consumeAp(player, cost)) {
            apFailure(player, cost);
            return;
        }
        markCombatAction(player);
        growth.onDodgeStarted(player, cost);
        Vector direction = player.getLocation().getDirection().setY(0).normalize();
        if (player.isSneaking()) {
            direction.multiply(-1.0);
        }
        double equipmentDistance = 1.0 + Math.min(0.30, equipmentEvasion * 0.01);
        player.setVelocity(direction.multiply(0.9 * PlayerStatPolicy.dodgeDistanceMultiplier(state.investedStats)
                * equipmentDistance).setY(0.12));
        invulnerableUntilEpochMs.put(player.getUniqueId(), Instant.now().plusMillis(450).toEpochMilli());
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.35f, 1.6f);
        ActionBarService.notice(player, Component.text("◇ 회피 / AP -" + Math.round(cost), NamedTextColor.AQUA), 24);
    }

    private void startShortGuard(Player player) {
        if (!equipment.isOffhandShieldUsable(player)) {
            ActionBarService.notice(player, Component.text("사용 가능한 보조 방패가 필요합니다.", NamedTextColor.RED), 35);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.45f, 0.7f);
            return;
        }
        long tick = Bukkit.getCurrentTick();
        ShortGuardPolicy.State existing = shortGuards.get(player.getUniqueId());
        if (existing != null) {
            ShortGuardPolicy.State advanced = ShortGuardPolicy.advance(existing, tick);
            if (advanced != null) {
                shortGuards.put(player.getUniqueId(), advanced);
                ActionBarService.notice(player, Component.text("현재 패링/단기 방어 실행이 끝나지 않았습니다.",
                        NamedTextColor.GRAY), 20);
                return;
            }
            parryReadyAtTicks.put(player.getUniqueId(), existing.parryReadyAtTick());
            shortGuards.remove(player.getUniqueId());
        }
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        double apBefore = state.ap;
        long readyAt = parryReadyAtTicks.getOrDefault(player.getUniqueId(), 0L);
        ShortGuardPolicy.Start start = ShortGuardPolicy.start(tick, apBefore, false, readyAt,
                ++guardInputSequence);
        if (!start.started()) {
            String message = "COOLDOWN".equals(start.result()) ? "패링 준비가 끝나지 않았습니다."
                    : "AP가 0이라 방어할 수 없습니다.";
            ActionBarService.notice(player, Component.text(message, NamedTextColor.RED), 30);
            return;
        }
        if (start.apAfter() != state.ap) {
            runs.mutateAtomically(run -> {
                RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
                if (!"ACTIVE".equals(mutable.lifeState) || Math.abs(mutable.ap - apBefore) > 1.0e-6) {
                    throw new IllegalStateException("Guard AP changed before start commit");
                }
                mutable.ap = start.apAfter();
            });
        }
        shortGuards.put(player.getUniqueId(), start.state());
        player.setSprinting(false);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 0.45f,
                "PARRY".equals(start.result()) ? 1.45f : 0.8f);
        ActionBarService.notice(player, Component.text("PARRY".equals(start.result())
                ? "패링 준비 · AP -15" : "AP 부족 · 3틱 뒤 단기 방어", NamedTextColor.YELLOW), 24);
        telemetry.event(runs.current().orElseThrow().runId, "SHORT_GUARD_STARTED",
                "{\"player\":\"" + player.getUniqueId() + "\",\"inputSequence\":"
                        + start.state().inputSequence() + ",\"mode\":\"" + start.result()
                        + "\",\"apBefore\":" + apBefore + ",\"apAfter\":" + start.apAfter() + "}");
        triggerArmedTestProductionAction(player);
    }

    private void processShortGuards() {
        if (shortGuards.isEmpty()) return;
        long tick = Bukkit.getCurrentTick();
        for (Map.Entry<UUID, ShortGuardPolicy.State> entry : new ArrayList<>(shortGuards.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline() || !runs.isRunningMember(player)
                    || isActionRestricted(player) || !inCombatStance(player)
                    || !equipment.isOffhandShieldUsable(player)) {
                cancelShortGuard(entry.getKey());
                continue;
            }
            ShortGuardPolicy.State advanced = ShortGuardPolicy.advance(entry.getValue(), tick);
            if (advanced == null) {
                parryReadyAtTicks.put(entry.getKey(), entry.getValue().parryReadyAtTick());
                shortGuards.remove(entry.getKey());
                continue;
            }
            shortGuards.put(entry.getKey(), advanced);
            if (advanced.phase() == ShortGuardPolicy.Phase.SHORT_GUARD && tick % 3L == 0L) {
                ActionBarService.show(player, Component.text("단기 방어 · AP "
                        + Math.round(runs.playerState(player.getUniqueId()).map(value -> value.ap).orElse(0.0)),
                        NamedTextColor.AQUA), 3, 90);
            }
        }
    }

    private boolean applyShortGuard(Player player, LivingEntity attacker, EnemyHitContext context,
                                    EntityDamageEvent event) {
        ShortGuardPolicy.State state = shortGuards.get(player.getUniqueId());
        if (state == null || attacker == null || context == null) return false;
        long tick = Bukkit.getCurrentTick();
        state = ShortGuardPolicy.advance(state, tick);
        if (state == null) {
            shortGuards.remove(player.getUniqueId());
            return false;
        }
        shortGuards.put(player.getUniqueId(), state);
        if (state.phase() == ShortGuardPolicy.Phase.PARRY_ACTIVE) {
            boolean success = facesSource(player, attacker, 150.0)
                    && ShortGuardPolicy.parryable(context.responseTags, context.tags);
            if (!success) {
                ShortGuardPolicy.State failed = ShortGuardPolicy.parryFailure(state, tick);
                shortGuards.put(player.getUniqueId(), failed);
                parryReadyAtTicks.put(player.getUniqueId(), failed.parryReadyAtTick());
                return false;
            }
            ShortGuardPolicy.State succeeded = ShortGuardPolicy.parrySuccess(state, tick);
            boolean committed = equipment.commitOffhandAction(player, 1,
                    "PARRY:" + context.executionId, run -> {
                RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
                mutable.ap = Math.min(mutable.maxAp, mutable.ap + ShortGuardPolicy.PARRY_REFUND);
            });
            if (!committed) throw new IllegalStateException("Parry durability transaction was rejected");
            event.setCancelled(true);
            context.outcome = HitOutcome.PARRIED;
            shortGuards.put(player.getUniqueId(), succeeded);
            parryReadyAtTicks.put(player.getUniqueId(), succeeded.parryReadyAtTick());
            double breakDamage = ShortGuardPolicy.normalizedGuardImpact(context.guardImpact, context.tags);
            applyBreak(attacker, breakDamage);
            counterWindows.put(player.getUniqueId(), new CounterWindow(runs.current().orElseThrow().runId, tick + 20L));
            if (breakDamage > 0.0) recordInterruptMethod("PARRY", attacker);
            if (context.tags.contains("INTERRUPTIBLE") && validInterruptEvidenceTarget(attacker)) {
                String pattern = context.executionId.split(":", 2)[0];
                recordChannelInterrupt("PARRY", pattern);
            }
            player.getWorld().spawnParticle(Particle.CRIT, player.getEyeLocation(), 18, 0.45, 0.45, 0.45, 0.08);
            player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 1.8f);
            ActionBarService.critical(player, Component.text("패링 성공 · AP +5", NamedTextColor.GOLD), 35);
            telemetry.event(runs.current().orElseThrow().runId, "PARRY_SUCCESS",
                    "{\"executionId\":\"" + context.executionId + "\"}");
            return true;
        }
        if (state.phase() != ShortGuardPolicy.Phase.SHORT_GUARD
                || !facesSource(player, attacker, 120.0)
                || !ShortGuardPolicy.guardable(context.responseTags, context.tags)) return false;
        double impact = ShortGuardPolicy.normalizedGuardImpact(context.guardImpact, context.tags);
        RunSnapshot.PlayerState before = runs.playerState(player.getUniqueId()).orElseThrow();
        boolean broken = before.ap <= impact + 1.0e-9;
        boolean committed = equipment.commitOffhandAction(player, 1,
                "GUARD:" + context.executionId, run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            mutable.ap = Math.max(0.0, mutable.ap - impact);
        });
        if (!committed) throw new IllegalStateException("Guard durability transaction was rejected");
        event.setDamage(event.getDamage() * ShortGuardPolicy.guardedDamageMultiplier(context.tags));
        context.outcome = HitOutcome.GUARDED;
        if (broken) {
            ShortGuardPolicy.State brokenState = ShortGuardPolicy.guardBroken(state, tick);
            shortGuards.put(player.getUniqueId(), brokenState);
            parryReadyAtTicks.put(player.getUniqueId(), brokenState.parryReadyAtTick());
            ActionBarService.critical(player, Component.text("가드 붕괴 · AP 0", NamedTextColor.RED), 35);
        } else {
            ActionBarService.notice(player, Component.text("단기 방어 · 가드 충격 AP -"
                    + Math.round(impact), NamedTextColor.AQUA), 24);
        }
        telemetry.event(runs.current().orElseThrow().runId, "SHORT_GUARD_HIT",
                "{\"player\":\"" + player.getUniqueId() + "\",\"executionId\":\""
                        + context.executionId + "\",\"impact\":" + impact + ",\"broken\":"
                        + broken + "}");
        return false;
    }

    private boolean facesSource(Player player, LivingEntity source, double fullAngleDegrees) {
        Vector facing = player.getEyeLocation().getDirection().setY(0.0);
        Vector toward = source.getEyeLocation().toVector().subtract(player.getEyeLocation().toVector()).setY(0.0);
        if (facing.lengthSquared() < 1.0e-6 || toward.lengthSquared() < 1.0e-6) return true;
        double threshold = Math.cos(Math.toRadians(fullAngleDegrees / 2.0));
        return facing.normalize().dot(toward.normalize()) + 1.0e-9 >= threshold;
    }

    private boolean hasShortGuard(Player player) {
        return shortGuards.containsKey(player.getUniqueId());
    }

    private void cancelShortGuard(Player player) {
        cancelShortGuard(player.getUniqueId());
    }

    private void cancelShortGuard(UUID playerId) {
        ShortGuardPolicy.State removed = shortGuards.remove(playerId);
        if (removed != null) parryReadyAtTicks.put(playerId, removed.parryReadyAtTick());
    }

    private boolean throwTrident(Player player, double cost, String skillId) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        if (!"HELD".equals(state.tridentState)) {
            ActionBarService.notice(player, Component.text("이미 투척 상태입니다", NamedTextColor.RED), 30);
            return false;
        }
        if (!runs.canConsumeAp(player, cost)) {
            apFailure(player, cost);
            return false;
        }
        Trident trident = player.getWorld().spawn(player.getEyeLocation(), Trident.class, entity -> {
            entity.setShooter(player);
            entity.setDamage(0.0);
            entity.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            entity.setVelocity(player.getEyeLocation().getDirection().multiply(2.2));
            entity.getPersistentDataContainer().set(projectileOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            entity.getPersistentDataContainer().set(projectileWeaponKey, PersistentDataType.STRING, "TRIDENT");
        });
        double effectiveApCost = runs.effectiveApCost(player, cost);
        long combatActionAtEpochMs = runs.clockNowMillis();
        try {
            boolean committed = equipment.commitMainWeaponAction(player, 1, "SKILL:" + skillId, run -> {
                RunSnapshot.PlayerState value = run.players.get(player.getUniqueId().toString());
                if (!"HELD".equals(value.tridentState)) {
                    throw new IllegalStateException("Trident state changed before throw commit");
                }
                CombatCostMutation.apply(value, new CombatCostMutation.Request(effectiveApCost,
                        CombatCostMutation.AmmoSource.NONE, 0, false, 0, 0, true));
                value.tridentState = "THROWN";
                value.tridentEntityUuid = trident.getUniqueId().toString();
                value.tridentThrownAtEpochMs = Instant.now().toEpochMilli();
                applyCombatActionScope(run, value, combatActionAtEpochMs);
            });
            if (!committed) {
                trident.remove();
                return false;
            }
        } catch (RuntimeException exception) {
            trident.remove();
            throw exception;
        }
        ActionBarService.notice(player, Component.text("공명 투창 / AP -" + Math.round(cost), NamedTextColor.AQUA), 30);
        return true;
    }

    private boolean recallTrident(Player player, double cost, String skillId) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        if ("HELD".equals(state.tridentState)) {
            ActionBarService.notice(player, Component.text("삼지창이 손에 있습니다", NamedTextColor.GRAY), 24);
            return false;
        }
        double chargedCost = "RETURNING".equals(state.tridentState) ? 0.0 : cost;
        if (!runs.canConsumeAp(player, chargedCost)) {
            apFailure(player, cost);
            return false;
        }
        double effectiveApCost = runs.effectiveApCost(player, chargedCost);
        long combatActionAtEpochMs = runs.clockNowMillis();
        boolean committed = equipment.commitMainWeaponAction(player, 1, "SKILL:" + skillId, run -> {
            RunSnapshot.PlayerState value = run.players.get(player.getUniqueId().toString());
            if ("HELD".equals(value.tridentState)) {
                throw new IllegalStateException("Trident was recovered before recall commit");
            }
            CombatCostMutation.apply(value, new CombatCostMutation.Request(effectiveApCost,
                    CombatCostMutation.AmmoSource.NONE, 0, false, 0, 0, true));
            value.tridentState = "RETURNING";
            applyCombatActionScope(run, value, combatActionAtEpochMs);
        });
        if (!committed) return false;
        ActionBarService.notice(player, Component.text("공명 회수 / AP -" + Math.round(cost), NamedTextColor.AQUA), 30);
        return true;
    }

    private void processTridents(long now) {
        for (Player player : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
            if ("HELD".equals(state.tridentState)) {
                continue;
            }
            Entity entity = findEntity(state.tridentEntityUuid);
            if (entity == null) {
                if ("RETURNING".equals(state.tridentState)) {
                    recoverTrident(player);
                } else if (!"RECOVERABLE".equals(state.tridentState)) {
                    runs.mutate(run -> run.players.get(player.getUniqueId().toString()).tridentState = "RECOVERABLE");
                }
                continue;
            }
            storeThrownTrident(player, entity.getLocation(), entity.getUniqueId());
            if (now - state.tridentThrownAtEpochMs >= 45_000L && !"RETURNING".equals(state.tridentState)) {
                runs.mutate(run -> run.players.get(player.getUniqueId().toString()).tridentState = "RETURNING");
            }
            if (!"RETURNING".equals(state.tridentState)) {
                continue;
            }
            Vector delta = player.getEyeLocation().toVector().subtract(entity.getLocation().toVector());
            if (delta.lengthSquared() <= 2.25) {
                entity.remove();
                recoverTrident(player);
                continue;
            }
            entity.setGravity(false);
            entity.setVelocity(delta.normalize().multiply(1.2));
            for (Entity nearby : entity.getNearbyEntities(1.2, 1.2, 1.2)) {
                if (nearby instanceof LivingEntity target && isPlayerAttackTarget(target)
                        && tridentHitCooldown.getOrDefault(target.getUniqueId(), 0L) < now) {
                    tridentHitCooldown.put(target.getUniqueId(), now + 3000L);
                    damageCombatEntity(player, target, 75.0, 60.0,
                            "trident-return:" + state.tridentEntityUuid + ":" + target.getUniqueId());
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 0, true, true));
                }
            }
        }
    }

    private void recoverTrident(Player player) {
        runs.mutate(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            state.tridentState = "HELD";
            state.tridentEntityUuid = null;
            state.tridentWorld = null;
        });
        equipment.syncAuthoritativeEquipment(player);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RETURN, 0.8f, 1.0f);
    }

    private void storeThrownTrident(Player player, Location location, UUID entityId) {
        runs.mutateTransient(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            if (!"RETURNING".equals(state.tridentState)) {
                state.tridentState = "THROWN";
            }
            state.tridentEntityUuid = entityId.toString();
            state.tridentWorld = location.getWorld().getName();
            state.tridentX = location.getX();
            state.tridentY = location.getY();
            state.tridentZ = location.getZ();
        });
    }

    private void enterDowned(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        if (!"ACTIVE".equals(state.lifeState)) {
            return;
        }
        if (DeathRuntimePolicy.fatalInsteadOfDowned(state.injuryStacks)) {
            completeDeath(player, "MAX_INJURY_FATAL");
            return;
        }
        long now = Instant.now().toEpochMilli();
        int nextInjury = state.injuryStacks + 1;
        double maximumHealth = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                : player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double downedMaximum = maximumHealth * DeathRuntimePolicy.downedHealthFraction(nextInjury);
        RunSnapshot.DownedInventoryState inventory = runs.current()
                .filter(run -> "SEASON_1".equals(run.runType)).map(run -> downedInventoryCapture.apply(player)).orElse(null);
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState value = run.players.get(player.getUniqueId().toString());
            value.lifeState = "DOWNED_GRACE";
            value.downedAtEpochMs = now;
            value.downedGraceUntilEpochMs = now + DeathRuntimePolicy.DOWNED_GRACE_MILLIS;
            value.downedMaxHp = downedMaximum;
            value.downedHp = downedMaximum;
            value.downedInventory = inventory;
            value.injuryStacks = nextInjury;
            value.reviveProgress = 0.0;
            value.reviveLastContributionAtEpochMs = 0L;
            value.reviveContributions.clear();
            value.reviveProtectionUntilEpochMs = 0L;
            value.reviveTailProtectionUntilEpochMs = 0L;
            value.ap = 0.0;
            runs.updatePartyWipeGrace(run, now);
        });
        invulnerableUntilEpochMs.remove(player.getUniqueId());
        cancelAllReviveParticipation(player.getUniqueId(), "구조자 빈사");
        reviveSessions.remove(player.getUniqueId());
        statuses.clearControls(player);
        player.setHealth(1.0);
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false));
        if (player.isInsideVehicle()) player.leaveVehicle();
        applyLifeMovementProfile(player, "DOWNED_GRACE");
        runs.broadcast(ChatColor.RED + "[빈사 보호] " + player.getName() + " — 부상 " + nextInjury
                + "/3 · " + DeathRuntimePolicy.DOWNED_GRACE_MILLIS / 1000.0 + "초");
        for (Player member : runs.onlineMembers()) {
            ActionBarService.critical(member, Component.text("[빈사] " + player.getName() + " — 웅크리고 우클릭하여 구조", NamedTextColor.RED), 80);
        }
        telemetry.event(runs.current().orElseThrow().runId, "PLAYER_STATE_CHANGED", "{\"state\":\"DOWNED\"}");
    }

    private void processRevives(long now) {
        for (Player target : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(target.getUniqueId()).orElseThrow();
            if ("BEING_REVIVED".equals(state.lifeState)) {
                reviveSessions.computeIfAbsent(target.getUniqueId(), ignored ->
                        new ReviveSession(target.getUniqueId(), now));
            }
        }
        List<UUID> removeSessions = new ArrayList<>();
        for (ReviveSession session : reviveSessions.values()) {
            Player target = Bukkit.getPlayer(session.target);
            RunSnapshot.PlayerState targetState = runs.playerState(session.target).orElse(null);
            if (target == null || targetState == null || !("DOWNED".equals(targetState.lifeState)
                    || "BEING_REVIVED".equals(targetState.lifeState))) {
                removeSessions.add(session.target);
                continue;
            }
            long elapsed = Math.max(0L, Math.min(250L, now - session.lastTickAtEpochMs));
            session.lastTickAtEpochMs = now;
            List<ReviveContributor> ordered = session.contributors.values().stream()
                    .sorted(Comparator.comparingLong(value -> value.startedAtEpochMs)).toList();
            List<UUID> invalid = new ArrayList<>();
            double weightedSpeed = 0.0;
            List<Player> activeContributors = new ArrayList<>();
            Map<UUID, Double> contributionWeights = new HashMap<>();
            for (int index = 0; index < ordered.size(); index++) {
                ReviveContributor contributor = ordered.get(index);
                Player reviver = Bukkit.getPlayer(contributor.playerUuid);
                if (!validReviveContributor(reviver, target, contributor)) {
                    invalid.add(contributor.playerUuid);
                    continue;
                }
                double apCost = DeathRuntimePolicy.reviveApCost(elapsed);
                if (apCost > 0.0 && !runs.consumeAp(reviver, apCost)) {
                    invalid.add(contributor.playerUuid);
                    ActionBarService.critical(reviver, Component.text("AP 부족으로 구조 중단", NamedTextColor.RED), 40);
                    continue;
                }
                runs.mutateTransient(run -> run.players.get(reviver.getUniqueId().toString())
                        .apRegenBlockedUntilEpochMs = now + 1_000L);
                double speed = growth.reviveSpeedMultiplier(reviver) * DeathRuntimePolicy.contributorWeight(index);
                RunSnapshot run = runs.current().orElseThrow();
                if (FacilityStateAccess.activeNear(run, "FAC-P07", target.getWorld().getName(),
                        target.getX(), target.getY(), target.getZ(), 12.0)) speed *= 1.15;
                weightedSpeed += speed;
                activeContributors.add(reviver);
                contributionWeights.put(reviver.getUniqueId(), speed);
            }
            invalid.forEach(contributorId -> {
                session.contributors.remove(contributorId);
                clearActiveRescueBrace(contributorId);
            });
            double previousProgress = targetState.reviveProgress;
            double nextProgress = previousProgress;
            if (!activeContributors.isEmpty()) {
                double delta = DeathRuntimePolicy.reviveProgressDelta(
                        Math.max(1, targetState.injuryStacks), elapsed, weightedSpeed);
                nextProgress = Math.min(1.0, previousProgress + delta);
                double creditedProgress = nextProgress - previousProgress;
                if (creditedProgress > 0.0) activateRescueBraces(activeContributors, creditedProgress);
                double totalWeight = weightedSpeed;
                double persistedProgress = nextProgress;
                runs.mutateTransient(run -> {
                    RunSnapshot.PlayerState value = run.players.get(session.target.toString());
                    value.lifeState = "BEING_REVIVED";
                    value.reviveProgress = persistedProgress;
                    value.reviveLastContributionAtEpochMs = now;
                    for (Player contributor : activeContributors) {
                        double share = contributionWeights.getOrDefault(contributor.getUniqueId(), 0.0) / totalWeight;
                        value.reviveContributions.merge(contributor.getUniqueId().toString(),
                                creditedProgress * share, Double::sum);
                    }
                });
            } else if (now - targetState.reviveLastContributionAtEpochMs > 500L) {
                nextProgress = Math.max(0.0, previousProgress - DeathRuntimePolicy.reviveProgressDecay(elapsed));
                double persistedProgress = nextProgress;
                runs.mutateTransient(run -> run.players.get(session.target.toString()).reviveProgress = persistedProgress);
                if (nextProgress <= 0.0) {
                    runs.mutate(run -> run.players.get(session.target.toString()).lifeState = "DOWNED");
                    removeSessions.add(session.target);
                    continue;
                }
            }
            int percent = (int) Math.round(nextProgress * 100.0);
            String progressText = "구조 " + percent + "% · " + activeContributors.size() + "/2명";
            ActionBarService.show(target, Component.text(progressText, NamedTextColor.AQUA), 3, 100);
            for (Player contributor : activeContributors) {
                ActionBarService.show(contributor, Component.text(target.getName() + " " + progressText,
                        NamedTextColor.AQUA), 3, 100);
            }
            if (nextProgress >= 1.0) {
                revive(target, activeContributors);
                removeSessions.add(session.target);
            }
        }
        for (UUID targetId : removeSessions) {
            ReviveSession removed = reviveSessions.remove(targetId);
            if (removed != null) removed.contributors.keySet().forEach(this::clearActiveRescueBrace);
        }
    }

    private void revive(Player target, List<Player> contributors) {
        RunSnapshot.PlayerState before = runs.playerState(target.getUniqueId()).orElseThrow();
        long downedAt = before.downedAtEpochMs;
        Player primary = contributors.stream().max(Comparator.comparingDouble(player ->
                before.reviveContributions.getOrDefault(player.getUniqueId().toString(), 0.0))).orElse(null);
        long now = Instant.now().toEpochMilli();
        runs.mutate(run -> {
            RunSnapshot.PlayerState state = run.players.get(target.getUniqueId().toString());
            com.lsc.corp.wsplugin.finale.FinalConfirmationPolicy.recordRescue(run, target.getUniqueId().toString(),
                    contributors.stream().map(player -> player.getUniqueId().toString()).toList());
            state.lifeState = "ACTIVE";
            state.downedInventory = null;
            state.downedAtEpochMs = 0L;
            state.downedGraceUntilEpochMs = 0L;
            state.downedHp = 0.0;
            state.downedMaxHp = 0.0;
            state.reviveProgress = 0.0;
            state.reviveLastContributionAtEpochMs = 0L;
            state.reviveProtectionUntilEpochMs = now + 2_000L;
            state.reviveTailProtectionUntilEpochMs = now + 3_000L;
            runs.updatePartyWipeGrace(run, now);
            state.ap = state.maxAp * 0.20;
        });
        target.removePotionEffect(PotionEffectType.SLOWNESS);
        target.removePotionEffect(PotionEffectType.GLOWING);
        restoreActiveMovementProfile(target);
        statuses.remove(target, "BURN", 64);
        statuses.remove(target, "POISON", 64);
        statuses.remove(target, "BLEED", 64);
        target.removePotionEffect(PotionEffectType.POISON);
        target.removePotionEffect(PotionEffectType.WITHER);
        target.setFireTicks(0);
        RunSnapshot.PlayerState revived = runs.playerState(target.getUniqueId()).orElseThrow();
        double maximum = target.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                : target.getAttribute(Attribute.MAX_HEALTH).getValue();
        target.setHealth(Math.max(1.0, maximum * DeathRuntimePolicy.reviveHealthFraction(
                Math.max(1, revived.injuryStacks))));
        if (primary != null) {
            growth.onReviveCompleted(primary, target);
            var discovery = statuses.discoveryObservations();
            if (discovery != null) discovery.rescued(primary, target, downedAt);
        }
        String rescuerNames = contributors.isEmpty() ? "파티" : contributors.stream().map(Player::getName)
                .collect(java.util.stream.Collectors.joining(", "));
        runs.broadcast(ChatColor.GREEN + rescuerNames + "이(가) " + target.getName() + "을 구조했습니다.");
        for (Player contributor : contributors) {
            ActionBarService.critical(contributor, Component.text(target.getName() + " 구조 완료", NamedTextColor.GREEN), 60);
        }
        ActionBarService.critical(target, Component.text("구조 완료 · 전투 복귀", NamedTextColor.GREEN), 60);
        telemetry.event(runs.current().orElseThrow().runId, "PLAYER_STATE_CHANGED", "{\"state\":\"ACTIVE\",\"reason\":\"REVIVED\",\"contributors\":"
                + contributors.size() + "}");
    }

    private boolean withinReviveRange(Player reviver, Player target) {
        return reviver.getWorld().equals(target.getWorld())
                && reviver.getLocation().distanceSquared(target.getLocation()) <= REVIVE_RANGE_SQUARED;
    }

    private boolean validReviveGeometry(Player reviver, Player target) {
        if (!withinReviveRange(reviver, target) || !reviver.hasLineOfSight(target)) return false;
        Vector direction = reviver.getEyeLocation().getDirection().normalize();
        Vector towardTarget = target.getEyeLocation().toVector().subtract(reviver.getEyeLocation().toVector());
        return towardTarget.lengthSquared() > 0.0001 && direction.dot(towardTarget.normalize()) >= 0.35;
    }

    private boolean validReviveContributor(Player reviver, Player target, ReviveContributor contributor) {
        if (reviver == null || !reviver.isOnline() || !runs.isRunningMember(reviver) || !reviver.isSneaking()) return false;
        if (!runs.playerState(reviver.getUniqueId()).map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)
                || statuses.blocksAllActions(reviver)) return false;
        if (!validReviveGeometry(reviver, target)) return false;
        return contributor.anchor.getWorld() != null && contributor.anchor.getWorld().equals(reviver.getWorld())
                && contributor.anchor.distanceSquared(reviver.getLocation()) <= 0.75 * 0.75;
    }

    private void interruptReviveContributionOnDamage(Player player, double finalDamage) {
        if (!isReviving(player) || !Double.isFinite(finalDamage) || finalDamage <= 0.0) return;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        double maximum = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                : player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double threshold = RescueBracePolicy.interruptFraction(state.activeRescueInterruptThresholdBonus);
        if (finalDamage + 1.0e-6 < maximum * threshold) return;
        cancelAllReviveParticipation(player.getUniqueId(), "강한 피해로 구조 중단");
    }

    private void activateRescueBraces(List<Player> contributors, double creditedProgress) {
        for (Player contributor : contributors) {
            RunSnapshot.PlayerState before = runs.playerState(contributor.getUniqueId()).orElse(null);
            if (before == null || before.rescueBraceCharges <= 0) continue;
            RescueBracePolicy.Activation activation = RescueBracePolicy.activate(before.rescueBraceCharges,
                    before.rescueInterruptThresholdBonus, before.activeRescueInterruptThresholdBonus,
                    creditedProgress);
            if (!activation.consumed()) continue;
            runs.mutate(run -> {
                RunSnapshot.PlayerState state = run.players.get(contributor.getUniqueId().toString());
                RescueBracePolicy.Activation current = RescueBracePolicy.activate(state.rescueBraceCharges,
                        state.rescueInterruptThresholdBonus, state.activeRescueInterruptThresholdBonus,
                        creditedProgress);
                state.rescueBraceCharges = current.charges();
                state.rescueInterruptThresholdBonus = current.pendingBonus();
                state.activeRescueInterruptThresholdBonus = current.activeBonus();
            });
            ActionBarService.notice(contributor, Component.text("구조 고정대 적용 · 중단 임계 +"
                    + Math.round(activation.activeBonus() * 100.0) + "%", NamedTextColor.YELLOW), 35);
        }
    }

    private void cancelAllReviveParticipation(UUID contributorId, String reason) {
        Player contributor = Bukkit.getPlayer(contributorId);
        for (ReviveSession session : reviveSessions.values()) {
            if (session.contributors.remove(contributorId) != null && contributor != null) {
                ActionBarService.critical(contributor, Component.text(reason, NamedTextColor.RED), 40);
            }
        }
        clearActiveRescueBrace(contributorId);
    }

    private void clearActiveRescueBrace(UUID contributorId) {
        if (runs.playerState(contributorId).map(state -> state.activeRescueInterruptThresholdBonus > 0.0)
                .orElse(false)) {
            runs.mutate(run -> run.players.get(contributorId.toString()).activeRescueInterruptThresholdBonus = 0.0);
        }
    }

    private boolean isReviving(Player player) {
        return reviveSessions.values().stream()
                .anyMatch(session -> session.contributors.containsKey(player.getUniqueId()));
    }

    private boolean reviveProtected(Player player) {
        for (ReviveSession session : reviveSessions.values()) {
            if (!session.target.equals(player.getUniqueId())
                    && !session.contributors.containsKey(player.getUniqueId())) continue;
            for (UUID contributorId : session.contributors.keySet()) {
                Player reviver = Bukkit.getPlayer(contributorId);
                if (reviver != null && growth.hasAugment(reviver, "AUG-P-014")) return true;
            }
        }
        return false;
    }

    private boolean isDamageOverTime(EntityDamageEvent.DamageCause cause) {
        return cause == EntityDamageEvent.DamageCause.FIRE_TICK
                || cause == EntityDamageEvent.DamageCause.POISON
                || cause == EntityDamageEvent.DamageCause.WITHER;
    }

    public void processLifeStates(long now) {
        for (Player player : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
            if ("DEAD_PENDING".equals(state.lifeState)) {
                completeDeath(player, Objects.requireNonNullElse(state.pendingDeathReason, "RECOVER_PENDING"));
                continue;
            }
            if ("DOWNED_GRACE".equals(state.lifeState) && now >= state.downedGraceUntilEpochMs) {
                runs.mutate(run -> run.players.get(player.getUniqueId().toString()).lifeState = "DOWNED");
                ActionBarService.critical(player, Component.text("빈사 상태 · 구조가 필요합니다.", NamedTextColor.RED), 60);
            }
        }
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && "SEASON_1".equals(snapshot.runType)) {
            settleSeasonWipe(now);
            return;
        }
        if (snapshot != null && "RUNNING".equals(snapshot.state)
                && snapshot.players.values().stream().noneMatch(state -> "DEAD_PENDING".equals(state.lifeState))
                && runs.survivableCount() == 0) {
            try {
                runs.stop("PARTY_WIPED", "system");
            } catch (java.io.IOException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private void settleSeasonWipe(long now) {
        runs.refreshPartyWipeGrace(now);
        RunSnapshot run = runs.current().orElseThrow();
        boolean graceExpired = PartyWipePolicy.shouldSettleDowned(run, now);
        for (String id : run.registeredPlayers) {
            UUID uuid = UUID.fromString(id);
            RunSnapshot.PlayerState state = runs.playerState(uuid).orElse(null);
            if (state == null) continue;
            Player player = Bukkit.getPlayer(uuid);
            if ("DEAD_PENDING".equals(state.lifeState) && (player == null || !player.isOnline())) {
                completeOfflineDeath(uuid, Objects.requireNonNullElse(state.pendingDeathReason, "RECOVER_PENDING"));
            } else if (graceExpired && isDowned(state.lifeState)) {
                if (player != null && player.isOnline()) completeDeath(player, "PARTY_WIPE_GRACE_EXPIRED");
                else completeOfflineDeath(uuid, "PARTY_WIPE_GRACE_EXPIRED");
            }
        }
        runs.failWipedParty();
    }

    private void synchronizeLifeMovement() {
        Set<UUID> online = new HashSet<>();
        for (Player player : runs.onlineMembers()) {
            online.add(player.getUniqueId());
            String lifeState = runs.playerState(player.getUniqueId()).map(state -> state.lifeState).orElse("");
            if (isDowned(lifeState)) {
                applyLifeMovementProfile(player, lifeState);
                player.setSprinting(false);
                player.removePotionEffect(PotionEffectType.SLOWNESS);
                if (player.isInsideVehicle()) player.leaveVehicle();
            } else if (lifeMovementProfiles.contains(player.getUniqueId())) {
                restoreActiveMovementProfile(player);
            }
        }
        lifeMovementProfiles.removeIf(uuid -> !online.contains(uuid));
    }

    private void applyLifeMovementProfile(Player player, String lifeState) {
        if (entityPresentations != null) entityPresentations.downed(player, true);
        var speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.setBaseValue(activeMovementSpeed(player) * DeathRuntimePolicy.movementFraction(lifeState));
        lifeMovementProfiles.add(player.getUniqueId());
    }

    private void restoreActiveMovementProfile(Player player) {
        if (entityPresentations != null) entityPresentations.downed(player, false);
        var speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(activeMovementSpeed(player));
        lifeMovementProfiles.remove(player.getUniqueId());
    }

    private double activeMovementSpeed(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return 0.11;
        return Math.min(0.16, PlayerStatPolicy.movementSpeed(state.investedStats)
                * (1.0 + equipment.activeStats(player).value("SPD") / 100.0));
    }

    private void enforceSpectatorBoundaries() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        SpectatorAnchor arena = activeArenaAnchor(snapshot);
        List<SpectatorAnchor> normalAnchors = arena == null ? spectatorAnchors(snapshot) : List.of(arena);
        if (normalAnchors.isEmpty()) return;
        for (Player spectator : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(spectator.getUniqueId()).orElse(null);
            if (state == null || !"DEAD".equals(state.lifeState) || spectator.getGameMode() != GameMode.SPECTATOR) {
                continue;
            }
            Entity viewed = spectator.getSpectatorTarget();
            if (viewed instanceof Player viewedPlayer && normalAnchors.stream()
                    .anyMatch(anchor -> anchor.player != null && anchor.player.equals(viewedPlayer))) continue;
            if (normalAnchors.stream().anyMatch(anchor -> anchor.contains(spectator.getLocation()))) continue;
            SpectatorAnchor nearest = normalAnchors.stream().min(Comparator.comparingDouble(anchor ->
                    anchor.distanceSquared(spectator.getLocation()))).orElse(null);
            if (nearest == null) continue;
            if (nearest.player != null && nearest.player.isOnline()) {
                teleportRestricted(spectator, nearest.player.getLocation());
                spectator.setSpectatorTarget(nearest.player);
            } else {
                teleportRestricted(spectator, nearest.location.clone().add(0.0, 2.0, 0.0));
            }
            ActionBarService.critical(spectator,
                    Component.text("관전 허용 영역으로 복귀했습니다.", NamedTextColor.YELLOW), 50);
            telemetry.event(snapshot.runId, "SPECTATOR_BOUNDARY_RECOVERY",
                    "{\"player\":\"" + spectator.getUniqueId() + "\",\"radius\":" + nearest.radius + "}");
        }
    }

    private SpectatorAnchor activeArenaAnchor(RunSnapshot snapshot) {
        RunSnapshot.FinalState finale = snapshot.finalObjective;
        if (finale != null && finale.state != null && finale.state.startsWith("ACTIVE_STAGE_")
                && finale.arenaWorld != null) {
            org.bukkit.World world = Bukkit.getWorld(finale.arenaWorld);
            if (world != null) return new SpectatorAnchor(new Location(world, finale.arenaX, finale.arenaY, finale.arenaZ),
                    DeathRuntimePolicy.spectatorArenaRadius(finale.objectiveId), null);
        }
        RunSnapshot.BossState boss = snapshot.boss;
        if (boss == null || !"ACTIVE".equals(boss.state) || boss.world == null) return null;
        org.bukkit.World world = Bukkit.getWorld(boss.world);
        if (world == null) return null;
        return new SpectatorAnchor(new Location(world, boss.x, boss.y, boss.z),
                DeathRuntimePolicy.spectatorArenaRadius(boss.bossId), null);
    }

    private List<SpectatorAnchor> spectatorAnchors(RunSnapshot snapshot) {
        List<SpectatorAnchor> anchors = new ArrayList<>();
        for (Player member : runs.onlineMembers()) {
            if (runs.playerState(member.getUniqueId()).map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)) {
                anchors.add(new SpectatorAnchor(member.getLocation(), 48.0, member));
            }
        }
        long now = Instant.now().toEpochMilli();
        for (RunSnapshot.FacilityInstanceState facility : FacilityStateAccess.instances(snapshot).values()) {
            if (!"ACTIVE".equals(facility.state) || FacilityStateAccess.expired(facility, now)
                    || facility.world == null) continue;
            org.bukkit.World world = Bukkit.getWorld(facility.world);
            if (world != null) anchors.add(new SpectatorAnchor(
                    new Location(world, facility.x + 0.5, facility.y + 0.5, facility.z + 0.5), 32.0, null));
        }
        return anchors;
    }

    private boolean teleportRestricted(Player player, Location destination) {
        permittedRestrictedTeleports.add(player.getUniqueId());
        try {
            return player.teleport(destination);
        } finally {
            permittedRestrictedTeleports.remove(player.getUniqueId());
        }
    }

    private void trackLastSafeLocations(long now) {
        for (Player player : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
            Location location = player.getLocation();
            if (state == null || !"ACTIVE".equals(state.lifeState) || !player.isOnGround()
                    || location.getBlock().isLiquid()
                    || !location.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) continue;
            runs.mutateTransient(run -> {
                RunSnapshot.PlayerState stored = run.players.get(player.getUniqueId().toString());
                stored.lastSafeWorld = location.getWorld().getName();
                stored.lastSafeX = location.getX();
                stored.lastSafeY = location.getY();
                stored.lastSafeZ = location.getZ();
                stored.lastSafeAtEpochMs = now;
            });
        }
    }

    private void rescueFromVoid(Player player, long now) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        Location destination = null;
        if (DeathRuntimePolicy.recentSafeLocation(now, state.lastSafeAtEpochMs) && state.lastSafeWorld != null) {
            org.bukkit.World world = Bukkit.getWorld(state.lastSafeWorld);
            if (world != null) destination = new Location(world, state.lastSafeX, state.lastSafeY, state.lastSafeZ);
        }
        if (destination == null) destination = player.getWorld().getSpawnLocation();
        runs.mutate(run -> run.players.get(player.getUniqueId().toString()).voidRescueUsed = true);
        player.teleport(destination);
        runs.broadcast(ChatColor.DARK_AQUA + player.getName() + "의 1회 공허 구조가 소모되었습니다.");
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_CHORUS_FRUIT_TELEPORT, 0.8f, 0.7f);
    }

    private void requestHelp(Player player, RunSnapshot.PlayerState state) {
        long now = Instant.now().toEpochMilli();
        if (!DeathRuntimePolicy.helpSignalReady(now, state.helpSignalCooldownUntilEpochMs)) {
            double seconds = Math.ceil((state.helpSignalCooldownUntilEpochMs - now) / 1000.0);
            ActionBarService.critical(player, Component.text("도움 요청 재사용 " + (int) seconds + "초",
                    NamedTextColor.RED), 30);
            return;
        }
        runs.mutate(run -> run.players.get(player.getUniqueId().toString())
                .helpSignalCooldownUntilEpochMs = now + 10_000L);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0),
                28, 0.45, 0.8, 0.45, 0.02);
        List<Player> presentationViewers = new ArrayList<>();
        for (Player member : runs.onlineMembers()) {
            if (member.equals(player)) continue;
            RunSnapshot.PlayerState memberState = runs.playerState(member.getUniqueId()).orElse(null);
            if (memberState == null || !"ACTIVE".equals(memberState.lifeState)) continue;
            if (member.getWorld().equals(player.getWorld())) presentationViewers.add(member);
            String locationText = member.getWorld().equals(player.getWorld())
                    ? Math.round(member.getLocation().distance(player.getLocation())) + "m · "
                    + compassDirection(member.getLocation(), player.getLocation())
                    : "다른 차원";
            member.sendMessage(ChatColor.RED + "[도움 요청] " + player.getName() + " · " + locationText);
            ActionBarService.critical(member, Component.text("도움 요청: " + player.getName() + " · " + locationText,
                    NamedTextColor.RED), 60);
            member.playSound(member.getLocation(), Sound.BLOCK_BELL_USE, 0.75f, 1.2f);
        }
        if (entityPresentations != null) entityPresentations.help(player, presentationViewers);
        ActionBarService.critical(player, Component.text("도움 요청을 보냈습니다.", NamedTextColor.YELLOW), 60);
        telemetry.event(runs.current().orElseThrow().runId, "DOWNED_HELP_SIGNAL",
                "{\"player\":\"" + player.getUniqueId() + "\"}");
        var discovery = statuses.discoveryObservations();
        if (discovery != null) discovery.requestedHelp(player, state.downedAtEpochMs);
    }

    private String compassDirection(Location from, Location to) {
        double degrees = Math.toDegrees(Math.atan2(to.getX() - from.getX(), -(to.getZ() - from.getZ())));
        int index = Math.floorMod((int) Math.round(degrees / 45.0), 8);
        return List.of("북", "북동", "동", "남동", "남", "남서", "서", "북서").get(index);
    }

    private void applyDownedDamage(Player player, double finalDamage, double typeMultiplier) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        double damage = DeathRuntimePolicy.downedDamage(finalDamage, typeMultiplier, state.downedMaxHp);
        if (damage <= 0.0) return;
        double remaining = Math.max(0.0, state.downedHp - damage);
        runs.mutate(run -> {
            RunSnapshot.PlayerState current = run.players.get(player.getUniqueId().toString());
            current.downedHp = remaining;
            current.lastDamageAtEpochMs = Instant.now().toEpochMilli();
        });
        ActionBarService.critical(player, Component.text("빈사 체력 " + Math.round(remaining) + "/"
                + Math.round(state.downedMaxHp), remaining <= state.downedMaxHp * 0.25
                ? NamedTextColor.DARK_RED : NamedTextColor.RED), 45);
        if (remaining <= 0.0) completeDeath(player, "DOWNED_HP_ZERO");
    }

    private double downedDamageMultiplier(EntityDamageEvent event) {
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) return 0.50;
        LivingEntity source = combatAttacker(byEntity);
        if (source == null) return 0.50;
        String id = enemyId(source);
        ProductionContentCatalog.EnemyEntry entry = production.enemiesById().get(id);
        return id.startsWith("BOSS-") || production.bossesById().containsKey(id)
                || (entry != null && entry.elite()) ? 0.75 : 0.50;
    }

    private void completeDeath(Player player, String reason) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null || "DEAD".equals(state.lifeState)) return;
        cancelAllReviveParticipation(player.getUniqueId(), "구조자 완전 사망");
        reviveSessions.remove(player.getUniqueId());
        if (!"DEAD_PENDING".equals(state.lifeState)) {
            RunSnapshot.DownedInventoryState inventory = runs.current()
                    .filter(run -> "SEASON_1".equals(run.runType)).map(run -> downedInventoryCapture.apply(player)).orElse(null);
            beginDeath(player.getUniqueId(), reason, inventory);
        }
        if (!deathHandler.prepareDeath(player, reason)) {
            telemetry.event(runs.current().orElseThrow().runId, "PLAYER_DEATH_BLOCKED",
                    "{\"reason\":\"REMAINS_NOT_PERSISTED\"}");
            return;
        }
        statuses.clearOnDeath(player);
        restoreActiveMovementProfile(player);
        if (player.isOnline()) {
            player.setGameMode(GameMode.SPECTATOR);
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            player.removePotionEffect(PotionEffectType.GLOWING);
        }
        finishDeath(player.getUniqueId(), player.getName(), reason);
    }

    private void completeOfflineDeath(UUID player, String reason) {
        RunSnapshot.PlayerState state = runs.playerState(player).orElse(null);
        if (state == null || "DEAD".equals(state.lifeState)) return;
        if (!"DEAD_PENDING".equals(state.lifeState)) beginDeath(player, reason, null);
        if (offlineDeathHandler.test(player, reason)) finishDeath(player, state.lastKnownName, reason);
    }

    private void beginDeath(UUID player, String reason, RunSnapshot.DownedInventoryState inventory) {
        long now = Instant.now().toEpochMilli();
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.toString());
            state.lifeState = "DEAD_PENDING";
            state.pendingDeathReason = reason;
            if (inventory != null) state.downedInventory = inventory;
            runs.updatePartyWipeGrace(run, now);
        });
    }

    private void finishDeath(UUID player, String name, String reason) {
        long now = Instant.now().toEpochMilli();
        RunSnapshot.PlayerState owner = runs.playerState(player).orElseThrow();
        boolean committed = runs.commitOnceAtomically("death:" + player + ":" + owner.deathCount, "PLAYER_STATE_CHANGED",
                "{\"state\":\"DEAD\",\"reason\":\"" + reason + "\"}", run -> {
            RunSnapshot.PlayerState state = run.players.get(player.toString());
            state.lifeState = "DEAD";
            state.pendingDeathReason = null;
            state.downedInventory = null;
            runs.updatePartyWipeGrace(run, now);
        });
        if (!committed) return;
        runs.broadcast(ChatColor.DARK_RED + "[완전 사망] " + name);
        for (Player member : runs.onlineMembers()) {
            ActionBarService.critical(member, Component.text("[완전 사망] " + name, NamedTextColor.DARK_RED), 80);
        }
    }

    private void defeatEnemy(Player attacker, LivingEntity target, String enemyId) {
        UUID entityId = target.getUniqueId();
        ProductionContentCatalog.EnemyEntry productionEnemy = production.enemiesById().get(enemyId);
        boolean pressureEnemy = target.getPersistentDataContainer().has(pressureEncounterKey,
                PersistentDataType.STRING);
        boolean naturalEnemy = target.getPersistentDataContainer().has(naturalOriginKey,
                PersistentDataType.BYTE);
        if (productionEnemy != null) {
            List<Player> contributors = naturalEnemy
                    ? naturalEnemyContributors(entityId, attacker, target)
                    : productionContributors(entityId, attacker);
            if (!pressureEnemy && productionEnemy.rewardsPlayers()) {
                productionLootHandler.reward((naturalEnemy ? "natural-enemy:" : "enemy:")
                        + entityId, productionEnemy, contributors);
            }
            if (!pressureEnemy && productionEnemy.activityExp() > 0) {
                for (Player contributor : contributors) {
                    if (naturalEnemy) growth.awardNaturalEnemyExp(contributor, productionEnemy, entityId);
                    else growth.awardExp(contributor, productionEnemy.activityExp(),
                            "enemy-exp:" + entityId + ":" + contributor.getUniqueId());
                }
            }
            if (pressureEnemy && !rewardPurificationSample(attacker, target, productionEnemy, contributors)) {
                recordPressureDefeat(target);
            }
            runs.commitOnce("enemy-defeat:" + entityId, "ENEMY_DEFEATED",
                    "{\"enemyId\":\"" + enemyId + "\",\"contributors\":" + contributors.size() + "}", run -> { });
        }
        if (entityPresentations != null) entityPresentations.remove(target);
        target.remove();
        activeCombatEntities.remove(entityId);
        enemyContributions.remove(entityId);
        enemyContributionAt.remove(entityId);
        BossBar bar = breakBars.remove(entityId);
        if (bar != null) {
            bar.removeAll();
        }
        if (productionEnemy != null) return;
        PrototypeContent.EnemyDefinition definition = contentEnemy(enemyId);
        boolean rewarded = runs.commitOnce("enemy-defeat:" + entityId, "ENEMY_DEFEATED",
                "{\"enemyId\":\"" + enemyId + "\"}", run -> { });
        if (rewarded) for (var drop : definition.drops().entrySet()) {
            int amount = Math.max(1, (int) Math.floor(drop.getValue() * growth.resourceMultiplier(attacker)));
            itemRewardHandler.reward(attacker, drop.getKey(), amount);
        }
        for (Player member : runs.onlineMembers()) {
            growth.awardExp(member, definition.activityExp(), "enemy-exp:" + entityId + ":" + member.getUniqueId());
        }
    }

    private boolean rewardPurificationSample(Player attacker, LivingEntity target,
                                             ProductionContentCatalog.EnemyEntry enemy, List<Player> contributors) {
        if (earlyPurificationTrials == null || attacker == null || !contributors.contains(attacker)) return false;
        var data = target.getPersistentDataContainer();
        return earlyPurificationTrials.rewardPressureSample(attacker,
                data.get(enemyRunIdKey, PersistentDataType.STRING),
                data.get(pressureEncounterKey, PersistentDataType.STRING),
                data.get(pressureSlotKey, PersistentDataType.INTEGER), target.getUniqueId(), enemy,
                data.getOrDefault(enemyVariantKey, PersistentDataType.STRING, ""));
    }

    private void recordPressureDefeat(LivingEntity entity) {
        String encounterId = entity.getPersistentDataContainer().get(pressureEncounterKey,
                PersistentDataType.STRING);
        Integer slot = entity.getPersistentDataContainer().get(pressureSlotKey, PersistentDataType.INTEGER);
        if (encounterId == null || slot == null || slot < 0) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !run.encounters.containsKey(encounterId)) return;
        runs.mutateAtomically(snapshot -> snapshot.encounters.get(encounterId).defeatedSpawnSlots.add(slot));
    }

    private void applyWeaponStatus(Player attacker, LivingEntity target, PrototypeContent.WeaponDefinition weapon, int stage,
                                   String executionId) {
        RunSnapshot.PlayerState state = runs.playerState(attacker.getUniqueId()).orElse(null);
        double chance = weapon.statusChance() + (state == null ? 0.0 : PlayerStatPolicy.statusChanceBonus(state.investedStats))
                + growth.statusHitBonus(attacker, hasDamageOverTime(target));
        if (stage != weapon.attackCoefficients().size() - 1) return;
        applyStatus(attacker, target, weapon.statusId(), "basic:" + weapon.id(), chance,
                0.0, 0.0, executionId);
    }

    private StatusService.ApplyResult applyStatus(Player attacker, LivingEntity target, String statusId,
                                                   String sourceId, double chance, double durationSeconds,
                                                   double strength, String executionId) {
        StatusService.TargetGrade grade = statusTargetGrade(target);
        StatusService.ApplyResult result = statuses.apply(target, statusId,
                attacker == null ? null : attacker.getUniqueId(), sourceId, chance, durationSeconds,
                strength, executionId, grade);
        if (result.convertedToBreak()) {
            double maximum = target.getPersistentDataContainer().getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0);
            double multiplier = attacker == null ? 1.0 : growth.breakMultiplier(attacker)
                    * (1.0 + Math.max(0.0, equipment.activeStat(attacker, "BREAK_DAMAGE")) / 100.0);
            applyBreak(target, maximum * result.breakFraction() * multiplier);
            if (attacker != null) {
                if (maximum * result.breakFraction() * multiplier > 0.0) recordInterruptMethod("STATUS_CONVERT", target);
                ActionBarService.notice(attacker, Component.text(statusId + " → BREAK 변환", NamedTextColor.YELLOW), 28);
            }
        }
        return result;
    }

    private StatusService.TargetGrade statusTargetGrade(LivingEntity target) {
        if (interruptPractice.containsKey(target.getUniqueId())) {
            return StatusService.TargetGrade.valueOf(
                    com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().training().statusTargetGrade());
        }
        if (target instanceof Player) return StatusService.TargetGrade.PLAYER;
        String id = enemyId(target);
        if (id.startsWith("BOSS-") || production.bossesById().containsKey(id)) return StatusService.TargetGrade.BOSS;
        ProductionContentCatalog.EnemyEntry enemy = production.enemiesById().get(id);
        return enemy != null && enemy.elite() ? StatusService.TargetGrade.ELITE : StatusService.TargetGrade.NORMAL;
    }

    private List<LivingEntity> coneTargets(Player player, double range, double arcDegrees, int maximum) {
        Location origin = player.getEyeLocation();
        Vector facing = origin.getDirection().normalize();
        double minimumDot = Math.cos(Math.toRadians(arcDegrees / 2.0));
        Predicate<Entity> eligible = entity -> entity instanceof LivingEntity living && living != player
                && isPlayerAttackTarget(living);
        return player.getWorld().getNearbyEntities(origin, range, range, range, eligible).stream()
                .map(entity -> (LivingEntity) entity)
                .filter(entity -> {
                    Vector direction = entity.getEyeLocation().toVector().subtract(origin.toVector());
                    return direction.lengthSquared() <= range * range && facing.dot(direction.normalize()) >= minimumDot
                            && player.hasLineOfSight(entity);
                })
                .sorted(Comparator.comparingDouble(entity -> entity.getLocation().distanceSquared(player.getLocation())))
                .limit(maximum)
                .toList();
    }

    private java.util.Optional<LivingEntity> nearestTarget(Player player, double range) {
        RayTraceResult result = player.getWorld().rayTraceEntities(player.getEyeLocation(), player.getEyeLocation().getDirection(),
                range, 0.8, entity -> entity instanceof LivingEntity living && isPlayerAttackTarget(living));
        return result != null && result.getHitEntity() instanceof LivingEntity living
                && player.hasLineOfSight(living) ? java.util.Optional.of(living) : java.util.Optional.empty();
    }

    private void updateHud() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) {
            return;
        }
        for (Player player : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
            if (isDowned(state.lifeState)) {
                String rescue = switch (state.lifeState) {
                    case "DOWNED_GRACE" -> "보호";
                    case "BEING_REVIVED" -> "구조 " + Math.round(state.reviveProgress * 100.0) + "%";
                    default -> "웅크리기+우클릭 구조";
                };
                ActionBarService.renderHud(player, Component.text("빈사 체력 " + Math.round(state.downedHp) + "/"
                        + Math.round(state.downedMaxHp), HudTheme.DANGER)
                        .append(Component.text("  ·  부상 " + state.injuryStacks + "/3  ·  " + rescue, HudTheme.PARCHMENT)));
                continue;
            }
            String status = statuses.summary(player);
            String weaponId = equipment.resolveWeaponId(player);
            String ammoText = usesArrowAmmo(weaponId)
                    ? "  ·  화살 " + AmmoLedgerPolicy.balance(state.ammoLedger, AmmoLedgerPolicy.GENERAL_ARROW)
                    + ("CROSSBOW".equals(weaponId) ? " (탄창 " + state.crossbowLoadedAmmo + ")" : "") : "";
            String details = ammoText + (status.isBlank() ? "" : "  ·  " + status);
            Component readout = Component.text("Day " + snapshot.day, HudTheme.PEWTER);
            if (!detailedHudVisible.test(player)) {
                readout = readout.append(Component.text("  ·  AP " + Math.round(state.ap) + "/" + state.maxAp,
                                state.ap <= 20.0 ? HudTheme.DANGER : HudTheme.AMBER))
                        .append(Component.text("  ·  Lv." + state.level + "  ·  " + weaponId, HudTheme.PARCHMENT));
            }
            ActionBarService.renderHud(player, readout.append(Component.text(details, HudTheme.PARCHMENT)));
        }
    }

    private void updateBreakBar(LivingEntity target, double current, double maximum) {
        BossBar bar = breakBars.computeIfAbsent(target.getUniqueId(), ignored -> {
            String targetName = target.getCustomName();
            BossBar created = Bukkit.createBossBar(HudTheme.bossTitle("BREAK", HudTheme.AMBER,
                            targetName == null ? enemyId(target) : ChatColor.stripColor(targetName)),
                    BarColor.WHITE, BarStyle.SEGMENTED_10);
            runs.onlineMembers().forEach(created::addPlayer);
            return created;
        });
        bar.setProgress(Math.max(0.0, Math.min(1.0, current / maximum)));
        bar.setVisible(true);
    }

    private void refreshBreakBars() {
        breakBars.entrySet().removeIf(entry -> {
            Entity entity = findEntity(entry.getKey().toString());
            if (!(entity instanceof LivingEntity living) || !living.isValid()) {
                entry.getValue().removeAll();
                return true;
            }
            PersistentDataContainer pdc = living.getPersistentDataContainer();
            double current = pdc.getOrDefault(breakKey, PersistentDataType.DOUBLE, 0.0);
            double max = pdc.getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0);
            entry.getValue().setProgress(max <= 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, current / max)));
            return false;
        });
    }

    private boolean isCombatEntity(Entity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        String runId = pdc.get(enemyRunIdKey, PersistentDataType.STRING);
        return pdc.has(enemyIdKey, PersistentDataType.STRING)
                && runs.current().map(run -> run.runId.equals(runId)).orElse(false);
    }

    private boolean isNaturalMobTarget(Entity entity) {
        return entity instanceof Mob && entity.isValid() && !entity.isDead()
                && !entity.getPersistentDataContainer().has(enemyIdKey, PersistentDataType.STRING);
    }

    private boolean isPlayerAttackTarget(Entity entity) {
        return isCombatEntity(entity) || isNaturalMobTarget(entity);
    }

    private double damageNaturalMob(Player attacker, LivingEntity target, double rawDamage, String executionId) {
        double nativeDamage = NaturalMobCombatPolicy.vanillaDamage(rawDamage);
        if (nativeDamage <= 0.0) return 0.0;
        PlayerMobHitPermit permit = new PlayerMobHitPermit(attacker.getUniqueId(), target.getUniqueId());
        permittedNaturalMobHits.put(permit, -1.0);
        if (damageNumbers != null) damageNumbers.scaleNextVanillaHit(attacker, target, PLAYER_HP_SCALE);
        try {
            // A real native damage event preserves vanilla armor, drops and kill attribution.
            target.damage(nativeDamage, attacker);
            double applied = Math.max(0.0, permittedNaturalMobHits.getOrDefault(permit, -1.0));
            if (applied > 0.0) telemetry.event(runs.current().orElseThrow().runId, "COMBAT_RESULT",
                    "{\"executionId\":\"" + executionId + "\",\"targetId\":\"VANILLA_"
                            + target.getType().name() + "\",\"damage\":" + round(applied * PLAYER_HP_SCALE)
                            + ",\"nativeDamage\":" + round(applied) + "}");
            return applied * PLAYER_HP_SCALE;
        } finally {
            permittedNaturalMobHits.remove(permit);
            if (damageNumbers != null) damageNumbers.clearScaledVanillaHit(attacker, target);
        }
    }

    private String enemyId(Entity entity) {
        return entity.getPersistentDataContainer().getOrDefault(enemyIdKey, PersistentDataType.STRING, "UNKNOWN");
    }

    private double enemyAttackDamage(LivingEntity attacker) {
        Double override = attacker.getPersistentDataContainer().get(attackDamageOverrideKey, PersistentDataType.DOUBLE);
        if (override != null) {
            return override;
        }
        String id = enemyId(attacker);
        if (id.startsWith("BOSS-")) {
            ProductionContentCatalog.BossEntry boss = production.bossesById().get(id);
            return boss == null ? 110.0 : boss.attackDamage();
        }
        ProductionContentCatalog.EnemyEntry enemy = production.enemiesById().get(id);
        if (enemy != null) return enemy.attackDamage();
        return contentEnemy(id).attackDamage();
    }

    private void processProductionEnemyActions() {
        long tick = runs.clockTick();
        Set<UUID> live = new HashSet<>();
        for (UUID uuid : new HashSet<>(activeCombatEntities)) {
            Entity found = findEntity(uuid.toString());
            if (!(found instanceof LivingEntity enemy) || !enemy.isValid() || enemy.isDead()) continue;
            ProductionContentCatalog.EnemyEntry definition = production.enemiesById().get(enemyId(enemy));
            if (definition == null) continue;
            live.add(uuid);
            if (statuses.blocksAllActions(enemy)) continue;
            ProductionContentCatalog.ActionBundleEntry bundle = production.actionBundlesById()
                    .get(definition.actionBundleId());
            if (bundle == null || bundle.actions().isEmpty()) continue;
            ProductionContentCatalog.ActionEntry action = bundle.actions().getFirst();
            EnemyActionState state = productionActionStates.computeIfAbsent(uuid,
                    ignored -> new EnemyActionState(tick + 20L));
            if (state.targetUuid != null) {
                long actionTick = ProductionEnemyTestActionPolicy.actionTick(
                        state.testForced, tick, Bukkit.getCurrentTick());
                Player target = Bukkit.getPlayer(state.targetUuid);
                if (!lockedProductionTargetValid(enemy, definition, target, action.range())) {
                    clearEnemyTelegraphGlyph(enemy, action);
                    finishTestProductionAction(enemy, state);
                    state.targetUuid = null;
                    state.executeAtTick = 0L;
                    state.nextReadyTick = tick;
                    continue;
                }
                if (actionTick < state.executeAtTick) {
                    if (actionTick % 5L == 0L) {
                        showEnemyTelegraphGlyph(enemy, action, state.executeAtTick - actionTick);
                        telegraphEnemyAction(enemy, target, action);
                    }
                    continue;
                }
                clearEnemyTelegraphGlyph(enemy, action);
                executeProductionEnemyAction(enemy, target, action, actionTick);
                finishTestProductionAction(enemy, state);
                state.targetUuid = null;
                state.executeAtTick = 0L;
                state.nextReadyTick = tick + action.cooldownTicks();
                continue;
            }
            if (tick < state.nextReadyTick || !enemy.hasAI()
                    || enemy.getPersistentDataContainer().getOrDefault(groggyUntilKey,
                    PersistentDataType.LONG, 0L) > Instant.now().toEpochMilli()) continue;
            Player target = nearestProductionTarget(enemy, definition, action.range()).orElse(null);
            if (target == null) continue;
            applySkitter(enemy, target, tick);
            state.targetUuid = target.getUniqueId();
            String augment = enemy.getPersistentDataContainer().getOrDefault(
                    enemyAugmentKey, PersistentDataType.STRING, "");
            state.executeAtTick = tick + EnemyVariantPolicy.telegraphTicks(action.telegraphTicks(), augment);
            beginEnemyPresentation(enemy, definition.id(), action);
            showEnemyTelegraphGlyph(enemy, action, state.executeAtTick - tick);
            telegraphEnemyAction(enemy, target, action);
        }
        productionActionStates.keySet().removeIf(uuid -> !live.contains(uuid));
    }

    private ProductionContentCatalog.ActionEntry productionAction(LivingEntity enemy) {
        if (!isCombatEntity(enemy)) {
            throw new IllegalArgumentException("Target is not a WildSurvival combat entity");
        }
        ProductionContentCatalog.EnemyEntry definition = production.enemiesById().get(enemyId(enemy));
        if (definition == null) {
            throw new IllegalArgumentException("Target does not use a production enemy action bundle");
        }
        ProductionContentCatalog.ActionBundleEntry bundle = production.actionBundlesById()
                .get(definition.actionBundleId());
        if (bundle == null || bundle.actions().isEmpty()) {
            throw new IllegalArgumentException("Target has no executable production enemy action");
        }
        return bundle.actions().getFirst();
    }

    private void triggerArmedTestProductionAction(Player target) {
        ArmedTestProductionAction armed = armedTestProductionActions.remove(target.getUniqueId());
        if (armed == null) return;
        Entity found = findEntity(armed.enemyUuid().toString());
        if (!(found instanceof LivingEntity enemy) || !enemy.isValid() || enemy.isDead()) {
            restoreArmedTestProductionAction(armed);
            ActionBarService.critical(target, Component.text("검증할 적이 사라졌습니다.", NamedTextColor.RED), 30);
            return;
        }
        ProductionContentCatalog.ActionEntry action;
        try {
            action = productionAction(enemy);
        } catch (RuntimeException exception) {
            restoreArmedTestProductionAction(armed);
            throw exception;
        }
        scheduleTestProductionAction(enemy, target, action, armed.plan(), armed.restoreAi());
        target.sendMessage(ChatColor.YELLOW + "[Test Lab] " + armed.plan().mode()
                + " 검증 공격이 실제 패턴 경로에 예약되었습니다 (" + armed.plan().offsetTicks() + "틱).");
    }

    private void scheduleTestProductionAction(LivingEntity enemy, Player target,
                                              ProductionContentCatalog.ActionEntry action,
                                              ProductionEnemyTestActionPolicy.Plan plan,
                                              boolean restoreAi) {
        long logicalTick = runs.clockTick();
        long serverTick = Bukkit.getCurrentTick();
        EnemyActionState state = productionActionStates.computeIfAbsent(enemy.getUniqueId(),
                ignored -> new EnemyActionState(logicalTick));
        boolean restoreAfterTest = state.testForced ? state.restoreAiAfterTest : restoreAi;
        state.testForced = true;
        state.restoreAiAfterTest = restoreAfterTest;
        state.targetUuid = target.getUniqueId();
        state.executeAtTick = serverTick + plan.offsetTicks();
        state.nextReadyTick = logicalTick;
        enemy.setAI(false);
        beginEnemyPresentation(enemy, enemyId(enemy), action);
        showEnemyTelegraphGlyph(enemy, action, plan.offsetTicks());
        telegraphEnemyAction(enemy, target, action);
        telemetry.event(runs.current().orElseThrow().runId, "TEST_ENEMY_ACTION_SCHEDULED",
                "{\"enemyId\":\"" + enemyId(enemy) + "\",\"actionId\":\"" + action.id()
                        + "\",\"target\":\"" + target.getUniqueId() + "\",\"mode\":\""
                        + plan.mode() + "\",\"executeAtTick\":" + state.executeAtTick + "}");
    }

    private void finishTestProductionAction(LivingEntity enemy, EnemyActionState state) {
        if (!state.testForced) return;
        enemy.setAI(state.restoreAiAfterTest);
        state.testForced = false;
        state.restoreAiAfterTest = false;
    }

    private void restoreArmedTestProductionAction(ArmedTestProductionAction armed) {
        if (armed == null) return;
        Entity found = findEntity(armed.enemyUuid().toString());
        if (found instanceof LivingEntity enemy && enemy.isValid() && !enemy.isDead()) {
            enemy.setAI(armed.restoreAi());
        }
    }

    private java.util.Optional<Player> nearestProductionTarget(LivingEntity enemy,
                                                               ProductionContentCatalog.EnemyEntry definition,
                                                               double range) {
        double maximum = Math.max(3.0, range);
        UUID forcedTarget = statuses.tauntTarget(enemy).orElse(null);
        if (forcedTarget != null) {
            Player forced = Bukkit.getPlayer(forcedTarget);
            if (forced != null && forced.isOnline() && forced.getWorld().equals(enemy.getWorld())
                    && runs.playerState(forced.getUniqueId()).map(state -> "ACTIVE".equals(state.lifeState)).orElse(false)
                    && forced.getLocation().distanceSquared(enemy.getLocation()) <= maximum * maximum
                    && enemy.hasLineOfSight(forced)) return java.util.Optional.of(forced);
        }
        List<Player> candidates = runs.onlineMembers().stream()
                .filter(player -> player.getWorld().equals(enemy.getWorld()))
                .filter(player -> player.getLocation().distanceSquared(enemy.getLocation()) <= maximum * maximum)
                .filter(enemy::hasLineOfSight).toList();
        boolean activeAvailable = candidates.stream().anyMatch(player -> runs.playerState(player.getUniqueId())
                .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false));
        boolean executor = definition.flags().contains("DOWNED_EXECUTOR");
        return candidates.stream().filter(player -> DeathRuntimePolicy.enemyTargetPriority(executor,
                        runs.playerState(player.getUniqueId()).map(state -> state.lifeState).orElse(""),
                        activeAvailable) < Integer.MAX_VALUE)
                .min(Comparator.comparingInt((Player player) -> DeathRuntimePolicy.enemyTargetPriority(executor,
                                runs.playerState(player.getUniqueId()).map(state -> state.lifeState).orElse(""),
                                activeAvailable))
                        .thenComparingDouble(player -> player.getLocation().distanceSquared(enemy.getLocation())));
    }

    private boolean lockedProductionTargetValid(LivingEntity enemy,
                                                ProductionContentCatalog.EnemyEntry definition,
                                                Player target, double range) {
        if (target == null || !target.isOnline() || !target.getWorld().equals(enemy.getWorld())
                || target.getLocation().distanceSquared(enemy.getLocation()) > Math.max(3.0, range) * Math.max(3.0, range)
                || !enemy.hasLineOfSight(target)) return false;
        String lifeState = runs.playerState(target.getUniqueId()).map(state -> state.lifeState).orElse("");
        if ("ACTIVE".equals(lifeState)) return true;
        if (!("DOWNED".equals(lifeState) || "BEING_REVIVED".equals(lifeState))) return false;
        if (definition.flags().contains("DOWNED_EXECUTOR")) return true;
        return runs.onlineMembers().stream().filter(player -> player.getWorld().equals(enemy.getWorld()))
                .filter(player -> runs.playerState(player.getUniqueId())
                        .map(state -> "ACTIVE".equals(state.lifeState)).orElse(false))
                .filter(player -> player.getLocation().distanceSquared(enemy.getLocation())
                        <= Math.max(3.0, range) * Math.max(3.0, range))
                .noneMatch(enemy::hasLineOfSight);
    }

    private void beginEnemyPresentation(LivingEntity enemy, String id, ProductionContentCatalog.ActionEntry action) {
        if (entityPresentations != null && (!"EN-D18-E01".equals(id) || "ED20-CLING-TRAIL".equals(action.id()))) {
            entityPresentations.telegraph(enemy, id, action.id());
        }
    }

    private void showEnemyTelegraphGlyph(LivingEntity enemy, ProductionContentCatalog.ActionEntry action,
                                         long ticksUntilResolution) {
        if (entityPresentations != null && "ED50-PURIFY-JAM".equals(action.id()) && ticksUntilResolution > 0L) {
            entityPresentations.glyph(enemy, "purifier_jamming", (int) Math.min(ticksUntilResolution, 5L));
        }
    }

    private void clearEnemyTelegraphGlyph(LivingEntity enemy, ProductionContentCatalog.ActionEntry action) {
        if (entityPresentations != null && "ED50-PURIFY-JAM".equals(action.id())) {
            entityPresentations.clearGlyph(enemy, "purifier_jamming");
        }
    }

    private void telegraphEnemyAction(LivingEntity enemy, Player target,
                                      ProductionContentCatalog.ActionEntry action) {
        if (target == null || !target.isOnline() || !target.getWorld().equals(enemy.getWorld())) return;
        if (validInterruptEvidenceTarget(enemy) && runs.isRunningMember(target)
                && runs.playerState(target.getUniqueId()).map(player -> "ACTIVE".equals(player.lifeState)).orElse(false)) {
            String key = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().patternKey(action.id());
            commitInterruptEvidence(key, "INTERRUPT_PATTERN_OBSERVED", "{\"actionId\":\"" + action.id() + "\"}");
        }
        enemy.getWorld().spawnParticle(Particle.ENCHANTED_HIT, enemy.getEyeLocation(), 8, 0.35, 0.35, 0.35, 0.01);
        enemy.getWorld().spawnParticle(Particle.DUST_PLUME, target.getLocation().add(0, 0.1, 0),
                5, 0.45, 0.02, 0.45, 0.0);
        if (runs.clockTick() % 10L == 0L) {
            target.playSound(target.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.45f, 0.6f);
            ActionBarService.critical(target, Component.text(action.name() + " 전조", NamedTextColor.RED), 12);
        }
    }

    private void recordInterruptMethod(String tag, LivingEntity target) {
        if (!validInterruptEvidenceTarget(target) || target.getPersistentDataContainer()
                .getOrDefault(breakMaxKey, PersistentDataType.DOUBLE, 0.0) <= 0.0) return;
        String key = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().methodKey(tag);
        commitInterruptEvidence(key, "INTERRUPT_METHOD_OBSERVED", "{\"actionTag\":\"" + tag + "\"}");
    }

    private void interruptProductionChannel(LivingEntity target) {
        if (!validInterruptEvidenceTarget(target)) return;
        InterruptPractice practice = interruptPractice.get(target.getUniqueId());
        if (practice != null) {
            if (practice.announced() && runs.clockTick() < practice.executeAt()) {
                recordChannelInterrupt("BREAK", activePracticePattern(practice));
                advanceInterruptPractice(target.getUniqueId(), practice);
            }
            return;
        }
        EnemyActionState state = productionActionStates.get(target.getUniqueId());
        long tick = runs.clockTick();
        if (state == null || state.targetUuid == null || tick >= state.executeAtTick) return;
        var enemy = production.enemiesById().get(enemyId(target));
        var bundle = production.actionBundlesById().get(enemy.actionBundleId());
        if (bundle == null || bundle.actions().isEmpty()) return;
        var action = bundle.actions().getFirst();
        if (!action.tags().contains("INTERRUPTIBLE")) return;
        state.targetUuid = null;
        state.executeAtTick = 0L;
        state.nextReadyTick = tick + action.cooldownTicks();
        recordChannelInterrupt("BREAK", action.id());
    }

    private void recordChannelInterrupt(String method, String patternId) {
        String key = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard()
                .channelInterruptedKey(method, patternId);
        commitInterruptEvidence(key, "PATTERN_CHANNEL_INTERRUPTED", "{}");
    }

    private void commitInterruptEvidence(String key, String event, String payload) {
        if (!runs.current().orElseThrow().committedKeys.contains(key)) {
            runs.commitOnceAtomically(key, event, payload, candidate -> { });
        }
    }

    private boolean validInterruptEvidenceTarget(LivingEntity target) {
        RunSnapshot run = runs.current().orElse(null);
        ProductionContentCatalog.EnemyEntry definition = production.enemiesById().get(enemyId(target));
        return run != null && "RUNNING".equals(run.state) && "SEASON_1".equals(run.runType) && run.day >= 31
                && definition != null && definition.firstDay() >= 31 && definition.firstDay() < 40
                && run.runId.equals(target.getPersistentDataContainer().get(enemyRunIdKey, PersistentDataType.STRING));
    }

    private record CounterWindow(String runId, long expiresAtTick) { }

    public void startInterruptPractice(Player player, RunSnapshot.FacilityInstanceState facility) {
        var rule = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().training();
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"SEASON_1".equals(run.runType) || !runs.isRunningMember(player)
                || run.day < rule.minimumDay() || !requireActiveAction(player)
                || !rule.facilityId().equals(facility.facilityType) || !"ACTIVE".equals(facility.state)
                || facility.hp <= 0 || !player.getWorld().getName().equals(facility.world) || hasActiveEnemies()) {
            player.sendMessage(ChatColor.YELLOW + "Day 31 이후 안전하게 가동 중인 훈련 단말에서 시작하세요.");
            return;
        }
        Location terminal = new Location(player.getWorld(), facility.x + .5, facility.y + .5, facility.z + .5);
        if (player.getLocation().distanceSquared(terminal) > 4.5 * 4.5) return;
        Vector toward = player.getLocation().getDirection().setY(0);
        if (toward.lengthSquared() < 0.01) return;
        Location spawn = player.getLocation().clone().add(toward.normalize().multiply(2.5));
        if (!spawn.getBlock().isPassable() || spawn.getBlock().isLiquid()
                || !spawn.clone().add(0, 1, 0).getBlock().isPassable()
                || !spawn.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) {
            player.sendMessage(ChatColor.YELLOW + "바닥이 있는 빈 공간을 바라보고 훈련을 시작하세요.");
            return;
        }
        LivingEntity target = spawnProductionEnemy(rule.enemyTemplateId(), spawn, 1.0,
                "interrupt-practice:" + run.runId, 0);
        target.setAI(false);
        target.setPersistent(false);
        target.setCustomName(ChatColor.AQUA + "중단 훈련 표적");
        target.getPersistentDataContainer().set(breakMaxKey, PersistentDataType.DOUBLE, rule.initialBreak());
        long tick = runs.clockTick();
        interruptPractice.put(target.getUniqueId(), new InterruptPractice(run.runId, player.getUniqueId(),
                facility.instanceId, tick + rule.durationSeconds() * 20L, 0, tick + 10L, false));
        player.closeInventory();
        player.sendMessage(ChatColor.AQUA + "표적의 전조에 맞춰 패링하거나 브레이크를 채우세요. 유효 반격과 상태 변환도 기록합니다.");
    }

    private void tickInterruptPractice() {
        if (interruptPractice.isEmpty()) return;
        var rule = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().training();
        RunSnapshot run = runs.current().orElse(null);
        long tick = runs.clockTick();
        for (var entry : new ArrayList<>(interruptPractice.entrySet())) {
            UUID targetId = entry.getKey();
            InterruptPractice practice = entry.getValue();
            Entity entity = Bukkit.getEntity(targetId);
            Player caster = Bukkit.getPlayer(practice.caster());
            RunSnapshot.FacilityInstanceState station = run == null ? null : run.facilities.get(practice.facilityId());
            if (!(entity instanceof LivingEntity target) || caster == null || !caster.isOnline()
                    || run == null || !practice.runId().equals(run.runId) || !"RUNNING".equals(run.state)
                    || station == null || !"ACTIVE".equals(station.state) || station.hp <= 0
                    || tick >= practice.expiresAt() || !caster.getWorld().equals(target.getWorld())
                    || caster.getLocation().distanceSquared(target.getLocation())
                    > rule.maximumDistanceBlocks() * rule.maximumDistanceBlocks()
                    || !runs.playerState(caster.getUniqueId()).map(actor -> "ACTIVE".equals(actor.lifeState)).orElse(false)) {
                interruptPractice.remove(targetId);
                if (entity != null) entity.remove();
                continue;
            }
            if (tick < practice.executeAt()) continue;
            String pattern = activePracticePattern(practice);
            if (!practice.announced()) {
                ActionBarService.critical(caster, Component.text("훈련 전조 · 패링 또는 브레이크", NamedTextColor.GOLD),
                        rule.telegraphTicks());
                caster.playSound(caster.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, .7f, .8f);
                interruptPractice.put(targetId, new InterruptPractice(practice.runId(), practice.caster(),
                        practice.facilityId(), practice.expiresAt(), practice.pattern(), tick + rule.telegraphTicks(), true));
            } else {
                if (caster.getHealth() > 2.0 && target.hasLineOfSight(caster)) {
                    damagePlayerFromPattern(target, caster, 1.0, 25.0, List.of("INTERRUPTIBLE", "CHANNEL"),
                            List.of("PARRY", "GUARD"), pattern + ":" + tick);
                }
                advanceInterruptPractice(targetId, practice);
            }
        }
    }

    private String activePracticePattern(InterruptPractice practice) {
        var patterns = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().training().patterns();
        return patterns.get(Math.floorMod(practice.pattern(), patterns.size()));
    }

    private void advanceInterruptPractice(UUID targetId, InterruptPractice practice) {
        var rule = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard().training();
        interruptPractice.put(targetId, new InterruptPractice(practice.runId(), practice.caster(), practice.facilityId(),
                practice.expiresAt(), practice.pattern() + 1, runs.clockTick() + rule.betweenPatternsTicks(), false));
    }

    private record InterruptPractice(String runId, UUID caster, String facilityId, long expiresAt,
                                     int pattern, long executeAt, boolean announced) { }

    private void executeProductionEnemyAction(LivingEntity enemy, Player target,
                                              ProductionContentCatalog.ActionEntry action,
                                              long executionTick) {
        if (target == null || !target.isOnline() || !target.getWorld().equals(enemy.getWorld())
                || target.getLocation().distanceSquared(enemy.getLocation()) > action.range() * action.range()
                || !enemy.hasLineOfSight(target)) return;
        String augment = enemy.getPersistentDataContainer().getOrDefault(
                enemyAugmentKey, PersistentDataType.STRING, "");
        HitOutcome outcome = damagePlayerFromPattern(enemy, target, action.damage(),
                EnemyVariantPolicy.guardImpact(action.breakDamage(), augment),
                action.tags(), action.responseTags(), action.id() + ":" + executionTick);
        if (outcome != HitOutcome.REJECTED && midseasonDiscovery != null) {
            midseasonDiscovery.recordCombatObservation(target, enemy, action.id(), action.statusId());
        }
        boolean guardedStatusPassed = outcome != HitOutcome.GUARDED
                || java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.50;
        if (outcome != HitOutcome.PARRIED && guardedStatusPassed && !action.statusId().isBlank()
                && !"NONE".equals(action.statusId())
                && invulnerableUntilEpochMs.getOrDefault(target.getUniqueId(), 0L) < Instant.now().toEpochMilli()) {
            applyEnemyStatus(enemy, target, action);
        }
        enemy.getWorld().spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1, 0),
                2, 0.2, 0.2, 0.2, 0.0);
        enemy.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.65f, 0.75f);
        telemetry.event(runs.current().orElseThrow().runId, "ENEMY_ACTION_COMMITTED",
                "{\"enemyId\":\"" + enemyId(enemy) + "\",\"actionId\":\"" + action.id()
                + "\",\"target\":\"" + target.getUniqueId() + "\"}");
    }

    private void applySkitter(LivingEntity enemy, Player target, long tick) {
        PersistentDataContainer pdc = enemy.getPersistentDataContainer();
        if (!"MUT_SKITTER".equals(pdc.get(enemyMutationKey, PersistentDataType.STRING))
                || tick < pdc.getOrDefault(skitterReadyTickKey, PersistentDataType.LONG, 0L)) return;
        Vector forward = target.getLocation().toVector().subtract(enemy.getLocation().toVector()).setY(0.0);
        if (forward.lengthSquared() < 0.001) return;
        Vector side = new Vector(-forward.getZ(), 0.0, forward.getX()).normalize()
                .multiply(((enemy.getUniqueId().getLeastSignificantBits() & 1L) == 0L) ? 0.42 : -0.42);
        side.setY(0.10);
        enemy.setVelocity(side);
        pdc.set(skitterReadyTickKey, PersistentDataType.LONG, tick + 100L);
        enemy.getWorld().spawnParticle(Particle.CLOUD, enemy.getLocation().add(0, 0.2, 0),
                7, 0.35, 0.05, 0.35, 0.02);
    }

    private void applyEnemyStatus(LivingEntity enemy, Player target, ProductionContentCatalog.ActionEntry action) {
        StatusService.ApplyResult result = statuses.apply(target, action.statusId(), enemy.getUniqueId(), action.id(),
                1.0, 0.0, 0.0, "enemy-status:" + enemy.getUniqueId() + ":" + action.id()
                        + ":" + runs.clockTick(), StatusService.TargetGrade.PLAYER);
        if (result.applied()) {
            ActionBarService.critical(target, Component.text(action.statusId() + " 상태이상", NamedTextColor.DARK_RED), 35);
        } else if ("RESISTED".equals(result.reason())) {
            ActionBarService.notice(target, Component.text(action.statusId() + " 저항", NamedTextColor.GRAY), 24);
        }
    }

    private boolean playerStatusActive(Player player, String id) {
        return statusActive(player, id);
    }

    private void showControlRestriction(Player player, String message) {
        ActionBarService.notice(player, Component.text(message, NamedTextColor.RED), 35);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.65f);
    }

    private List<Player> productionContributors(UUID entityId, Player fallback) {
        Set<UUID> ids = new HashSet<>(enemyContributions.getOrDefault(entityId, Map.of()).keySet());
        if (fallback != null) ids.add(fallback.getUniqueId());
        return ids.stream().map(Bukkit::getPlayer).filter(java.util.Objects::nonNull)
                .filter(Player::isOnline).filter(runs::isMember)
                .sorted(Comparator.comparing(Player::getUniqueId)).toList();
    }

    private List<Player> naturalEnemyContributors(UUID entityId, Player fallback, LivingEntity target) {
        long now = Instant.now().toEpochMilli();
        Map<UUID, Long> recent = enemyContributionAt.getOrDefault(entityId, Map.of());
        return productionContributors(entityId, fallback).stream()
                .filter(player -> player.getWorld().equals(target.getWorld())
                        && player.getLocation().distanceSquared(target.getLocation()) <= 32.0 * 32.0
                        && (player.equals(fallback) || now - recent.getOrDefault(player.getUniqueId(), 0L) <= 15_000L)
                        && runs.playerState(player.getUniqueId())
                        .map(state -> !"DEAD".equals(state.lifeState) && !"DEAD_PENDING".equals(state.lifeState))
                        .orElse(false))
                .toList();
    }

    private LivingEntity combatAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof LivingEntity living && isCombatEntity(living)) {
            return living;
        }
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof LivingEntity living && isCombatEntity(living)) {
            return living;
        }
        return null;
    }

    private Entity naturalMobAttacker(EntityDamageByEntityEvent event) {
        if (isNaturalMobTarget(event.getDamager())) return event.getDamager();
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Entity shooter && isNaturalMobTarget(shooter)) return shooter;
        return null;
    }

    private PrototypeContent.EnemyDefinition contentEnemy(String id) {
        return content.enemy(id);
    }

    private PrototypeContent.WeaponDefinition contentWeapon(Player ignored, String id) {
        return content.weapon(id);
    }

    private Entity findEntity(String uuid) {
        if (uuid == null) {
            return null;
        }
        try {
            UUID id = UUID.fromString(uuid);
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                Entity entity = world.getEntity(id);
                if (entity != null) {
                    return entity;
                }
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return null;
    }

    private void apFailure(Player player, double required) {
        double current = runs.playerState(player.getUniqueId()).map(state -> state.ap).orElse(0.0);
        ActionBarService.notice(player, Component.text("AP 부족: 필요 " + Math.round(required) + " / 현재 " + Math.round(current), NamedTextColor.RED), 35);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.7f);
    }

    private boolean requireActiveAction(Player player) {
        if (ritualAction.test(player)) return false;
        if (ritualReturnProtected(player)) {
            ActionBarService.notice(player, Component.text("부활 보호 상태에서는 전투 행동을 할 수 없습니다.", NamedTextColor.RED), 25);
            return false;
        }
        if (!isActionRestricted(player)) return true;
        showRestrictedAction(player);
        return false;
    }

    private boolean ritualReturnProtected(Player player) {
        long now = runs.clockNowMillis();
        return runs.playerState(player.getUniqueId()).map(state -> state.ritualProtectionUntilEpochMs > now
                || "FACILITY_RITUAL".equals(state.pendingResurrectionType)).orElse(false);
    }

    private boolean requireUsableWeapon(Player player) {
        if (equipment.isMainWeaponUsable(player)) return true;
        ActionBarService.notice(player,
                Component.text("장비가 파손되었습니다. 장비 메뉴에서 수리해야 합니다.", NamedTextColor.RED), 45);
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.35f, 0.55f);
        return false;
    }

    private boolean isActionRestricted(Player player) {
        return isMovementRestricted(player) || rejoinProtected(player);
    }

    private boolean isMovementRestricted(Player player) {
        return runs.playerState(player.getUniqueId())
                .map(state -> !"ACTIVE".equals(state.lifeState)
                        || Instant.now().toEpochMilli() < state.reviveProtectionUntilEpochMs).orElse(true)
                || statuses.blocksAllActions(player) || isReviving(player);
    }

    private boolean rejoinProtected(Player player) {
        return runs.playerState(player.getUniqueId()).map(state -> RejoinProtectionPolicy.active(
                state.rejoinProtectionUntilEpochMs, Instant.now().toEpochMilli())).orElse(false);
    }

    static boolean isDowned(String lifeState) {
        return "DOWNED_GRACE".equals(lifeState) || "DOWNED".equals(lifeState)
                || "BEING_REVIVED".equals(lifeState);
    }

    private void showRestrictedAction(Player player) {
        long now = Instant.now().toEpochMilli();
        String message = isReviving(player) ? "구조 중에는 전투·아이템·블록 행동을 할 수 없습니다."
                : rejoinProtected(player)
                ? "재접속 보호 중에는 이동만 가능합니다. 전투·아이템·블록 행동은 5초 뒤 사용하세요."
                : runs.playerState(player.getUniqueId()).map(state -> now < state.reviveProtectionUntilEpochMs).orElse(false)
                ? "구조 직후 회복 보호 중에는 공격·아이템·시설 행동을 할 수 없습니다."
                : statuses.blocksAllActions(player)
                ? "강한 제어 상태에서는 행동할 수 없습니다."
                : "빈사·사망 상태에서는 이동과 도움 요청 외 행동을 할 수 없습니다.";
        ActionBarService.notice(player, Component.text(message, NamedTextColor.RED), 30);
    }

    private void applySkillEffect(Player attacker, LivingEntity target, PrototypeContent.SkillDefinition skill,
                                  String executionId) {
        switch (skill.effect()) {
            case "SLOW" -> applyStatus(attacker, target, "SLOW", skill.id(), 1.0,
                    3.0, 0.30, executionId + ":slow");
            case "ROOT" -> applyStatus(attacker, target, "ROOT", skill.id(), 1.0,
                    0.8, 1.0, executionId + ":root");
            case "MARK" -> applyStatus(attacker, target, "MARK", skill.id(), 1.0,
                    markDuration(skill.id()), 0.10, executionId + ":mark");
            case "BLEED" -> applyDamageOverTime(attacker, target, skill, "bleed", 4, 20L, 7.0);
            case "POISON" -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 0, true, true));
                applyDamageOverTime(attacker, target, skill, "poison", 4, 25L, 5.0);
            }
            case "BURN" -> {
                target.setFireTicks(Math.max(target.getFireTicks(), 80));
                applyDamageOverTime(attacker, target, skill, "burn", 4, 20L, 8.0);
            }
            case "VULNERABLE" -> applyStatus(attacker, target, "VULNERABLE", skill.id(), 1.0,
                    6.0, 0.20, executionId + ":vulnerable");
            case "ARMOR_SHRED" -> applyStatus(attacker, target, "ARMOR_BREAK", skill.id(), 1.0,
                    5.0, 20.0, executionId + ":armor-break");
            default -> { }
        }
    }

    private static double markDuration(String skillId) {
        if (skillId.contains("focused_duel")) return 8.0;
        if (skillId.contains("rally_lunge")) return 5.0;
        return 6.0;
    }

    private void applyCasterSkillEffect(Player player, PrototypeContent.SkillDefinition skill, List<LivingEntity> targets) {
        String id = skill.id();
        if (id.contains("rally_lunge")) {
            player.setVelocity(player.getLocation().getDirection().normalize().multiply(1.15).setY(0.12));
        } else if (id.contains("shadowstep")) {
            player.setVelocity(player.getLocation().getDirection().normalize().multiply(0.9).setY(0.08));
        } else if (id.contains("fading_feint")) {
            player.setVelocity(player.getLocation().getDirection().normalize().multiply(-0.9).setY(0.08));
        }
        if (skill.effect().equals("HEAL") || id.contains("purifying_field")) {
            for (Player member : runs.onlineMembers()) if (sameWorldWithin(player, member, 5.0)) {
                heal(member, 3.0);
                cleanseWeakEffects(member);
            }
        }
        if (id.contains("rescue_flare")) {
            for (Player member : runs.onlineMembers()) if (sameWorldWithin(player, member, 4.0)) {
                member.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120, 0, true, true));
            }
        }
        if (id.contains("turning_guard") || id.contains("bulwark_strike") || id.contains("centered_stance")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE,
                    id.contains("centered_stance") ? 100 : 40, 0, true, true));
        }
        if (id.contains("guard_intercept")) {
            for (Player member : runs.onlineMembers()) if (sameWorldWithin(player, member, 3.0)) {
                member.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 40, 0, true, true));
            }
        }
    }

    private void executeCommonEffect(Player player, PrototypeContent.SkillDefinition skill, LivingEntity target) {
        String id = skill.id();
        switch (skill.effect()) {
            case "HEAL" -> {
                if (id.contains("shared_breath")) {
                    for (Player member : runs.onlineMembers()) if (!member.equals(player) && sameWorldWithin(player, member, 5.0)) {
                        runs.mutate(run -> {
                            RunSnapshot.PlayerState state = run.players.get(member.getUniqueId().toString());
                            state.ap = Math.min(state.maxAp, state.ap + 8.0);
                        });
                    }
                } else {
                    double maximum = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                            : player.getAttribute(Attribute.MAX_HEALTH).getValue();
                    heal(player, maximum * 0.08 + 4.0);
                    player.removePotionEffect(PotionEffectType.POISON);
                }
            }
            case "CLEANSE" -> cleanseWeakEffects(player);
            case "CONTROL_CLEANSE" -> ConsumableRuntimePolicy.neuralCleansePriority().stream()
                    .filter(status -> statuses.active(player, status)).findFirst()
                    .ifPresent(status -> statuses.remove(player, status, 1));
            case "AP_STIM" -> startApStim(player);
            case "MARK" -> {
                if (target != null) applyStatus(player, target, "MARK", skill.id(), 1.0,
                        6.0, 0.10, "common-mark:" + skill.id() + ":" + UUID.randomUUID());
            }
            case "RESCUE_PULL" -> pullDowned(player, (Player) target);
            case "COVER" -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 240, 1, true, true));
                coverFields.put(player.getUniqueId(), new CoverField(player.getLocation().clone(),
                        Instant.now().plusSeconds(12).toEpochMilli()));
                player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0),
                        60, 1.5, 1.0, 0.4, Material.COBBLESTONE.createBlockData());
            }
            case "SUPPORT" -> {
                if (id.contains("guard_step")) {
                    player.setVelocity(player.getLocation().getDirection().normalize().multiply(0.75).setY(0.08));
                    invulnerableUntilEpochMs.put(player.getUniqueId(), Instant.now().plusMillis(800).toEpochMilli());
                } else if (id.contains("break_call") && target != null) {
                    setTimedStatus(target, "break_call", 80L);
                }
            }
            default -> { }
        }
    }

    private void startApStim(Player player) {
        runs.mutateAtomically(run -> applyApStimState(run.players.get(player.getUniqueId().toString())));
    }

    private static void applyApStimState(RunSnapshot.PlayerState state) {
        ApStimPulsePolicy.State started = ApStimPulsePolicy.start(state.ap, state.maxAp);
        state.ap = started.ap();
        state.apStimPulsesRemaining = started.pulsesRemaining();
        state.apStimTicksUntilNextPulse = started.ticksUntilNextPulse();
    }

    private void processApStimPulses() {
        List<String> due = new ArrayList<>();
        runs.mutateTransient(run -> {
            for (Map.Entry<String, RunSnapshot.PlayerState> entry : run.players.entrySet()) {
                RunSnapshot.PlayerState state = entry.getValue();
                if (state.apStimPulsesRemaining <= 0) continue;
                if (state.apStimTicksUntilNextPulse > 1) {
                    state.apStimTicksUntilNextPulse--;
                    continue;
                }
                due.add(entry.getKey());
            }
        });
        for (String playerId : due) {
            runs.mutateAtomically(run -> {
                RunSnapshot.PlayerState state = run.players.get(playerId);
                if (state == null || state.apStimPulsesRemaining <= 0
                        || state.apStimTicksUntilNextPulse > 1) return;
                ApStimPulsePolicy.State pulsed = ApStimPulsePolicy.tick(state.ap, state.maxAp,
                        state.apStimPulsesRemaining, state.apStimTicksUntilNextPulse);
                state.ap = pulsed.ap();
                state.apStimPulsesRemaining = pulsed.pulsesRemaining();
                state.apStimTicksUntilNextPulse = pulsed.ticksUntilNextPulse();
            });
        }
    }

    private boolean requireSkillReady(Player player, PrototypeContent.SkillDefinition skill) {
        long remaining = remainingSkillCooldownNanos(player.getUniqueId(), skill.id(), System.nanoTime());
        if (remaining <= 0L) return true;
        ActionBarService.notice(player, Component.text(skill.name() + " 재사용 대기 "
                + String.format(java.util.Locale.ROOT, "%.1f", remaining / 1_000_000_000.0) + "초", NamedTextColor.RED), 25);
        return false;
    }

    long skillCooldownSeconds(UUID player, String skillId, long now) {
        return CombatMath.cooldownDisplaySeconds(remainingSkillCooldownNanos(player, skillId, now));
    }

    private long remainingSkillCooldownNanos(UUID player, String skillId, long now) {
        Long readyAt = skillReadyAtNanos.get(player + ":" + skillId);
        return readyAt == null ? 0L : readyAt - now;
    }

    private void startSkillCooldown(Player player, PrototypeContent.SkillDefinition skill) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        double multiplier = runs.isTestRun() && state != null ? clamp(state.testCooldownMultiplier, 0.05, 10.0) : 1.0;
        long ticks = CombatMath.cooldownTicks(skills.cooldownTicks(skill.id()), multiplier);
        skillReadyAtNanos.put(player.getUniqueId() + ":" + skill.id(), System.nanoTime() + ticks * 50_000_000L);
    }

    private void setTimedStatus(LivingEntity target, String id, long durationTicks) {
        StatusService.ApplyResult result = statuses.applyGuaranteed(target, id, null, "INTERNAL",
                durationTicks / 20.0, 0.0, "internal:" + id + ":" + UUID.randomUUID(), statusTargetGrade(target));
        if (!"UNKNOWN_STATUS".equals(result.reason())) return;
        target.getPersistentDataContainer().set(new NamespacedKey(plugin, "status_" + id), PersistentDataType.LONG,
                Instant.now().plusMillis(durationTicks * 50L).toEpochMilli());
    }

    private boolean statusActive(LivingEntity target, String id) {
        if (statuses.active(target, id)) return true;
        NamespacedKey key = new NamespacedKey(plugin, "status_" + id);
        long expiry = target.getPersistentDataContainer().getOrDefault(key, PersistentDataType.LONG, 0L);
        if (expiry > Instant.now().toEpochMilli()) return true;
        target.getPersistentDataContainer().remove(key);
        return false;
    }

    private boolean hasDamageOverTime(LivingEntity target) {
        return statusActive(target, "bleed") || statusActive(target, "poison") || statusActive(target, "burn");
    }

    private void applyDamageOverTime(Player attacker, LivingEntity target, PrototypeContent.SkillDefinition skill,
                                     String status, int pulses, long intervalTicks, double rawDamage) {
        StatusService.ApplyResult applied = applyStatus(attacker, target, status, skill.id(), 1.0,
                (pulses * intervalTicks + 10L) / 20.0, 1.0,
                "dot-apply:" + skill.id() + ":" + UUID.randomUUID());
        if (!applied.applied()) return;
        for (int pulse = 1; pulse <= pulses; pulse++) {
            int sequence = pulse;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (target.isValid() && !target.isDead() && isPlayerAttackTarget(target)) {
                    damageCombatEntity(attacker, target, rawDamage, 0.0,
                            "dot:" + skill.id() + ":" + target.getUniqueId() + ":" + sequence);
                }
            }, pulse * intervalTicks);
        }
    }

    private void heal(Player player, double amount) {
        double maximum = player.getAttribute(Attribute.MAX_HEALTH) == null ? 20.0
                : player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double reduction = Math.min(0.90, Math.max(0.0, statuses.strength(player, "HEAL_REDUCTION")));
        player.setHealth(Math.min(maximum, player.getHealth() + amount * (1.0 - reduction)));
    }

    private void cleanseWeakEffects(Player player) {
        statuses.cleanseDispellable(player, 64);
        player.removePotionEffect(PotionEffectType.POISON);
        player.removePotionEffect(PotionEffectType.WITHER);
        player.removePotionEffect(PotionEffectType.WEAKNESS);
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.removePotionEffect(PotionEffectType.BLINDNESS);
    }

    private boolean sameWorldWithin(Player source, Player target, double range) {
        return source.getWorld().equals(target.getWorld())
                && source.getLocation().distanceSquared(target.getLocation()) <= range * range;
    }

    private boolean protectedByCover(Player player) {
        long now = Instant.now().toEpochMilli();
        coverFields.entrySet().removeIf(entry -> entry.getValue().expiresAtEpochMs < now);
        return coverFields.values().stream().anyMatch(field -> field.location.getWorld() != null
                && field.location.getWorld().equals(player.getWorld())
                && field.location.distanceSquared(player.getLocation()) <= 2.5 * 2.5);
    }

    private java.util.Optional<Player> nearestDowned(Player player) {
        return runs.onlineMembers().stream().filter(member -> !member.equals(player) && sameWorldWithin(player, member, 8.0))
                .filter(member -> runs.playerState(member.getUniqueId()).map(state -> "DOWNED".equals(state.lifeState)).orElse(false))
                .min(Comparator.comparingDouble(member -> member.getLocation().distanceSquared(player.getLocation())));
    }

    private void pullDowned(Player player, Player member) {
        Vector away = player.getLocation().toVector().subtract(member.getLocation().toVector());
        if (away.lengthSquared() < 0.01) away = player.getLocation().getDirection().multiply(-1.0);
        Location destination = player.getLocation().clone().subtract(away.normalize().multiply(1.5));
        teleportRestricted(member, destination);
    }

    private static Location skillEffectPoint(LivingEntity entity) {
        return entity.getLocation().add(0, entity.getHeight() * 0.6, 0);
    }

    private static boolean usesArrowAmmo(String weaponId) {
        return "BOW".equals(weaponId) || "CROSSBOW".equals(weaponId);
    }

    private boolean commitWeaponCost(Player player, String weaponId, double rawApCost,
                                     int ammoCost, boolean includeMagazine, boolean conserveAmmo,
                                     int magazineGain, boolean markSkillTutorial,
                                     int durabilityCost, String durabilityReason) {
        if (ammoCost > 0 && ammoService == null) {
            ActionBarService.notice(player, Component.text("탄약 서비스를 사용할 수 없습니다", NamedTextColor.RED), 35);
            return false;
        }
        if (ammoService != null && !ammoService.reconcilePendingInventory(player)) {
            ActionBarService.notice(player, Component.text("이전 탄약 거래 복구가 끝나지 않았습니다", NamedTextColor.RED), 40);
            return false;
        }
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return false;
        if (magazineGain > 0 && !"CROSSBOW".equals(weaponId)) {
            ActionBarService.notice(player, Component.text("석궁만 탄창을 장전할 수 있습니다", NamedTextColor.RED), 35);
            return false;
        }
        if (state.crossbowLoadedAmmo + magazineGain > 6) {
            ActionBarService.notice(player, Component.text("탄창에 2발을 넣을 공간이 없습니다", NamedTextColor.RED), 35);
            return false;
        }
        int vanillaArrowCount = ammoService == null ? 0 : ammoService.vanillaArrowCount(player);
        CombatCostMutation.AmmoSource source = ammoCost == 0
                ? CombatCostMutation.AmmoSource.NONE
                : CombatCostMutation.selectArrowSource(state, vanillaArrowCount, ammoCost, includeMagazine);
        if (ammoCost > 0 && source == CombatCostMutation.AmmoSource.NONE) {
            String message = magazineGain > 0 ? "순간 장전에는 화살 2개가 필요합니다" : "화살이 필요합니다";
            ActionBarService.notice(player, Component.text(message, NamedTextColor.RED), 30);
            return false;
        }
        if (!runs.canConsumeAp(player, rawApCost)) {
            apFailure(player, rawApCost);
            return false;
        }
        double effectiveApCost = runs.effectiveApCost(player, rawApCost);
        CombatCostMutation.Request request = new CombatCostMutation.Request(effectiveApCost, source,
                ammoCost, conserveAmmo, vanillaArrowCount, magazineGain, markSkillTutorial);
        CombatCostMutation.Result[] result = {null};
        long combatActionAtEpochMs = runs.clockNowMillis();
        Consumer<RunSnapshot> mutation = run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            result[0] = CombatCostMutation.apply(mutable, request);
            applyCombatActionScope(run, mutable, combatActionAtEpochMs);
        };
        boolean committed;
        if (durabilityCost > 0) {
            committed = equipment.commitMainWeaponAction(player, durabilityCost, durabilityReason, mutation);
        } else {
            runs.mutateAtomically(mutation);
            committed = true;
        }
        if (!committed || result[0] == null) return false;
        if (result[0].physicalArrowExpected() != null && !ammoService.reconcilePendingInventory(player)) {
            ActionBarService.notice(player,
                    Component.text("화살 비용은 저장됐으며 물리 수량 복구를 재시도합니다", NamedTextColor.YELLOW), 45);
        }
        return true;
    }

    private boolean inCombatStance(Player player) {
        return player.getInventory().getHeldItemSlot() == 0;
    }

    private void returnToCombatStance(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (runs.isRunningMember(player)) player.getInventory().setHeldItemSlot(0);
        });
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public record CombatEntityView(String uuid, String enemyId, String entityType, double health,
                                   double maxHealth, double defence, double currentBreak, double maxBreak,
                                   double attackDamage, boolean ai, boolean invulnerable, List<String> statuses) {
    }

    public record TestProductionActionView(String enemyId, String actionId, String mode,
                                           int offsetTicks, boolean waitsForGuardInput) { }

    private record CoverField(Location location, long expiresAtEpochMs) { }

    private record SpectatorAnchor(Location location, double radius, Player player) {
        private boolean contains(Location other) {
            return location.getWorld() != null && location.getWorld().equals(other.getWorld())
                    && DeathRuntimePolicy.insideBoundary(location.distanceSquared(other), radius);
        }

        private double distanceSquared(Location other) {
            return location.getWorld() != null && location.getWorld().equals(other.getWorld())
                    ? location.distanceSquared(other) : Double.MAX_VALUE;
        }
    }

    private static final class EnemyActionState {
        private long nextReadyTick;
        private UUID targetUuid;
        private long executeAtTick;
        private boolean testForced;
        private boolean restoreAiAfterTest;

        private EnemyActionState(long nextReadyTick) {
            this.nextReadyTick = nextReadyTick;
        }
    }

    private record ArmedTestProductionAction(UUID enemyUuid, ProductionEnemyTestActionPolicy.Plan plan,
                                             boolean restoreAi) { }

    private record EnemyHitPermit(UUID enemyUuid, UUID playerUuid) { }
    private record PlayerMobHitPermit(UUID playerUuid, UUID mobUuid) { }

    private static final class EnemyHitContext {
        private final double rawDamage;
        private final double guardImpact;
        private final List<String> tags;
        private final List<String> responseTags;
        private final String executionId;
        private HitOutcome outcome = HitOutcome.HIT;

        private EnemyHitContext(double rawDamage, double guardImpact, List<String> tags,
                                List<String> responseTags, String executionId) {
            this.rawDamage = rawDamage;
            this.guardImpact = guardImpact;
            this.tags = tags == null ? List.of() : List.copyOf(tags);
            this.responseTags = responseTags == null ? List.of() : List.copyOf(responseTags);
            this.executionId = executionId == null ? "UNKNOWN" : executionId;
        }
    }

    private enum HitOutcome { HIT, GUARDED, PARRIED, REJECTED }

    private record QuickUseChannel(String itemId, int slot, long startedAtTick, long completesAtTick) { }

    public record DamagePreview(double rawDamage, double defenceFactor, double augmentDamageMultiplier,
                                double testDamageMultiplier, double finalDamage, double rawBreak,
                                double augmentBreakMultiplier, double testBreakMultiplier, double finalBreak) {
    }

    private static final class ComboState {
        private String weaponId;
        private int stage;
        private long lastAttackAtEpochMs;
    }

    private static final class ReviveSession {
        private final UUID target;
        private final Map<UUID, ReviveContributor> contributors = new HashMap<>();
        private long lastTickAtEpochMs;

        private ReviveSession(UUID target, long lastTickAtEpochMs) {
            this.target = target;
            this.lastTickAtEpochMs = lastTickAtEpochMs;
        }
    }

    private static final class ReviveContributor {
        private final UUID playerUuid;
        private final long startedAtEpochMs;
        private final Location anchor;

        private ReviveContributor(UUID playerUuid, long startedAtEpochMs, Location anchor) {
            this.playerUuid = playerUuid;
            this.startedAtEpochMs = startedAtEpochMs;
            this.anchor = anchor;
        }
    }

    public interface BossDamageHandler {
        void damage(Player attacker, LivingEntity boss, double damage, double breakDamage, String executionId);
    }

    @FunctionalInterface
    public interface DeathHandler {
        boolean prepareDeath(Player player, String reason);
    }

    @FunctionalInterface
    public interface ItemRewardHandler {
        void reward(Player player, String resourceId, int amount);
    }

    @FunctionalInterface
    public interface ProductionLootHandler {
        void reward(String transactionId, ProductionContentCatalog.EnemyEntry enemy, List<Player> contributors);
    }
}
