package com.lsc.corp.wsplugin.world;

import com.google.gson.JsonObject;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.status.StatusService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class EarlyActivityService implements Listener {
    private static final Set<String> ACTIVE_STATES = Set.of("PLANNED", "ACTIVE");

    private final RunService runs;
    private final ProductionContentCatalog production;
    private final ItemCodexService codex;
    private final GrowthService growth;
    private final DiscoveryService discoveries;
    private final NamespacedKey activityKey;
    private final SeasonFieldObjectives fieldObjectives;

    public EarlyActivityService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                                ItemCodexService codex, GrowthService growth, DiscoveryService discoveries) {
        this.runs = runs;
        this.production = production;
        this.codex = codex;
        this.growth = growth;
        this.discoveries = discoveries;
        this.activityKey = new NamespacedKey(plugin, "early_activity_id");
        this.fieldObjectives = new SeasonFieldObjectives(runs, codex, discoveries, activityKey);
    }

    public void setFieldStatuses(StatusService statuses) {
        fieldObjectives.setStatuses(statuses);
    }

    public void beginDay(ProductionContentCatalog.DayEntry day) {
        if (day.day() > 10) return;
        cleanupOldMarkers(day.day());
        List<ProductionContentCatalog.EventEntry> activities = day.eventIds().stream()
                .map(production.eventsById()::get)
                .filter(event -> event != null && "NATURAL_ACTIVITY".equals(event.kind())).toList();
        if (activities.isEmpty()) return;
        Player anchor = runs.onlineMembers().stream().findFirst().orElse(null);
        if (anchor == null) return;
        long expiresAt = runs.current().orElseThrow().seasonDay.warningStartedAtEpochMs;
        for (int index = 0; index < activities.size(); index++) {
            ProductionContentCatalog.EventEntry event = activities.get(index);
            RunSnapshot run = runs.current().orElseThrow();
            if (run.activities.containsKey(event.id())) continue;
            Location location = run.dedicatedWorld
                    ? SeasonSessionMaps.marker(run, SessionTerrainSurvey.Kind.ANOMALY,
                            anchor.getLocation(), day.day() + index)
                    : candidate(anchor.getWorld(), anchor.getLocation(), day.day(), index, 20 + index * 8);
            if (location == null) continue;
            int required = EarlyActivityPolicy.requiredInteractions(event.objectiveText());
            runs.commitOnce("activity-plan:" + event.id(), "EARLY_ACTIVITY_PLANNED",
                    "{\"activityId\":\"" + event.id() + "\",\"day\":" + day.day() + "}", snapshot -> {
                        RunSnapshot.ActivityState state = new RunSnapshot.ActivityState();
                        state.activityId = event.id();
                        state.day = day.day();
                        state.state = "ACTIVE";
                        state.world = location.getWorld().getName();
                        state.x = location.getX();
                        state.y = location.getY();
                        state.z = location.getZ();
                        state.requiredInteractions = required;
                        state.startedAtEpochMs = runs.clockNowMillis();
                        state.expiresAtEpochMs = expiresAt;
                        snapshot.activities.put(event.id(), state);
                    });
            materialize(event.id());
        }
    }

    public void restore() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || run.day > 10) return;
        for (RunSnapshot.ActivityState state : run.activities.values()) {
            if (state.day == run.day && ACTIVE_STATES.contains(state.state)) materialize(state.activityId);
            else if ("COMPLETED".equals(state.state) && !state.rewardCommitted) settleReward(state.activityId);
        }
    }

    public void tick() {
        fieldObjectives.tick();
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || run.seasonDay == null || run.day > 10) return;
        long logicalNow = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        for (RunSnapshot.ActivityState state : new ArrayList<>(run.activities.values())) {
            if (state.day != run.day) continue;
            if (ACTIVE_STATES.contains(state.state) && state.expiresAtEpochMs > 0L
                    && logicalNow >= state.expiresAtEpochMs) {
                expire(state.activityId);
            } else if (ACTIVE_STATES.contains(state.state) && !markerAlive(state.markerUuid)) {
                materialize(state.activityId);
            } else if ("COMPLETED".equals(state.state) && !state.rewardCommitted) {
                settleReward(state.activityId);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof ArmorStand stand)) return;
        String activityId = stand.getPersistentDataContainer().get(activityKey, PersistentDataType.STRING);
        if (activityId == null || !runs.isRunningMember(event.getPlayer())) return;
        event.setCancelled(true);
        if (SeasonFieldObjectives.owns(activityId)) fieldObjectives.interact(event.getPlayer(), activityId);
        else interact(event.getPlayer(), activityId);
    }

    private void interact(Player player, String activityId) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.ActivityState before = run.activities.get(activityId);
        if (before == null || !ACTIVE_STATES.contains(before.state) || before.day != run.day) return;
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        if (now - before.lastInteractionAtEpochMs < 1_000L) {
            player.sendMessage(ChatColor.YELLOW + "활동 장치를 다시 확인하는 중입니다.");
            return;
        }
        String point = point(before.world, before.x, before.y, before.z);
        boolean committed = runs.commitOnce("activity-step:" + activityId + ":" + before.completedInteractions,
                "EARLY_ACTIVITY_PROGRESS", "{\"activityId\":\"" + activityId + "\",\"step\":"
                        + (before.completedInteractions + 1) + "}", snapshot -> {
                    RunSnapshot.ActivityState state = snapshot.activities.get(activityId);
                    state.completedInteractions++;
                    state.lastInteractionAtEpochMs = now;
                    state.participantUuids.add(player.getUniqueId().toString());
                    state.rewardOwnerUuid = player.getUniqueId().toString();
                    state.measurementPoints.add(point);
                    if (state.completedInteractions >= state.requiredInteractions) {
                        state.state = "COMPLETED";
                        state.completedAtEpochMs = now;
                    }
                });
        if (!committed) return;
        RunSnapshot.ActivityState after = runs.current().orElseThrow().activities.get(activityId);
        player.playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.6f, 1.4f);
        if ("COMPLETED".equals(after.state)) {
            removeMarker(after.markerUuid);
            runs.broadcast(ChatColor.GREEN + "[활동 완료] " + event(activityId).objectiveText());
            settleReward(activityId);
        } else {
            player.sendMessage(ChatColor.AQUA + "활동 진행 " + after.completedInteractions + "/"
                    + after.requiredInteractions);
            if (EarlyActivityPolicy.requiresSeparatedMeasurements(activityId)) relocate(activityId);
        }
    }

    private void settleReward(String activityId) {
        RunSnapshot.ActivityState state = runs.current().orElseThrow().activities.get(activityId);
        if (state == null || state.rewardCommitted || state.rewardOwnerUuid == null) return;
        Player owner = Bukkit.getPlayer(UUID.fromString(state.rewardOwnerUuid));
        if (owner == null || !owner.isOnline()) return;
        ProductionContentCatalog.EventEntry event = event(activityId);
        String budget = string(event.payload(), "resourceBudgetText");
        for (EarlyActivityPolicy.ResourceReward reward : EarlyActivityPolicy.rewards(
                budget, runs.effectivePartySize())) {
            codex.grantResourceOnce(owner, reward.resourceId(), reward.amount(),
                    "activity-resource:" + activityId + ":" + reward.resourceId());
        }
        int exp = integer(event.payload(), "activityExp");
        growth.awardSeasonExp(exp, "activity:" + activityId, true);
        for (EarlyActivityPolicy.Evidence evidence : EarlyActivityPolicy.completionEvidence(activityId)) {
            discoveries.recordEvidence(evidence.discoveryId(), evidence.evidenceId(), owner, evidence.conclusive());
        }
        runs.commitOnce("activity-reward:" + activityId, "EARLY_ACTIVITY_REWARD_COMMITTED",
                "{\"activityId\":\"" + activityId + "}", run ->
                        run.activities.get(activityId).rewardCommitted = true);
    }

    private void relocate(String activityId) {
        RunSnapshot.ActivityState state = runs.current().orElseThrow().activities.get(activityId);
        removeMarker(state.markerUuid);
        World world = Bukkit.getWorld(state.world);
        if (world == null) return;
        Location origin = new Location(world, state.x, state.y, state.z);
        Location next = candidate(world, origin, state.day, state.completedInteractions,
                56 + state.completedInteractions * 8);
        runs.mutate(run -> {
            RunSnapshot.ActivityState stored = run.activities.get(activityId);
            stored.x = next.getX();
            stored.y = next.getY();
            stored.z = next.getZ();
            stored.markerUuid = null;
        });
        materialize(activityId);
    }

    private void materialize(String activityId) {
        RunSnapshot.ActivityState state = runs.current().orElseThrow().activities.get(activityId);
        if (state == null || !ACTIVE_STATES.contains(state.state) || markerAlive(state.markerUuid)) return;
        World world = Bukkit.getWorld(state.world);
        if (world == null) return;
        List<ArmorStand> existing = world.getEntitiesByClass(ArmorStand.class).stream()
                .filter(stand -> activityId.equals(stand.getPersistentDataContainer()
                        .get(activityKey, PersistentDataType.STRING))).toList();
        ArmorStand marker;
        if (existing.isEmpty()) {
            Location location = new Location(world, state.x, state.y, state.z);
            marker = world.spawn(location, ArmorStand.class, stand -> {
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSmall(true);
                stand.setCustomNameVisible(true);
                stand.setCustomName(ChatColor.AQUA + "[자연 활동] " + event(activityId).objectiveText()
                        + ChatColor.GRAY + " · 우클릭");
                stand.getEquipment().setHelmet(new ItemStack(activityMaterial(activityId)));
                stand.getPersistentDataContainer().set(activityKey, PersistentDataType.STRING, activityId);
            });
        } else {
            marker = existing.getFirst();
            existing.stream().skip(1).forEach(Entity::remove);
        }
        String uuid = marker.getUniqueId().toString();
        runs.mutate(run -> run.activities.get(activityId).markerUuid = uuid);
        world.spawnParticle(Particle.END_ROD, marker.getLocation().add(0.0, 1.0, 0.0),
                12, 0.7, 0.8, 0.7, 0.02);
    }

    private void expire(String activityId) {
        RunSnapshot.ActivityState state = runs.current().orElseThrow().activities.get(activityId);
        if (state == null || !ACTIVE_STATES.contains(state.state)) return;
        removeMarker(state.markerUuid);
        runs.mutate(run -> run.activities.get(activityId).state = "EXPIRED");
    }

    private void cleanupOldMarkers(int currentDay) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        List<String> stale = snapshot.activities.values().stream()
                .filter(state -> state.day != currentDay && ACTIVE_STATES.contains(state.state))
                .map(state -> state.activityId).toList();
        for (String id : stale) expire(id);
    }

    private Location candidate(World world, Location origin, int day, int index, int radius) {
        double angle = Math.floorMod((long) day * 31L + index * 17L, 360L) * Math.PI / 180.0;
        int x = (int) Math.floor(origin.getX() + Math.cos(angle) * radius);
        int z = (int) Math.floor(origin.getZ() + Math.sin(angle) * radius);
        int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        return new Location(world, x + 0.5, y, z + 0.5);
    }

    private boolean markerAlive(String uuidText) {
        if (uuidText == null || uuidText.isBlank()) return false;
        try {
            UUID uuid = UUID.fromString(uuidText);
            return Bukkit.getWorlds().stream().map(world -> world.getEntity(uuid))
                    .anyMatch(entity -> entity != null && entity.isValid() && !entity.isDead());
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private void removeMarker(String uuidText) {
        if (uuidText == null || uuidText.isBlank()) return;
        try {
            UUID uuid = UUID.fromString(uuidText);
            Bukkit.getWorlds().stream().map(world -> world.getEntity(uuid))
                    .filter(java.util.Objects::nonNull).forEach(Entity::remove);
        } catch (IllegalArgumentException ignored) {
            // 손상된 UUID는 다음 복구 때 새 표식으로 대체한다.
        }
    }

    private ProductionContentCatalog.EventEntry event(String activityId) {
        ProductionContentCatalog.EventEntry event = production.eventsById().get(activityId);
        if (event == null) throw new IllegalStateException("활동 데이터가 없습니다: " + activityId);
        return event;
    }

    private static String point(String world, double x, double y, double z) {
        return world + ":" + Math.round(x) + ":" + Math.round(y) + ":" + Math.round(z);
    }

    private static String string(JsonObject object, String key) {
        return object != null && object.has(key) ? object.get(key).getAsString() : "";
    }

    private static int integer(JsonObject object, String key) {
        return object != null && object.has(key) ? object.get(key).getAsInt() : 0;
    }

    private static Material activityMaterial(String activityId) {
        if (activityId.contains("SIGNAL")) return Material.RECOVERY_COMPASS;
        if (activityId.contains("RIFT") || activityId.contains("CRYSTAL")) return Material.AMETHYST_BLOCK;
        if (activityId.contains("BLOOM")) return Material.SPORE_BLOSSOM;
        if (activityId.contains("ORE")) return Material.RAW_IRON_BLOCK;
        if (activityId.contains("HERD") || activityId.contains("RATION")) return Material.HAY_BLOCK;
        return Material.BARREL;
    }
}
