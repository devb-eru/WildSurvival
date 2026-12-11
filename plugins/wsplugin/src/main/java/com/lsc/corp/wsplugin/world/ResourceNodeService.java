package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.status.StatusService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

public final class ResourceNodeService implements Listener {
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final ItemCodexService codex;
    private final NamespacedKey nodeKey;
    private final FieldGathering field;
    private final LateReconstructionNodes late;
    private final Map<String, Extraction> extractions = new HashMap<>();
    private StatusService fieldStatuses;

    public ResourceNodeService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                               ItemCodexService codex) {
        this.runs = runs;
        this.production = production;
        this.codex = codex;
        this.nodeKey = new NamespacedKey(plugin, "resource_node_instance");
        this.field = new FieldGathering(production);
        this.late = new LateReconstructionNodes(plugin, runs, codex, nodeKey);
    }

    public void setFieldStatuses(StatusService statuses) {
        this.fieldStatuses = statuses;
    }

    public void beginDay(ProductionContentCatalog.DayEntry day) {
        expireOldNodes(day.day());
        if (day.day() > 10) {
            late.beginDay();
            planFieldNodes();
            return;
        }
        RunSnapshot run = runs.current().orElseThrow();
        String instanceId = "resource-node:day" + day.day();
        if (run.resourceNodes.containsKey(instanceId)) return;
        ProductionContentCatalog.EventEntry event = ResourceNodePolicy.select(
                production.eventsById(), day.day(), run.seed);
        Player anchor = runs.onlineMembers().stream().findFirst().orElse(null);
        if (event == null || anchor == null) return;
        Location location = run.dedicatedWorld
                ? SeasonSessionMaps.marker(run, SessionTerrainSurvey.Kind.GATHERING, anchor.getLocation(), day.day())
                : candidate(anchor.getWorld(), anchor.getLocation(), day.day());
        if (location == null) return;
        long now = runs.clockNowMillis();
        long expiresAt = now + ResourceNodePolicy.expirationMillis(
                ResourceNodePolicy.text(event, "expirationText"));
        runs.commitOnce("resource-node-plan:day" + day.day(), "RESOURCE_NODE_PLANNED",
                "{\"eventId\":\"" + event.id() + "\",\"day\":" + day.day() + "}", snapshot -> {
                    RunSnapshot.ResourceNodeState state = new RunSnapshot.ResourceNodeState();
                    state.nodeInstanceId = instanceId;
                    state.eventId = event.id();
                    state.day = day.day();
                    state.world = location.getWorld().getName();
                    state.x = location.getX();
                    state.y = location.getY();
                    state.z = location.getZ();
                    state.requiredInteractions = ResourceNodePolicy.interactions(
                            ResourceNodePolicy.text(event, "interactionText"));
                    state.startedAtEpochMs = now;
                    state.expiresAtEpochMs = expiresAt;
                    snapshot.resourceNodes.put(instanceId, state);
                });
        materialize(instanceId);
        runs.broadcast(ChatColor.GREEN + "[자원 노드] " + displayName(event)
                + ChatColor.GRAY + " · 주변 탐색으로 발견할 수 있습니다.");
    }

    public void restore() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) return;
        for (RunSnapshot.ResourceNodeState state : run.resourceNodes.values()) {
            if (state.day == run.day && "ACTIVE".equals(state.state)) materialize(state.nodeInstanceId);
            else if ("COMPLETED".equals(state.state) && !state.rewardCommitted) settleReward(state.nodeInstanceId);
        }
    }

    public void tick() {
        late.tick();
        RunSnapshot run = runs.current().orElse(null);
        if (run == null) return;
        if (!"RUNNING".equals(run.state) || run.seasonDay == null) {
            run.resourceNodes.values().stream().filter(state -> state.eventId != null && field.node(state.eventId) != null)
                    .forEach(state -> removeMarker(state.markerUuid));
            return;
        }
        planFieldNodes();
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        for (RunSnapshot.ResourceNodeState state : new ArrayList<>(run.resourceNodes.values())) {
            if ("COMPLETED".equals(state.state) && !state.rewardCommitted) {
                settleReward(state.nodeInstanceId);
            } else if ("ACTIVE".equals(state.state) && (state.day != run.day
                    || state.expiresAtEpochMs > 0L && now >= state.expiresAtEpochMs)) {
                expire(state.nodeInstanceId);
            } else if ("ACTIVE".equals(state.state) && !markerAlive(state.markerUuid)) {
                materialize(state.nodeInstanceId);
            }
        }
    }

    private void planFieldNodes() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.day < 11 || run.day > 50 || !"SEASON_1".equals(run.runType)
                || !"RUNNING".equals(run.state) || run.seasonDay == null
                || !"PREPARING".equals(run.seasonDay.state)) return;
        long existing = run.resourceNodes.values().stream()
                .filter(state -> state.day == run.day && "ACTIVE".equals(state.state)).count();
        existing += run.reconstruction.nodeTrials.values().stream().filter(state -> state.day == run.day
                && state.definitionId != null && state.definitionId.startsWith("NODE-") && !"COMPLETE".equals(state.state)
                && !"EXPIRED".equals(state.state)).count();
        if (existing >= 2L) return;
        Player player = runs.onlineMembers().stream().filter(owner -> active(run, owner)).findFirst().orElse(null);
        if (player == null) return;
        for (FieldGathering.Node node : field.available(run)) {
            var placement = FieldGathering.placement(run, player.getLocation(), node, point -> open(run, point));
            if (placement == null) continue;
            Location site = placement.location();
            String instance = FieldGathering.instanceId(node, run.day);
            long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
            if (!runs.commitOnceAtomically("resource-node-plan:" + instance, "RESOURCE_NODE_PLANNED",
                    "{\"eventId\":\"" + node.id() + "\",\"day\":" + run.day + "}", candidate -> {
                        RunSnapshot.ResourceNodeState state = new RunSnapshot.ResourceNodeState();
                        state.nodeInstanceId = instance;
                        state.eventId = node.id();
                        state.terrainFallback = placement.fallback();
                        state.day = run.day;
                        state.world = site.getWorld().getName();
                        state.x = site.getX();
                        state.y = site.getY();
                        state.z = site.getZ();
                        state.requiredInteractions = node.steps();
                        state.startedAtEpochMs = now;
                        state.expiresAtEpochMs = now + 360_000L;
                        candidate.resourceNodes.put(instance, state);
                    })) return;
            materialize(instance);
            runs.broadcast(ChatColor.GREEN + "[채집] " + name(node, placement.fallback())
                    + ChatColor.GRAY + " · " + site.getBlockX() + ", " + site.getBlockY() + ", " + site.getBlockZ());
            return;
        }
    }

    private static boolean open(RunSnapshot run, Location point) {
        String world = point.getWorld().getName();
        return FieldGathering.clearOfFacilities(run, point, 16)
                && run.resourceNodes.values().stream().noneMatch(state -> state.day == run.day
                && world.equals(state.world) && Math.hypot(point.getX() - state.x, point.getZ() - state.z) < 16);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof ArmorStand stand)) return;
        String instanceId = stand.getPersistentDataContainer().get(nodeKey, PersistentDataType.STRING);
        if (instanceId == null || !runs.isRunningMember(event.getPlayer())) return;
        event.setCancelled(true);
        if (late.owns(instanceId)) {
            late.interact(event.getPlayer(), instanceId);
            return;
        }
        interact(event.getPlayer(), instanceId);
    }

    private void interact(Player player, String instanceId) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.ResourceNodeState before = run.resourceNodes.get(instanceId);
        if (before == null || !"ACTIVE".equals(before.state) || before.day != run.day) return;
        FieldGathering.Node node = field.node(before.eventId);
        if (node != null) {
            startExtraction(run, before, node, player);
            return;
        }
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        if (now - before.lastInteractionAtEpochMs < 1_000L) {
            player.sendMessage(ChatColor.YELLOW + "채집 지점을 안정화하는 중입니다.");
            return;
        }
        boolean committed = runs.commitOnce("resource-node-step:" + instanceId + ":" + before.completedInteractions,
                "RESOURCE_NODE_PROGRESS", "{\"instanceId\":\"" + instanceId + "\",\"step\":"
                        + (before.completedInteractions + 1) + "}", snapshot -> {
                    RunSnapshot.ResourceNodeState state = snapshot.resourceNodes.get(instanceId);
                    state.completedInteractions++;
                    state.lastInteractionAtEpochMs = now;
                    state.rewardOwnerUuid = player.getUniqueId().toString();
                    if (state.completedInteractions >= state.requiredInteractions) state.state = "COMPLETED";
                });
        if (!committed) return;
        RunSnapshot.ResourceNodeState after = runs.current().orElseThrow().resourceNodes.get(instanceId);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_HIT, 0.8f, 1.2f);
        if ("COMPLETED".equals(after.state)) {
            removeMarker(after.markerUuid);
            settleReward(instanceId);
        } else {
            player.sendMessage(ChatColor.AQUA + "노드 채집 " + after.completedInteractions + "/"
                    + after.requiredInteractions);
        }
    }

    private void startExtraction(RunSnapshot run, RunSnapshot.ResourceNodeState state,
                                 FieldGathering.Node node, Player player) {
        if (!active(run, player) || !near(player, state, 4)) return;
        if (extractions.containsKey(state.nodeInstanceId)) {
            player.sendMessage(ChatColor.YELLOW + "채집이 진행 중입니다.");
            return;
        }
        if (!node.affordable(run.seasonDay.lockedResourceBudgets)) {
            player.sendMessage(ChatColor.YELLOW + "오늘 이 노드의 자원 예산을 다 썼습니다.");
            return;
        }
        int now = Bukkit.getCurrentTick();
        extractions.put(state.nodeInstanceId, new Extraction(player.getUniqueId(), run.runId,
                run.players.get(player.getUniqueId().toString()).lastDamageAtEpochMs,
                now + node.warningTicks(), now + node.warningTicks() + node.ticks()));
        player.sendMessage(ChatColor.YELLOW + (node.warningTicks() > 0
                ? node.hazard().name + " 전조 · 표식에서 2~4블록을 두면 피할 수 있습니다."
                : "채집 시작 · 표식 가까이에서 잠시 관측하세요."));
    }

    public void tickFieldChannels() {
        if (extractions.isEmpty()) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || run.seasonDay == null) {
            extractions.clear();
            return;
        }
        int tick = Bukkit.getCurrentTick();
        for (Map.Entry<String, Extraction> entry : List.copyOf(extractions.entrySet())) {
            String id = entry.getKey();
            Extraction channel = entry.getValue();
            var state = run.resourceNodes.get(id);
            var player = Bukkit.getPlayer(channel.actor);
            if (player == null || state == null || !run.runId.equals(channel.runId) || state.day != run.day
                    || !"ACTIVE".equals(state.state) || !active(run, player) || !near(player, state, 4)
                    || run.players.get(channel.actor.toString()).lastDamageAtEpochMs != channel.lastDamageAt) {
                extractions.remove(id);
                if (player != null) player.sendMessage(ChatColor.YELLOW + "채집이 중단됐습니다.");
                continue;
            }
            FieldGathering.Node node = field.node(state.eventId);
            if (node == null) {
                extractions.remove(id);
                continue;
            }
            if (!channel.warned && tick - channel.warningEnd >= 0) {
                channel.warned = true;
                if (node.warningTicks() > 0 && fieldStatuses != null && near(player, state, 1.9)) {
                    fieldStatuses.applyGuaranteed(player, node.hazard().status, null, node.id(), 1.5,
                            -1.0, id + ":" + state.completedInteractions, StatusService.TargetGrade.PLAYER);
                }
            }
            if (tick - channel.channelEnd >= 0) {
                extractions.remove(id);
                finishExtraction(id, state, node, player);
            }
        }
    }

    private void finishExtraction(String id, RunSnapshot.ResourceNodeState state, FieldGathering.Node node,
                                  Player player) {
        RunSnapshot current = runs.current().orElseThrow();
        boolean completed = state.completedInteractions + 1 >= state.requiredInteractions;
        if (completed && !node.affordable(current.seasonDay.lockedResourceBudgets)) {
            player.sendMessage(ChatColor.YELLOW + "오늘 이 노드의 자원 예산을 다 썼습니다.");
            return;
        }
        if (!runs.commitOnceAtomically("resource-node-step:" + id + ":" + state.completedInteractions,
                "RESOURCE_NODE_PROGRESS", "{\"instanceId\":\"" + id + "\"}", run -> {
                    var saved = run.resourceNodes.get(id);
                    saved.completedInteractions++;
                    if (completed) {
                        List<Integer> cost = node.cost();
                        List<Integer> budget = run.seasonDay.lockedResourceBudgets;
                        for (int axis = 0; axis < cost.size(); axis++) {
                            budget.set(axis, budget.get(axis) - cost.get(axis));
                        }
                        saved.rewardOwnerUuid = player.getUniqueId().toString();
                        saved.state = "COMPLETED";
                    }
                })) return;
        if (completed) {
            removeMarker(state.markerUuid);
            settleReward(id);
        } else {
            player.sendMessage(ChatColor.AQUA + "노드 채집 " + (state.completedInteractions + 1)
                    + "/" + state.requiredInteractions);
        }
    }

    private static boolean active(RunSnapshot run, Player player) {
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        return state != null && "ACTIVE".equals(state.lifeState);
    }

    private static boolean near(Player player, RunSnapshot.ResourceNodeState state, double radius) {
        return player.getWorld().getName().equals(state.world) && player.getLocation().distanceSquared(
                new Location(player.getWorld(), state.x, state.y, state.z)) <= radius * radius;
    }

    private void settleReward(String instanceId) {
        RunSnapshot.ResourceNodeState state = runs.current().orElseThrow().resourceNodes.get(instanceId);
        if (state == null || state.rewardCommitted || state.rewardOwnerUuid == null) return;
        Player owner = Bukkit.getPlayer(UUID.fromString(state.rewardOwnerUuid));
        if (owner == null || !owner.isOnline()) return;
        FieldGathering.Node fieldNode = field.node(state.eventId);
        Map<String, Integer> capacity = new java.util.LinkedHashMap<>();
        if (fieldNode != null) {
            fieldNode.rewards().forEach(reward -> capacity.put(reward.id(), reward.amount()));
        } else {
            capacity.putAll(ResourceNodePolicy.capacity(ResourceNodePolicy.text(event(state.eventId), "capacityText")));
        }
        for (Map.Entry<String, Integer> reward : capacity.entrySet()) {
            codex.grantResourceOnce(owner, reward.getKey(), reward.getValue(),
                    "resource-node-reward:" + instanceId + ":" + reward.getKey());
        }
        runs.commitOnce("resource-node-complete:" + instanceId, "RESOURCE_NODE_REWARD_COMMITTED",
                "{\"instanceId\":\"" + instanceId + "\"}", snapshot ->
                        snapshot.resourceNodes.get(instanceId).rewardCommitted = true);
        String name = fieldNode == null ? displayName(event(state.eventId)) : name(fieldNode, state.terrainFallback);
        runs.broadcast(ChatColor.GREEN + "[자원 노드 완료] " + name
                + ChatColor.GRAY + " · 채집자 개인 원장으로 정산");
    }

    private void materialize(String instanceId) {
        RunSnapshot.ResourceNodeState state = runs.current().orElseThrow().resourceNodes.get(instanceId);
        if (state == null || !"ACTIVE".equals(state.state) || markerAlive(state.markerUuid)) return;
        World world = Bukkit.getWorld(state.world);
        if (world == null) return;
        List<ArmorStand> matches = world.getEntitiesByClass(ArmorStand.class).stream()
                .filter(stand -> instanceId.equals(stand.getPersistentDataContainer()
                        .get(nodeKey, PersistentDataType.STRING))).toList();
        ArmorStand marker;
        if (matches.isEmpty()) {
            FieldGathering.Node definition = field.node(state.eventId);
            String name = definition == null ? displayName(event(state.eventId)) : name(definition, state.terrainFallback);
            Material icon = definition == null ? material(state.eventId)
                    : state.terrainFallback ? definition.alternateIcon() : definition.icon();
            marker = world.spawn(new Location(world, state.x, state.y, state.z), ArmorStand.class, stand -> {
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSmall(true);
                stand.setCustomNameVisible(true);
                stand.setCustomName(ChatColor.GREEN + "[자원 노드] " + name
                        + ChatColor.GRAY + " · 우클릭 채집");
                stand.getEquipment().setHelmet(new ItemStack(icon));
                if (definition != null) {
                    stand.setPersistent(false);
                    stand.addEquipmentLock(EquipmentSlot.HEAD, ArmorStand.LockType.ADDING_OR_CHANGING);
                }
                stand.getPersistentDataContainer().set(nodeKey, PersistentDataType.STRING, instanceId);
            });
        } else {
            marker = matches.getFirst();
            matches.stream().skip(1).forEach(Entity::remove);
        }
        runs.mutate(run -> run.resourceNodes.get(instanceId).markerUuid = marker.getUniqueId().toString());
        world.spawnParticle(Particle.HAPPY_VILLAGER, marker.getLocation().add(0.0, 1.0, 0.0),
                16, 0.8, 0.8, 0.8, 0.02);
    }

    private void expireOldNodes(int currentDay) {
        RunSnapshot run = runs.current().orElseThrow();
        run.resourceNodes.values().stream().filter(state -> state.day != currentDay && "ACTIVE".equals(state.state))
                .map(state -> state.nodeInstanceId).toList().forEach(this::expire);
    }

    private void expire(String instanceId) {
        RunSnapshot.ResourceNodeState state = runs.current().orElseThrow().resourceNodes.get(instanceId);
        if (state == null || !"ACTIVE".equals(state.state)) return;
        removeMarker(state.markerUuid);
        runs.mutate(run -> run.resourceNodes.get(instanceId).state = "EXPIRED");
    }

    private Location candidate(World world, Location origin, int day) {
        double angle = Math.floorMod(day * 73L, 360L) * Math.PI / 180.0;
        int radius = 28 + Math.floorMod(day * 11, 17);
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
            // 손상된 UUID는 새 표식을 만들 때 자연스럽게 대체한다.
        }
    }

    private ProductionContentCatalog.EventEntry event(String eventId) {
        ProductionContentCatalog.EventEntry result = production.eventsById().get(eventId);
        if (result == null) throw new IllegalStateException("자원 노드 데이터가 없습니다: " + eventId);
        return result;
    }

    private static String displayName(ProductionContentCatalog.EventEntry event) {
        String value = ResourceNodePolicy.text(event, "displayName");
        return value.isBlank() ? event.id() : value;
    }

    private static String name(FieldGathering.Node node, boolean fallback) {
        return fallback ? node.alternate() : node.name();
    }

    private static final class Extraction {
        private final UUID actor;
        private final String runId;
        private final long lastDamageAt;
        private final int warningEnd;
        private final int channelEnd;
        private boolean warned;

        private Extraction(UUID actor, String runId, long lastDamageAt, int warningEnd, int channelEnd) {
            this.actor = actor;
            this.runId = runId;
            this.lastDamageAt = lastDamageAt;
            this.warningEnd = warningEnd;
            this.channelEnd = channelEnd;
        }
    }

    private static Material material(String eventId) {
        if (eventId.contains("IRON")) return Material.RAW_IRON_BLOCK;
        if (eventId.contains("COPPER")) return Material.RAW_COPPER_BLOCK;
        if (eventId.contains("AMETHYST")) return Material.AMETHYST_BLOCK;
        if (eventId.contains("BLOOM")) return Material.SPORE_BLOSSOM;
        if (eventId.contains("RIFT")) return Material.CRYING_OBSIDIAN;
        if (eventId.contains("STONE")) return Material.TUFF;
        if (eventId.contains("HERD")) return Material.HAY_BLOCK;
        if (eventId.contains("SALVAGE")) return Material.BARREL;
        return Material.OAK_LEAVES;
    }
}
