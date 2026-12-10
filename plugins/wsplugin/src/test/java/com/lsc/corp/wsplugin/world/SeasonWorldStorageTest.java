package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeasonWorldStorageTest {
    @TempDir Path dimension;

    @Test
    void requiresGenerationSettingsPaperIdentityAndBothSavedChunks() throws IOException {
        Path regionFolder = Files.createDirectories(dimension.resolve("region"));
        writeSlot(regionFolder.resolve("r.0.0.mca"), 0, 0, 3);
        writeSlot(regionFolder.resolve("r.-1.0.mca"), 21, 0, 3);
        assertFalse(SeasonWorldStorage.complete(dimension, 2, 2, -174, 6));

        Path data = Files.createDirectories(dimension.resolve("data/minecraft"));
        Files.write(data.resolve("world_gen_settings.dat"), new byte[] {1});
        assertFalse(SeasonWorldStorage.complete(dimension, 2, 2, -174, 6));
        writeIdentity();
        assertTrue(SeasonWorldStorage.complete(dimension, 2, 2, -174, 6));
        assertFalse(SeasonWorldStorage.complete(dimension, 2, 2, -158, 6));
    }

    @Test
    void rejectsRegionSlotThatPointsPastEndOfFile() throws IOException {
        Path data = Files.createDirectories(dimension.resolve("data/minecraft"));
        Files.write(data.resolve("world_gen_settings.dat"), new byte[] {1});
        writeIdentity();
        Path regionFolder = Files.createDirectories(dimension.resolve("region"));
        writeSlot(regionFolder.resolve("r.0.0.mca"), 0, 0, 3);
        writeSlot(regionFolder.resolve("r.-1.0.mca"), 21, 0, 2);

        assertFalse(SeasonWorldStorage.complete(dimension, 2, 2, -174, 6));
    }

    private void writeIdentity() throws IOException {
        Path data = Files.createDirectories(dimension.resolve("data/paper"));
        Files.write(data.resolve("metadata.dat"), new byte[] {1});
    }

    private static void writeSlot(Path region, int insideX, int insideZ, int sectors) throws IOException {
        try (RandomAccessFile file = new RandomAccessFile(region.toFile(), "rw")) {
            file.setLength(4096L * sectors);
            file.seek(4L * (insideX + 32 * insideZ));
            file.writeInt((2 << 8) | 1);
        }
    }
}
