package com.lsc.corp.wsplugin.tools.fantasyworld;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;

public final class FantasyWorld {
    private static final int FIRST_CHUNK = Math.floorDiv(FantasyLayout.MIN, 16);
    private static final int LAST_CHUNK = Math.floorDiv(FantasyLayout.MAX - 1, 16);

    private record Job(int rx, int rz) {}
    private record Counts(int terrain, int entities) {
        Counts plus(Counts other) { return new Counts(terrain + other.terrain, entities + other.entities); }
    }

    private FantasyWorld() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            throw new IllegalArgumentException("Usage: FantasyWorld <layout.json> <biome-pack.zip> <new output folder> [--sample] [--workers=N]");
        }
        Path source = Path.of(args[0]);
        Path pack = Path.of(args[1]);
        Path target = Path.of(args[2]).toAbsolutePath().normalize();
        int workers = Math.clamp(Runtime.getRuntime().availableProcessors() - 2, 1, 12);
        boolean sample = false;
        for (int i = 3; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--sample")) sample = true;
            else if (arg.startsWith("--workers=")) workers = Math.clamp(Integer.parseInt(arg.substring(10)), 1, 24);
            else throw new IllegalArgumentException("Unknown option " + arg);
        }
        if (!Files.isRegularFile(pack)) throw new IOException("Biome datapack is missing: " + pack);
        Files.createDirectories(target.getParent());
        Files.createDirectory(target);
        FantasyLayout layout = FantasyLayout.read(source);
        Path world = target.resolve("world");
        Path datapacks = world.resolve("datapacks");
        Files.createDirectories(datapacks);
        Files.copy(pack, datapacks.resolve(pack.getFileName()));
        FantasyAnvil.writeMetadata(world, layout, pack.getFileName().toString());
        layout.writeManifest(target.resolve("fantasy-world-layout.json"));
        Path dimension = world.resolve("dimensions/minecraft/overworld");
        Path region = Files.createDirectories(dimension.resolve("region"));
        Path entities = Files.createDirectories(dimension.resolve("entities"));
        System.out.println("Constructing shorelines, height profiles, watercourses and grades.");
        FantasyTerrain terrain = new FantasyTerrain(layout);
        FantasyFeatures features = new FantasyFeatures(layout, terrain);
        if (sample) preview(terrain, target.resolve("terrain-overview.png"));

        Set<Long> chunks = sample ? sampleChunks(layout) : Set.of();
        List<Job> jobs = jobs(chunks, sample);
        System.out.printf("Writing %d Anvil regions on %d workers (%s).%n", jobs.size(), workers, sample ? "sample" : "full world");
        Counts totals = new Counts(0, 0);
        try (var executor = Executors.newFixedThreadPool(workers)) {
            CompletionService<Counts> tasks = new ExecutorCompletionService<>(executor);
            for (Job job : jobs) tasks.submit(regionTask(job, chunks, sample, features, region, entities));
            try {
                for (int index = 1; index <= jobs.size(); index++) {
                    totals = totals.plus(tasks.take().get());
                    if (index == jobs.size() || index % 10 == 0) {
                        System.out.printf("Regions %d/%d, terrain chunks %,d, entity chunks %,d%n", index, jobs.size(),
                                totals.terrain(), totals.entities());
                    }
                }
            } catch (Exception error) {
                executor.shutdownNow();
                throw error;
            }
        }
        int expected = sample ? chunks.size() : (LAST_CHUNK - FIRST_CHUNK + 1) * (LAST_CHUNK - FIRST_CHUNK + 1);
        if (totals.terrain() != expected) throw new IllegalStateException("Incomplete chunk set: " + totals);
        Files.writeString(target.resolve(sample ? "SAMPLE" : "COMPLETE"),
                "DataVersion=" + FantasyAnvil.DATA_VERSION + "\n" + "chunks=" + totals.terrain() + "\n");
        System.out.println("Export complete: " + target);
    }

    private static Callable<Counts> regionTask(Job job, Set<Long> wanted, boolean sample, FantasyFeatures features,
                                                Path region, Path entities) {
        return () -> {
            String filename = "r." + job.rx() + "." + job.rz() + ".mca";
            int terrainCount = 0, entityCount = 0;
            try (var writer = new FantasyAnvil.Region(region.resolve(filename));
                 var encoder = new FantasyAnvil.Encoder(features.blocks)) {
                FantasyAnvil.Region animalWriter = null;
                try {
                    for (int z = Math.max(FIRST_CHUNK, job.rz() << 5); z <= Math.min(LAST_CHUNK, (job.rz() << 5) + 31); z++) {
                        for (int x = Math.max(FIRST_CHUNK, job.rx() << 5); x <= Math.min(LAST_CHUNK, (job.rx() << 5) + 31); x++) {
                            if (Thread.currentThread().isInterrupted()) throw new InterruptedException("World export interrupted");
                            if (sample && !wanted.contains(key(x, z))) continue;
                            FantasyAnvil.Chunk chunk = features.build(x, z);
                            writer.write(x, z, encoder.terrain(chunk));
                            terrainCount++;
                            if (!chunk.entities.isEmpty()) {
                                if (animalWriter == null) animalWriter = new FantasyAnvil.Region(entities.resolve(filename));
                                animalWriter.write(x, z, encoder.entities(chunk));
                                entityCount++;
                            }
                        }
                    }
                } finally {
                    if (animalWriter != null) animalWriter.close();
                }
            }
            return new Counts(terrainCount, entityCount);
        };
    }

    private static List<Job> jobs(Set<Long> chunks, boolean sample) {
        List<Job> jobs = new ArrayList<>();
        Set<Long> regions = new HashSet<>();
        if (sample) for (long packed : chunks) regions.add(key((int) (packed >> 32) >> 5, (int) packed >> 5));
        for (int z = FIRST_CHUNK >> 5; z <= LAST_CHUNK >> 5; z++) {
            for (int x = FIRST_CHUNK >> 5; x <= LAST_CHUNK >> 5; x++) {
                if (!sample || regions.contains(key(x, z))) jobs.add(new Job(x, z));
            }
        }
        return jobs;
    }

    private static Set<Long> sampleChunks(FantasyLayout layout) {
        Set<Long> chunks = new HashSet<>();
        for (var p : layout.spawns) around(chunks, p.at(), 8);
        for (var p : layout.landmarks.values()) around(chunks, p.at(), 5);
        for (var c : layout.crossings) around(chunks, c.position(), 5);
        around(chunks, new FantasyLayout.Point(FantasyLayout.RIFT_X, FantasyLayout.RIFT_Z), 6);
        around(chunks, new FantasyLayout.Point(3670, 920), 5);
        around(chunks, new FantasyLayout.Point(4180, 375), 6);
        around(chunks, new FantasyLayout.Point(800, -1580), 5);
        around(chunks, new FantasyLayout.Point(725, -1710), 4);
        around(chunks, new FantasyLayout.Point(0, 0), 8);
        return chunks;
    }

    private static void around(Set<Long> chunks, FantasyLayout.Point p, int radius) {
        for (int z = (p.z() >> 4) - radius; z <= (p.z() >> 4) + radius; z++) {
            for (int x = (p.x() >> 4) - radius; x <= (p.x() >> 4) + radius; x++) {
                if (x >= FIRST_CHUNK && z >= FIRST_CHUNK && x <= LAST_CHUNK && z <= LAST_CHUNK) chunks.add(key(x, z));
            }
        }
    }

    private static long key(int x, int z) { return (long) x << 32 | (z & 0xffffffffL); }

    private static void preview(FantasyTerrain terrain, Path target) throws IOException {
        int side = 1200;
        BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        for (int j = 0; j < side; j++) {
            for (int i = 0; i < side; i++) {
                int x = FantasyLayout.MIN + 10000 * i / side;
                int z = FantasyLayout.MIN + 10000 * j / side;
                FantasyTerrain.Column c = terrain.column(x, z);
                int color = switch (c.zone()) {
                    case OCEAN -> 0x225275;
                    case LAKE -> 0x529EA7;
                    case BEACH -> 0xC6BC9B;
                    case PINES -> 0x406951;
                    case GORGE -> 0x487B69;
                    case WHITE -> 0xD5D2BD;
                    case UPLAND -> 0x8FA76F;
                    case GRASS -> 0x718B50;
                    case NEEDLES -> 0x848268;
                    case RIFT -> 0x7C6F86;
                    case MARSH -> 0x61987B;
                    case DRY_SLOPE -> 0xBC9F62;
                    case PORT -> 0xB78C67;
                    case ISLAND -> 0x77906A;
                };
                if (c.water() > c.surface() && c.zone() != FantasyTerrain.Zone.OCEAN) color = 0x54969A;
                if (c.road()) color = 0xC1AA80;
                int slope = (terrain.ground(x, z + 13) - terrain.ground(x - 13, z)) / 3;
                int delta = Math.clamp(slope, -35, 35) + (c.surface() - 70) / 10;
                int r = Math.clamp((color >> 16) + delta, 0, 255);
                int g = Math.clamp((color >> 8 & 255) + delta, 0, 255);
                int b = Math.clamp((color & 255) + delta, 0, 255);
                image.setRGB(i, j, r << 16 | g << 8 | b);
            }
        }
        ImageIO.write(image, "png", target.toFile());
    }
}
