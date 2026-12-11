package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunSnapshot.StartSiteState;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.io.IOException;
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

    static World openForPreparation(String runId, long seed, SeasonWorldTemplate template) {
        return load(key(runId), seed, template);
    }

    static World restore(String runId, long seed, StartSiteState site) {
        NamespacedKey worldKey = key(runId);
        Path dimension = storagePath(worldKey);
        SeasonWorldTemplate template = SeasonWorldTemplate.existing(dimension);
        if (template == null) {
            if (site == null || site.templateSpawn != null
                    || !savedTerrain(dimension, SeasonTerrainGenerator.basin(seed))) throw missingTerrain(dimension);
        } else {
            if (!matchesSpawn(template, site) || !savedTemplate(dimension, template)) throw missingTerrain(dimension);
        }
        World world = load(worldKey, seed, template);
        if (template != null) setSpawn(world, site);
        return world;
    }

    private static World load(NamespacedKey worldKey, long seed, SeasonWorldTemplate template) {
        requireServerThread();
        Biome rift = requireRiftBiome();
        if (template != null) {
            try {
                template.requireTerrain(storagePath(worldKey));
            } catch (IOException failure) {
                throw new IllegalStateException("Cannot open the copied Season 1 template for " + worldKey, failure);
            }
        }
        World world = Bukkit.getWorld(worldKey);
        if (world == null) world = createWorld(worldKey, seed, rift, template);
        validateIdentity(world, worldKey, seed, template);
        if (template != null) {
            var border = world.getWorldBorder();
            if (border.getCenter().getX() != 0.0 || border.getCenter().getZ() != 0.0) border.setCenter(0, 0);
            if (border.getSize() != SeasonWorldTemplate.SIZE) border.setSize(SeasonWorldTemplate.SIZE);
        }
        return world;
    }

    /** Persists the asynchronously generated starter and basin chunks before any player admission. */
    public static World commitOpening(World world) {
        requireServerThread();
        NamespacedKey worldKey = world.getKey();
        long seed = world.getSeed();
        if (Bukkit.getWorld(worldKey) != world) throw new IllegalStateException("World is no longer loaded: " + worldKey);
        validateIdentity(world, worldKey, seed, null);
        Biome rift = requireRiftBiome();
        Path dimension = storagePath(worldKey);
        SeasonTerrainGenerator.Basin basin = SeasonTerrainGenerator.basin(seed);
        if (savedTerrain(dimension, basin)) return world;

        Location opening = openingCoordinates(world);
        if (usableLoadedSurface(world, opening.getBlockX(), opening.getBlockZ(), opening.getBlockY() - 1, Biome.PLAINS) == null) {
            throw new IllegalStateException("No usable opening ground in " + worldKey);
        }
        Location field = riftCoordinates(world, null);
        if (usableLoadedSurface(world, field.getBlockX(), field.getBlockZ(), field.getBlockY() - 1, rift) == null) {
            throw new IllegalStateException("No usable " + RIFT_BASIN + " terrain in " + worldKey);
        }
        // A regular world save can return before new chunk records are present on disk.
        // Close the newly prepared dimension before the lobby can expose it to players.
        if (!Bukkit.unloadWorld(world, true)) throw new IllegalStateException("Cannot save and close " + worldKey);
        if (!savedTerrain(dimension, basin)) throw missingTerrain(dimension);
        world = createWorld(worldKey, seed, rift, null);
        validateIdentity(world, worldKey, seed, null);
        return world;
    }

    static World commitTemplateOpening(World world, SeasonWorldTemplate template, StartSiteState site) {
        requireServerThread();
        NamespacedKey key = world.getKey();
        long seed = world.getSeed();
        if (Bukkit.getWorld(key) != world || !matchesSpawn(template, site) || !world.getName().equals(site.world)) {
            throw new IllegalStateException("Cannot save the selected Season 1 template spawn in " + key);
        }
        validateIdentity(world, key, seed, template);
        setSpawn(world, site);
        world.save();
        Path dimension = storagePath(key);
        if (savedTemplate(dimension, template)) return world;
        if (!Bukkit.unloadWorld(world, true)) throw new IllegalStateException("Cannot save and close " + key);
        if (!savedTemplate(dimension, template)) throw missingTerrain(dimension);
        World reopened = load(key, seed, template);
        setSpawn(reopened, site);
        return reopened;
    }

    private static boolean matchesSpawn(SeasonWorldTemplate template, StartSiteState site) {
        return site != null && template.spawns().stream().anyMatch(point -> point.id().equals(site.templateSpawn)
                && point.x() == site.x && point.y() == site.y && point.z() == site.z);
    }

    private static void setSpawn(World world, StartSiteState site) {
        Location current = world.getSpawnLocation();
        if (current.getBlockX() == site.x && current.getBlockY() == site.y && current.getBlockZ() == site.z) return;
        if (!world.setSpawnLocation(site.x, site.y, site.z)) {
            throw new IllegalStateException("Cannot set the Season 1 template spawn in " + world.getKey());
        }
    }

    /** Returns the expected spawn point for async preloading without accessing terrain. */
    public static Location openingCoordinates(World world) {
        return new Location(world, SeasonTerrainGenerator.OPENING_X + 0.5, SeasonTerrainGenerator.OPENING_Y + 1,
                SeasonTerrainGenerator.OPENING_Z + 0.5);
    }

    /** Returns the expected basin center for async preloading without accessing terrain. */
    static Location riftCoordinates(World world, SeasonWorldTemplate template) {
        if (template != null) return templateLocation(world, template.riftBasin());
        SeasonTerrainGenerator.Basin basin = SeasonTerrainGenerator.basin(world.getSeed());
        return new Location(world, basin.x() + 0.5, basin.groundY(basin.x(), basin.z()) + 1, basin.z() + 0.5);
    }

    static Location templateLocation(World world, SeasonWorldTemplate.Point point) {
        return new Location(world, point.x() + 0.5, point.y(), point.z() + 0.5);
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

    static Path storagePath(NamespacedKey key) {
        return Bukkit.getServer().getLevelDirectory().resolve("dimensions")
                .resolve(key.getNamespace()).resolve(key.getKey());
    }

    private static World createWorld(NamespacedKey key, long seed, Biome rift, SeasonWorldTemplate template) {
        WorldCreator creator = WorldCreator.ofKey(key).environment(World.Environment.NORMAL).type(WorldType.NORMAL).seed(seed);
        if (template == null) creator.generator(new SeasonTerrainGenerator(rift));
        return creator.createWorld();
    }

    private static void validateIdentity(World world, NamespacedKey key, long seed, SeasonWorldTemplate template) {
        if (world == null || !key.equals(world.getKey()) || world.getSeed() != seed
                || world.getEnvironment() != World.Environment.NORMAL
                || (world.getGenerator() instanceof SeasonTerrainGenerator) != (template == null)) {
            throw new IllegalStateException("Could not load the expected Season 1 world with key " + key);
        }
    }

    private static boolean savedTerrain(Path dimension, SeasonTerrainGenerator.Basin basin) {
        return SeasonWorldStorage.complete(dimension, SeasonTerrainGenerator.OPENING_X, SeasonTerrainGenerator.OPENING_Z,
                basin.x(), basin.z());
    }

    private static boolean savedTemplate(Path dimension, SeasonWorldTemplate template) {
        try {
            if (!SeasonWorldStorage.hasIdentity(dimension)) return false;
            template.requireTerrain(dimension);
            return true;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read the copied Season 1 world at " + dimension, failure);
        }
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
    static Location riftBasin(World world, SeasonWorldTemplate template) {
        Location expected = riftCoordinates(world, template);
        int x = expected.getBlockX();
        int z = expected.getBlockZ();
        int floor = expected.getBlockY() - 1;
        Biome biome = requireRiftBiome();
        Location surface = usableSurface(world, x, z, floor, biome);
        for (int offset = 4; surface == null && offset <= 16; offset += 4) {
            surface = firstSurface(world, x, z, offset, floor, biome);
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
