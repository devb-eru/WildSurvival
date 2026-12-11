package com.lsc.corp.wsplugin.boss;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.RunSnapshot.ArenaBlockState;
import com.lsc.corp.wsplugin.run.RunSnapshot.ArenaDeploymentState;
import com.lsc.corp.wsplugin.run.RunSnapshot.ArenaPosition;
import com.lsc.corp.wsplugin.run.RunSnapshot.FacilityInstanceState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Resolves physical arena layouts from already resident terrain, before reserving their input. */
public final class ArenaFieldPlanner {
    private static final int[][] DIRECTIONS = {{0, -1}, {1, -1}, {1, 0}, {1, 1},
            {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
    private static final int[][] STEPS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private ArenaFieldPlanner() { }

    public record MiddlePlan(ArenaTerrainScanner.ScanResult terrain, ArenaDeploymentState field) { }

    public static MiddlePlan middle(RunSnapshot run, World world, ArenaManifestPolicy.Candidate base,
                                    List<ArenaManifestPolicy.Stake> stakes,
                                    List<FacilityInstanceState> facilities, String id) {
        if (world == null) return null;
        Rules rules = switch (base.bossId()) {
            case "BOSS-D20" -> new Rules(8, .65, .30, .05, 12);
            case "BOSS-D30" -> new Rules(6, .60, .35, .08, 14);
            case "BOSS-D40" -> new Rules(6, .60, .25, .05, 14);
            default -> new Rules(6, .60, .35, .10, 14);
        };
        Terrain terrain = new Terrain(world);
        List<FacilityInstanceState> outputs = facilities.stream().filter(facility ->
                world.getName().equals(facility.world) && "ACTIVE".equals(facility.state) && facility.hp > 0
                        && Set.of("FAC-S13", "FAC-P05").contains(facility.facilityType)).toList();
        List<ArenaManifestPolicy.Stake> attached = stakes.stream()
                .filter(stake -> base.stakeInstanceIds().contains(stake.instanceId())).toList();
        for (Column column : centers(base, outputs)) {
            Surface center = terrain.surface(column);
            if (center == null || !center.safe || !terrain.fits(column, base.arenaRadius())
                    || opensOnSpawn(run, world, column, base.arenaRadius())) continue;
            Set<String> allowed = new HashSet<>(base.stakeInstanceIds());
            FacilityInstanceState output = null;
            if ("BOSS-D30".equals(base.bossId())) {
                output = outputs.stream().filter(candidate -> {
                    long square = distance(column, new Column(candidate.x, candidate.z));
                    return square >= 12 * 12 && square <= 24 * 24;
                }).findFirst().orElse(null);
                if (output == null) continue;
                allowed.add(output.instanceId);
            }
            if (protectedOverlap(world, column, base.arenaRadius(), facilities, allowed, 0)) continue;
            ArenaTerrainPolicy.Metrics metrics = terrain.metrics(column, center, rules);
            if (metrics == null) continue;
            Set<Column> connected = terrain.connected(column, base.arenaRadius(), ignored -> true);
            if (attached.size() != 3 || attached.stream().anyMatch(stake ->
                    terrain.approach(connected, new Column(Location.locToBlock(stake.x()),
                            Location.locToBlock(stake.z())), Location.locToBlock(stake.y())) == null)) continue;
            if (!"BOSS-D10".equals(base.bossId()) && !terrain.circulation(column, connected)) continue;
            if (output != null && terrain.approach(connected, new Column(output.x, output.z), output.y) == null) continue;
            String profile = ArenaTerrainPolicy.evaluate(metrics).terrainProfile();
            ArenaDeploymentState field = deployment(id, world, column, center, base.arenaRadius());
            if (!middleFeatures(base.bossId(), run.seed, terrain, field, connected, column, metrics.coverCount())) continue;
            return new MiddlePlan(new ArenaTerrainScanner.ScanResult(true, "OK", column.x + .5, center.y,
                    column.z + .5, metrics, profile), field);
        }
        return null;
    }

    public static ArenaDeploymentState finale(RunSnapshot run, World world, FacilityInstanceState device, String id) {
        Terrain terrain = new Terrain(world);
        Column machine = new Column(device.x, device.z);
        List<FacilityInstanceState> facilities = List.copyOf(run.facilities.values());
        for (int reach : new int[]{24, 18, 30, 36, 42, 48, 56, 63}) {
            for (Column column : ring(machine, reach, 16, 0)) {
                Surface center = terrain.surface(column);
                if (center == null || !center.safe || !terrain.fits(column, 50)
                        || opensOnSpawn(run, world, column, 12)
                        || protectedOverlap(world, column, 50, facilities, Set.of(device.instanceId), 12)) continue;
                if (terrain.metrics(column, center, new Rules(8, .65, .25, .05, 16)) == null) continue;
                Set<Column> connected = terrain.connected(column, 66, ignored -> true);
                if (!terrain.circulation(column, connected)) continue;
                Column endpoint = terrain.approach(connected, machine, device.y);
                if (endpoint == null) continue;
                List<Column> access = terrain.path(column, endpoint, 66, ignored -> true);
                if (access.isEmpty() || !terrain.alternateApproach(column, machine, device.y, access)) continue;
                ArenaDeploymentState field = deployment(id, world, column, center, 50);
                field.variant = "ARENA-06";
                field.facilityId = device.instanceId;
                List<Column> stakes = positions(terrain, field, connected, column, 3, 18, 14, 24);
                if (!place(terrain, field, stakes, "FINAL_STAKE_", Material.DISPENSER, 3)) continue;
                if (!covers(terrain, field, connected, column, 3)) continue;
                field.relay = distance(column, machine) > 36 * 36;
                if (field.relay && !relay(terrain, field, access, machine)) continue;
                addSpawns(terrain, field, connected, column, 8, 5, 11, 20);
                if (field.spawnPoints.size() < 6) continue;
                return field;
            }
        }
        return null;
    }

    private static ArenaDeploymentState deployment(String id, World world, Column column, Surface center, int radius) {
        ArenaDeploymentState field = new ArenaDeploymentState();
        field.id = id;
        field.world = world.getName();
        field.x = column.x;
        field.y = center.y;
        field.z = column.z;
        field.radius = radius;
        return field;
    }

    private static boolean middleFeatures(String boss, long seed, Terrain terrain, ArenaDeploymentState field,
                                          Set<Column> connected, Column center, int coverCount) {
        return switch (boss) {
            case "BOSS-D20" -> {
                field.variant = "ARENA-03";
                List<Column> points = positions(terrain, field, connected, center, 4, 8, 10, 18);
                addSpawns(terrain, field, connected, center, 6, 5, 16, 24);
                yield points.size() == 4 && field.spawnPoints.size() == 6
                        && place(terrain, field, points, "SAFE_", Material.BARREL, 4)
                        && (coverCount >= 2 || covers(terrain, field, connected, center, 2));
            }
            case "BOSS-D30" -> {
                field.variant = "ARENA-05";
                List<Column> rifts = positions(terrain, field, connected, center, 3, 14, 11, 22);
                if (!place(terrain, field, rifts, "RIFT_", Material.CRAFTER, 3)) yield false;
                List<Column> pools = positions(terrain, field, connected, center, 2, 8, 7, 16);
                yield place(terrain, field, pools, "POOL_", Material.DECORATED_POT, 2)
                        && (coverCount >= 2 || covers(terrain, field, connected, center, 2));
            }
            case "BOSS-D40" -> {
                field.variant = "ARENA-04";
                List<Column> points = positions(terrain, field, connected, center, 3, 10, 12, 20);
                yield place(terrain, field, points, "INTERRUPT_", Material.DISPENSER, 3)
                        && covers(terrain, field, connected, center, 2);
            }
            default -> {
                field.variant = "ARENA-01";
                if (Math.floorMod(seed, 3) == 0) {
                    List<Column> points = positions(terrain, field, connected, center, 3, 8, 9, 14);
                    if (place(terrain, field, points, "SIGNAL_", Material.DISPENSER, 3)) field.variant = "ARENA-02";
                }
                yield coverCount >= 3 || covers(terrain, field, connected, center, 2);
            }
        };
    }

    private static boolean covers(Terrain terrain, ArenaDeploymentState field, Set<Column> connected,
                                  Column center, int count) {
        List<Column> points = positions(terrain, field, connected, center, count, 8, 6, 13);
        if (points.size() != count) return false;
        List<ArenaBlockState> blocks = new ArrayList<>();
        for (int index = 0; index < points.size(); index++) {
            Location feet = terrain.location(points.get(index));
            for (int height = 0; height < 2; height++) {
                ArenaBlockState block = ArenaDeploymentService.plan(feet.clone().add(0, height, 0),
                        Material.BARREL, "COVER_" + index);
                if (block == null) return false;
                blocks.add(block);
            }
        }
        field.blocks.addAll(blocks);
        return true;
    }

    private static boolean relay(Terrain terrain, ArenaDeploymentState field, List<Column> access, Column machine) {
        List<Column> points = new ArrayList<>();
        for (int index = 5; index < access.size() - 4; index += 8) {
            Column step = access.get(index);
            for (int[] offset : STEPS) {
                Column side = new Column(step.x + offset[0], step.z + offset[1]);
                if (access.contains(side) || distance(side, machine) < 9
                        || !clear(terrain, field, side)) continue;
                points.add(side);
                break;
            }
        }
        return points.size() >= 3 && place(terrain, field, points, "RELAY_", Material.DROPPER, points.size());
    }

    private static void addSpawns(Terrain terrain, ArenaDeploymentState field, Set<Column> connected,
                                  Column center, int count, int gap, int min, int max) {
        for (Column point : positions(terrain, field, connected, center, count, gap, min, max)) {
            field.spawnPoints.add(new ArenaPosition(point.x, terrain.surface(point).y, point.z));
        }
    }

    private static boolean place(Terrain terrain, ArenaDeploymentState field, List<Column> columns,
                                 String role, Material type, int count) {
        if (columns.size() < count) return false;
        List<ArenaBlockState> blocks = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            ArenaBlockState planned = ArenaDeploymentService.plan(terrain.location(columns.get(index)), type, role + index);
            if (planned == null) return false;
            blocks.add(planned);
        }
        field.blocks.addAll(blocks);
        return true;
    }

    private static List<Column> positions(Terrain terrain, ArenaDeploymentState field, Set<Column> connected,
                                          Column center, int count, int gap, int minimum, int maximum) {
        List<Column> selected = new ArrayList<>();
        for (int radius = minimum; radius <= maximum; radius += 2) {
            for (Column point : ring(center, radius, 16, 0)) {
                if (!connected.contains(point) || !clear(terrain, field, point)
                        || selected.stream().anyMatch(old -> distance(old, point) < gap * gap)) continue;
                selected.add(point);
                if (selected.size() == count) return selected;
            }
        }
        return selected;
    }

    private static boolean clear(Terrain terrain, ArenaDeploymentState field, Column point) {
        Surface floor = terrain.surface(point);
        if (floor == null || !floor.safe || !terrain.world.getBlockAt(point.x, floor.y, point.z).isEmpty()
                || !terrain.world.getBlockAt(point.x, floor.y + 1, point.z).isEmpty()) return false;
        return field.blocks.stream().noneMatch(site -> site.x == point.x && site.z == point.z)
                && field.spawnPoints.stream().noneMatch(site -> site.x() == point.x && site.z() == point.z);
    }

    private static List<Column> centers(ArenaManifestPolicy.Candidate candidate, List<FacilityInstanceState> outputs) {
        Column center = new Column(Location.locToBlock(candidate.x()), Location.locToBlock(candidate.z()));
        Set<Column> result = new LinkedHashSet<>();
        result.add(center);
        for (int radius : candidate.offsetRings()) {
            if (radius > 0) for (int[] direction : DIRECTIONS) {
                result.add(new Column(center.x + radius * direction[0], center.z + radius * direction[1]));
            }
        }
        if ("BOSS-D30".equals(candidate.bossId())) for (FacilityInstanceState output : outputs) {
            Column source = new Column(output.x, output.z);
            if (distance(source, center) <= 48 * 48) result.addAll(ring(source, 18, 8, 0));
        }
        return List.copyOf(result);
    }

    private static boolean opensOnSpawn(RunSnapshot run, World world, Column center, int radius) {
        Location spawn = world.getSpawnLocation();
        int worldMargin = radius + Math.max(0, Bukkit.getServer().getSpawnRadius());
        if (distance(center, new Column(spawn.getBlockX(), spawn.getBlockZ())) <= (long) worldMargin * worldMargin) return true;
        if (run.startSite == null || !world.getName().equals(run.startSite.world)) return false;
        int margin = radius + 8;
        return distance(center, new Column(run.startSite.x, run.startSite.z)) <= margin * margin;
    }

    private static boolean protectedOverlap(World world, Column center, int radius,
                                              List<FacilityInstanceState> facilities, Set<String> allowed, int safety) {
        for (FacilityInstanceState facility : facilities) {
            if (!world.getName().equals(facility.world) || Set.of("REMOVED", "EXPIRED").contains(facility.state)) continue;
            long separation = distance(center, new Column(facility.x, facility.z));
            if (separation < safety * safety) return true;
            if (safety == 0 && !allowed.contains(facility.instanceId) && separation <= (long) radius * radius) return true;
        }
        return false;
    }

    private static long distance(Column a, Column b) {
        long x = (long) a.x - b.x, z = (long) a.z - b.z;
        return x * x + z * z;
    }

    private static List<Column> ring(Column center, int radius, int steps, double angle) {
        List<Column> points = new ArrayList<>(steps);
        for (int step = 0; step < steps; step++) {
            double bearing = angle + Math.PI * 2 * step / steps;
            points.add(new Column(center.x + (int) Math.round(radius * Math.cos(bearing)),
                    center.z + (int) Math.round(radius * Math.sin(bearing))));
        }
        return points;
    }

    private record Rules(int sampleRadius, double platforms, double liquid, double lava, int heightRange) { }
    private record Column(int x, int z) { }
    private record Surface(int y, boolean safe, boolean water, boolean lava) { }

    private static final class Terrain {
        private final World world;
        private final Map<Column, Surface> surfaces = new HashMap<>();

        Terrain(World world) {
            this.world = world;
        }

        Surface surface(Column point) {
            if (!surfaces.containsKey(point)) surfaces.put(point, read(point));
            return surfaces.get(point);
        }

        private Surface read(Column point) {
            if (!world.isChunkLoaded(point.x >> 4, point.z >> 4)
                    || !world.getWorldBorder().isInside(new Location(world, point.x + .5, 0, point.z + .5))) return null;
            int y = world.getHighestBlockYAt(point.x, point.z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            if (y <= world.getMinHeight() || y + 1 >= world.getMaxHeight()) return null;
            Block ground = world.getBlockAt(point.x, y - 1, point.z);
            Material type = ground.getType();
            boolean solid = type.isSolid() && !Set.of(Material.MAGMA_BLOCK, Material.POWDER_SNOW,
                    Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.CACTUS).contains(type)
                    && !type.name().endsWith("_FENCE") && !type.name().endsWith("_WALL");
            boolean safe = solid && clear(world.getBlockAt(point.x, y, point.z))
                    && clear(world.getBlockAt(point.x, y + 1, point.z));
            return new Surface(y, safe, type == Material.WATER, type == Material.LAVA);
        }

        private static boolean clear(Block block) {
            return block.isPassable() && !block.isLiquid() && !Set.of(Material.NETHER_PORTAL, Material.END_PORTAL,
                    Material.FIRE, Material.SOUL_FIRE, Material.POWDER_SNOW).contains(block.getType());
        }

        Location location(Column point) {
            return new Location(world, point.x + .5, surface(point).y, point.z + .5);
        }

        boolean fits(Column center, int radius) {
            for (int dx : new int[]{-radius, radius}) for (int dz : new int[]{-radius, radius}) {
                if (!world.getWorldBorder().isInside(new Location(world, center.x + dx + .5, 0, center.z + dz + .5))) {
                    return false;
                }
            }
            return true;
        }

        ArenaTerrainPolicy.Metrics metrics(Column origin, Surface center, Rules rules) {
            int sampled = 0, standable = 0, liquids = 0, lava = 0, low = center.y, high = center.y;
            double maximumStep = 0;
            List<Column> covers = new ArrayList<>();
            for (int dx = -rules.sampleRadius; dx <= rules.sampleRadius; dx++) {
                for (int dz = -rules.sampleRadius; dz <= rules.sampleRadius; dz++) {
                    if (dx * dx + dz * dz > rules.sampleRadius * rules.sampleRadius) continue;
                    Column point = new Column(origin.x + dx, origin.z + dz);
                    Surface floor = surface(point);
                    if (floor == null) return null;
                    sampled++;
                    if (floor.water || floor.lava) liquids++;
                    if (floor.lava) lava++;
                    if (floor.safe) {
                        standable++;
                        low = Math.min(low, floor.y);
                        high = Math.max(high, floor.y);
                        if (floor.y >= center.y + 2 && covers.stream().noneMatch(old -> distance(old, point) < 16)) {
                            covers.add(point);
                        }
                        for (int direction = 1; direction <= 2; direction++) {
                            Surface neighbor = surface(new Column(point.x + STEPS[direction][0], point.z + STEPS[direction][1]));
                            if (neighbor != null && neighbor.safe) {
                                maximumStep = Math.max(maximumStep, Math.abs(neighbor.y - floor.y));
                            }
                        }
                    }
                }
            }
            for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) {
                Surface body = surface(new Column(origin.x + dx, origin.z + dz));
                if (body == null || !body.safe || Math.abs(center.y - body.y) > 1
                        || !clear(world.getBlockAt(origin.x + dx, body.y + 2, origin.z + dz))) return null;
            }
            double walkable = (double) standable / sampled;
            double liquidRatio = (double) liquids / sampled;
            double lavaRatio = (double) lava / sampled;
            if (walkable < rules.platforms || liquidRatio > rules.liquid || lavaRatio > rules.lava
                    || high - low > rules.heightRange || maximumStep > 4) return null;
            return new ArenaTerrainPolicy.Metrics(sampled, walkable, 3, 3, maximumStep, high - low,
                    liquidRatio, lavaRatio, false, true, covers.size());
        }

        Set<Column> connected(Column start, int radius, Predicate<Column> allowed) {
            return search(start, null, radius, allowed).keySet();
        }

        List<Column> path(Column start, Column end, int radius, Predicate<Column> allowed) {
            Map<Column, Column> from = search(start, end, radius, allowed);
            if (!from.containsKey(end)) return List.of();
            List<Column> route = new ArrayList<>();
            for (Column point = end; point != null; point = from.get(point)) route.add(point);
            Collections.reverse(route);
            return route;
        }

        private Map<Column, Column> search(Column start, Column end, int radius, Predicate<Column> allowed) {
            Map<Column, Column> from = new HashMap<>();
            Surface first = surface(start);
            if (first == null || !first.safe) return from;
            ArrayDeque<Column> pending = new ArrayDeque<>();
            from.put(start, null);
            pending.add(start);
            while (!pending.isEmpty()) {
                Column current = pending.removeFirst();
                if (current.equals(end)) break;
                int y = surface(current).y;
                for (int[] direction : STEPS) {
                    Column next = new Column(current.x + direction[0], current.z + direction[1]);
                    if (distance(start, next) > radius * radius || !allowed.test(next) || from.containsKey(next)) continue;
                    Surface floor = surface(next);
                    if (floor == null || !floor.safe || Math.abs(y - floor.y) > 1) continue;
                    Column upper = y < floor.y ? current : next;
                    if (floor.y != y && !clear(world.getBlockAt(upper.x, Math.min(y, floor.y) + 2, upper.z))) continue;
                    from.put(next, current);
                    pending.addLast(next);
                }
            }
            return from;
        }

        Column approach(Set<Column> connected, Column endpoint, int endpointY) {
            for (int[] direction : STEPS) {
                Column target = new Column(endpoint.x + direction[0], endpoint.z + direction[1]);
                if (connected.contains(target) && Math.abs(surface(target).y - endpointY) <= 2) return target;
            }
            return null;
        }

        boolean circulation(Column center, Set<Column> connected) {
            for (boolean northSouth : new boolean[]{true, false}) {
                Column first = new Column(center.x + (northSouth ? -8 : 0), center.z + (northSouth ? 0 : -8));
                Column last = new Column(center.x + (northSouth ? 8 : 0), center.z + (northSouth ? 0 : 8));
                if (!connected.contains(first) || !connected.contains(last)) continue;
                boolean clockwise = !path(first, last, 24, point -> distance(center, point) >= 16
                        && (northSouth ? point.z >= center.z : point.x >= center.x)).isEmpty();
                if (clockwise && !path(first, last, 24, point -> distance(center, point) >= 16
                        && (northSouth ? point.z <= center.z : point.x <= center.x)).isEmpty()) return true;
            }
            return false;
        }

        boolean alternateApproach(Column start, Column endpoint, int endpointY, List<Column> first) {
            Set<Column> occupied = new HashSet<>(first.subList(1, first.size()));
            Set<Column> alternate = connected(start, 66, point -> !occupied.contains(point));
            return approach(alternate, endpoint, endpointY) != null;
        }
    }
}
