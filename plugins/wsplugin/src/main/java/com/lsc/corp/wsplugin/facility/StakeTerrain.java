package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

final class StakeTerrain {
    private static final int[][] WALK_NEIGHBORS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    record Survey(List<StakeGeometry.Point> reachable, List<StakeGeometry.Point> possible, boolean complete) { }

    private StakeTerrain() { }

    static Survey survey(RunSnapshot run, RunSnapshot.FacilityInstanceState lens, ReconstructionPolicy.Stakes limits) {
        World world = Bukkit.getWorld(lens.world);
        if (world == null) return new Survey(List.of(), List.of(), false);
        int radius = limits.maximumDistance();
        int rise = limits.maximumElevation();
        boolean complete = true;
        Set<StakeGeometry.Point> surfaces = new HashSet<>();
        Location spawn = world.getSpawnLocation();
        int protection = Bukkit.getServer().getSpawnRadius();
        Map<StakeGeometry.Point, String> buildings = new java.util.HashMap<>();
        for (RunSnapshot.FacilityInstanceState facility : run.facilities.values()) {
            if (lens.world.equals(facility.world)) buildings.put(point(facility), facility.facilityType);
        }
        for (int x = lens.x - radius; x <= lens.x + radius; x++) {
            for (int z = lens.z - radius; z <= lens.z + radius; z++) {
                if (!world.getWorldBorder().isInside(new Location(world, x + 0.5, lens.y, z + 0.5))) continue;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    complete = false;
                    continue;
                }
                if (prohibited(run, world, x, z, spawn, protection)) continue;
                for (int y = Math.max(world.getMinHeight() + 1, lens.y - rise);
                     y <= Math.min(world.getMaxHeight() - 2, lens.y + rise); y++) {
                    StakeGeometry.Point point = new StakeGeometry.Point(x, y, z);
                    if (walkable(world, point, buildings)) surfaces.add(point);
                }
            }
        }
        Set<StakeGeometry.Point> reachable = reachable(surfaces, point(lens));
        StakeGeometry.Point origin = point(lens);
        var directions = StakeGeometry.Direction.values();
        List<StakeGeometry.Point> proved = new ArrayList<>();
        List<StakeGeometry.Point> possible = new ArrayList<>();
        for (StakeGeometry.Point surface : surfaces) {
            for (StakeGeometry.Direction direction : directions) {
                if (!StakeGeometry.withinSector(origin, surface, direction, limits)) continue;
                possible.add(surface);
                if (reachable.contains(surface)) proved.add(surface);
                break;
            }
        }
        return new Survey(proved, possible, complete);
    }

    static StakeGeometry.Point point(RunSnapshot.FacilityInstanceState facility) {
        return new StakeGeometry.Point(facility.x, facility.y, facility.z);
    }

    static boolean buildable(RunSnapshot run, World world, StakeGeometry.Point point,
                             Map<StakeGeometry.Point, String> buildings) {
        int x = point.x(), y = point.y(), z = point.z();
        if (y <= world.getMinHeight() || y >= world.getMaxHeight() - 1 || !world.isChunkLoaded(x >> 4, z >> 4)
                || !world.getWorldBorder().isInside(new Location(world, x + 0.5, y, z + 0.5))
                || prohibited(run, world, x, z, world.getSpawnLocation(), Bukkit.getServer().getSpawnRadius())) return false;
        return walkable(world, point, buildings);
    }

    private static boolean walkable(World world, StakeGeometry.Point point, Map<StakeGeometry.Point, String> buildings) {
        int x = point.x(), y = point.y(), z = point.z();
        String building = buildings.get(point);
        if (building != null && !"FAC-R05".equals(building)) return false;
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block base = world.getBlockAt(x, y - 1, z);
        return (building == null ? feet.getType().isAir() : feet.getType() == Material.LODESTONE)
                && head.getType().isAir() && safeSolid(base.getType());
    }

    private static boolean safeSolid(Material material) {
        return material.isSolid() && material != Material.MAGMA_BLOCK && material != Material.CACTUS
                && material != Material.CAMPFIRE && material != Material.SOUL_CAMPFIRE;
    }

    private static boolean prohibited(RunSnapshot run, World world, int x, int z, Location spawn, int protectedRadius) {
        RunSnapshot.ArenaManifestState arena = run.arenaManifest;
        if (arena != null && run.boss != null && "ACTIVE".equals(run.boss.state) && world.getName().equals(arena.world)) {
            double dx = x + 0.5 - arena.x;
            double dz = z + 0.5 - arena.z;
            if (dx * dx + dz * dz <= arena.arenaRadius * arena.arenaRadius) return true;
        }
        return protectedRadius > 0 && Math.abs(x - spawn.getBlockX()) <= protectedRadius
                && Math.abs(z - spawn.getBlockZ()) <= protectedRadius;
    }

    private static Set<StakeGeometry.Point> reachable(Set<StakeGeometry.Point> surfaces, StakeGeometry.Point origin) {
        Set<StakeGeometry.Point> seen = new HashSet<>();
        ArrayDeque<StakeGeometry.Point> frontier = new ArrayDeque<>();
        frontier.add(origin);
        while (!frontier.isEmpty()) {
            StakeGeometry.Point point = frontier.removeFirst();
            for (int[] direction : WALK_NEIGHBORS) {
                for (int dy = -1; dy <= 1; dy++) {
                    StakeGeometry.Point candidate = new StakeGeometry.Point(point.x() + direction[0],
                            point.y() + dy, point.z() + direction[1]);
                    if (surfaces.contains(candidate) && seen.add(candidate)) frontier.add(candidate);
                }
            }
        }
        return seen;
    }
}
