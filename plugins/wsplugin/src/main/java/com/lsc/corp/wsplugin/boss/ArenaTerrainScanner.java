package com.lsc.corp.wsplugin.boss;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class ArenaTerrainScanner {
    private static final int SAMPLE_RADIUS = 6;
    private static final int[][] DIRECTIONS = {
            {0, -1}, {1, -1}, {1, 0}, {1, 1},
            {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}
    };

    private ArenaTerrainScanner() {
    }

    public static ScanResult find(World world, ArenaManifestPolicy.Candidate candidate,
                                  List<ArenaManifestPolicy.Stake> stakes,
                                  Iterable<RunSnapshot.FacilityInstanceState> facilities) {
        if (world == null || candidate == null) return ScanResult.rejected("ARENA_WORLD_MISSING");
        Map<String, ArenaManifestPolicy.Stake> byId = new HashMap<>();
        for (ArenaManifestPolicy.Stake stake : stakes) byId.put(stake.instanceId(), stake);
        List<ArenaManifestPolicy.Stake> selected = candidate.stakeInstanceIds().stream()
                .map(byId::get).filter(java.util.Objects::nonNull).toList();
        if (selected.size() != candidate.stakeInstanceIds().size()) {
            return ScanResult.rejected("STAKE_STATE_CHANGED");
        }
        for (Offset offset : offsets(candidate.offsetRings())) {
            double x = candidate.x() + offset.x();
            double z = candidate.z() + offset.z();
            int y = world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z),
                    HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            ArenaTerrainPolicy.Metrics metrics = sample(world, x, y, z, selected,
                    candidate.arenaRadius(), Set.copyOf(candidate.stakeInstanceIds()), facilities);
            ArenaTerrainPolicy.Decision decision = ArenaTerrainPolicy.evaluate(metrics);
            if (decision.accepted()) {
                return new ScanResult(true, "OK", x, y, z, metrics, decision.terrainProfile());
            }
        }
        return ScanResult.rejected("NO_SAFE_TERRAIN_CANDIDATE");
    }

    private static ArenaTerrainPolicy.Metrics sample(World world, double centerX, int centerY, double centerZ,
                                                      List<ArenaManifestPolicy.Stake> stakes, int arenaRadius,
                                                      Set<String> stakeIds,
                                                      Iterable<RunSnapshot.FacilityInstanceState> facilities) {
        int centerBlockX = (int) Math.floor(centerX);
        int centerBlockZ = (int) Math.floor(centerZ);
        int samples = 0;
        int platforms = 0;
        int liquids = 0;
        int lava = 0;
        int cover = 0;
        double maximumStep = 0.0;
        int minimumHeight = Integer.MAX_VALUE;
        int maximumHeight = Integer.MIN_VALUE;
        Map<Long, Integer> heights = new HashMap<>();
        for (int dx = -SAMPLE_RADIUS; dx <= SAMPLE_RADIUS; dx++) {
            for (int dz = -SAMPLE_RADIUS; dz <= SAMPLE_RADIUS; dz++) {
                if (dx * dx + dz * dz > SAMPLE_RADIUS * SAMPLE_RADIUS) continue;
                samples++;
                int x = centerBlockX + dx;
                int z = centerBlockZ + dz;
                int surfaceY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                Block surface = world.getBlockAt(x, surfaceY, z);
                if (surface.getType() == Material.LAVA) lava++;
                if (surface.isLiquid()) liquids++;
                if (walkable(world, x, surfaceY, z)) {
                    platforms++;
                    heights.put(key(dx, dz), surfaceY);
                    minimumHeight = Math.min(minimumHeight, surfaceY);
                    maximumHeight = Math.max(maximumHeight, surfaceY);
                }
                if (Math.abs(dx) >= 3 && Math.abs(dz) >= 3 && surfaceY >= centerY + 2) cover++;
            }
        }
        for (Map.Entry<Long, Integer> entry : heights.entrySet()) {
            int dx = keyX(entry.getKey());
            int dz = keyZ(entry.getKey());
            Integer east = heights.get(key(dx + 1, dz));
            Integer south = heights.get(key(dx, dz + 1));
            if (east != null) maximumStep = Math.max(maximumStep, Math.abs(entry.getValue() - east));
            if (south != null) maximumStep = Math.max(maximumStep, Math.abs(entry.getValue() - south));
        }
        int paths = 0;
        for (ArenaManifestPolicy.Stake stake : stakes) {
            if (hasWalkablePath(world, centerX, centerZ, stake.x(), stake.z())) paths++;
        }
        boolean protectedOverlap = protectedOverlap(world.getName(), centerX, centerY, centerZ,
                arenaRadius, stakeIds, facilities);
        boolean passage = hasBodyPassage(world, centerBlockX, centerBlockZ);
        double platformRatio = samples == 0 ? 0.0 : (double) platforms / samples;
        double liquidRatio = samples == 0 ? 0.0 : (double) liquids / samples;
        double lavaRatio = samples == 0 ? 0.0 : (double) lava / samples;
        double heightRange = heights.isEmpty() ? 0.0 : maximumHeight - minimumHeight;
        return new ArenaTerrainPolicy.Metrics(samples, platformRatio, paths, stakes.size(), maximumStep,
                heightRange, liquidRatio, lavaRatio, protectedOverlap, passage, cover);
    }

    private static boolean hasWalkablePath(World world, double fromX, double fromZ, double toX, double toZ) {
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(toX - fromX, toZ - fromZ)));
        Integer previousY = null;
        // 마지막 두 칸은 말뚝 블록 자체이므로 경로 판정에서 제외한다.
        for (int step = 0; step <= Math.max(0, steps - 2); step++) {
            double ratio = steps == 0 ? 0.0 : (double) step / steps;
            int x = (int) Math.floor(fromX + (toX - fromX) * ratio);
            int z = (int) Math.floor(fromZ + (toZ - fromZ) * ratio);
            int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
            if (!walkable(world, x, y, z)) return false;
            if (previousY != null && Math.abs(y - previousY) > 4) return false;
            previousY = y;
        }
        return true;
    }

    private static boolean hasBodyPassage(World world, int centerX, int centerZ) {
        for (int dx = -1; dx <= 2; dx++) {
            for (int dz = -1; dz <= 2; dz++) {
                int x = centerX + dx;
                int z = centerZ + dz;
                int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                if (!walkable(world, x, y, z)) return false;
            }
        }
        return true;
    }

    private static boolean walkable(World world, int x, int surfaceY, int z) {
        if (surfaceY < world.getMinHeight() || surfaceY + 2 >= world.getMaxHeight()) return false;
        Block ground = world.getBlockAt(x, surfaceY, z);
        return ground.getType().isSolid()
                && world.getBlockAt(x, surfaceY + 1, z).isPassable()
                && world.getBlockAt(x, surfaceY + 2, z).isPassable();
    }

    private static boolean protectedOverlap(String world, double x, double y, double z, int radius,
                                              Set<String> stakeIds,
                                              Iterable<RunSnapshot.FacilityInstanceState> facilities) {
        double radiusSquared = radius * radius;
        for (RunSnapshot.FacilityInstanceState facility : facilities) {
            if (facility == null || !"ACTIVE".equals(facility.state) || !world.equals(facility.world)
                    || stakeIds.contains(facility.instanceId) || "FAC-P06".equals(facility.facilityType)) continue;
            double dx = facility.x + 0.5 - x;
            double dy = facility.y + 0.5 - y;
            double dz = facility.z + 0.5 - z;
            if (dx * dx + dy * dy + dz * dz <= radiusSquared) return true;
        }
        return false;
    }

    private static List<Offset> offsets(List<Integer> rings) {
        List<Offset> result = new ArrayList<>();
        result.add(new Offset(0, 0));
        for (int radius : rings) {
            if (radius <= 0) continue;
            for (int[] direction : DIRECTIONS) result.add(new Offset(direction[0] * radius, direction[1] * radius));
        }
        return result;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    private static int keyZ(long key) {
        return (int) key;
    }

    private record Offset(int x, int z) {
    }

    public record ScanResult(boolean accepted, String reason, double x, double y, double z,
                             ArenaTerrainPolicy.Metrics metrics, String terrainProfile) {
        private static ScanResult rejected(String reason) {
            return new ScanResult(false, reason, 0.0, 0.0, 0.0, null, "");
        }
    }
}
