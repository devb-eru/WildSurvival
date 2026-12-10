package com.lsc.corp.wsplugin.world;

import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

/** Leaves vanilla generation in place outside the two bounded Season 1 landforms. */
final class SeasonTerrainGenerator extends ChunkGenerator {
    static final int OPENING_X = 2;
    static final int OPENING_Z = 2;
    static final int OPENING_Y = 73;
    private static final int OPENING_CORE = 44;
    private static final int OPENING_EDGE = 66;
    private static final int BASIN_RADIUS_X = 42;
    private static final int BASIN_RADIUS_Z = 34;
    private static final double BASIN_CORE = 0.72;

    private final Biome riftBiome;

    SeasonTerrainGenerator(Biome riftBiome) {
        this.riftBiome = riftBiome;
    }

    static Basin basin(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        int near = 148 + 4 * random.nextInt(13);
        int across = 4 * random.nextInt(-18, 19);
        return switch (random.nextInt(4)) {
            case 0 -> new Basin(near + 2, across + 2);
            case 1 -> new Basin(-near + 2, across + 2);
            case 2 -> new Basin(across + 2, near + 2);
            default -> new Basin(across + 2, -near + 2);
        };
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, OPENING_X + 0.5, OPENING_Y + 1, OPENING_Z + 0.5);
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return List.of(new LandformPopulator(riftBiome));
    }

    @Override public boolean shouldGenerateNoise() { return true; }
    @Override public boolean shouldGenerateSurface() { return true; }
    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }

    @Override
    public boolean shouldGenerateStructures(WorldInfo info, Random random, int chunkX, int chunkZ) {
        int x = chunkX << 4;
        int z = chunkZ << 4;
        Basin basin = basin(info.getSeed());
        return !intersects(x, z, OPENING_X, OPENING_Z, OPENING_EDGE + 16, OPENING_EDGE + 16)
                && !intersects(x, z, basin.x, basin.z, BASIN_RADIUS_X + 16, BASIN_RADIUS_Z + 16);
    }

    private static boolean intersects(int x, int z, int centerX, int centerZ, int radiusX, int radiusZ) {
        return x <= centerX + radiusX && x + 15 >= centerX - radiusX
                && z <= centerZ + radiusZ && z + 15 >= centerZ - radiusZ;
    }

    record Basin(int x, int z) {
        double distance(int pointX, int pointZ) {
            return Math.hypot((pointX - x) / (double) BASIN_RADIUS_X, (pointZ - z) / (double) BASIN_RADIUS_Z);
        }

        int groundY(int pointX, int pointZ) {
            double distance = distance(pointX, pointZ);
            double ripple = Math.sin((pointX - x) / 9.0) + Math.sin((pointZ - z) / 7.0);
            return 69 + (int) Math.round(11 * distance * distance + ripple);
        }
    }

    private static final class LandformPopulator extends BlockPopulator {
        private final Biome riftBiome;

        private LandformPopulator(Biome riftBiome) {
            this.riftBiome = riftBiome;
        }

        @Override
        public void populate(WorldInfo info, Random random, int chunkX, int chunkZ, LimitedRegion region) {
            int startX = chunkX << 4;
            int startZ = chunkZ << 4;
            Basin basin = basin(info.getSeed());
            boolean opening = intersects(startX, startZ, OPENING_X, OPENING_Z, OPENING_EDGE, OPENING_EDGE);
            boolean rift = intersects(startX, startZ, basin.x, basin.z, BASIN_RADIUS_X, BASIN_RADIUS_Z);
            if (!opening && !rift) return;

            for (int x = startX; x < startX + 16; x++) {
                for (int z = startZ; z < startZ + 16; z++) {
                    if (opening) shapeOpening(region, x, z);
                    if (rift) shapeBasin(region, basin, x, z);
                }
            }
            // Assign whole 4×4×4 biome cells, keeping the natural cave biomes under the landforms.
            for (int x = startX + 2; x < startX + 16; x += 4) {
                for (int z = startZ + 2; z < startZ + 16; z += 4) {
                    if (opening && Math.hypot(x - OPENING_X, z - OPENING_Z) <= OPENING_CORE) {
                        setSurfaceBiome(info, region, x, z, Biome.PLAINS);
                    }
                    if (rift && basin.distance(x, z) <= BASIN_CORE) {
                        setSurfaceBiome(info, region, x, z, riftBiome);
                    }
                }
            }
        }

        private static void setSurfaceBiome(WorldInfo info, LimitedRegion region, int x, int z, Biome biome) {
            for (int y = 60; y < info.getMaxHeight(); y += 4) region.setBiome(x, y, z, biome);
        }

        private static void shapeOpening(LimitedRegion region, int x, int z) {
            double radius = Math.hypot(x - OPENING_X, z - OPENING_Z);
            if (radius >= OPENING_EDGE) return;
            double blend = interpolation(radius, OPENING_CORE, OPENING_EDGE);
            Material surface = radius >= OPENING_CORE && (x + 2 * z) % 7 == 0
                    ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
            shapeColumn(region, x, z, OPENING_Y, blend, surface, Material.DIRT);
        }

        private static void shapeBasin(LimitedRegion region, Basin basin, int x, int z) {
            double radius = basin.distance(x, z);
            if (radius >= 1.0) return;
            double blend = interpolation(radius, BASIN_CORE, 1.0);
            int bands = Math.floorMod((x - basin.x) - (z - basin.z) / 2, 21);
            Material surface = switch (bands) {
                case 0 -> Material.AMETHYST_BLOCK;
                case 1, 2, 3, 4 -> Material.COBBLED_DEEPSLATE;
                default -> radius > BASIN_CORE ? Material.STONE : Material.TUFF;
            };
            shapeColumn(region, x, z, basin.groundY(x, z), blend, surface, Material.TUFF);
        }

        private static double interpolation(double distance, double inner, double edge) {
            double t = Math.clamp((distance - inner) / (edge - inner), 0.0, 1.0);
            return 1.0 - t * t * (3.0 - 2.0 * t);
        }

        private static void shapeColumn(LimitedRegion region, int x, int z, int desiredY, double blend,
                                        Material cap, Material fill) {
            int highest = region.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING);
            int ground = region.getHighestBlockYAt(x, z, HeightMap.OCEAN_FLOOR);
            int base = Math.max(ground, region.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES));
            int target = base + (int) Math.round((desiredY - base) * blend);
            if (blend < 0.35 && target == base) return;
            for (int y = Math.min(ground, target - 3); y < target; y++) {
                region.setType(x, y, z, y >= target - 3 ? fill : Material.STONE);
            }
            region.setType(x, target, z, cap);
            int clearTo = Math.max(highest, target + 2);
            for (int y = target + 1; y <= clearTo && region.isInRegion(x, y, z); y++) {
                region.setType(x, y, z, Material.AIR);
            }
        }
    }
}
