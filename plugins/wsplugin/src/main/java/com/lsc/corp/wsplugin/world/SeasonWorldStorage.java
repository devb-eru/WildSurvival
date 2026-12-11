package com.lsc.corp.wsplugin.world;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;

/** Checks Paper 26.2's save before WorldCreator is allowed to open an active run's dimension. */
final class SeasonWorldStorage {
    private static final int SECTOR_BYTES = 4096;

    private SeasonWorldStorage() { }

    static boolean complete(Path dimension, int spawnX, int spawnZ, int fieldX, int fieldZ) {
        try {
            return hasIdentity(dimension)
                    && savedChunk(dimension, spawnX >> 4, spawnZ >> 4)
                    && savedChunk(dimension, fieldX >> 4, fieldZ >> 4);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read the saved Season 1 world at " + dimension, failure);
        }
    }

    static boolean hasIdentity(Path dimension) throws IOException {
        Path settings = dimension.resolve("data/minecraft/world_gen_settings.dat");
        Path paperIdentity = dimension.resolve("data/paper/metadata.dat");
        return Files.isRegularFile(settings) && Files.size(settings) > 0
                && Files.isRegularFile(paperIdentity) && Files.size(paperIdentity) > 0;
    }

    static boolean savedChunk(Path dimension, int chunkX, int chunkZ) throws IOException {
        Path region = dimension.resolve("region/r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mca");
        if (!Files.isRegularFile(region) || Files.size(region) < 2L * SECTOR_BYTES) return false;
        try (RandomAccessFile input = new RandomAccessFile(region.toFile(), "r")) {
            // The Anvil location table precedes the timestamps, one big-endian entry per chunk.
            input.seek(4L * (Math.floorMod(chunkX, 32) + 32 * Math.floorMod(chunkZ, 32)));
            int entry = input.readInt();
            int sector = entry >>> 8;
            int count = entry & 0xff;
            return sector >= 2 && count > 0 && (long) (sector + count) * SECTOR_BYTES <= input.length();
        }
    }
}
