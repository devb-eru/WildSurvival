package com.lsc.corp.wsplugin.world;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.nio.file.Path;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;

/** Creates and reopens Season 1's Paper dimensions using their saved run identity. */
public final class SeasonRunWorlds {
    public static final NamespacedKey RIFT_BASIN = new NamespacedKey("wildsurvival", "rift_basin");

    private SeasonRunWorlds() { }

    public static NamespacedKey key(String runId) {
        String id = runId.startsWith("s1-") ? runId.substring(3) : runId;
        UUID uuid = UUID.fromString(id);
        if (!uuid.toString().equals(id)) throw new IllegalArgumentException("Invalid Season 1 run ID: " + runId);
        return new NamespacedKey(RIFT_BASIN.getNamespace(), "season/" + uuid);
    }

    public static World openForPreparation(String runId, long seed) {
        return load(runId, seed, false);
    }

    public static World restore(String runId, long seed) {
        return load(runId, seed, true);
    }

    private static World load(String runId, long seed, boolean existingOnly) {
        requireServerThread();
        NamespacedKey worldKey = key(runId);
        Biome rift = requireRiftBiome();
        Path dimension = storagePath(worldKey);
        if (existingOnly && !savedTerrain(dimension, SeasonTerrainGenerator.basin(seed))) throw missingTerrain(dimension);
        World world = Bukkit.getWorld(worldKey);
        if (world == null) world = createWorld(worldKey, seed, rift);
        validateIdentity(world, worldKey, seed);
        return world;
    }

    /** Persists the asynchronously generated starter and basin chunks before any player admission. */
    public static World commitOpening(World world) {
        requireServerThread();
        NamespacedKey worldKey = world.getKey();
        long seed = world.getSeed();
        if (Bukkit.getWorld(worldKey) != world) throw new IllegalStateException("World is no longer loaded: " + worldKey);
        validateIdentity(world, worldKey, seed);
        Biome rift = requireRiftBiome();
        Path dimension = storagePath(worldKey);
        SeasonTerrainGenerator.Basin basin = SeasonTerrainGenerator.basin(seed);
        if (savedTerrain(dimension, basin)) return world;

        Location opening = openingCoordinates(world);
        if (usableLoadedSurface(world, opening.getBlockX(), opening.getBlockZ(), opening.getBlockY() - 1, Biome.PLAINS) == null) {
            throw new IllegalStateException("No usable opening ground in " + worldKey);
        }
        Location field = riftCoordinates(world);
        if (usableLoadedSurface(world, field.getBlockX(), field.getBlockZ(), field.getBlockY() - 1, rift) == null) {
            throw new IllegalStateException("No usable " + RIFT_BASIN + " terrain in " + worldKey);
        }
        // A regular world save can return before new chunk records are present on disk.
        // Close the newly prepared dimension before the lobby can expose it to players.
        if (!Bukkit.unloadWorld(world, true)) throw new IllegalStateException("Cannot save and close " + worldKey);
        if (!savedTerrain(dimension, basin)) throw missingTerrain(dimension);
        world = createWorld(worldKey, seed, rift);
        validateIdentity(world, worldKey, seed);
        return world;
    }

    /** Returns the expected spawn point for async preloading without accessing terrain. */
    public static Location openingCoordinates(World world) {
        return new Location(world, SeasonTerrainGenerator.OPENING_X + 0.5, SeasonTerrainGenerator.OPENING_Y + 1,
                SeasonTerrainGenerator.OPENING_Z + 0.5);
    }

    /** Returns the expected basin center for async preloading without accessing terrain. */
    public static Location riftCoordinates(World world) {
        SeasonTerrainGenerator.Basin basin = SeasonTerrainGenerator.basin(world.getSeed());
        return new Location(world, basin.x() + 0.5, basin.groundY(basin.x(), basin.z()) + 1, basin.z() + 0.5);
    }

    private static void requireServerThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Season worlds load on the server thread");
    }

    private static Biome requireRiftBiome() {
        Biome biome = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(RIFT_BASIN);
        if (biome == null) {
            throw new IllegalStateException("Install ws-season-worldgen-26.2.zip in the main world's datapacks folder"
                    + " and restart Paper to register " + RIFT_BASIN);
        }
        return biome;
    }

    private static Path storagePath(NamespacedKey key) {
        return Bukkit.getServer().getLevelDirectory().resolve("dimensions")
                .resolve(key.getNamespace()).resolve(key.getKey());
    }

    private static World createWorld(NamespacedKey key, long seed, Biome rift) {
        return WorldCreator.ofKey(key).environment(World.Environment.NORMAL).type(WorldType.NORMAL)
                .seed(seed).generator(new SeasonTerrainGenerator(rift)).createWorld();
    }

    private static void validateIdentity(World world, NamespacedKey key, long seed) {
        if (world == null || !key.equals(world.getKey()) || world.getSeed() != seed
                || world.getEnvironment() != World.Environment.NORMAL
                || !(world.getGenerator() instanceof SeasonTerrainGenerator)) {
            throw new IllegalStateException("Could not load the expected Season 1 world with key " + key);
        }
    }

    private static boolean savedTerrain(Path dimension, SeasonTerrainGenerator.Basin basin) {
        return SeasonWorldStorage.complete(dimension, SeasonTerrainGenerator.OPENING_X, SeasonTerrainGenerator.OPENING_Z,
                basin.x(), basin.z());
    }

    private static IllegalStateException missingTerrain(Path dimension) {
        return new IllegalStateException("Season 1 world data is missing or incomplete at " + dimension);
    }

    /** Rechecks the starter clearing without rewriting terrain changed by players. */
    public static Location openingAnchor(World world) {
        int x = SeasonTerrainGenerator.OPENING_X;
        int z = SeasonTerrainGenerator.OPENING_Z;
        Location surface = usableSurface(world, x, z, SeasonTerrainGenerator.OPENING_Y, Biome.PLAINS);
        for (int offset = 4; surface == null && offset <= 8; offset += 4) {
            surface = firstSurface(world, x, z, offset, SeasonTerrainGenerator.OPENING_Y, Biome.PLAINS);
        }
        if (surface == null) throw new IllegalStateException("No usable opening ground in " + world.getKey());
        return surface;
    }

    /** Supplies a native biome point with space to stand, leaving player terrain intact. */
    public static Location riftBasin(World world) {
        SeasonTerrainGenerator.Basin basin = SeasonTerrainGenerator.basin(world.getSeed());
        Biome biome = requireRiftBiome();
        Location surface = usableSurface(world, basin.x(), basin.z(), basin.groundY(basin.x(), basin.z()), biome);
        for (int offset = 4; surface == null && offset <= 16; offset += 4) {
            surface = firstSurface(world, basin.x(), basin.z(), offset, basin.groundY(basin.x(), basin.z()), biome);
        }
        if (surface == null) throw new IllegalStateException("No usable " + RIFT_BASIN + " terrain in " + world.getKey());
        return surface;
    }

    private static Location firstSurface(World world, int x, int z, int offset, int floor, Biome biome) {
        for (int[] direction : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            Location surface = usableSurface(world, x + direction[0] * offset, z + direction[1] * offset, floor, biome);
            if (surface != null) return surface;
        }
        return null;
    }

    private static Location usableSurface(World world, int x, int z, int floor, Biome biome) {
        world.getChunkAt(x >> 4, z >> 4);
        return usableLoadedSurface(world, x, z, floor, biome);
    }

    private static Location usableLoadedSurface(World world, int x, int z, int floor, Biome biome) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        for (int y = floor - 1; y <= floor + 4; y++) {
            Location location = new Location(world, x + 0.5, y + 1, z + 0.5);
            if (!world.getWorldBorder().isInside(location)) continue;
            Block ground = world.getBlockAt(x, y, z);
            Block feet = world.getBlockAt(x, y + 1, z);
            Block head = world.getBlockAt(x, y + 2, z);
            if (ground.getType().isSolid() && feet.isEmpty() && head.isEmpty()
                    && biome.equals(world.getComputedBiome(x, y + 1, z))) return location;
        }
        return null;
    }
}
