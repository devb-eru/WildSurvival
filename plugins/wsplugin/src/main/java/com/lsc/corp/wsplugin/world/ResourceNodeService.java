package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayList;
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
    private final LateReconstructionNodes late;

    public ResourceNodeService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                               ItemCodexService codex) {
        this.runs = runs;
        this.production = production;
        this.codex = codex;
        this.nodeKey = new NamespacedKey(plugin, "resource_node_instance");
        this.late = new LateReconstructionNodes(plugin, runs, codex, nodeKey);
    }

    public void beginDay(ProductionContentCatalog.DayEntry day) {
        if (day.day() > 10) {
            late.beginDay();
            return;
        }
        expireOldNodes(day.day());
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
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || run.seasonDay == null) return;
        late.tick();
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        for (RunSnapshot.ResourceNodeState state : new ArrayList<>(run.resourceNodes.values())) {
            if (state.day != run.day) continue;
            if ("ACTIVE".equals(state.state) && state.expiresAtEpochMs > 0L && now >= state.expiresAtEpochMs) {
                expire(state.nodeInstanceId);
            } else if ("ACTIVE".equals(state.state) && !markerAlive(state.markerUuid)) {
                materialize(state.nodeInstanceId);
            } else if ("COMPLETED".equals(state.state) && !state.rewardCommitted) {
                settleReward(state.nodeInstanceId);
            }
        }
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

    private void settleReward(String instanceId) {
        RunSnapshot.ResourceNodeState state = runs.current().orElseThrow().resourceNodes.get(instanceId);
        if (state == null || state.rewardCommitted || state.rewardOwnerUuid == null) return;
        Player owner = Bukkit.getPlayer(UUID.fromString(state.rewardOwnerUuid));
        if (owner == null || !owner.isOnline()) return;
        ProductionContentCatalog.EventEntry event = event(state.eventId);
        Map<String, Integer> capacity = ResourceNodePolicy.capacity(ResourceNodePolicy.text(event, "capacityText"));
        for (Map.Entry<String, Integer> reward : capacity.entrySet()) {
            codex.grantResourceOnce(owner, reward.getKey(), reward.getValue(),
                    "resource-node-reward:" + instanceId + ":" + reward.getKey());
        }
        runs.commitOnce("resource-node-complete:" + instanceId, "RESOURCE_NODE_REWARD_COMMITTED",
                "{\"instanceId\":\"" + instanceId + "\"}", snapshot ->
                        snapshot.resourceNodes.get(instanceId).rewardCommitted = true);
        runs.broadcast(ChatColor.GREEN + "[자원 노드 완료] " + displayName(event)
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
            ProductionContentCatalog.EventEntry event = event(state.eventId);
            marker = world.spawn(new Location(world, state.x, state.y, state.z), ArmorStand.class, stand -> {
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSmall(true);
                stand.setCustomNameVisible(true);
                stand.setCustomName(ChatColor.GREEN + "[자원 노드] " + displayName(event)
                        + ChatColor.GRAY + " · 우클릭 채집");
                stand.getEquipment().setHelmet(new ItemStack(material(state.eventId)));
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
