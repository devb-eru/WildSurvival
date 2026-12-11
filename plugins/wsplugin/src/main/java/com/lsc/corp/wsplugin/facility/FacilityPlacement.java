package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.boss.ArenaDeploymentService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/** Keeps player construction and temporary reconstruction devices outside reserved ground. */
public final class FacilityPlacement {
    private static final Set<Material> PORTAL_OR_PROTECTED_BLOCKS = Set.of(
            Material.NETHER_PORTAL, Material.END_PORTAL, Material.END_PORTAL_FRAME, Material.END_GATEWAY,
            Material.BEDROCK, Material.BARRIER, Material.REINFORCED_DEEPSLATE, Material.STRUCTURE_BLOCK,
            Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
            Material.SPAWNER, Material.TRIAL_SPAWNER, Material.VAULT);
    private static final Set<Material> UNSAFE_SUPPORT = Set.of(Material.MAGMA_BLOCK, Material.CACTUS,
            Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.POWDER_SNOW);
    private static final Set<BlockFace> PORTAL_SIDES = Set.of(BlockFace.NORTH, BlockFace.EAST,
            BlockFace.SOUTH, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN);

    private FacilityPlacement() { }

    public static String rejection(RunSnapshot run, Block target) {
        return rejection(run, target, null);
    }

    public static String rejection(RunSnapshot run, Block target, String ownTrial) {
        World world = target.getWorld();
        Location center = target.getLocation().add(0.5, 0.0, 0.5);
        if (!world.getWorldBorder().isInside(center)) return "월드 보더 안에 설치하세요.";
        if (!target.getType().isAir() || !safeSupport(target.getRelative(BlockFace.DOWN).getType())) {
            return "안전한 바닥 위 빈 공간에만 설치할 수 있습니다.";
        }
        if (PORTAL_SIDES.stream().map(target::getRelative).map(Block::getType).anyMatch(PORTAL_OR_PROTECTED_BLOCKS::contains)) {
            return "포탈이나 보호 구조물과 맞닿은 곳에는 설치할 수 없습니다.";
        }
        int spawnRadius = Bukkit.getServer().getSpawnRadius();
        Location spawn = world.getSpawnLocation();
        if (inSpawnProtection(target.getX(), target.getZ(), spawn.getBlockX(), spawn.getBlockZ(), spawnRadius)) {
            return "월드 스폰 보호 구역에는 설치할 수 없습니다.";
        }
        if (protectedCenter(run, center, ownTrial)) return "전장 또는 보호된 현장 장치와 겹치지 않는 공간이 필요합니다.";
        return null;
    }

    static boolean safeSupport(Material material) {
        return material.isSolid() && !UNSAFE_SUPPORT.contains(material);
    }

    static boolean inSpawnProtection(int x, int z, int spawnX, int spawnZ, int radius) {
        return radius > 0 && Math.abs((long) x - spawnX) <= radius && Math.abs((long) z - spawnZ) <= radius;
    }

    private static boolean protectedCenter(RunSnapshot run, Location point, String ownTrial) {
        if (ArenaDeploymentService.protectedPlacement(run, point)) return true;
        String world = point.getWorld().getName();
        var center = run.arenaManifest;
        if (center != null && Set.of("MANIFESTED", "RESERVED", "ACTIVE").contains(center.state)
                && world.equals(center.world) && within(point, center.x, center.z, center.arenaRadius)) return true;
        var finale = run.finalObjective;
        if (finale != null && Set.of("ACTIVATING", "ACTIVE_STAGE_1", "ACTIVE_STAGE_2", "ACTIVE_STAGE_3", "RESOLVING")
                .contains(finale.state) && world.equals(finale.arenaWorld) && within(point, finale.arenaX, finale.arenaZ, 50)) {
            return true;
        }
        var start = run.startSite;
        if (start != null && world.equals(start.world)
                && start.cacheLogs + start.cacheString + start.cacheCobblestone + start.cacheBread > 0
                && within(point, start.cacheX + 0.5, start.cacheZ + 0.5, 2)) return true;
        if (run.remains.values().stream().anyMatch(remains -> "AVAILABLE".equals(remains.state)
                && world.equals(remains.world) && within(point, remains.x + 0.5, remains.z + 0.5, 1))) return true;
        if (run.resourceNodes.values().stream().anyMatch(node -> "ACTIVE".equals(node.state)
                && world.equals(node.world) && within(point, node.x, node.z, 1))) return true;
        if (run.activities.values().stream().anyMatch(activity -> "ACTIVE".equals(activity.state)
                && world.equals(activity.world) && within(point, activity.x, activity.z, 1))) return true;
        if (run.midseasonRift != null && world.equals(run.midseasonRift.world)
                && run.midseasonRift.sites.values().stream().anyMatch(site -> !site.stabilized
                && within(point, site.x + 0.5, site.z + 0.5, 1))) return true;
        return run.reconstruction != null && run.reconstruction.nodeTrials.entrySet().stream()
                .filter(entry -> !entry.getKey().equals(ownTrial)).map(java.util.Map.Entry::getValue)
                .anyMatch(trial -> run.day == trial.day && world.equals(trial.world)
                        && !Set.of("COMPLETE", "EXPIRED").contains(trial.state)
                        && (trial.points.stream().anyMatch(site -> within(point, site.x() + 0.5, site.z() + 0.5, 1))
                        || trial.fieldBlocks.stream().anyMatch(block -> block.x() == point.getBlockX()
                        && block.y() == point.getBlockY() && block.z() == point.getBlockZ())));
    }

    private static boolean within(Location point, double x, double z, double radius) {
        double dx = point.getX() - x;
        double dz = point.getZ() - z;
        return dx * dx + dz * dz <= radius * radius;
    }
}
