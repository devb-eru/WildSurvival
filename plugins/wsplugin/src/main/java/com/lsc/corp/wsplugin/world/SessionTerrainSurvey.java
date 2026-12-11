package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.boss.ArenaManifestPolicy;
import com.lsc.corp.wsplugin.boss.ArenaTerrainScanner;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Prepares field candidates from resident terrain. Callers own chunk loading and placement. */
public final class SessionTerrainSurvey {
    private static final int PRIMARY_CHUNK_RADIUS = 4;
    private static final int NEARBY_CHUNK_RADIUS = 2;
    private static final int RIFT_CHUNK_RADIUS = 1;
    private static final int PRIMARY_RADIUS = 62;
    private static final int NEARBY_RADIUS = 30;
    private static final int RIFT_RADIUS = 14;
    private static final int UNREACHABLE = Integer.MIN_VALUE;
    private static final int ARENA_SAMPLE_RADIUS = 6;
    private static final int BEARING_COUNT = 16;
    private static final int[][] STEPS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private static final List<Kind> SELECTION_ORDER = List.of(Kind.ARENA, Kind.RECONSTRUCTION,
            Kind.ANOMALY, Kind.GATHERING);
    private static final String RIFT_BIOME = "wildsurvival:rift_basin";
    private static final Set<Material> NATURAL_SOIL = Set.of(Material.GRASS_BLOCK, Material.DIRT,
            Material.COARSE_DIRT, Material.ROOTED_DIRT, Material.PODZOL, Material.MYCELIUM, Material.MUD,
            Material.MOSS_BLOCK, Material.CLAY);
    private static final Set<Material> NATURAL_STONE = Set.of(Material.STONE, Material.DEEPSLATE,
            Material.GRANITE, Material.DIORITE, Material.ANDESITE, Material.TUFF, Material.CALCITE,
            Material.DRIPSTONE_BLOCK, Material.AMETHYST_BLOCK);

    private SessionTerrainSurvey() { }

    public enum Kind { GATHERING, ANOMALY, ARENA, RECONSTRUCTION }

    public enum Mode { TERRAIN_MATCH, GENERIC_FALLBACK }

    public record ChunkPosition(int x, int z) { }

    public record Site(Kind kind, String world, int x, int y, int z, String biome, Mode mode,
                       String terrainProfile, int protectedRadius) { }

    public record Manifest(String world, int sessionStartDay, List<Site> candidates, Map<Kind, String> missing) {
        public Manifest {
            candidates = List.copyOf(candidates);
            Map<Kind, String> ordered = new EnumMap<>(Kind.class);
            ordered.putAll(missing);
            missing = Collections.unmodifiableMap(ordered);
        }

        public List<Site> sites(Kind kind) {
            return candidates.stream().filter(site -> site.kind() == kind).toList();
        }

        public boolean ready() {
            return missing.isEmpty();
        }
    }

    public static Set<ChunkPosition> chunks(Location anchor) {
        return chunks(anchor, PRIMARY_CHUNK_RADIUS);
    }

    public static Set<ChunkPosition> riftChunks(Location anchor) {
        return chunks(anchor, RIFT_CHUNK_RADIUS);
    }

    private static Set<ChunkPosition> chunks(Location anchor, int radius) {
        World world = Objects.requireNonNull(anchor.getWorld(), "Survey world");
        Bounds bounds = Bounds.from(world);
        int anchorX = anchor.getBlockX() >> 4;
        int anchorZ = anchor.getBlockZ() >> 4;
        Set<ChunkPosition> chunks = new LinkedHashSet<>();
        for (int ring = 0; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    ChunkPosition chunk = new ChunkPosition(anchorX + dx, anchorZ + dz);
                    if (bounds.intersects(chunk)) chunks.add(chunk);
                }
            }
        }
        return Collections.unmodifiableSet(chunks);
    }

    public static Manifest survey(RunSnapshot run, Location anchor, int sessionStartDay) {
        return survey(run, anchor, null, sessionStartDay);
    }

    public static Manifest survey(RunSnapshot run, Location anchor, Location riftAnchor, int sessionStartDay) {
        return survey(run, anchor, riftAnchor, sessionStartDay, run.startSite);
    }

    static Manifest survey(RunSnapshot run, Location anchor, Location riftAnchor, int sessionStartDay,
                           RunSnapshot.StartSiteState plannedStart) {
        World world = Objects.requireNonNull(anchor.getWorld(), "Survey world");
        if (riftAnchor != null && !world.equals(riftAnchor.getWorld())) {
            throw new IllegalArgumentException("Survey anchors must be in the same world");
        }
        Map<Kind, Integer> minimums = new EnumMap<>(Kind.class);
        minimums.put(Kind.GATHERING, 2);
        minimums.put(Kind.ANOMALY, sessionStartDay == 1 ? 1 : 3);
        minimums.put(Kind.ARENA, 1);
        if (sessionStartDay >= 41) minimums.put(Kind.RECONSTRUCTION, 3);

        List<Site> candidates = new ArrayList<>();
        Map<Kind, String> missing = new EnumMap<>(Kind.class);
        ArenaManifestPolicy.Spec arenaSpec = arenaSpec(sessionStartDay);
        List<ProtectedPoint> protectedPoints = protectedPoints(run, world.getName(), plannedStart);
        Reachability area = new Reachability(anchor, PRIMARY_RADIUS, chunks(anchor));
        List<Point> points = area.sites(run.seed + sessionStartDay, new int[]{18, 24, 32, 40, 48, 56});
        for (Kind kind : SELECTION_ORDER) {
            Integer minimum = minimums.get(kind);
            if (minimum == null) continue;
            List<Site> found = select(kind, area, points, protectedPoints, candidates, arenaSpec, false, minimum);
            candidates.addAll(found);
            if (found.size() < minimum) {
                String reason = area.loaded.size() < area.expectedChunks ? "LOADED_TERRAIN_INCOMPLETE"
                        : area.hasOrigin ? "INSUFFICIENT_REACHABLE_SITES" : "ANCHOR_BLOCKED";
                missing.put(kind, reason + ":" + found.size() + "/" + minimum);
            }
        }
        // Reserve the required alternatives first so that optional sites do not consume sparse land.
        for (Kind kind : SELECTION_ORDER) {
            if (!minimums.containsKey(kind) || missing.containsKey(kind)) continue;
            int extra = kind == Kind.ARENA ? 1 : 3;
            candidates.addAll(select(kind, area, points, protectedPoints, candidates, arenaSpec, false, extra));
        }
        if (riftAnchor != null) {
            Reachability basin = new Reachability(riftAnchor, RIFT_RADIUS, riftChunks(riftAnchor));
            List<Point> basinPoints = basin.sites(run.seed + sessionStartDay, new int[]{6, 10, 14});
            candidates.addAll(select(Kind.ANOMALY, basin, basinPoints, protectedPoints, candidates,
                    arenaSpec, true, 3));
            if (minimums.containsKey(Kind.RECONSTRUCTION)) {
                candidates.addAll(select(Kind.RECONSTRUCTION, basin, basinPoints, protectedPoints, candidates,
                        arenaSpec, true, 3));
            }
        }
        return new Manifest(world.getName(), sessionStartDay, candidates, missing);
    }

    /** Finds reachable alternatives near a player after they move away from the session's planned area. */
    public static List<Site> findNearby(RunSnapshot run, Location anchor, Kind kind, int day, int count) {
        if (count <= 0) return List.of();
        World world = Objects.requireNonNull(anchor.getWorld(), "Survey world");
        Reachability area = new Reachability(anchor, NEARBY_RADIUS, chunks(anchor, NEARBY_CHUNK_RADIUS));
        List<Point> points = area.sites(run.seed + day, new int[]{12, 18, 24, 28});
        int sessionStart = Math.min(41, ((Math.max(1, day) - 1) / 10) * 10 + 1);
        return List.copyOf(select(kind, area, points, protectedPoints(run, world.getName()), List.of(),
                arenaSpec(sessionStart), false, count));
    }

    public static Location location(Site site, World world) {
        if (world == null || !world.getName().equals(site.world())) {
            throw new IllegalArgumentException("Site belongs to world " + site.world());
        }
        return new Location(world, site.x() + 0.5, site.y(), site.z() + 0.5);
    }

    /** Rechecks the marker location. Boss callers still validate the entire arena and its stakes. */
    public static boolean usable(Site site, World world) {
        if (site == null || world == null || !world.getName().equals(site.world())) return false;
        Bounds bounds = Bounds.from(world);
        return bounds.contains(site.x(), site.z(), site.protectedRadius())
                && world.isChunkLoaded(site.x() >> 4, site.z() >> 4)
                && markerSpace(world, site.x(), site.y(), site.z())
                && biome(world, site.x(), site.y(), site.z()).equals(site.biome());
    }

    public static boolean usable(Site site, World world, RunSnapshot run) {
        return usable(site, world) && clearOfProtected(protectedPoints(run, site.world()),
                site.x(), site.z(), site.protectedRadius());
    }

    private static ArenaManifestPolicy.Spec arenaSpec(int day) {
        return ArenaManifestPolicy.spec(switch (day) {
            case 1 -> "WSI-CALL-D10";
            case 11 -> "WSI-CALL-D20";
            case 21 -> "WSI-CALL-D30";
            default -> "WSI-CALL-D40";
        });
    }

    private static List<Site> select(Kind kind, Reachability area, List<Point> points,
                                     List<ProtectedPoint> protectedPoints, List<Site> reserved,
                                     ArenaManifestPolicy.Spec arenaSpec, boolean riftOnly, int target) {
        int protection = kind == Kind.ARENA ? arenaSpec.arenaRadius() : 5;
        List<Site> matches = new ArrayList<>();
        List<Site> alternatives = new ArrayList<>();
        for (Point point : points) {
            if (!area.bounds.contains(point.x, point.z, protection)
                    || !clearOfProtected(protectedPoints, point.x, point.z, protection)
                    || !separatedFrom(reserved, point, kind)) continue;
            if (riftOnly && !RIFT_BIOME.equals(point.biome)) continue;
            String profile = profile(kind, area, point, arenaSpec);
            if (profile == null) continue;
            Mode mode = "OPEN_TERRAIN".equals(profile) ? Mode.GENERIC_FALLBACK : Mode.TERRAIN_MATCH;
            Site site = new Site(kind, area.world.getName(), point.x, point.y, point.z, point.biome, mode,
                    profile, protection);
            if (mode == Mode.GENERIC_FALLBACK) {
                // A preferred site may displace an early fallback, so keep later options for the final spacing check.
                alternatives.add(site);
            } else if (separatedFrom(matches, point, kind)) {
                matches.add(site);
            }
            if (matches.size() >= target) break;
        }
        for (Site site : alternatives) {
            if (matches.size() >= target) break;
            if (separatedFrom(matches, new Point(site.x(), site.y(), site.z(), site.biome()), kind)) {
                matches.add(site);
            }
        }
        return matches;
    }

    private static String profile(Kind kind, Reachability area, Point point, ArenaManifestPolicy.Spec spec) {
        if (kind == Kind.ARENA) {
            if (!area.residentSquare(point.x, point.z, ARENA_SAMPLE_RADIUS)) return null;
            var candidate = new ArenaManifestPolicy.Candidate(spec.callItemId(), spec.bossId(), area.world.getName(),
                    point.x + 0.5, point.y, point.z + 0.5, spec.arenaRadius(), spec.recoveryRadius(),
                    List.of(), "", List.of());
            var result = ArenaTerrainScanner.find(area.world, candidate, List.of(), List.of());
            // The surface arena scanner may choose the roof or hillside above a reachable cave column.
            return result.accepted() && Math.abs(point.y - result.y()) <= 1 ? result.terrainProfile() : null;
        }
        boolean rift = RIFT_BIOME.equals(point.biome);
        Material substrate = area.world.getBlockAt(point.x, point.y - 1, point.z).getType();
        return switch (kind) {
            case GATHERING -> naturalSoil(substrate) ? "VEGETATED_SURFACE"
                    : naturalStone(substrate) ? "EXPOSED_STONE" : "OPEN_TERRAIN";
            case ANOMALY -> rift ? "RIFT_BASIN"
                    : naturalStone(substrate) ? "ROCKY_SURFACE" : "OPEN_TERRAIN";
            case RECONSTRUCTION -> area.sameLevelNeighbors(point) < 3 ? null
                    : rift ? "RIFT_BASIN" : "LEVEL_WORK_AREA";
            case ARENA -> throw new AssertionError(kind);
        };
    }

    private static boolean separatedFrom(List<Site> sites, Point point, Kind kind) {
        for (Site site : sites) {
            int gap = site.kind() == kind && kind == Kind.ARENA ? 20 : site.kind() == kind ? 10 : 5;
            if (distanceSquared(site.x(), site.z(), point.x, point.z) < gap * gap) return false;
        }
        return true;
    }

    private static boolean clearOfProtected(List<ProtectedPoint> occupied, int x, int z, int radius) {
        for (ProtectedPoint point : occupied) {
            int gap = point.radius + radius;
            if (distanceSquared(point.x, point.z, x, z) <= gap * gap) return false;
        }
        return true;
    }

    private static double distanceSquared(int x1, int z1, int x2, int z2) {
        double dx = (double) x1 - x2;
        double dz = (double) z1 - z2;
        return dx * dx + dz * dz;
    }

    private static List<ProtectedPoint> protectedPoints(RunSnapshot run, String world) {
        return protectedPoints(run, world, run.startSite);
    }

    private static List<ProtectedPoint> protectedPoints(RunSnapshot run, String world, RunSnapshot.StartSiteState start) {
        List<ProtectedPoint> points = new ArrayList<>();
        if (start != null && world.equals(start.world)) {
            points.add(new ProtectedPoint(start.x, start.z, 8));
            if (start.cacheLogs + start.cacheString + start.cacheCobblestone + start.cacheBread > 0) {
                points.add(new ProtectedPoint(start.cacheX, start.cacheZ, 3));
            }
        }
        if (run.facility != null && run.facility.active && world.equals(run.facility.world)) {
            points.add(new ProtectedPoint(run.facility.x, run.facility.z, 5));
        }
        for (var facility : run.facilities.values()) {
            if (facility != null && "ACTIVE".equals(facility.state) && world.equals(facility.world)) {
                points.add(new ProtectedPoint(facility.x, facility.z, 5));
            }
        }
        for (var resource : run.resourceNodes.values()) {
            if (resource != null && "ACTIVE".equals(resource.state) && world.equals(resource.world)) {
                points.add(new ProtectedPoint(Location.locToBlock(resource.x), Location.locToBlock(resource.z), 3));
            }
        }
        for (var activity : run.activities.values()) {
            if (activity != null && "ACTIVE".equals(activity.state) && world.equals(activity.world)) {
                points.add(new ProtectedPoint(Location.locToBlock(activity.x), Location.locToBlock(activity.z), 3));
            }
        }
        if (run.midseasonRift != null && world.equals(run.midseasonRift.world)) {
            for (var rift : run.midseasonRift.sites.values()) {
                if (!rift.stabilized) points.add(new ProtectedPoint(rift.x, rift.z, 3));
            }
        }
        if (run.reconstruction != null) {
            for (var trial : run.reconstruction.nodeTrials.values()) {
                if (!world.equals(trial.world) || trial.day != run.day
                        || "COMPLETE".equals(trial.state) || "EXPIRED".equals(trial.state)) continue;
                for (var point : trial.points) points.add(new ProtectedPoint(point.x(), point.z(), 3));
            }
        }
        return points;
    }

    private static boolean markerSpace(World world, int x, int y, int z) {
        if (!standingSpace(world, x, y, z)) return false;
        Material ground = world.getBlockAt(x, y - 1, z).getType();
        return (naturalStone(ground) || naturalSoil(ground) || Tag.SAND.isTagged(ground)
                || switch (ground) {
                    case SAND, RED_SAND, GRAVEL, SNOW_BLOCK,
                            TERRACOTTA, WHITE_TERRACOTTA, ORANGE_TERRACOTTA, YELLOW_TERRACOTTA,
                            LIGHT_GRAY_TERRACOTTA, BROWN_TERRACOTTA, RED_TERRACOTTA -> true;
                    default -> false;
                }) && world.getBlockAt(x, y, z).isEmpty() && world.getBlockAt(x, y + 1, z).isEmpty();
    }

    private static boolean naturalSoil(Material ground) {
        return NATURAL_SOIL.contains(ground) || Tag.DIRT.isTagged(ground);
    }

    private static boolean naturalStone(Material ground) {
        return NATURAL_STONE.contains(ground) || Tag.BASE_STONE_OVERWORLD.isTagged(ground);
    }

    private static boolean standingSpace(World world, int x, int y, int z) {
        if (y <= world.getMinHeight() || y + 1 >= world.getMaxHeight()) return false;
        Material ground = world.getBlockAt(x, y - 1, z).getType();
        String groundName = ground.name();
        return ground.isSolid() && !unsafe(ground) && !groundName.endsWith("_LEAVES")
                && !groundName.endsWith("_FENCE") && !groundName.endsWith("_WALL")
                && open(world.getBlockAt(x, y, z)) && open(world.getBlockAt(x, y + 1, z));
    }

    private static boolean unsafe(Material material) {
        return switch (material) {
            case MAGMA_BLOCK, CACTUS, POWDER_SNOW, CAMPFIRE, SOUL_CAMPFIRE, FIRE, SOUL_FIRE,
                    SWEET_BERRY_BUSH, POINTED_DRIPSTONE, WITHER_ROSE, COBWEB, BUBBLE_COLUMN -> true;
            default -> false;
        };
    }

    private static boolean open(Block block) {
        return block.isPassable() && !block.isLiquid() && !unsafe(block.getType());
    }

    private static String biome(World world, int x, int y, int z) {
        return world.getBiome(x, y, z).getKey().toString();
    }

    private record Point(int x, int y, int z, String biome) { }

    private record ProtectedPoint(int x, int z, int radius) { }

    private record Bounds(double minX, double maxX, double minZ, double maxZ) {
        static Bounds from(World world) {
            var border = world.getWorldBorder();
            Location center = border.getCenter();
            double radius = border.getSize() / 2;
            return new Bounds(center.getX() - radius, center.getX() + radius,
                    center.getZ() - radius, center.getZ() + radius);
        }

        boolean contains(int x, int z, int margin) {
            return x + 0.5 - margin >= minX && x + 0.5 + margin < maxX
                    && z + 0.5 - margin >= minZ && z + 0.5 + margin < maxZ;
        }

        boolean intersects(ChunkPosition chunk) {
            int x = chunk.x() << 4;
            int z = chunk.z() << 4;
            return x + 16 > minX && x < maxX && z + 16 > minZ && z < maxZ;
        }
    }

    /** Visits grounded, adjacent columns from the anchor without reading unresident chunks. */
    private static final class Reachability {
        private final World world;
        private final Bounds bounds;
        private final Set<ChunkPosition> loaded;
        private final int expectedChunks;
        private final int originX;
        private final int originZ;
        private final int originY;
        private final int radius;
        private final int width;
        private final int[] heights;
        private boolean hasOrigin;

        Reachability(Location anchor, int radius, Set<ChunkPosition> chunks) {
            world = anchor.getWorld();
            bounds = Bounds.from(world);
            expectedChunks = chunks.size();
            loaded = new LinkedHashSet<>();
            for (ChunkPosition chunk : chunks) {
                if (world.isChunkLoaded(chunk.x(), chunk.z())) loaded.add(chunk);
            }
            originX = anchor.getBlockX();
            originY = anchor.getBlockY();
            originZ = anchor.getBlockZ();
            this.radius = radius;
            width = 2 * radius + 1;
            heights = new int[width * width];
            Arrays.fill(heights, UNREACHABLE);
            trace();
        }

        private void trace() {
            ArrayDeque<Integer> pending = new ArrayDeque<>();
            if (resident(originX, originZ) && standingSpace(world, originX, originY, originZ)) {
                enqueue(pending, originX, originY, originZ);
            } else {
                // A facility anchor can be an occupied core block. Start at a walkable face of that block.
                for (int[] step : STEPS) {
                    int x = originX + step[0];
                    int z = originZ + step[1];
                    if (!resident(x, z)) continue;
                    if (standingSpace(world, x, originY, z)) enqueue(pending, x, originY, z);
                    else if (standingSpace(world, x, originY + 1, z)) enqueue(pending, x, originY + 1, z);
                }
            }
            hasOrigin = !pending.isEmpty();
            while (!pending.isEmpty()) {
                int cell = pending.removeFirst();
                int x = cell % width + originX - radius;
                int z = cell / width + originZ - radius;
                int y = heights[cell];
                for (int[] step : STEPS) {
                    int nextX = x + step[0];
                    int nextZ = z + step[1];
                    if (!resident(nextX, nextZ) || heights[index(nextX, nextZ)] != UNREACHABLE) continue;
                    int nextY = stepHeight(x, y, z, nextX, nextZ);
                    if (nextY != UNREACHABLE) enqueue(pending, nextX, nextY, nextZ);
                }
            }
        }

        private int stepHeight(int x, int y, int z, int nextX, int nextZ) {
            if (standingSpace(world, nextX, y, nextZ)) return y;
            if (y + 2 < world.getMaxHeight() && open(world.getBlockAt(x, y + 2, z))
                    && standingSpace(world, nextX, y + 1, nextZ)) return y + 1;
            if (open(world.getBlockAt(nextX, y + 1, nextZ))
                    && standingSpace(world, nextX, y - 1, nextZ)) return y - 1;
            return UNREACHABLE;
        }

        private void enqueue(ArrayDeque<Integer> pending, int x, int y, int z) {
            int index = index(x, z);
            heights[index] = y;
            pending.addLast(index);
        }

        private int index(int x, int z) {
            return (z - originZ + radius) * width + x - originX + radius;
        }

        private boolean resident(int x, int z) {
            return Math.abs(x - originX) <= radius && Math.abs(z - originZ) <= radius
                    && bounds.contains(x, z, 0) && loaded.contains(new ChunkPosition(x >> 4, z >> 4));
        }

        private boolean residentSquare(int x, int z, int margin) {
            if (!bounds.contains(x, z, margin)) return false;
            for (int cx = (x - margin) >> 4; cx <= (x + margin) >> 4; cx++) {
                for (int cz = (z - margin) >> 4; cz <= (z + margin) >> 4; cz++) {
                    if (!loaded.contains(new ChunkPosition(cx, cz))) return false;
                }
            }
            return true;
        }

        private List<Point> sites(long seed, int[] distances) {
            List<Point> result = new ArrayList<>();
            Set<Integer> seen = new LinkedHashSet<>();
            int firstBearing = Math.floorMod(seed, BEARING_COUNT);
            for (int distance : distances) {
                for (int turn = 0; turn < BEARING_COUNT; turn++) {
                    double angle = (firstBearing + turn) * (2 * Math.PI / BEARING_COUNT);
                    int x = originX + (int) Math.round(Math.cos(angle) * distance);
                    int z = originZ + (int) Math.round(Math.sin(angle) * distance);
                    int i = index(x, z);
                    int y = heights[i];
                    if (y == UNREACHABLE || !seen.add(i) || !markerSpace(world, x, y, z)) continue;
                    result.add(new Point(x, y, z, biome(world, x, y, z)));
                }
            }
            return result;
        }

        private int sameLevelNeighbors(Point point) {
            int count = 0;
            for (int[] step : STEPS) {
                int x = point.x + step[0];
                int z = point.z + step[1];
                if (resident(x, z) && heights[index(x, z)] == point.y) count++;
            }
            return count;
        }
    }
}
