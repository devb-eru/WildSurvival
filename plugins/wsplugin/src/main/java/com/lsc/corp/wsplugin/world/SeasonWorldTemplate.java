package com.lsc.corp.wsplugin.world;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

/** Installs a new run's own terrain and retains the original coordinate ledger with that copy. */
record SeasonWorldTemplate(List<SeasonWorldTemplate.Point> spawns, SeasonWorldTemplate.Point riftBasin) {
    static final String LAYOUT_FILENAME = "fantasy-world-layout.json";
    static final int SIZE = 10_000;
    private static final int EDGE = SIZE / 2;
    private static final int SPAWN_PROBE_RADIUS = 128;
    private static final List<String> SPAWN_IDS = List.of("S1", "S2", "S3", "S4", "S5", "S6");
    private static final List<String> TERRAIN_FOLDERS = List.of("region", "entities", "poi");
    private static final Pattern CHUNK_FILE = Pattern.compile("(?:r\\.-?\\d+\\.-?\\d+\\.mca|c\\.-?\\d+\\.-?\\d+\\.mcc)");

    static void installIfNeeded(Path dimension, Path pluginData, String configuredDirectory) {
        if (configuredDirectory.isBlank() || Files.exists(dimension, NOFOLLOW_LINKS)) return;
        Path relative = Path.of(configuredDirectory);
        Path base = pluginData.toAbsolutePath().normalize();
        Path path = base.resolve(relative).normalize();
        if (relative.isAbsolute() || path.equals(base) || !path.startsWith(base)) {
            throw new IllegalArgumentException("season.world-template must identify a directory below " + base);
        }
        try {
            Path source = path.toRealPath();
            if (!source.startsWith(base.toRealPath()) || !Files.isDirectory(source)) {
                throw new IOException("Template directory must be within " + base);
            }
            Path level = source.resolve("world");
            Path overworld = level.resolve("dimensions/minecraft/overworld");
            if (!Files.isRegularFile(level.resolve("level.dat"), NOFOLLOW_LINKS)
                    || Files.size(level.resolve("level.dat")) == 0L
                    || !Files.isDirectory(overworld, NOFOLLOW_LINKS) || !overworld.toRealPath().startsWith(source)) {
                throw new IOException("Expected a Minecraft 26.2 world under " + level);
            }
            Path ledger = source.resolve(LAYOUT_FILENAME);
            SeasonWorldTemplate template = read(ledger);
            template.requireTerrain(overworld);
            copyTerrain(dimension, overworld, ledger);
        } catch (IOException | JsonParseException failure) {
            throw new IllegalStateException("Cannot prepare the Season 1 template at " + path + ": "
                    + failure.getMessage(), failure);
        }
    }

    static SeasonWorldTemplate existing(Path dimension) {
        Path ledger = dimension.resolve(LAYOUT_FILENAME);
        if (!Files.exists(ledger, NOFOLLOW_LINKS)) return null;
        try {
            return read(ledger);
        } catch (IOException | JsonParseException failure) {
            throw new IllegalStateException("Cannot read the saved Season 1 layout at " + ledger, failure);
        }
    }

    private static SeasonWorldTemplate read(Path ledger) throws IOException {
        if (!Files.isRegularFile(ledger, NOFOLLOW_LINKS)) throw new IOException("Missing layout file " + ledger);
        try (var reader = Files.newBufferedReader(ledger)) {
            Layout layout = new Gson().fromJson(reader, Layout.class);
            if (layout == null || layout.world() == null || !layout.world().hasExpectedBounds()
                    || layout.spawns() == null || layout.spawns().size() != SPAWN_IDS.size()) {
                throw new IOException("Expected the 10,000×10,000 layout and start sites S1–S6");
            }
            List<Point> spawns = new ArrayList<>(SPAWN_IDS.size());
            var positions = new HashSet<List<Integer>>();
            for (String id : SPAWN_IDS) {
                Coordinates coordinates = layout.spawns().stream()
                        .filter(spawn -> spawn != null && id.equals(spawn.id())).findFirst()
                        .orElseThrow(() -> new IOException("Missing start site " + id));
                Point point = coordinates.point(id, SPAWN_PROBE_RADIUS);
                if (!positions.add(List.of(point.x(), point.z()))) {
                    throw new IOException("Duplicate start position for " + id);
                }
                spawns.add(point);
            }
            if (layout.riftBasin() == null) throw new IOException("Missing riftBasin coordinates");
            return new SeasonWorldTemplate(List.copyOf(spawns), layout.riftBasin().point("riftBasin", 32));
        }
    }

    List<Point> spawnOrder(long runSeed) {
        List<Point> order = new ArrayList<>(spawns);
        Collections.shuffle(order, new Random(runSeed));
        return order;
    }

    void requireTerrain(Path dimension) throws IOException {
        for (Point spawn : spawns) requireChunk(dimension, spawn);
        requireChunk(dimension, riftBasin);
    }

    private static void requireChunk(Path dimension, Point point) throws IOException {
        if (!SeasonWorldStorage.savedChunk(dimension, point.x() >> 4, point.z() >> 4)) {
            throw new IOException("Missing saved chunk for " + point.id() + " in " + dimension);
        }
    }

    private static void copyTerrain(Path dimension, Path source, Path ledger) throws IOException {
        Files.createDirectories(dimension.getParent());
        Path staging = dimension.resolveSibling("." + dimension.getFileName() + ".season-template-copy");
        clearStaging(staging);
        Files.createDirectory(staging);
        try {
            for (String folder : TERRAIN_FOLDERS) copyChunkFiles(source.resolve(folder), staging.resolve(folder));
            Files.copy(ledger, staging.resolve(LAYOUT_FILENAME));
            Files.move(staging, dimension, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failure) {
            try {
                clearStaging(staging);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    private static void copyChunkFiles(Path source, Path target) throws IOException {
        if (!Files.exists(source, NOFOLLOW_LINKS)) return;
        if (!Files.isDirectory(source, NOFOLLOW_LINKS)) throw new IOException("Invalid chunk folder " + source);
        Files.createDirectory(target);
        try (var files = Files.list(source)) {
            for (Path file : files.toList()) {
                if (!CHUNK_FILE.matcher(file.getFileName().toString()).matches()) continue;
                if (!Files.isRegularFile(file, NOFOLLOW_LINKS)) throw new IOException("Invalid chunk file " + file);
                Files.copy(file, target.resolve(file.getFileName()));
            }
        }
    }

    private static void clearStaging(Path staging) throws IOException {
        if (!Files.exists(staging, NOFOLLOW_LINKS)) return;
        try (var paths = Files.walk(staging)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
        }
    }

    record Point(String id, int x, int y, int z) {
        int index() { return SPAWN_IDS.indexOf(id); }
    }

    private record Layout(Bounds world, List<Coordinates> spawns, Coordinates riftBasin) { }

    private record Bounds(int[] size, int[] minInclusive, int[] maxExclusive) {
        boolean hasExpectedBounds() {
            return Arrays.equals(size, new int[] {SIZE, SIZE})
                    && Arrays.equals(minInclusive, new int[] {-EDGE, -EDGE})
                    && Arrays.equals(maxExclusive, new int[] {EDGE, EDGE});
        }
    }

    private record Coordinates(String id, int[] xz, Integer y) {
        Point point(String label, int margin) throws IOException {
            if (xz == null || xz.length != 2 || !withinBorder(xz[0], margin) || !withinBorder(xz[1], margin)
                    || y == null || y < -63 || y > 318) {
                throw new IOException("Invalid coordinates for " + label);
            }
            return new Point(label, xz[0], y, xz[1]);
        }

        private static boolean withinBorder(int coordinate, int margin) {
            return coordinate >= -EDGE + margin && coordinate < EDGE - margin;
        }
    }
}
