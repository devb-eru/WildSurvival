package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeasonWorldTemplateTest {
    private static final String CONFIG = "season-template";
    private static final String LEDGER = """
            {"world":{"size":[10000,10000],"minInclusive":[-5000,-5000],"maxExclusive":[5000,5000]},
             "spawns":[{"id":"S6","xz":[81,1],"y":85},{"id":"S2","xz":[17,1],"y":79},
                       {"id":"S3","xz":[33,1],"y":80},{"id":"S4","xz":[49,1],"y":81},
                       {"id":"S5","xz":[65,1],"y":82},{"id":"S1","xz":[1,1],"y":78}],
             "riftBasin":{"xz":[97,1],"y":76}}
            """;

    @TempDir Path files;

    @Test
    void copiesIndependentAnvilDataAndKeepsRunLayoutsOnRetry() throws IOException {
        Path source = writeTemplate(LEDGER, 7);
        Path first = files.resolve("dimensions/first");
        Path second = files.resolve("dimensions/second");
        Path abandoned = Files.createDirectories(first.resolveSibling(".first.season-template-copy"));
        Files.writeString(abandoned.resolve("interrupted"), "old copy");
        SeasonWorldTemplate.installIfNeeded(first, files, CONFIG);
        SeasonWorldTemplate.installIfNeeded(second, files, CONFIG);

        assertFalse(Files.exists(abandoned));
        assertFalse(Files.exists(first.resolve("data")));
        assertFalse(Files.exists(first.resolve("level.dat")));
        assertEquals(-1L, Files.mismatch(source.resolve("region/r.0.0.mca"), first.resolve("region/r.0.0.mca")));
        assertEquals("separate entities", Files.readString(first.resolve("entities/r.0.0.mca")));
        assertEquals("separate poi", Files.readString(first.resolve("poi/r.0.0.mca")));

        Files.writeString(first.resolve("entities/r.0.0.mca"), "run entity changes");
        Files.writeString(layout(files.resolve(CONFIG)), "removed source layout");
        SeasonWorldTemplate.installIfNeeded(first, files, CONFIG);
        assertEquals("run entity changes", Files.readString(first.resolve("entities/r.0.0.mca")));
        assertEquals("separate entities", Files.readString(source.resolve("entities/r.0.0.mca")));
        assertEquals("separate entities", Files.readString(second.resolve("entities/r.0.0.mca")));
        assertEquals("S1", SeasonWorldTemplate.existing(first).spawns().getFirst().id());
        assertEquals(LEDGER, Files.readString(layout(second)));
    }

    @Test
    void rejectsAnIncompleteOrInvalidTemplateBeforePublishingAnyDimension() throws IOException {
        writeTemplate(LEDGER, 6);
        Path destination = files.resolve("dimensions/new-run");
        assertThrows(IllegalStateException.class, () -> SeasonWorldTemplate.installIfNeeded(destination, files, CONFIG));
        assertFalse(Files.exists(destination));

        writeTemplate(LEDGER.replace("\"S2\"", "\"S1\""), 7);
        assertThrows(IllegalStateException.class, () -> SeasonWorldTemplate.installIfNeeded(destination, files, CONFIG));
        assertFalse(Files.exists(destination));

        writeTemplate(LEDGER, 7);
        SeasonWorldTemplate.installIfNeeded(destination, files, CONFIG);
        assertTrue(Files.isRegularFile(layout(destination)));
    }

    @Test
    void skipsExistingGeneratedWorldsAndUnconfiguredNewRuns() throws IOException {
        Path existing = Files.createDirectories(files.resolve("dimensions/existing"));
        Path newRun = files.resolve("dimensions/new-run");
        SeasonWorldTemplate.installIfNeeded(existing, files, CONFIG);
        SeasonWorldTemplate.installIfNeeded(newRun, files, "");
        assertNull(SeasonWorldTemplate.existing(existing));
        assertFalse(Files.exists(newRun));
    }

    @Test
    void randomizesSpawnOrderByRunSeedAndRemainsStableAcrossRetries() throws IOException {
        writeTemplate(LEDGER, 7);
        Path destination = files.resolve("dimensions/new-run");
        SeasonWorldTemplate.installIfNeeded(destination, files, CONFIG);
        var template = SeasonWorldTemplate.existing(destination);
        assertEquals(List.of("S1", "S2", "S3", "S4", "S5", "S6"),
                template.spawns().stream().map(SeasonWorldTemplate.Point::id).toList());
        assertEquals(List.of(0, 1, 2, 3, 4, 5), template.spawns().stream().map(SeasonWorldTemplate.Point::index).toList());
        assertEquals(new SeasonWorldTemplate.Point("riftBasin", 97, 76, 1), template.riftBasin());
        assertEquals(template.spawnOrder(7425), template.spawnOrder(7425));
        var firstChoices = new HashSet<SeasonWorldTemplate.Point>();
        for (int seed = 0; seed < 100; seed++) {
            var order = template.spawnOrder(seed);
            assertEquals(new HashSet<>(template.spawns()), new HashSet<>(order));
            firstChoices.add(order.getFirst());
        }
        assertEquals(6, firstChoices.size());
    }

    private Path writeTemplate(String ledger, int chunkCount) throws IOException {
        Path root = files.resolve(CONFIG);
        Path overworld = root.resolve("world/dimensions/minecraft/overworld");
        Path region = Files.createDirectories(overworld.resolve("region")).resolve("r.0.0.mca");
        Files.writeString(layout(root), ledger);
        Files.writeString(root.resolve("world/level.dat"), "standalone world identity");
        Files.writeString(Files.createDirectories(overworld.resolve("data/paper")).resolve("metadata.dat"), "original id");
        Files.writeString(Files.createDirectories(overworld.resolve("entities")).resolve("r.0.0.mca"), "separate entities");
        Files.writeString(Files.createDirectories(overworld.resolve("poi")).resolve("r.0.0.mca"), "separate poi");
        try (RandomAccessFile file = new RandomAccessFile(region.toFile(), "rw")) {
            file.setLength(4096L * (chunkCount + 2));
            file.seek(0);
            for (int chunk = 0; chunk < chunkCount; chunk++) file.writeInt(((chunk + 2) << 8) | 1);
        }
        return overworld;
    }

    private static Path layout(Path directory) {
        return directory.resolve(SeasonWorldTemplate.LAYOUT_FILENAME);
    }
}
