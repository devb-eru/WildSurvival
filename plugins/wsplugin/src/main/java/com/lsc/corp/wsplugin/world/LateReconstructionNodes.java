package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.facility.ReconstructionState.NodePoint;
import com.lsc.corp.wsplugin.facility.ReconstructionState.NodeTrial;
import com.lsc.corp.wsplugin.facility.ReconstructionTrials;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** The Day 41–50 field trials, entered by interacting with their physical markers. */
final class LateReconstructionNodes {
    private static final int SPECIALIST_BUDGET = 4;
    private static final String POWER = "NODE-D50-POWER-RIFT";
    private static final String LENS = "NODE-D50-CALIBRATION";
    private static final String PURIFIER = "NODE-D50-PURIFY-TRIAD";
    private static final String FRAME = "NODE-D50-FRAME-RECOVERY";
    private static final String TEMPORARY_FRAME = "EV50-D42-POWER-TEST";
    private static final String RELAY = "EV50-D47-RELAY-LINE";
    private static final String POWER_RESEARCH = "RS-D42-REBUILD-B";
    private static final List<String> REAGENTS = List.of("WATER", "MINERAL", "BIOLOGICAL");
    private final RunService runs;
    private final ItemCodexService codex;
    private final NamespacedKey key;
    private final ReconstructionPolicy policy = ReconstructionPolicy.standard();
    private int lastPlanTick;

    LateReconstructionNodes(JavaPlugin plugin, RunService runs, ItemCodexService codex, NamespacedKey interactionKey) {
        this.runs = runs;
        this.codex = codex;
        this.key = interactionKey;
    }

    void beginDay() {
        RunSnapshot run = runs.current().orElseThrow();
        if (run.day < 41) return;
        for (NodeTrial old : List.copyOf(run.reconstruction.nodeTrials.values())) {
            if (old.day < run.day && !"COMPLETE".equals(old.state) && !"EXPIRED".equals(old.state)) {
                removeMarker(old);
                runs.mutateAtomically(candidate -> candidate.reconstruction.nodeTrials.get(instanceId(old.definitionId, old.day))
                        .state = "EXPIRED");
            }
        }
        ensureTrials();
    }

    private void ensureTrials() {
        RunSnapshot run = runs.current().orElseThrow();
        if (run.day < 41 || run.seasonDay == null || !"PREPARING".equals(run.seasonDay.state)) return;
        Player anchor = runs.onlineMembers().stream().filter(player -> eligible(run, player))
                .min(Comparator.comparing(Player::getUniqueId)).orElse(null);
        if (anchor == null) return;
        Map.Entry<String, ReconstructionPolicy.Node> eligible = selectResourceNode(run);
        if (eligible != null) plan(anchor, eligible.getKey(), eligible.getValue().steps());
        ReconstructionPolicy.FieldEvidence power = policy.fieldEvidence().get(TEMPORARY_FRAME);
        if (run.day >= power.firstDay() && run.reconstruction.observationsOf("POWER_OUTPUT_TEST") < power.steps()
                && (run.day <= 50 || replayAuthorized(run, POWER_RESEARCH, TEMPORARY_FRAME))) {
            plan(anchor, TEMPORARY_FRAME, power.steps());
        }
        ReconstructionPolicy.FieldEvidence relay = policy.fieldEvidence().get(RELAY);
        if (run.day >= relay.firstDay() && run.reconstruction.observationsOf("PORTABLE_FALLBACK_SUCCESS") == 0
                && (run.day <= 50 || replayAuthorized(run, ReconstructionPolicy.SYNTHESIS, RELAY))) {
            plan(anchor, RELAY, relay.steps());
        }
    }

    private static boolean replayAuthorized(RunSnapshot run, String target, String event) {
        RunSnapshot.FinalRecoveryState recovery = run.finalObjective == null ? null : run.finalObjective.recovery;
        return recovery != null && recovery.reservedDay == run.day && "EVIDENCE".equals(recovery.targetKind)
                && target.equals(recovery.targetId) && event.equals(recovery.eventId);
    }

    private Map.Entry<String, ReconstructionPolicy.Node> selectResourceNode(RunSnapshot run) {
        List<Map.Entry<String, ReconstructionPolicy.Node>> available = policy.nodes().entrySet().stream()
                .filter(entry -> run.day >= entry.getValue().firstDay() && run.day <= entry.getValue().lastDay())
                .filter(entry -> remainingBudget(run) >= entry.getValue().budget())
                .sorted(Comparator.comparing(Map.Entry::getKey)).toList();
        if (available.isEmpty()) return null;
        return available.stream().filter(entry -> entry.getValue().firstDay() == run.day).findFirst()
                .orElse(available.get(Math.floorMod(run.seed + run.day, available.size())));
    }

    private void plan(Player anchor, String definitionId, int count) {
        RunSnapshot run = runs.current().orElseThrow();
        String instance = instanceId(definitionId, run.day);
        if (run.reconstruction.nodeTrials.containsKey(instance)) return;
        if (policy.nodes().containsKey(definitionId) && run.reconstruction.nodeTrials.values().stream()
                .anyMatch(node -> node.day == run.day && policy.nodes().containsKey(node.definitionId))) return;
        Location origin = FRAME.equals(definitionId) ? frameRecoveryOrigin(run) : anchor.getLocation();
        if (origin == null) return;
        List<NodePoint> points = placement(run, origin, definitionId, count);
        if (points.size() != count) return;
        runs.commitOnceAtomically("reconstruction-node-plan:" + instance, "RECONSTRUCTION_NODE_PLANNED",
                "{\"eventId\":\"" + definitionId + "\",\"day\":" + run.day + "}", candidate -> {
                    NodeTrial state = new NodeTrial();
                    state.definitionId = definitionId;
                    state.day = candidate.day;
                    state.world = origin.getWorld().getName();
                    state.points.addAll(points);
                    candidate.reconstruction.nodeTrials.put(instance, state);
                });
        materialize(instance);
        announce(runs.current().orElseThrow().reconstruction.nodeTrials.get(instance));
    }

    private static List<NodePoint> placement(RunSnapshot run, Location origin, String id, int count) {
        long seed = run.seed + run.day;
        List<NodePoint> points = positions(origin, id, count, seed);
        if (points.size() == count || !run.dedicatedWorld || FRAME.equals(id)) return points;
        for (Location candidate : SeasonSessionMaps.sites(run, SessionTerrainSurvey.Kind.RECONSTRUCTION,
                origin, 64, id.hashCode())) {
            points = positions(candidate, id, count, seed);
            if (points.size() == count) return points;
        }
        return List.of();
    }

    private static Location frameRecoveryOrigin(RunSnapshot run) {
        RunSnapshot.ArenaManifestState ruins = run.arenaManifest;
        if (ruins == null || !run.defeatedBossIds.contains(ruins.bossId)) return null;
        World world = Bukkit.getWorld(ruins.world);
        return world == null ? null : new Location(world, ruins.x, ruins.y, ruins.z);
    }

    private static List<NodePoint> positions(Location anchor, String id, int count, long seed) {
        int gap = RELAY.equals(id) ? 24 : 12;
        World world = anchor.getWorld();
        for (int turn = 0; turn < 8; turn++) {
            double angle = Math.floorMod(seed + turn * 45 - id.hashCode(), 360) * Math.PI / 180.0;
            List<NodePoint> points = new ArrayList<>();
            for (int step = 0; step < count; step++) {
                int distance = 12 + gap * step;
                int x = anchor.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
                int z = anchor.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
                if (!world.isChunkLoaded(x >> 4, z >> 4) || !world.getWorldBorder().isInside(
                        new Location(world, x + 0.5, anchor.getY(), z + 0.5))) break;
                int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
                if (y >= world.getMaxHeight() - 1 || !world.getBlockAt(x, y, z).isEmpty()
                        || !world.getBlockAt(x, y + 1, z).isEmpty()
                        || !world.getBlockAt(x, y - 1, z).getType().isSolid()) break;
                points.add(new NodePoint(x, y, z));
            }
            if (points.size() == count) return points;
        }
        return List.of();
    }

    boolean owns(String id) {
        return id.startsWith("reconstruction-node:");
    }

    void interact(Player player, String instance) {
        RunSnapshot run = runs.current().orElseThrow();
        NodeTrial node = run.reconstruction.nodeTrials.get(instance);
        if (node == null || node.day != run.day || !eligible(run, player) || !near(node, player, 5)) return;
        if ("PAYOUT".equals(node.state)) { settle(player, instance, node); return; }
        if (!"AVAILABLE".equals(node.state)) {
            if ("PROCESSING".equals(node.state)) player.sendMessage(ChatColor.YELLOW + "시험 진행 " + node.elapsedSeconds + "초");
            return;
        }
        if (policy.nodes().containsKey(node.definitionId)
                && remainingBudget(run) < policy.nodes().get(node.definitionId).budget()) {
            player.sendMessage(ChatColor.YELLOW + "오늘의 해당 자원 보상 예산이 소진됐습니다.");
            return;
        }
        String hint = requirement(run, node, player);
        if (hint != null) { player.sendMessage(ChatColor.YELLOW + hint); return; }
        if (RELAY.equals(node.definitionId) && node.step < node.points.size() - 1) { nextPoint(instance, node); return; }
        runs.mutateAtomically(candidate -> {
            NodeTrial state = candidate.reconstruction.nodeTrials.get(instance);
            state.state = "PROCESSING";
            state.playerUuid = player.getUniqueId().toString();
            state.damageAtStart = candidate.players.get(state.playerUuid).lastDamageAtEpochMs;
        });
        player.sendMessage(ChatColor.AQUA + "관측 시작 · " + seconds(node.definitionId)
                + "초 동안 시험 지점을 유지하세요.");
    }

    void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || run.day < 41) return;
        int tick = Bukkit.getCurrentTick();
        if (tick - lastPlanTick >= 100 || lastPlanTick == 0) {
            lastPlanTick = tick;
            ensureTrials();
        }
        run = runs.current().orElseThrow();
        for (Map.Entry<String, NodeTrial> entry : List.copyOf(run.reconstruction.nodeTrials.entrySet())) {
            NodeTrial node = entry.getValue();
            if (node.day != run.day || "EXPIRED".equals(node.state) || "COMPLETE".equals(node.state)) continue;
            materialize(entry.getKey());
            if ("PAYOUT".equals(node.state)) {
                Player owner = Bukkit.getPlayer(UUID.fromString(node.playerUuid));
                if (owner != null && eligible(run, owner)) settle(owner, entry.getKey(), node);
            } else if ("PROCESSING".equals(node.state)) tickTrial(entry.getKey(), node);
        }
    }

    private void tickTrial(String instance, NodeTrial node) {
        RunSnapshot run = runs.current().orElseThrow();
        Player player = Bukkit.getPlayer(UUID.fromString(node.playerUuid));
        if (player == null || !eligible(run, player)) return;
        World world = Bukkit.getWorld(node.world);
        NodePoint point = node.points.get(node.step);
        if (world == null || !world.isChunkLoaded(point.x() >> 4, point.z() >> 4)) return;
        RunSnapshot.PlayerState member = run.players.get(node.playerUuid);
        boolean reflux = PURIFIER.equals(node.definitionId) && node.elapsedSeconds == 1 && near(node, player, 2);
        boolean valid = !reflux && near(node, player, 5) && member.lastDamageAtEpochMs == node.damageAtStart
                && requirement(run, node, player) == null;
        int duration = seconds(node.definitionId);
        if (PURIFIER.equals(node.definitionId) && node.elapsedSeconds == 0) {
            player.sendMessage(ChatColor.YELLOW + "정화 역류 전조 · 지점에서 2블록 이상 떨어지세요.");
        }
        int elapsed = node.elapsedSeconds + 1;
        int stable = node.validSeconds + (valid ? 1 : 0);
        if (!valid && !TEMPORARY_FRAME.equals(node.definitionId) || elapsed >= duration
                && stable < requiredStableSeconds(node.definitionId)) {
            runs.mutateAtomically(candidate -> {
                NodeTrial stored = candidate.reconstruction.nodeTrials.get(instance);
                stored.state = "AVAILABLE";
                stored.elapsedSeconds = 0;
                stored.validSeconds = 0;
            });
            player.sendMessage(ChatColor.YELLOW + "시험이 중단되었습니다. 같은 지점에서 다시 시도하세요.");
            return;
        }
        if (elapsed < duration) {
            runs.mutateAtomically(candidate -> {
                NodeTrial stored = candidate.reconstruction.nodeTrials.get(instance);
                stored.elapsedSeconds = elapsed;
                stored.validSeconds = stable;
                if (member.lastDamageAtEpochMs != stored.damageAtStart) stored.damageAtStart = member.lastDamageAtEpochMs;
            });
            return;
        }
        recordObservation(instance, node);
        if (node.step + 1 < node.points.size()) { nextPoint(instance, node); return; }
        if (policy.nodes().containsKey(node.definitionId)) {
            runs.mutateAtomically(candidate -> candidate.reconstruction.nodeTrials.get(instance).state = "PAYOUT");
            settle(player, instance, node);
        } else {
            runs.mutateAtomically(candidate -> candidate.reconstruction.nodeTrials.get(instance).state = "COMPLETE");
            removeMarker(node);
        }
    }

    private void recordObservation(String instance, NodeTrial node) {
        String type = switch (node.definitionId) {
            case POWER, TEMPORARY_FRAME -> "POWER_OUTPUT_TEST";
            case LENS -> "RESONANCE_BEARING";
            case PURIFIER -> "PURIFY_REACTION";
            case FRAME -> "STRUCTURAL_TEST";
            case RELAY -> "PORTABLE_FALLBACK_SUCCESS";
            default -> throw new IllegalArgumentException(node.definitionId);
        };
        String context = PURIFIER.equals(node.definitionId) ? REAGENTS.get(node.step) : instance + ":" + node.step;
        runs.commitOnceAtomically("reconstruction-trial:" + instance + ":" + node.step, "RECONSTRUCTION_OBSERVED",
                "{}", candidate -> candidate.reconstruction.observe(type, context));
    }

    private void settle(Player player, String instance, NodeTrial node) {
        RunSnapshot run = runs.current().orElseThrow();
        ReconstructionPolicy.Node definition = policy.nodes().get(node.definitionId);
        if (definition == null || remainingBudget(run) < definition.budget()) return;
        boolean committed = codex.grantResourceOnceAtomically(player, definition.item(), 1,
                "reconstruction-node-reward:" + instance, candidate -> {
                    var budget = candidate.seasonDay.lockedResourceBudgets;
                    budget.set(SPECIALIST_BUDGET, budget.get(SPECIALIST_BUDGET) - definition.budget());
                    candidate.reconstruction.nodeTrials.get(instance).state = "COMPLETE";
                });
        if (committed) {
            removeMarker(node);
            runs.broadcast(ChatColor.GREEN + "[자원 노드] " + name(node.definitionId) + " · " + definition.item() + " 1개");
        }
    }

    private void nextPoint(String instance, NodeTrial node) {
        removeMarker(node);
        runs.mutateAtomically(candidate -> {
            NodeTrial stored = candidate.reconstruction.nodeTrials.get(instance);
            stored.step++;
            stored.elapsedSeconds = 0;
            stored.validSeconds = 0;
            stored.markerUuid = null;
            stored.state = "AVAILABLE";
        });
        materialize(instance);
        announce(runs.current().orElseThrow().reconstruction.nodeTrials.get(instance));
    }

    private static String requirement(RunSnapshot run, NodeTrial node, Player player) {
        if ((POWER.equals(node.definitionId) || FRAME.equals(node.definitionId))
                && run.encounters.values().stream().noneMatch(encounter -> encounter.day == run.day
                && "ACTIVE".equals(encounter.state) && (node.world.equals(encounter.pursuitWorld)
                || encounter.pressureSpawnSlots.values().stream().anyMatch(slot -> node.world.equals(slot.world))))) {
            return "공세가 진행되는 동안에만 이 지점을 방어하며 시험할 수 있습니다.";
        }
        if (PURIFIER.equals(node.definitionId)) {
            String category = REAGENTS.get(node.step);
            if (!category.equals(ReconstructionTrials.sampleCategory(player.getInventory().getItemInOffHand().getType()))) {
                return "보조 손에 정화 시험 표본을 드세요. " + category;
            }
        }
        if (LENS.equals(node.definitionId)) {
            NodePoint from = node.points.get(node.step);
            NodePoint target = node.points.get((node.step + 1) % node.points.size());
            double dx = target.x() - from.x();
            double dz = target.z() - from.z();
            // Interacting with the marker already uses the vertical aim. Check the horizontal
            // approach direction, not the view angle needed to click a nearby stand.
            double approachX = from.x() + 0.5 - player.getLocation().getX();
            double approachZ = from.z() + 0.5 - player.getLocation().getZ();
            double length = Math.hypot(dx, dz) * Math.hypot(approachX, approachZ);
            if (length < 0.5 || (dx * approachX + dz * approachZ) / length < Math.cos(Math.PI / 4)) {
                return "신호선에 맞춰 " + bearing(dx, dz) + " 방향을 바라보는 쪽에서 접근하세요.";
            }
        }
        return null;
    }

    private static String bearing(double x, double z) {
        if (Math.abs(x) > Math.abs(z)) return x >= 0 ? "동쪽" : "서쪽";
        return z >= 0 ? "남쪽" : "북쪽";
    }

    private static boolean near(NodeTrial node, Player player, int distance) {
        NodePoint point = node.points.get(node.step);
        return node.world.equals(player.getWorld().getName()) && player.getLocation().distanceSquared(
                new Location(player.getWorld(), point.x() + 0.5, point.y(), point.z() + 0.5)) <= distance * distance;
    }

    private static boolean eligible(RunSnapshot run, Player player) {
        RunSnapshot.PlayerState member = run.players.get(player.getUniqueId().toString());
        return member != null && "ACTIVE".equals(member.lifeState) && player.isOnline();
    }

    private static int remainingBudget(RunSnapshot run) {
        List<Integer> budget = run.seasonDay.lockedResourceBudgets;
        return budget.size() <= SPECIALIST_BUDGET ? 0 : budget.get(SPECIALIST_BUDGET);
    }

    private int seconds(String id) {
        ReconstructionPolicy.Node node = policy.nodes().get(id);
        return node == null ? policy.fieldEvidence().get(id).seconds() : node.seconds();
    }

    private int requiredStableSeconds(String id) {
        ReconstructionPolicy.FieldEvidence event = policy.fieldEvidence().get(id);
        return event == null ? seconds(id) : event.requiredValidSeconds();
    }

    private static String name(String id) {
        return switch (id) {
            case POWER -> "균열 에너지 포집";
            case LENS -> "세 방향 교정 신호";
            case PURIFIER -> "정화 매질 반응";
            case FRAME -> "재건 프레임 회수";
            case TEMPORARY_FRAME -> "임시 동력 시험 프레임";
            case RELAY -> "휴대 이동 중계";
            default -> id;
        };
    }

    private void materialize(String instance) {
        NodeTrial node = runs.current().orElseThrow().reconstruction.nodeTrials.get(instance);
        World world = Bukkit.getWorld(node.world);
        NodePoint point = node.points.get(node.step);
        if (world == null || !world.isChunkLoaded(point.x() >> 4, point.z() >> 4)
                || node.markerUuid != null && world.getEntity(UUID.fromString(node.markerUuid)) != null) return;
        List<ArmorStand> existing = world.getNearbyEntities(new Location(world, point.x() + 0.5, point.y(), point.z() + 0.5),
                        2, 2, 2).stream().filter(ArmorStand.class::isInstance).map(ArmorStand.class::cast)
                .filter(stand -> instance.equals(stand.getPersistentDataContainer().get(key, PersistentDataType.STRING))).toList();
        ArmorStand marker;
        if (!existing.isEmpty()) {
            marker = existing.getFirst();
            existing.stream().skip(1).forEach(Entity::remove);
        } else {
            marker = world.spawn(new Location(world, point.x() + 0.5, point.y(), point.z() + 0.5), ArmorStand.class, stand -> {
                stand.setGravity(false);
                stand.setInvulnerable(true);
                stand.setSmall(true);
                stand.setCustomNameVisible(true);
                stand.setCustomName(ChatColor.AQUA + name(node.definitionId) + " " + (node.step + 1) + "/" + node.points.size());
                stand.getEquipment().setHelmet(new ItemStack(RELAY.equals(node.definitionId) ? Material.COPPER_BLOCK
                        : Material.AMETHYST_BLOCK));
                stand.getPersistentDataContainer().set(key, PersistentDataType.STRING, instance);
            });
        }
        runs.mutateAtomically(candidate -> candidate.reconstruction.nodeTrials.get(instance).markerUuid =
                marker.getUniqueId().toString());
    }

    private void removeMarker(NodeTrial state) {
        World world = Bukkit.getWorld(state.world);
        if (state.markerUuid == null || world == null) return;
        Entity entity = world.getEntity(UUID.fromString(state.markerUuid));
        if (entity != null) entity.remove();
    }

    private void announce(NodeTrial state) {
        NodePoint point = state.points.get(state.step);
        runs.broadcast(ChatColor.AQUA + "[재건 관측] " + name(state.definitionId) + " · " + point.x() + ", "
                + point.y() + ", " + point.z());
    }

    private static String instanceId(String definitionId, int day) {
        return "reconstruction-node:" + definitionId + ":" + day;
    }
}
