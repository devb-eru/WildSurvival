package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.entity.EntityPresentationService;
import com.lsc.corp.wsplugin.entity.EntityPresentationService.WorldRig;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.facility.ReconstructionState.Experiment;
import com.lsc.corp.wsplugin.facility.ReconstructionState.NodeTrial;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.RunSnapshot.FacilityInstanceState;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;

/** Derives pack displays from the same durable records that own the interactive world blocks. */
public final class WorldPresentationService {
    private static final Set<String> FACILITIES = Set.of("FAC-R01", "FAC-R02", "FAC-R03", "FAC-R04", "FAC-R05", "FAC-R06");
    private static final Set<String> NODES = Set.of(
            "NODE-D50-POWER-RIFT", "NODE-D50-CALIBRATION", "NODE-D50-PURIFY-TRIAD", "NODE-D50-FRAME-RECOVERY");
    private static final Set<String> REMOVED = Set.of("DESTROYED", "EXPIRED", "DISMANTLED");
    private static final int LAST_FRAME = Integer.MAX_VALUE;

    private final RunService runs;
    private final EntityPresentationService art;
    private final Predicate<String> channelActive;
    private final ReconstructionPolicy reconstruction = ReconstructionPolicy.standard();

    public WorldPresentationService(RunService runs, EntityPresentationService art, Predicate<String> channelActive) {
        this.runs = runs;
        this.art = art;
        this.channelActive = channelActive;
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) {
            art.syncWorldRigs(Map.of());
            return;
        }
        Map<String, WorldRig> rigs = new LinkedHashMap<>();
        var finalArena = run.finalObjective == null ? null : run.arenaDeployments.get(run.finalObjective.arenaManifestId);
        boolean arenaActive = finalArena != null && "ACTIVE".equals(finalArena.state);
        long now = runs.clockNowMillis();
        for (FacilityInstanceState facility : FacilityStateAccess.instances(run).values()) {
            if (!FACILITIES.contains(facility.facilityType) || REMOVED.contains(facility.state)
                    || FacilityStateAccess.expired(facility, now)) continue;
            Location anchor = point(facility.world, facility.x, facility.y, facility.z);
            if (anchor == null) continue;
            Block core = anchor.getBlock();
            if (!core.getType().name().equals(facility.coreMaterial)) continue;
            Experiment work = run.reconstruction.experiments.get(facility.instanceId);
            Clip animation = facilityClip(run, facility, core, work, arenaActive ? finalArena : null);
            rigs.put(run.runId + ":facility:" + facility.instanceId,
                    new WorldRig(facility.facilityType, anchor.add(0, 1, 0), animation.name(), animation.elapsed()));
        }
        if (arenaActive) addArenaStakes(run, finalArena, rigs);
        for (Map.Entry<String, NodeTrial> entry : run.reconstruction.nodeTrials.entrySet()) {
            NodeTrial node = entry.getValue();
            if (!NODES.contains(node.definitionId) || node.day != run.day
                    || (!"AVAILABLE".equals(node.state) && !"PROCESSING".equals(node.state))
                    || node.step < 0 || node.step >= node.points.size()) continue;
            var site = node.points.get(node.step);
            Location anchor = point(node.world, site.x(), site.y(), site.z());
            if (anchor == null) continue;
            String clip = "PROCESSING".equals(node.state) ? nodeClip(node) : null;
            rigs.put(run.runId + ":node:" + entry.getKey() + ":" + node.step,
                    new WorldRig(node.definitionId, anchor, clip, node.elapsedSeconds * 20L));
        }
        art.syncWorldRigs(rigs);
    }

    private Clip facilityClip(RunSnapshot run, FacilityInstanceState facility, Block core, Experiment work,
                              RunSnapshot.ArenaDeploymentState finalArena) {
        String state = facility.state;
        if (work != null) {
            String clip = switch (work.operation) {
                case "FRAME_JOIN" -> "seat_assembly_frame";
                case "POWER" -> "stability_test_60s";
                case "LENS_SUBMIT" -> "calibrate_" + work.context.toLowerCase(Locale.ROOT) + "_bearing";
                case "ENVIRONMENT" -> "sample_environment_10s";
                case "STAKE_SUBMIT" -> "calibrate_5s";
                default -> null;
            };
            if (clip != null) return new Clip(clip, work.processedMillis / 50L);
        }
        return switch (facility.facilityType) {
            case "FAC-R01" -> run.committedKeys.contains(reconstruction.proofKey(facility.instanceId, "R01-JOINED"))
                    ? new Clip("seat_assembly_frame", LAST_FRAME) : Clip.REST;
            case "FAC-R02" -> core.getBlockData() instanceof Lightable lamp && lamp.isLit()
                    ? new Clip("power_ready", 0) : new Clip("power_offline", 0);
            case "FAC-R04" -> "READY".equals(state) ? new Clip("medium_ready", 0) : Clip.REST;
            case "FAC-R05" -> finalArena == null && channelActive.test("F50-STAKE:" + facility.instanceId)
                    ? new Clip("final_stake_channel_3s", 0)
                    : "CALIBRATED".equals(state) ? new Clip("final_stake_lock", 0) : Clip.REST;
            case "FAC-R06" -> outputClip(finalArena == null || facility.instanceId.equals(finalArena.facilityId)
                    ? run.finalObjective : null, state);
            default -> Clip.REST;
        };
    }

    private Clip outputClip(RunSnapshot.FinalState objective, String facilityState) {
        if (objective != null) {
            if (objective.completionCommitted) return new Clip("first_signal", 0);
            if ("ACTIVE_STAGE_1".equals(objective.state)) {
                return new Clip(channelActive.test("FAC-R06-OUTPUT") ? "output_channel" : "activate_output", 0);
            }
            if ("ACTIVE_STAGE_3".equals(objective.state)) {
                return new Clip(objective.activeEntityUuids.isEmpty() ? "output_channel" : "output_interference", 0);
            }
        }
        return "READY".equals(facilityState) || "READY_LOCKED".equals(facilityState)
                ? new Clip("unlock_ready", 0) : Clip.REST;
    }

    private void addArenaStakes(RunSnapshot run, RunSnapshot.ArenaDeploymentState arena, Map<String, WorldRig> rigs) {
        for (int slot = 0; slot < arena.componentIds.size(); slot++) {
            String role = "FINAL_STAKE_" + slot;
            var marker = arena.blocks.stream().filter(block -> block.enabled && role.equals(block.role)).findFirst().orElse(null);
            if (marker == null) continue;
            Location anchor = point(arena.world, marker.x, marker.y, marker.z);
            if (anchor == null) continue;
            String component = arena.componentIds.get(slot);
            String clip = channelActive.test(component) ? "final_stake_channel_3s"
                    : run.finalObjective.componentProgress.getOrDefault(component, 0) >= 100 ? "final_stake_lock" : null;
            rigs.put(run.runId + ":arena:" + arena.id + ":" + role,
                    new WorldRig("FAC-R05", anchor.add(0, 1, 0), clip, 0));
        }
    }

    private static String nodeClip(NodeTrial node) {
        return switch (node.definitionId) {
            case "NODE-D50-POWER-RIFT" -> "defense_point_" + (node.step + 1);
            case "NODE-D50-CALIBRATION" -> "bearing_sample";
            case "NODE-D50-PURIFY-TRIAD" -> switch (node.step) {
                case 0 -> "water_reaction_reflux";
                case 1 -> "mineral_reaction_reflux";
                case 2 -> "biological_reaction_reflux";
                default -> null;
            };
            case "NODE-D50-FRAME-RECOVERY" -> "structural_recovery";
            default -> null;
        };
    }

    private static Location point(String name, int x, int y, int z) {
        if (name == null) return null;
        var world = Bukkit.getWorld(name);
        if (world == null || !world.isChunkLoaded(x >> 4, z >> 4)) return null;
        return new Location(world, x + 0.5, y, z + 0.5, 180, 0);
    }

    private record Clip(String name, long elapsed) {
        static final Clip REST = new Clip(null, 0);
    }
}
