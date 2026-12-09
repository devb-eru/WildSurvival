package com.lsc.corp.wsplugin.facility;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Biome;

/** Incrementally checks the existing terrain within the open world boundary without generating any terrain. */
final class EnvironmentCoverage {
    private static final int BLOCKS_PER_TICK = 2_048;
    private static final int RETRY_INTERVAL_TICKS = 100;
    private Survey survey;

    void request(String expected, Location origin) {
        Scope scope = currentScope(expected);
        if (scope == null) {
            survey = null;
        } else if (survey == null || !scope.equals(survey.scope)) {
            int centerX = Math.clamp(origin.getBlockX() >> 4, scope.bounds.minimumX() >> 4, scope.bounds.maximumX() >> 4);
            int centerZ = Math.clamp(origin.getBlockZ() >> 4, scope.bounds.minimumZ() >> 4, scope.bounds.maximumZ() >> 4);
            survey = new Survey(scope, new ChunkCursor(scope.bounds, centerX, centerZ));
        }
    }

    String status(String expected) {
        if (survey == null || !expected.equals(survey.scope.expected)) return "열린 차원 또는 환경 범위를 확인할 수 없습니다.";
        if (survey.otherBiome) return "보더 안에서 다른 환경을 확인했습니다. 실제 방문한 환경에서 시험하세요.";
        if (survey.complete) return "보더 안에 두 번째 환경이 없음을 확인했습니다.";
        if (survey.awaitingGeneration && survey.coordinates != null) {
            return "미조사 청크 " + survey.coordinates.x + ", " + survey.coordinates.z + " · 보더 확인 "
                    + survey.checked + "/" + survey.scope.bounds.chunkCount();
        }
        return "보더 조사 " + survey.checked + "/" + survey.scope.bounds.chunkCount() + " 청크";
    }

    boolean onlyEnvironment(String expected) {
        return survey != null && survey.complete && !survey.otherBiome && survey.scope.equals(currentScope(expected));
    }

    void clear() {
        survey = null;
    }

    void tick() {
        Survey work = survey;
        if (work == null || work.complete || work.otherBiome) return;
        Scope live = currentScope(work.scope.expected);
        if (!work.scope.equals(live)) {
            clear();
            return;
        }
        World world = Bukkit.getWorld(work.scope.worldId);
        if (world == null) {
            clear();
            return;
        }
        if (work.snapshot == null && !readNextChunk(work, world)) return;
        examine(work);
    }

    private static boolean readNextChunk(Survey survey, World world) {
        if (survey.coordinates == null) {
            survey.coordinates = survey.cursor.next();
            if (survey.coordinates == null) {
                survey.complete = true;
                return false;
            }
        }
        int x = survey.coordinates.x, z = survey.coordinates.z;
        if (survey.loading == null) {
            if (survey.awaitingGeneration && Bukkit.getCurrentTick() - survey.lastRetry < RETRY_INTERVAL_TICKS) return false;
            survey.lastRetry = Bukkit.getCurrentTick();
            if (!world.isChunkGenerated(x, z)) {
                survey.awaitingGeneration = true;
                return false;
            }
            survey.awaitingGeneration = false;
            if (world.isChunkLoaded(x, z)) {
                survey.snapshot = world.getChunkAt(x, z).getChunkSnapshot(false, true, false);
                return true;
            }
            survey.loading = world.getChunkAtAsync(x, z, false);
        }
        if (!survey.loading.isDone()) return false;
        Chunk chunk;
        try {
            chunk = survey.loading.getNow(null);
        } catch (CompletionException error) {
            chunk = null;
        }
        survey.loading = null;
        if (chunk == null || !chunk.isLoaded()) {
            survey.awaitingGeneration = true;
            return false;
        }
        survey.snapshot = chunk.getChunkSnapshot(false, true, false);
        return true;
    }

    private static void examine(Survey survey) {
        Scope scope = survey.scope;
        int baseX = survey.coordinates.x << 4, baseZ = survey.coordinates.z << 4;
        int minimumX = Math.max(baseX, scope.bounds.minimumX);
        int minimumZ = Math.max(baseZ, scope.bounds.minimumZ);
        int columnsX = Math.min(baseX + 15, scope.bounds.maximumX) - minimumX + 1;
        int columnsZ = Math.min(baseZ + 15, scope.bounds.maximumZ) - minimumZ + 1;
        int height = scope.maximumY - scope.minimumY;
        int length = columnsX * columnsZ * height;
        int end = Math.min(length, survey.sampleIndex + BLOCKS_PER_TICK);
        while (survey.sampleIndex < end) {
            int index = survey.sampleIndex++;
            int column = index / height;
            int x = minimumX + column % columnsX, z = minimumZ + column / columnsX;
            if (!scope.biome.equals(survey.snapshot.getBiome(x & 15, scope.minimumY + index % height, z & 15))) {
                survey.otherBiome = true;
                survey.snapshot = null;
                return;
            }
        }
        if (survey.sampleIndex == length) {
            survey.checked++;
            survey.sampleIndex = 0;
            survey.snapshot = null;
            survey.coordinates = null;
        }
    }

    private static Scope currentScope(String expected) {
        List<World> worlds = Bukkit.getWorlds();
        // An extra loaded world or an enabled vanilla dimension without a loaded world leaves an
        // open route that this survey cannot exclude.
        if (worlds.size() != 1 || Bukkit.getAllowNether() || Bukkit.getAllowEnd()) return null;
        World world = worlds.getFirst();
        String dimension = world.getKey() + "|";
        if (!expected.startsWith(dimension)) return null;
        NamespacedKey biomeKey = NamespacedKey.fromString(expected.substring(dimension.length()));
        Biome biome = biomeKey == null ? null : Registry.BIOME.get(biomeKey);
        if (biome == null) return null;
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double half = border.getSize() / 2.0;
        Bounds bounds = new Bounds((int) Math.floor(center.getX() - half), (int) Math.floor(center.getX() + half),
                (int) Math.floor(center.getZ() - half), (int) Math.floor(center.getZ() + half));
        return new Scope(world.getUID(), expected, biome, bounds, world.getMinHeight(), world.getMaxHeight(),
                center.getX(), center.getZ(), border.getSize());
    }

    record Bounds(int minimumX, int maximumX, int minimumZ, int maximumZ) {
        long chunkCount() {
            return ((maximumX >> 4) - (minimumX >> 4) + 1L) * ((maximumZ >> 4) - (minimumZ >> 4) + 1L);
        }

        boolean contains(ChunkPosition position) {
            return position.x >= minimumX >> 4 && position.x <= maximumX >> 4
                    && position.z >= minimumZ >> 4 && position.z <= maximumZ >> 4;
        }
    }

    record ChunkPosition(int x, int z) { }

    /** Nearest rings first, releasing each generated snapshot before advancing. */
    static final class ChunkCursor {
        private final Bounds bounds;
        private final int centerX;
        private final int centerZ;
        private final int lastRing;
        private int ring;
        private int offset;

        ChunkCursor(Bounds bounds, int centerX, int centerZ) {
            this.bounds = bounds;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.lastRing = Math.max(Math.max(Math.abs(centerX - (bounds.minimumX >> 4)),
                    Math.abs(centerX - (bounds.maximumX >> 4))), Math.max(Math.abs(centerZ - (bounds.minimumZ >> 4)),
                    Math.abs(centerZ - (bounds.maximumZ >> 4))));
        }

        ChunkPosition next() {
            if (ring == 0) {
                ring = 1;
                return new ChunkPosition(centerX, centerZ);
            }
            while (ring <= lastRing) {
                int sideLength = ring * 2;
                int side = offset / sideLength;
                int step = offset % sideLength;
                int minX = bounds.minimumX >> 4, maxX = bounds.maximumX >> 4;
                int minZ = bounds.minimumZ >> 4, maxZ = bounds.maximumZ >> 4;
                int first;
                int last;
                switch (side) {
                    case 0 -> {
                        first = minX - (centerX - ring);
                        last = maxX - (centerX - ring);
                        if (centerZ - ring < minZ || centerZ - ring > maxZ) last = -1;
                    }
                    case 1 -> {
                        first = minZ - (centerZ - ring);
                        last = maxZ - (centerZ - ring);
                        if (centerX + ring < minX || centerX + ring > maxX) last = -1;
                    }
                    case 2 -> {
                        first = centerX + ring - maxX;
                        last = centerX + ring - minX;
                        if (centerZ + ring < minZ || centerZ + ring > maxZ) last = -1;
                    }
                    default -> {
                        first = centerZ + ring - maxZ;
                        last = centerZ + ring - minZ;
                        if (centerX - ring < minX || centerX - ring > maxX) last = -1;
                    }
                }
                step = Math.max(first, step);
                if (step >= sideLength || step > last) {
                    advance(sideLength * (side + 1), sideLength);
                    continue;
                }
                ChunkPosition position = switch (side) {
                    case 0 -> new ChunkPosition(centerX - ring + step, centerZ - ring);
                    case 1 -> new ChunkPosition(centerX + ring, centerZ - ring + step);
                    case 2 -> new ChunkPosition(centerX + ring - step, centerZ + ring);
                    default -> new ChunkPosition(centerX - ring, centerZ + ring - step);
                };
                advance(sideLength * side + step + 1, sideLength);
                return position;
            }
            return null;
        }

        private void advance(int next, int sideLength) {
            offset = next;
            if (offset == sideLength * 4) {
                ring++;
                offset = 0;
            }
        }
    }

    private record Scope(UUID worldId, String expected, Biome biome, Bounds bounds, int minimumY, int maximumY,
                         double centerX, double centerZ, double size) { }

    private static final class Survey {
        private final Scope scope;
        private final ChunkCursor cursor;
        private ChunkPosition coordinates;
        private CompletableFuture<Chunk> loading;
        private ChunkSnapshot snapshot;
        private int sampleIndex;
        private long checked;
        private int lastRetry;
        private boolean awaitingGeneration;
        private boolean complete;
        private boolean otherBiome;

        private Survey(Scope scope, ChunkCursor cursor) {
            this.scope = scope;
            this.cursor = cursor;
        }
    }
}
