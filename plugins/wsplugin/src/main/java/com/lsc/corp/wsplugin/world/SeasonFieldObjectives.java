package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.status.StatusService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class SeasonFieldObjectives {
    static final String TRIAGE = "EV20-11-TRIAGE";
    static final String TOXIC_FIRE = "EV20-12-TOXIC-FIRE";
    static final String BREATHING_FOG = "EV20-16-BREATHING-FOG";
    static final String MOVING_BORDER = "EV50-D21-MOVING-BORDER";
    private static final String PREFIX = "field-objective:";
    private static final int BIOLOGICAL_BUDGET = 4;

    private static final Map<String, Objective> OBJECTIVES = Map.of(
            TRIAGE, new Objective("현장 분류", 24, false,
                    List.of(new Step("의약 표본", Material.OXEYE_DAISY, 0, ""),
                            new Step("독성 표본", Material.FERMENTED_SPIDER_EYE, 0, ""),
                            new Step("가상 생체 신호", Material.HEART_OF_THE_SEA, 8, ""))),
            TOXIC_FIRE, new Objective("독성·열성 원점", 28, true,
                    List.of(new Step("독성 안개 원점", Material.SPORE_BLOSSOM, 6, "POISON"),
                            new Step("열성 확산 원점", Material.CAMPFIRE, 6, "BURN"))),
            BREATHING_FOG, new Objective("움직이는 안개", 40, false,
                    List.of(new Step("구름 바깥 표본", Material.GLASS_BOTTLE, 1, ""),
                            new Step("이동 구름 안쪽 표본", Material.SCULK, 2, "POISON"),
                            new Step("안전 귀환점", Material.EMERALD_BLOCK, 0, ""))),
            MOVING_BORDER, new Objective("이동 오염 경계", 48, false,
                    List.of(new Step("첫 경계 측정점", Material.COMPASS, 1, "SLOW"),
                            new Step("두 번째 경계 측정점", Material.COMPASS, 1, "SLOW"),
                            new Step("세 번째 경계 측정점", Material.COMPASS, 1, "SLOW"),
                            new Step("경계 밖 비교 표본 A", Material.WATER_BUCKET, 1, ""),
                            new Step("경계 안 비교 표본 A", Material.SCULK, 1, "SLOW"),
                            new Step("경계 밖 비교 표본 B", Material.WATER_BUCKET, 1, ""),
                            new Step("경계 안 비교 표본 B", Material.SCULK, 1, "SLOW")))
    );

    private final RunService runs;
    private final ItemCodexService codex;
    private final DiscoveryService discoveries;
    private final NamespacedKey key;
    private final Map<String, Channel> channels = new HashMap<>();
    private final Map<UUID, Integer> lastHazardTick = new HashMap<>();
    private StatusService statuses;

    SeasonFieldObjectives(RunService runs, ItemCodexService codex, DiscoveryService discoveries, NamespacedKey key) {
        this.runs = runs;
        this.codex = codex;
        this.discoveries = discoveries;
        this.key = key;
    }

    void setStatuses(StatusService value) {
        statuses = value;
    }

    static boolean owns(String id) {
        return id.startsWith(PREFIX);
    }

    void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || !"SEASON_1".equals(run.runType) || run.seasonDay == null) {
            if (run != null) run.activities.forEach((id, state) -> {
                if (owns(id)) remove(state);
            });
            channels.clear();
            lastHazardTick.clear();
            return;
        }
        RunSnapshot.DayState day = run.seasonDay;
        if ("PREPARING".equals(day.state) && day.activeEventId != null && OBJECTIVES.containsKey(day.activeEventId)) {
            plan(run, day.activeEventId);
            run = runs.current().orElseThrow();
        }
        for (var entry : List.copyOf(run.activities.entrySet())) {
            String id = entry.getKey();
            if (!owns(id)) continue;
            RunSnapshot.ActivityState state = entry.getValue();
            if ("COMPLETED".equals(state.state) && !state.rewardCommitted) settle(id, state);
            if (state.day != run.day) {
                remove(state);
                continue;
            }
            if (!"ACTIVE".equals(state.state) || !unlocked(run, id, state.activityId)) continue;
            materialize(id, state);
            tickHazards(run, id, state);
        }
        tickChannels();
    }

    private void plan(RunSnapshot run, String event) {
        if (run.activities.containsKey(id(event, 0))) return;
        Player anchor = runs.onlineMembers().stream().filter(player -> active(run, player)).findFirst().orElse(null);
        if (anchor == null) return;
        Objective definition = OBJECTIVES.get(event);
        List<Location> positions = placement(run, anchor.getLocation(), definition);
        if (positions.size() != definition.steps().size()) return;
        long now = DayClockPolicy.effectiveNow(run.seasonDay, runs.clockNowMillis());
        if (!runs.commitOnceAtomically(PREFIX + "plan:" + event, "SEASON_FIELD_OBJECTIVE_PLANNED",
                "{\"eventId\":\"" + event + "\"}", candidate -> {
                    for (int index = 0; index < positions.size(); index++) {
                        Location point = positions.get(index);
                        RunSnapshot.ActivityState state = new RunSnapshot.ActivityState();
                        state.activityId = event;
                        state.day = run.day;
                        state.state = "ACTIVE";
                        state.world = point.getWorld().getName();
                        state.x = point.getX();
                        state.y = point.getY();
                        state.z = point.getZ();
                        state.startedAtEpochMs = now;
                        state.requiredInteractions = 1;
                        candidate.activities.put(id(event, index), state);
                    }
                })) return;
        runs.broadcast(ChatColor.YELLOW + "[" + definition.name() + "] 현장 표식을 확인하세요. "
                + firstPoint(positions.getFirst()));
    }

    private static List<Location> placement(RunSnapshot run, Location origin, Objective goal) {
        Set<Location> possible = new LinkedHashSet<>(SeasonSessionMaps.sites(
                run, SessionTerrainSurvey.Kind.ANOMALY, origin, goal.radius(), run.day));
        SessionTerrainSurvey.findNearby(run, origin, SessionTerrainSurvey.Kind.ANOMALY, run.day, 16).stream()
                .map(site -> SessionTerrainSurvey.location(site, origin.getWorld())).forEach(possible::add);
        List<Location> chosen = new ArrayList<>();
        for (Location point : possible.stream().filter(point -> origin.distanceSquared(point) <= goal.radius() * goal.radius())
                .filter(point -> FieldGathering.clearOfFacilities(run, point, 12))
                .sorted(Comparator.comparingDouble(origin::distanceSquared)).toList()) {
            if (select(chosen, point, goal.steps().size())) return List.copyOf(chosen);
        }
        for (int distance = 5; distance <= goal.radius(); distance += 4) {
            for (int sector = 0; sector < 8; sector++) {
                double angle = (sector + Math.floorMod(run.day, 8)) * Math.PI / 4;
                Location nearby = surveyedFallback(origin, angle, distance);
                if (nearby != null && FieldGathering.clearOfFacilities(run, nearby, 12)
                        && select(chosen, nearby, goal.steps().size())) return List.copyOf(chosen);
            }
        }
        return List.of();
    }

    private static boolean select(List<Location> chosen, Location point, int count) {
        if (chosen.stream().anyMatch(other -> other.distanceSquared(point) < 25)) return false;
        chosen.add(point);
        return chosen.size() == count;
    }

    private static Location surveyedFallback(Location origin, double angle, int distance) {
        World world = origin.getWorld();
        Location last = origin;
        for (int step = 1; step <= distance; step++) {
            int x = origin.getBlockX() + (int) Math.round(Math.cos(angle) * step);
            int z = origin.getBlockZ() + (int) Math.round(Math.sin(angle) * step);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
            int y = world.getHighestBlockYAt(x, z, org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            Location next = new Location(world, x + 0.5, y, z + 0.5);
            if (y >= world.getMaxHeight() - 1 || Math.abs(last.getY() - y) > 1
                    || !world.getWorldBorder().isInside(next) || !next.getBlock().isEmpty()
                    || !next.getBlock().getRelative(0, 1, 0).isEmpty()
                    || !next.getBlock().getRelative(0, -1, 0).getType().isSolid()) return null;
            last = next;
        }
        return last;
    }

    private boolean unlocked(RunSnapshot run, String id, String event) {
        Objective goal = OBJECTIVES.get(event);
        int index = index(id);
        if (goal.parallel() || index == 0 || (TRIAGE.equals(event) && index == 1)) return true;
        for (int previous = 0; previous < index; previous++) {
            var state = run.activities.get(id(event, previous));
            if (state == null || !"COMPLETED".equals(state.state)) return false;
        }
        return true;
    }

    void interact(Player player, String id) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !active(run, player)) return;
        RunSnapshot.ActivityState state = run.activities.get(id);
        if (state == null || state.day != run.day || !"ACTIVE".equals(state.state) || !unlocked(run, id, state.activityId)
                || !near(player, state, 4) || channels.containsKey(id)) return;
        Step step = step(id, state);
        if (step.seconds() == 0) {
            complete(id, state, player);
            return;
        }
        int tick = Bukkit.getCurrentTick();
        channels.put(id, new Channel(run.runId, player.getUniqueId(),
                run.players.get(player.getUniqueId().toString()).lastDamageAtEpochMs,
                tick + step.seconds() * 20));
        player.sendMessage(ChatColor.AQUA + step.name() + " · " + step.seconds() + "초 동안 접근 범위를 유지하세요.");
    }

    private void tickChannels() {
        int tick = Bukkit.getCurrentTick();
        for (var entry : List.copyOf(channels.entrySet())) {
            var run = runs.current().orElseThrow();
            String id = entry.getKey();
            Channel channel = entry.getValue();
            Player player = Bukkit.getPlayer(channel.actor());
            var state = run.activities.get(id);
            if (state == null || state.day != run.day || !run.runId.equals(channel.runId())
                    || player == null || !active(run, player) || !near(player, state, 4)
                    || run.players.get(channel.actor().toString()).lastDamageAtEpochMs != channel.damageAt()) {
                channels.remove(id);
                if (player != null) player.sendMessage(ChatColor.YELLOW + "현장 작업이 중단됐습니다. 같은 표식에서 다시 시작하세요.");
            } else if (tick - channel.finishAt() >= 0) {
                channels.remove(id);
                complete(id, state, player);
            }
        }
    }

    private void tickHazards(RunSnapshot run, String id, RunSnapshot.ActivityState state) {
        if (statuses == null) return;
        Step step = step(id, state);
        if (step.status().isEmpty()) return;
        int tick = Bukkit.getCurrentTick();
        for (Player player : runs.onlineMembers()) {
            int last = lastHazardTick.getOrDefault(player.getUniqueId(), tick - 60);
            if (!active(run, player) || !near(player, state, 2) || tick - last < 60) continue;
            lastHazardTick.put(player.getUniqueId(), tick);
            statuses.applyGuaranteed(player, step.status(), null, state.activityId, 1.2, -1.0,
                    id + ":" + tick, StatusService.TargetGrade.PLAYER);
        }
    }

    private void complete(String id, RunSnapshot.ActivityState state, Player player) {
        Objective objective = OBJECTIVES.get(state.activityId);
        Map<String, Integer> reward = rewards(state.activityId, index(id));
        RunSnapshot run = runs.current().orElseThrow();
        int value = reward.values().stream().mapToInt(Integer::intValue).sum();
        List<Integer> budget = run.seasonDay.lockedResourceBudgets;
        boolean payable = budget.size() > BIOLOGICAL_BUDGET && budget.get(BIOLOGICAL_BUDGET) >= value;
        if (!runs.commitOnceAtomically(PREFIX + "complete:" + id, "SEASON_FIELD_OBJECTIVE_STEP",
                "{\"eventId\":\"" + state.activityId + "\",\"step\":" + index(id) + "}", candidate -> {
                    RunSnapshot.ActivityState record = candidate.activities.get(id);
                    record.state = "COMPLETED";
                    record.rewardOwnerUuid = player.getUniqueId().toString();
                    record.completedInteractions = 1;
                    record.completedAtEpochMs = runs.clockNowMillis();
                    if (payable && value > 0) {
                        var current = candidate.seasonDay.lockedResourceBudgets;
                        current.set(BIOLOGICAL_BUDGET, current.get(BIOLOGICAL_BUDGET) - value);
                    } else if (value > 0) {
                        record.measurementPoints.add("NO_PAYOUT");
                    }
                })) return;
        remove(state);
        settle(id, runs.current().orElseThrow().activities.get(id));
        String next = id(state.activityId, index(id) + 1);
        RunSnapshot latest = runs.current().orElseThrow();
        var pending = latest.activities.get(next);
        if (pending != null && unlocked(latest, next, state.activityId)) {
            World world = Bukkit.getWorld(pending.world);
            if (world != null) runs.broadcast(ChatColor.AQUA + "[" + objective.name() + "] 다음 현장 "
                    + firstPoint(new Location(world, pending.x, pending.y, pending.z)));
        }
    }

    private void settle(String id, RunSnapshot.ActivityState state) {
        if (state.rewardCommitted || state.rewardOwnerUuid == null) return;
        Player owner = Bukkit.getPlayer(UUID.fromString(state.rewardOwnerUuid));
        if (owner == null || !owner.isOnline()) return;
        if (!state.measurementPoints.contains("NO_PAYOUT")) {
            rewards(state.activityId, index(id)).forEach((item, amount) ->
                    codex.grantResourceOnce(owner, item, amount, PREFIX + "reward:" + id + ":" + item));
        }
        if (TRIAGE.equals(state.activityId) && index(id) == 2) {
            discoveries.recordEvidence("C08", "EV20-11-TRIAGE:STABILIZED", owner, false);
        }
        if (MOVING_BORDER.equals(state.activityId) && index(id) == 6) {
            discoveries.recordEvidence("C14", "EV50-D21-MOVING-BORDER:COMPARED", owner, false);
        }
        runs.commitOnceAtomically(PREFIX + "settled:" + id, "SEASON_FIELD_OBJECTIVE_SETTLED", "{}",
                candidate -> candidate.activities.get(id).rewardCommitted = true);
    }

    private static Map<String, Integer> rewards(String event, int step) {
        Map<String, Integer> result = new LinkedHashMap<>();
        if (TRIAGE.equals(event) && step == 2) {
            result.put("WSR-HERB", 5);
            result.put("WSR-TOXIN_SAMPLE", 2);
        } else if (TOXIC_FIRE.equals(event)) {
            result.put(step == 0 ? "WSR-TOXIN_SAMPLE" : "WSR-THERMAL_SAMPLE", 3);
        } else if (BREATHING_FOG.equals(event) && step == 2) {
            result.put("WSR-VITAL_TISSUE", 2);
            result.put("WSR-NEURAL_SAMPLE", 3);
        }
        return result;
    }

    private void materialize(String id, RunSnapshot.ActivityState state) {
        World world = Bukkit.getWorld(state.world);
        if (world == null || !world.isChunkLoaded(((int) Math.floor(state.x)) >> 4, ((int) Math.floor(state.z)) >> 4)) return;
        if (marker(state) != null) return;
        Location center = new Location(world, state.x, state.y, state.z);
        Step step = step(id, state);
        var entity = world.spawn(center, ArmorStand.class, stand -> {
            stand.setVisible(false);
            stand.setSmall(true);
            stand.setGravity(false);
            stand.setInvulnerable(true);
            stand.setPersistent(false);
            stand.setCustomNameVisible(true);
            stand.setCustomName(ChatColor.AQUA + step.name() + " · 우클릭");
            stand.getEquipment().setHelmet(new ItemStack(step.icon()));
            stand.addEquipmentLock(org.bukkit.inventory.EquipmentSlot.HEAD, ArmorStand.LockType.ADDING_OR_CHANGING);
            stand.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        });
        runs.mutate(candidate -> candidate.activities.get(id).markerUuid = entity.getUniqueId().toString());
    }

    private static Entity marker(RunSnapshot.ActivityState state) {
        if (state.markerUuid == null) return null;
        World world = Bukkit.getWorld(state.world);
        return world == null ? null : world.getEntity(UUID.fromString(state.markerUuid));
    }

    private static void remove(RunSnapshot.ActivityState state) {
        Entity marker = marker(state);
        if (marker != null) marker.remove();
    }

    private static boolean active(RunSnapshot run, Player player) {
        var state = run.players.get(player.getUniqueId().toString());
        return state != null && "ACTIVE".equals(state.lifeState);
    }

    private static boolean near(Player player, RunSnapshot.ActivityState state, double radius) {
        return state.world.equals(player.getWorld().getName()) && player.getLocation().distanceSquared(
                new Location(player.getWorld(), state.x, state.y, state.z)) <= radius * radius;
    }

    private static String firstPoint(Location point) {
        return point.getBlockX() + ", " + point.getBlockY() + ", " + point.getBlockZ();
    }

    private static String id(String event, int index) {
        return PREFIX + event + ":" + index;
    }

    private static int index(String id) {
        return Integer.parseInt(id.substring(id.lastIndexOf(':') + 1));
    }

    private static Step step(String id, RunSnapshot.ActivityState state) {
        return OBJECTIVES.get(state.activityId).steps().get(index(id));
    }

    private record Step(String name, Material icon, int seconds, String status) {}
    private record Objective(String name, int radius, boolean parallel, List<Step> steps) {}
    private record Channel(String runId, UUID actor, long damageAt, int finishAt) {}
}
