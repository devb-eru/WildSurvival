package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.facility.FacilityPlacement;
import com.lsc.corp.wsplugin.facility.ReconstructionState.FieldBlock;
import com.lsc.corp.wsplugin.facility.ReconstructionState.NodePoint;
import com.lsc.corp.wsplugin.facility.ReconstructionState.NodeTrial;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;

/** Vanilla block footprints for the persistent temporary power and relay trials. */
final class ReconstructionFieldProps {
    private static final int[][] CARDINAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] CORNERS = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
    private static final int ROUTE_MARGIN = 4;
    private static final Set<Material> FLOOR_HAZARDS = Set.of(Material.MAGMA_BLOCK, Material.CACTUS,
            Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.POWDER_SNOW);

    private ReconstructionFieldProps() { }

    static List<FieldBlock> plan(RunSnapshot run, World world, List<NodePoint> points, boolean relay, String ownTrial) {
        List<FieldBlock> blocks = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            NodePoint point = points.get(i);
            if (!world.isChunkLoaded(point.x() >> 4, point.z() >> 4)) return List.of();
            Block core = world.getBlockAt(point.x(), point.y(), point.z());
            Block top = world.getBlockAt(point.x(), point.y() + 1, point.z());
            if (!top.isEmpty() || FacilityPlacement.rejection(run, core, ownTrial) != null) return List.of();
            add(blocks, i, core, relay ? Material.WAXED_COPPER_BLOCK : Material.REDSTONE_LAMP);
            add(blocks, i, top, relay ? Material.END_ROD : Material.AMETHYST_CLUSTER);
            int corners = 0;
            for (int[] corner : CORNERS) {
                int x = point.x() + corner[0];
                int z = point.z() + corner[1];
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block base = world.getBlockAt(x, point.y(), z);
                if (FacilityPlacement.rejection(run, base, ownTrial) != null) continue;
                Material material = relay && corners == 0 ? Material.REDSTONE_LAMP
                        : relay ? Material.WAXED_WEATHERED_COPPER
                        : corner[0] == corner[1] ? Material.WAXED_CUT_COPPER : Material.POLISHED_TUFF_SLAB;
                add(blocks, i, base, material);
                corners++;
            }
            if (corners < 2) return List.of();
        }
        if (!routesOpen(world, points, blocks)) return List.of();
        return List.copyOf(blocks);
    }

    private static void add(List<FieldBlock> target, int point, Block block, Material material) {
        target.add(new FieldBlock(point, block.getX(), block.getY(), block.getZ(), material.name(), block.getType().name()));
    }

    static void materialize(World world, NodeTrial trial) {
        for (FieldBlock prop : trial.fieldBlocks) {
            if (!world.isChunkLoaded(prop.x() >> 4, prop.z() >> 4)) continue;
            Block block = world.getBlockAt(prop.x(), prop.y(), prop.z());
            Material expected = Material.valueOf(prop.material());
            if (block.getType() != expected && block.getType().name().equals(prop.original())) block.setType(expected, false);
            if (expected == Material.REDSTONE_LAMP && block.getType() == expected && block.getBlockData() instanceof Lightable lamp) {
                boolean active = prop.pointIndex() < trial.step
                        || prop.pointIndex() == trial.step && "PROCESSING".equals(trial.state);
                if (lamp.isLit() != active) {
                    lamp.setLit(active);
                    block.setBlockData(lamp, false);
                }
            }
        }
    }

    static List<FieldBlock> removeLoaded(World world, List<FieldBlock> owned) {
        List<FieldBlock> removed = new ArrayList<>();
        for (FieldBlock prop : owned) {
            if (!world.isChunkLoaded(prop.x() >> 4, prop.z() >> 4)) continue;
            Block block = world.getBlockAt(prop.x(), prop.y(), prop.z());
            if (block.getType().name().equals(prop.material())) block.setType(Material.valueOf(prop.original()), false);
            removed.add(prop);
        }
        return removed;
    }

    static boolean operating(World world, NodeTrial trial, boolean relay) {
        if (trial.fieldBlocks.isEmpty()) return false;
        for (FieldBlock prop : trial.fieldBlocks) {
            if (!world.isChunkLoaded(prop.x() >> 4, prop.z() >> 4)) return false;
            Block block = world.getBlockAt(prop.x(), prop.y(), prop.z());
            if (!block.getType().name().equals(prop.material())) return false;
            if (relay && prop.pointIndex() < trial.step && block.getBlockData() instanceof Lightable lamp && !lamp.isLit()) {
                return false;
            }
        }
        return !relay || routesOpen(world, trial.points, trial.fieldBlocks);
    }

    static boolean owns(Block block, NodeTrial trial) {
        return owns(block, trial, false);
    }

    static boolean owns(Block block, NodeTrial trial, boolean includeSupport) {
        return block.getWorld().getName().equals(trial.world) && trial.fieldBlocks.stream().anyMatch(prop ->
                block.getX() == prop.x() && block.getZ() == prop.z()
                        && (block.getY() == prop.y() || includeSupport && block.getY() == prop.y() - 1));
    }

    private static boolean routesOpen(World world, List<NodePoint> points, List<FieldBlock> planned) {
        for (int i = 1; i < points.size(); i++) {
            if (!reachable(world, points.get(i - 1), points.get(i), planned)) return false;
        }
        return true;
    }

    private static boolean reachable(World world, NodePoint from, NodePoint to, List<FieldBlock> planned) {
        int minimumX = Math.min(from.x(), to.x()) - ROUTE_MARGIN;
        int maximumX = Math.max(from.x(), to.x()) + ROUTE_MARGIN;
        int minimumZ = Math.min(from.z(), to.z()) - ROUTE_MARGIN;
        int maximumZ = Math.max(from.z(), to.z()) + ROUTE_MARGIN;
        Set<Long> blocked = new HashSet<>();
        for (FieldBlock prop : planned) blocked.add(column(prop.x(), prop.z()));
        ArrayDeque<NodePoint> open = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        for (int[] offset : CARDINAL) {
            NodePoint entrance = walkPoint(world, from.x() + offset[0], from.z() + offset[1], blocked);
            if (entrance != null && Math.abs(entrance.y() - from.y()) <= 1) {
                open.add(entrance);
                visited.add(column(entrance.x(), entrance.z()));
            }
        }
        while (!open.isEmpty()) {
            NodePoint step = open.removeFirst();
            if (Math.abs(step.x() - to.x()) + Math.abs(step.z() - to.z()) == 1 && Math.abs(step.y() - to.y()) <= 1) {
                return true;
            }
            for (int[] offset : CARDINAL) {
                int x = step.x() + offset[0];
                int z = step.z() + offset[1];
                long column = column(x, z);
                if (x < minimumX || x > maximumX || z < minimumZ || z > maximumZ || visited.contains(column)) continue;
                NodePoint next = walkPoint(world, x, z, blocked);
                if (next == null || Math.abs(next.y() - step.y()) > 1) continue;
                visited.add(column);
                open.addLast(next);
            }
        }
        return false;
    }

    private static NodePoint walkPoint(World world, int x, int z, Set<Long> blocked) {
        if (blocked.contains(column(x, z)) || !world.isChunkLoaded(x >> 4, z >> 4)
                || !world.getWorldBorder().isInside(new org.bukkit.Location(world, x + 0.5, 0, z + 0.5))) return null;
        int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        if (y <= world.getMinHeight() || y >= world.getMaxHeight() - 1) return null;
        Block floor = world.getBlockAt(x, y - 1, z);
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        if (!floor.getType().isSolid() || FLOOR_HAZARDS.contains(floor.getType())
                || !feet.isPassable() || !head.isPassable() || feet.isLiquid() || head.isLiquid()) return null;
        return new NodePoint(x, y, z);
    }

    private static long column(int x, int z) {
        return ((long) x << 32) | Integer.toUnsignedLong(z);
    }
}
