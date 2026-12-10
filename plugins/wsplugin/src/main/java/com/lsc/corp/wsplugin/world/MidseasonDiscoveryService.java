package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class MidseasonDiscoveryService implements Listener {
    private static final double INTERACTION_RANGE = 3.0;
    private static final double MOVEMENT_TOLERANCE = 0.75;
    private static final List<String> BEARINGS = List.of("북", "북동", "동", "남동", "남", "남서", "서", "북서");
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final DiscoveryService discoveries;
    private final MidseasonDiscoveryRules rules = MidseasonDiscoveryRules.load();
    private final NamespacedKey markerRunKey;
    private final NamespacedKey markerSiteKey;
    private final NamespacedKey enemyRunKey;
    private final NamespacedKey enemyVariantKey;
    private final Map<UUID, Channel> channels = new HashMap<>();
    private final Map<UUID, ArmorStand> liveMarkers = new HashMap<>();

    public MidseasonDiscoveryService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                                     DiscoveryService discoveries) {
        this.runs = runs;
        this.production = production;
        this.discoveries = discoveries;
        rules.validateAgainst(production);
        markerRunKey = new NamespacedKey(plugin, "midseason_rift_run");
        markerSiteKey = new NamespacedKey(plugin, "midseason_rift_site");
        enemyRunKey = new NamespacedKey(plugin, "enemy_run_id");
        enemyVariantKey = new NamespacedKey(plugin, "enemy_variant");
    }

    public void recordCombatObservation(Player actor, LivingEntity enemy, String actionId, String statusId) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !active(run, actor) || run.discoveryIds.contains(rules.mutationDiscoveryId())
                || !run.runId.equals(enemy.getPersistentDataContainer().get(enemyRunKey, PersistentDataType.STRING))) return;
        String variant = enemy.getPersistentDataContainer().get(enemyVariantKey, PersistentDataType.STRING);
        String validStatus = statusId != null && production.statusesById().containsKey(statusId) ? statusId : null;
        Set<String> observations = rules.observations(variant, actionId, validStatus);
        for (String evidence : observations) {
            discoveries.recordEvidence(rules.mutationDiscoveryId(), evidence, actor, false);
        }
        if (!observations.isEmpty()) checkMutationDiscovery(actor);
    }

    private void checkMutationDiscovery(Player actor) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.discoveryIds.contains(rules.mutationDiscoveryId())) return;
        RunSnapshot.DiscoveryNodeState state = run.discoveryNodes.get(rules.mutationDiscoveryId());
        if (state != null && rules.sufficientCombatPatterns(state.evidence)) {
            discoveries.recordEvidence(rules.mutationDiscoveryId(), "FIVE_DISTINCT_COMBAT_OBSERVATIONS", actor, true);
        }
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) {
            disarm();
            return;
        }
        checkMutationDiscovery(null);
        run = runs.current().orElseThrow();
        if (rules.riftComplete(run.midseasonRift)) {
            discoveries.recordEvidence(rules.riftDiscoveryId(), "THREE_STABILIZED_RIFT_SITES", null, true);
            disarm();
            return;
        }
        if (!rules.riftCanOpen(run)) {
            disarm();
            return;
        }
        if (run.midseasonRift == null) {
            if (!planSites(run)) return;
            run = runs.current().orElseThrow();
        }
        ensureMarkers(run);
        tickChannels();
    }

    private boolean planSites(RunSnapshot run) {
        Player anchor = runs.onlineMembers().stream().filter(player -> active(run, player))
                .min(Comparator.comparing(Player::getUniqueId)).orElse(null);
        if (anchor == null) return false;
        Location origin = anchor.getLocation();
        MidseasonRiftState plan = new MidseasonRiftState();
        plan.world = origin.getWorld().getName();
        plan.openedDay = run.day;
        int startingDirection = Math.floorMod(run.seed, BEARINGS.size());
        List<Location> prepared = SeasonSessionMaps.sites(run, SessionTerrainSurvey.Kind.ANOMALY,
                origin, 56, startingDirection);
        if (prepared.size() < rules.riftPoints() && run.dedicatedWorld) {
            prepared = SessionTerrainSurvey.findNearby(run, origin, SessionTerrainSurvey.Kind.ANOMALY,
                    run.day, rules.riftPoints()).stream()
                    .map(site -> SessionTerrainSurvey.location(site, origin.getWorld())).toList();
        }
        for (int index = 0; index < rules.riftPoints(); index++) {
            MidseasonRiftState.Site site = prepared.size() >= rules.riftPoints()
                    ? riftSite(prepared.get(index)) : findSite(origin, startingDirection + index * 3);
            if (site == null) return false;
            plan.sites.put(Integer.toString(index + 1), site);
        }
        return runs.commitOnceAtomically("midseason-rift-plan:" + rules.riftEventId(), "MIDSEASON_RIFT_OPENED",
                "{\"eventId\":\"" + rules.riftEventId() + "\"}", candidate -> candidate.midseasonRift = plan);
    }

    private static MidseasonRiftState.Site findSite(Location anchor, int direction) {
        World world = anchor.getWorld();
        double angle = Math.floorMod(direction, BEARINGS.size()) * Math.PI / 4.0;
        for (int distance : new int[]{18, 24, 30, 12, 36}) {
            int x = anchor.getBlockX() + (int) Math.round(distance * Math.sin(angle));
            int z = anchor.getBlockZ() - (int) Math.round(distance * Math.cos(angle));
            if (!world.isChunkLoaded(x >> 4, z >> 4) || !world.getWorldBorder().isInside(
                    new Location(world, x + 0.5, anchor.getY(), z + 0.5))) continue;
            int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            if (y >= world.getMaxHeight() - 1 || !world.getBlockAt(x, y, z).isEmpty()
                    || !world.getBlockAt(x, y + 1, z).isEmpty() || !world.getBlockAt(x, y - 1, z).getType().isSolid()) continue;
            return riftSite(new Location(world, x, y, z));
        }
        return null;
    }

    private static MidseasonRiftState.Site riftSite(Location location) {
        var site = new MidseasonRiftState.Site();
        site.x = location.getBlockX();
        site.y = location.getBlockY();
        site.z = location.getBlockZ();
        return site;
    }

    private void ensureMarkers(RunSnapshot run) {
        World world = Bukkit.getWorld(run.midseasonRift.world);
        if (world == null) return;
        for (Map.Entry<String, MidseasonRiftState.Site> entry : run.midseasonRift.sites.entrySet()) {
            MidseasonRiftState.Site site = entry.getValue();
            if (site.stabilized || !world.isChunkLoaded(site.x >> 4, site.z >> 4)
                    || !world.getWorldBorder().isInside(center(world, site))) continue;
            ArmorStand marker = findMarker(world, run.runId, entry.getKey(), site);
            if (marker == null) {
                marker = world.spawn(center(world, site), ArmorStand.class, armor -> {
                    armor.setCustomName("이동 균열 " + entry.getKey() + " · 우클릭");
                    armor.setCustomNameVisible(true);
                    armor.setGravity(false);
                    armor.setInvulnerable(true);
                    armor.setVisible(false);
                    armor.setSmall(true);
                    armor.getEquipment().setHelmet(new ItemStack(Material.ENDER_EYE));
                    armor.getPersistentDataContainer().set(markerRunKey, PersistentDataType.STRING, run.runId);
                    armor.getPersistentDataContainer().set(markerSiteKey, PersistentDataType.STRING, entry.getKey());
                });
                for (Player player : runs.onlineMembers()) {
                    if (player.getWorld().equals(world) && active(run, player)) sendBearing(player, marker.getLocation());
                }
            }
            UUID id = marker.getUniqueId();
            liveMarkers.put(id, marker);
            if (!id.toString().equals(site.markerUuid)) {
                runs.mutateAtomically(candidate -> candidate.midseasonRift.sites.get(entry.getKey()).markerUuid = id.toString());
            }
        }
    }

    private ArmorStand findMarker(World world, String runId, String siteId, MidseasonRiftState.Site site) {
        Location location = center(world, site);
        if (site.markerUuid != null && world.getEntity(UUID.fromString(site.markerUuid)) instanceof ArmorStand marker
                && ownedMarker(marker, runId, siteId)) {
            if (within(marker.getLocation(), location, 1.5)) return marker;
            marker.remove();
        }
        return world.getNearbyEntities(location, 1.0, 1.5, 1.0).stream()
                .filter(ArmorStand.class::isInstance).map(ArmorStand.class::cast)
                .filter(marker -> ownedMarker(marker, runId, siteId)).findFirst().orElse(null);
    }

    private boolean ownedMarker(ArmorStand marker, String runId, String siteId) {
        return marker.isValid() && runId.equals(marker.getPersistentDataContainer().get(markerRunKey, PersistentDataType.STRING))
                && siteId.equals(marker.getPersistentDataContainer().get(markerSiteKey, PersistentDataType.STRING));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRiftInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof ArmorStand marker)) return;
        String runId = marker.getPersistentDataContainer().get(markerRunKey, PersistentDataType.STRING);
        String siteId = marker.getPersistentDataContainer().get(markerSiteKey, PersistentDataType.STRING);
        if (runId == null || siteId == null) return;
        event.setCancelled(true);
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !runId.equals(run.runId)) { marker.remove(); return; }
        Player player = event.getPlayer();
        if (!active(run, player) || !rules.riftCanOpen(run) || run.midseasonRift == null
                || !within(player.getLocation(), marker.getLocation(), INTERACTION_RANGE)) return;
        MidseasonRiftState.Site site = run.midseasonRift.sites.get(siteId);
        if (site == null || site.stabilized || !marker.getUniqueId().toString().equals(site.markerUuid)
                || !run.midseasonRift.world.equals(marker.getWorld().getName())
                || !within(marker.getLocation(), center(marker.getWorld(), site), 1.5)) return;
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        Channel channel = new Channel(runId, run.day, siteId, marker.getUniqueId(), player.getLocation().clone(), now,
                run.players.get(player.getUniqueId().toString()).lastDamageAtEpochMs);
        if (channels.putIfAbsent(player.getUniqueId(), channel) == null) {
            ActionBarService.critical(player, Component.text("균열 봉합 · " + rules.riftChannelSeconds()
                    + "초 동안 자리를 지키세요.", NamedTextColor.LIGHT_PURPLE), 60);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Channel channel = channels.get(event.getPlayer().getUniqueId());
        if (channel != null && event.getTo() != null && !within(event.getTo(), channel.origin, MOVEMENT_TOLERANCE)) {
            cancel(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getFinalDamage() > 0.0) cancel(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        channels.remove(event.getPlayer().getUniqueId());
    }

    private void tickChannels() {
        for (Map.Entry<UUID, Channel> entry : new ArrayList<>(channels.entrySet())) {
            RunSnapshot run = runs.current().orElseThrow();
            Channel channel = entry.getValue();
            Player player = Bukkit.getPlayer(entry.getKey());
            Entity marker = Bukkit.getEntity(channel.markerId);
            if (player == null || !active(run, player) || !run.runId.equals(channel.runId) || run.day != channel.day
                    || marker == null || !marker.isValid() || !within(player.getLocation(), marker.getLocation(), INTERACTION_RANGE)
                    || !within(player.getLocation(), channel.origin, MOVEMENT_TOLERANCE)
                    || run.players.get(entry.getKey().toString()).lastDamageAtEpochMs != channel.damageAtStart) {
                if (player == null) channels.remove(entry.getKey());
                else cancel(player);
                continue;
            }
            long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
            if (now - channel.startedAt >= rules.riftChannelSeconds() * 1_000L) finish(player, channel, marker);
            else ActionBarService.notice(player, Component.text("균열 봉합 " + (now - channel.startedAt) / 1000
                    + "/" + rules.riftChannelSeconds() + "초", NamedTextColor.LIGHT_PURPLE), 25);
        }
    }

    private void finish(Player player, Channel channel, Entity marker) {
        channels.remove(player.getUniqueId());
        boolean applied = runs.commitOnceAtomically("midseason-rift-stabilized:" + channel.siteId, "MIDSEASON_RIFT_STABILIZED",
                "{\"eventId\":\"" + rules.riftEventId() + "\",\"siteId\":\"" + channel.siteId + "\"}",
                run -> run.midseasonRift.sites.get(channel.siteId).stabilized = true);
        if (!applied) return;
        marker.remove();
        liveMarkers.remove(marker.getUniqueId());
        discoveries.recordEvidence(rules.riftDiscoveryId(), "RIFT_SITE:" + channel.siteId, player, false);
        ActionBarService.notice(player, Component.text("균열 " + channel.siteId + " 봉합 완료", NamedTextColor.AQUA), 60);
    }

    private void cancel(Player player) {
        if (channels.remove(player.getUniqueId()) != null) {
            ActionBarService.notice(player, Component.text("균열 봉합이 중단되었습니다.", NamedTextColor.YELLOW), 35);
        }
    }

    private void disarm() {
        liveMarkers.values().forEach(ArmorStand::remove);
        liveMarkers.clear();
        channels.clear();
    }

    private static void sendBearing(Player player, Location rift) {
        Location current = player.getLocation();
        double radians = Math.atan2(rift.getX() - current.getX(), current.getZ() - rift.getZ());
        int bearing = Math.floorMod((int) Math.round(radians / (Math.PI / 4.0)), BEARINGS.size());
        double distance = current.distance(rift);
        String strength = distance <= 16 ? "강" : distance <= 32 ? "중" : "약";
        player.sendMessage(Component.text("[이동 균열] " + BEARINGS.get(bearing) + " · 신호 " + strength,
                NamedTextColor.LIGHT_PURPLE));
    }

    private static boolean active(RunSnapshot run, Player player) {
        if (!"RUNNING".equals(run.state) || !player.isOnline()) return false;
        RunSnapshot.PlayerState member = run.players.get(player.getUniqueId().toString());
        return member != null && run.registeredPlayers.contains(player.getUniqueId().toString())
                && "ACTIVE".equals(member.lifeState);
    }

    private static boolean within(Location first, Location second, double radius) {
        return first.getWorld().equals(second.getWorld()) && first.distanceSquared(second) <= radius * radius;
    }

    private static Location center(World world, MidseasonRiftState.Site site) {
        return new Location(world, site.x + 0.5, site.y, site.z + 0.5);
    }

    private record Channel(String runId, int day, String siteId, UUID markerId, Location origin, long startedAt,
                           long damageAtStart) { }
}
