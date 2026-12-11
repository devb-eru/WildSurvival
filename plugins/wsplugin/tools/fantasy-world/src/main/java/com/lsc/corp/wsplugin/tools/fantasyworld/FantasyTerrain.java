package com.lsc.corp.wsplugin.tools.fantasyworld;

import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyLayout.Crossing;
import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyLayout.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class FantasyTerrain {
    static final int SEA = 63;
    static final int MIN_Y = -64;
    static final int MAX_Y = 319;
    static final int DRY = MIN_Y - 1;
    private static final int GRID_MIN = -5024;
    private static final int GRID_SIZE = 1257;
    private static final int GRID_STEP = 8;

    enum Zone {
        OCEAN("minecraft:ocean"), BEACH("minecraft:stony_shore"), PINES("minecraft:taiga"),
        GORGE("minecraft:windswept_forest"), WHITE("minecraft:stony_peaks"), UPLAND("minecraft:meadow"),
        GRASS("minecraft:plains"), NEEDLES("minecraft:windswept_hills"),
        RIFT("wildsurvival:rift_basin"), MARSH("minecraft:swamp"),
        DRY_SLOPE("minecraft:savanna_plateau"), PORT("minecraft:plains"), ISLAND("minecraft:forest"),
        LAKE("minecraft:river");

        final String biome;
        Zone(String biome) { this.biome = biome; }
    }

    record Segment(Point start, Point end, int y0, int y1, String name, double dx, double dz, double inverse) {
        Segment(Point a, Point b, int y0, int y1, String name) {
            this(a, b, y0, y1, name, b.x() - a.x(), b.z() - a.z(),
                    1.0 / ((double) (b.x() - a.x()) * (b.x() - a.x()) + (double) (b.z() - a.z()) * (b.z() - a.z())));
        }

        double t(int x, int z) {
            return clamp(((x - start.x()) * dx + (z - start.z()) * dz) * inverse, 0, 1);
        }

        double distanceSquared(int x, int z) {
            double t = t(x, z);
            return square(x - start.x() - t * dx) + square(z - start.z() - t * dz);
        }

        double height(int x, int z) { return mix(y0, y1, t(x, z)); }
    }

    record Bridge(Point position, String course, int floor, int span, int width) {}
    record Drop(Point upperLip, Point foot, int high, int low) {}
    record Column(int surface, int water, Zone zone, boolean road, boolean reserved, Bridge bridge, int bridgeFloor,
                  double roadDistance) {}
    private record Pad(int minX, int minZ, int maxX, int maxZ, int y, int taper) {
        double influence(int x, int z) {
            int dx = Math.max(0, Math.max(minX - x, x - maxX));
            int dz = Math.max(0, Math.max(minZ - z, z - maxZ));
            if (dx >= taper || dz >= taper) return 0;
            return 1 - smooth(Math.sqrt(dx * dx + dz * dz) / taper);
        }
    }

    private static final int[][] WHITE_MESAS = {
        {1810,-2370,121,88,205}, {2130,-2490,136,105,217}, {2490,-2150,143,94,210},
        {2890,-1980,86,68,191}, {2640,-1740,109,75,184}, {2090,-3010,163,98,240},
        {1600,-3120,137,104,221}, {1240,-2670,94,63,202}, {1010,-2360,51,49,171},
        {1570,-2040,68,48,180}, {2290,-1830,91,60,191}, {2500,-2920,99,69,229},
        {2780,-2330,57,45,189}, {3060,-2140,74,53,188}, {3260,-2320,63,44,159},
        {1250,-2980,79,79,205}, {1790,-3330,85,63,201}, {2280,-2750,81,59,219}
    };
    private static final int[][] DARK_SPIRES = {
        {-2590,2230,75,55,136}, {-2770,2100,87,74,179}, {-2360,2160,73,64,169},
        {-2210,1940,86,63,174}, {-2600,1760,92,62,151}, {-3100,1840,112,60,169},
        {-3180,2180,110,71,212}, {-3070,2510,105,68,183}, {-2740,2600,106,70,190},
        {-2630,2830,112,82,178}, {-2210,2740,80,93,166}, {-3190,3030,105,70,186},
        {-3520,2520,109,90,191}, {-2050,2290,70,68,162}, {-3390,1770,80,53,162},
        {-3120,2810,62,60,193}, {-2450,2400,59,61,150}, {-1810,2510,59,45,142},
        {-2840,1440,103,57,135}, {-2200,2570,73,57,183}, {-2490,2610,53,48,160}
    };

    private static final class Band {
        private static final int SIDE = 160;
        private static final int OFFSET = 5120;
        @SuppressWarnings("unchecked")
        private final List<Segment>[] cells = (List<Segment>[]) new List<?>[SIDE * SIDE];

        void add(Segment segment, int reach) {
            int xmin = index(Math.min(segment.start().x(), segment.end().x()) - reach);
            int xmax = index(Math.max(segment.start().x(), segment.end().x()) + reach);
            int zmin = index(Math.min(segment.start().z(), segment.end().z()) - reach);
            int zmax = index(Math.max(segment.start().z(), segment.end().z()) + reach);
            for (int z = zmin; z <= zmax; z++) {
                for (int x = xmin; x <= xmax; x++) {
                    int i = z * SIDE + x;
                    if (cells[i] == null) cells[i] = new ArrayList<>();
                    cells[i].add(segment);
                }
            }
        }

        Segment closest(int x, int z, double reach) {
            List<Segment> options = cells[index(z) * SIDE + index(x)];
            if (options == null) return null;
            double best = reach * reach;
            Segment result = null;
            for (Segment segment : options) {
                double distance = segment.distanceSquared(x, z);
                if (distance < best) {
                    best = distance;
                    result = segment;
                }
            }
            return result;
        }

        private static int index(int position) {
            return Math.clamp((position + OFFSET) >> 6, 0, SIDE - 1);
        }
    }

    private final FantasyLayout layout;
    private final Band channels = new Band();
    private final Band roads = new Band();
    private final List<Pad> pads = new ArrayList<>();
    private final List<Bridge> bridges = new ArrayList<>();
    final List<Drop> waterfalls = List.of(
            new Drop(new Point(-2342, -1444), new Point(-2344, -1441), 113, 107),
            new Drop(new Point(-2341, -1079), new Point(-2340, -1075), 107, 102),
            new Drop(new Point(-2302, -639), new Point(-2299, -637), 98, 77),
            new Drop(new Point(-2174, -1208), new Point(-2176, -1206), 142, 119),
            new Drop(new Point(-2546, -1425), new Point(-2544, -1422), 145, 124));
    private final float[] landGrid = new float[GRID_SIZE * GRID_SIZE];
    private final float[] shoreGrid = new float[GRID_SIZE * GRID_SIZE];
    private final List<Segment> coastEdges = new ArrayList<>();
    private final List<Segment> lakeEdges = new ArrayList<>();

    FantasyTerrain(FantasyLayout layout) {
        this.layout = layout;
        for (List<Point> coastline : layout.coast) addEdges(coastline, coastEdges);
        addEdges(layout.lake, lakeEdges);
        for (var spawn : layout.spawns) pad(spawn.x() - 9, spawn.z() - 9, spawn.x() + 9, spawn.z() + 9, spawn.floor(), 26);
        for (String id : List.of("L01", "L04", "L06", "L09")) {
            var p = layout.landmarks.get(id);
            pad(p.x() - 17, p.z() - 17, p.x() + 17, p.z() + 17, p.floor(), 24);
        }
        pad(-2695,-1091,-2582,-985,173,30);
        pad(2670,693,2880,870,78,30);
        pad(3585,884,3670,956,66,22);
        pad(4110,333,4226,436,104,24);
        pad(4329,300,4431,390,106,24);
        pad(499 - 12,2260 - 12,501 + 12,2260 + 12,75,18);
        pad(344,-128,378,-92,76,28);
        pad(2012,960,2086,1028,70,25);
        pad(1810,-645,1850,-600,111,22);
        pad(1440,2296,1545,2370,91,22);

        int[] mainWater = {118,117,113,107,102,98,77,76,73,72,71,70,69,68,67,66,65,65,64,64,63,63};
        int[] karstWater = {92,89,86,84,82,81,79,77,76,75,74,74,72,72,70};
        addChannel(layout.rivers.get(0), mainWater, "main", Map.of(3, waterfalls.get(0), 4, waterfalls.get(1), 6, waterfalls.get(2)));
        addChannel(layout.rivers.get(1), karstWater, "karst");
        addChannel(List.of(new Point(-2128,-1378), new Point(-2150,-1240), new Point(-2200,-1175),
                new Point(-2348,-1110)), new int[] {149,144,119,104}, "fall", Map.of(2, waterfalls.get(3)));
        addChannel(List.of(new Point(-2600,-1552), new Point(-2572,-1454), new Point(-2520,-1395),
                new Point(-2390,-1340)), new int[] {156,145,124,108}, "fall", Map.of(2, waterfalls.get(4)));

        for (int j = 0; j < GRID_SIZE; j++) {
            for (int i = 0; i < GRID_SIZE; i++) {
                int x = GRID_MIN + i * GRID_STEP;
                int z = GRID_MIN + j * GRID_STEP;
                double shore = shore(x, z);
                landGrid[j * GRID_SIZE + i] = (float) ungraded(x, z, shore);
                shoreGrid[j * GRID_SIZE + i] = (float) shore;
            }
        }
        for (Crossing crossing : layout.crossings) {
            Point p = crossing.position();
            int ground;
            int span;
            int width;
            switch (crossing.course()) {
                case "A" -> { ground = 107; span = 83; width = 5; }
                case "B" -> { ground = 119; span = 47; width = 4; }
                case "C" -> { ground = 79; span = 52; width = 4; }
                default -> {
                    ground = p.x() < 0 ? 88 : 76;
                    span = p.x() < 0 ? 56 : 72;
                    width = 4;
                }
            }
            bridges.add(new Bridge(p, crossing.course(), ground, span, width));
        }
        Map<Point, Integer> elevations = roadElevations();
        for (var route : layout.courses) {
            if (!route.mode().equals("land") && !route.mode().equals("trail")) continue;
            for (int i = 1; i < route.points().size(); i++) {
                Point a = route.points().get(i - 1);
                Point b = route.points().get(i);
                roads.add(new Segment(a, b, elevations.get(a), elevations.get(b), route.id()), 26);
            }
        }
    }

    private Map<Point, Integer> roadElevations() {
        Map<Point, Integer> heights = new HashMap<>();
        for (var route : layout.courses) {
            for (Point p : route.points()) {
                heights.putIfAbsent(p, Math.max(66, natural(p.x(), p.z())));
            }
        }
        for (var place : layout.landmarks.values()) {
            if (heights.containsKey(place.at()) && !place.id().equals("L05")) heights.put(place.at(), place.floor());
        }
        for (var spawn : layout.spawns) heights.put(spawn.at(), spawn.floor());
        for (Bridge bridge : bridges) heights.put(bridge.position(), bridge.floor());
        heights.put(new Point(3827,420), 66);
        heights.put(new Point(3666,920), 65);
        heights.put(new Point(2638,744), 77);
        heights.put(new Point(2667,780), 78);
        heights.put(new Point(2885,781), 78);
        heights.put(new Point(3490,880), 70);
        heights.put(new Point(3565,905), 67);
        heights.put(new Point(3594,919), 65);
        heights.put(new Point(4010,420), 91);
        heights.put(new Point(4170,440), 105);
        heights.put(new Point(4134,444), 105);
        heights.put(new Point(1810,-2350), 202);
        return heights;
    }

    private void pad(int minX, int minZ, int maxX, int maxZ, int y, int taper) {
        pads.add(new Pad(minX, minZ, maxX, maxZ, y, taper));
    }

    private void addChannel(List<Point> points, int[] y, String name) {
        addChannel(points, y, name, Map.of());
    }

    private void addChannel(List<Point> points, int[] y, String name, Map<Integer, Drop> drops) {
        if (points.size() != y.length) throw new IllegalArgumentException("Channel heights do not match " + name);
        for (int i = 1; i < points.size(); i++) {
            Point from = points.get(i - 1);
            Point to = points.get(i);
            Drop drop = drops.get(i);
            if (drop == null) channels.add(new Segment(from, to, y[i - 1], y[i], name), 137);
            else {
                channels.add(new Segment(from, drop.upperLip(), y[i - 1], drop.high(), name), 137);
                channels.add(new Segment(drop.upperLip(), drop.foot(), drop.high(), drop.low(), name), 137);
                channels.add(new Segment(drop.foot(), to, drop.low(), y[i], name), 137);
            }
        }
    }

    int ground(int x, int z) { return column(x, z).surface(); }

    Column column(int x, int z) {
        double shore = sample(shoreGrid, x, z);
        int elevation = natural(x, z);
        int water = shore < 0 ? SEA : DRY;
        Zone zone = zone(x, z, shore, elevation);
        if (shore > 0 && x < -2370 && z < -2050 && contains(layout.lake, x, z)) {
            double lakeBank = closestEdge(lakeEdges, x, z);
            elevation = 117 - (int) Math.min(18, 1 + lakeBank * 0.14);
            water = 118;
            zone = Zone.LAKE;
        }
        Segment channel = channels.closest(x, z, 137);
        if (channel != null && shore > -26) {
            double distance = Math.sqrt(channel.distanceSquared(x, z));
            int level = (int) Math.floor(channel.height(x, z));
            double width = channelWidth(channel, x, z);
            double lip = channel.name().equals("fall") ? 27 : x < -1680 && z < 0 ? 122 : 61;
            if (distance <= width) {
                int depth = 2 + (int) (7 * (1 - distance / width));
                elevation = level - depth;
                water = Math.max(water, level);
                if (zone != Zone.OCEAN && zone != Zone.RIFT) zone = Zone.LAKE;
            } else if (distance < width + lip) {
                double blend = smooth((distance - width) / lip);
                elevation = (int) Math.round(mix(level + 1, Math.max(level + 2, elevation), blend));
            }
        }
        if (zone == Zone.RIFT && oval(x, z, 680, 2330, 176, 135) < 1 && Math.abs(x - 500) > 26) {
            elevation = Math.min(elevation, 68);
            water = 71;
        }
        boolean reserved = false;
        for (Pad pad : pads) {
            double blend = pad.influence(x, z);
            if (blend <= 0) continue;
            elevation = (int) Math.round(mix(elevation, pad.y(), blend));
            if (blend > 0.72) {
                reserved = true;
                water = DRY;
                if (zone == Zone.LAKE || zone == Zone.OCEAN) zone = Zone.GRASS;
            }
        }
        Segment road = roads.closest(x, z, 26);
        if (road == null) return new Column(elevation, water, zone, false, reserved, null, 0, 30);
        double distance = Math.sqrt(road.distanceSquared(x, z));
        double roadY = road.height(x, z);
        Bridge deck = null;
        for (Bridge bridge : bridges) {
            if (!bridge.course().equals(road.name())) continue;
            double offset = bridge.position().distance(x, z);
            if (offset >= bridge.span() + 22) continue;
            roadY = mix(roadY, bridge.floor(), 1 - smooth((offset - bridge.span()) / 22));
            if (offset <= bridge.span() && distance <= bridge.width() + 0.65) deck = bridge;
        }
        boolean trail = road.name().startsWith("L");
        double margin = trail ? 1.55 : 2.65;
        if (deck != null) return new Column(elevation, water, zone, true, true, deck, deck.floor(), distance);
        double blend = 1 - smooth((distance - margin) / (trail ? 10 : 21));
        int graded = (int) Math.round(mix(elevation, roadY, blend));
        if (distance <= margin && !(water >= graded && shore < 0)) {
            return new Column(graded, DRY, zone, true, true, null, 0, distance);
        }
        return new Column(graded, water, zone, false, reserved, null, 0, distance);
    }

    private Zone zone(int x, int z, double shore, int height) {
        if (shore < 0) return Zone.OCEAN;
        if (shore < 20 && height < 70) return Zone.BEACH;
        if (x > 3745) return Zone.ISLAND;
        double edge = fractal(x + 77, z - 556, 335);
        int px = x + (int) (210 * edge);
        int pz = z + (int) (235 * fractal(x - 147, z + 239, 380));
        if (oval(x, z, 645, 2310, 850, 700) < 0.86 + 0.11 * edge) return Zone.RIFT;
        if (oval(x, z, 2090, 1000, 195, 145) < 1 + 0.18 * edge) return Zone.MARSH;
        if (oval(x, z, 1850, -675, 467, 389) < 0.76 + 0.14 * edge) return Zone.DRY_SLOPE;
        if (oval(px, pz, 2940, 888, 1020, 721) < 1.16) return Zone.PORT;
        if (oval(px, pz, -2830, -2750, 1510, 1530) < 1.12) return Zone.PINES;
        if (oval(px, pz, -2780, -545, 1510, 1110) < 1.1) return Zone.GORGE;
        if (oval(px, pz, -2850, 2350, 1560, 1540) < 1.11) return Zone.NEEDLES;
        if (oval(px, pz, 1980, -2520, 1630, 1500) < 1.1) return height > 148 ? Zone.WHITE : Zone.UPLAND;
        if (height > 119) return Zone.UPLAND;
        return Zone.GRASS;
    }

    private static double channelWidth(Segment segment, int x, int z) {
        if (segment.name().equals("fall")) return 7 + 3 * fractal(x, z, 71);
        if (segment.name().equals("karst")) return 28 + 6 * fractal(x, z, 100);
        return (x < -1680 ? 26 : 38) + 8 * fractal(x, z, 151);
    }

    private int natural(int x, int z) {
        return Math.clamp((int) Math.round(sample(landGrid, x, z) + 1.9 * fractal(x, z, 57)), -56, 282);
    }

    private double ungraded(int x, int z, double shore) {
        double rolling = 8 * fractal(x, z, 840) + 7 * fractal(x, z, 246);
        double foam = 3 * fractal(x, z, 99);
        if (shore < 0) return 62 - Math.min(124, -shore / 9.7) + 0.33 * rolling + foam;
        double contour = 81 + rolling + foam;
        contour += 111 * Math.pow(1 - smooth(oval(x, z, -1910, -3525, 1980, 1180) / 1.30), 1.27);
        contour += 60 * (1 - smooth(oval(x, z, -3180, -2550, 1300, 1660) / 1.28));
        contour += 46 * (1 - smooth(oval(x, z, -2660, -900, 1240, 1240)));
        contour += 36 * (1 - smooth(oval(x, z, 1760, -2470, 2110, 1680) / 1.25));
        contour += 40 * (1 - smooth(oval(x, z, -2820, 2670, 1240, 1380)));
        contour += 38 * (1 - smooth(oval(x, z, 950, 3110, 1710, 1130) / 1.2));
        contour += 38 * (1 - smooth(oval(x, z, 2980, 2690, 740, 1000)));
        contour += 48 * (1 - smooth(oval(x, z, 4150, 333, 420, 380)));
        double rift = oval(x, z, 650, 2310, 950, 765);
        if (rift < 1.30) {
            double bowl = 71 + 59 * smooth((rift - 0.27) / 0.56);
            contour = mix(contour, bowl + 10 * fractal(x, z, 182), 1 - smooth((rift - 0.84) / 0.46));
        }
        if (x > 870 && z < -1560) contour = decoratePeaks(contour, x, z, WHITE_MESAS, true);
        if (x < -1670 && z > 1290) contour = decoratePeaks(contour, x, z, DARK_SPIRES, false);
        return mix(64 + foam * 0.38, contour, smooth(shore / 135));
    }

    private static double decoratePeaks(double floor, int x, int z, int[][] peaks, boolean mesa) {
        double top = floor;
        double breaks = fractal(x, z, 45) * 0.22;
        for (int[] peak : peaks) {
            if (Math.abs(x - peak[0]) > peak[2] * 1.66 || Math.abs(z - peak[1]) > peak[3] * 1.66) continue;
            double radius = oval(x, z, peak[0], peak[1], peak[2], peak[3]) + breaks;
            double weight = mesa ? 1 - smooth((radius - 0.60) / 0.45) : Math.pow(1 - smooth(radius / 1.35), 1.8);
            top = Math.max(top, mix(floor, peak[4], weight) + (mesa ? 1 : 3) * fractal(x, z, 24));
        }
        return top;
    }

    private double shore(int x, int z) {
        int px = x + (int) (58 * fractal(x + 310, z - 46, 350) + 14 * fractal(x, z, 105));
        int pz = z + (int) (61 * fractal(x - 106, z + 298, 327) + 13 * fractal(x + 180, z, 81));
        boolean land = false;
        for (List<Point> outline : layout.coast) land |= contains(outline, px, pz);
        double distance = closestEdge(coastEdges, px, pz);
        double roughness = Math.min(distance * 0.7, 20) * fractal(x, z, 137);
        return land ? distance + roughness : -distance + roughness;
    }

    private static void addEdges(List<Point> polygon, List<Segment> result) {
        for (int i = 0; i < polygon.size(); i++) {
            result.add(new Segment(polygon.get(i), polygon.get((i + 1) % polygon.size()), 0, 0, ""));
        }
    }

    private static double closestEdge(List<Segment> edges, int x, int z) {
        double minimum = Double.POSITIVE_INFINITY;
        for (Segment e : edges) minimum = Math.min(minimum, e.distanceSquared(x, z));
        return Math.sqrt(minimum);
    }

    static boolean contains(List<Point> polygon, int x, int z) {
        boolean inside = false;
        Point a = polygon.getLast();
        for (Point b : polygon) {
            if ((a.z() > z) != (b.z() > z)
                    && x < a.x() + (double) (b.x() - a.x()) * (z - a.z()) / (b.z() - a.z())) {
                inside = !inside;
            }
            a = b;
        }
        return inside;
    }

    private static double sample(float[] grid, int x, int z) {
        double gx = Math.clamp((x - GRID_MIN) / (double) GRID_STEP, 0, GRID_SIZE - 1.001);
        double gz = Math.clamp((z - GRID_MIN) / (double) GRID_STEP, 0, GRID_SIZE - 1.001);
        int ix = (int) gx, iz = (int) gz;
        int i = iz * GRID_SIZE + ix;
        return mix(mix(grid[i], grid[i + 1], gx - ix), mix(grid[i + GRID_SIZE], grid[i + GRID_SIZE + 1], gx - ix), gz - iz);
    }

    static double fractal(int x, int z, int wavelength) {
        return noise(x, z, wavelength) * 0.68 + noise(x + 281, z - 913, Math.max(2, wavelength / 3)) * 0.32;
    }

    private static double noise(int x, int z, int wavelength) {
        int gx = Math.floorDiv(x, wavelength), gz = Math.floorDiv(z, wavelength);
        double fx = smooth(Math.floorMod(x, wavelength) / (double) wavelength);
        double fz = smooth(Math.floorMod(z, wavelength) / (double) wavelength);
        return mix(mix(unit(hash(gx, gz, wavelength)), unit(hash(gx + 1, gz, wavelength)), fx),
                mix(unit(hash(gx, gz + 1, wavelength)), unit(hash(gx + 1, gz + 1, wavelength)), fx), fz);
    }

    static long hash(int x, int z, int salt) {
        long v = (x * 0x9E3779B185EBCA87L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L) ^ FantasyLayout.SEED;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    static int random(long bits, int limit) { return (int) Long.remainderUnsigned(bits, limit); }
    private static double unit(long v) { return (v >>> 11) * 0x1.0p-52 - 1; }
    static double square(double x) { return x * x; }
    static double mix(double a, double b, double q) { return a + (b - a) * q; }
    static double clamp(double v, double min, double max) { return Math.clamp(v, min, max); }
    static double smooth(double v) {
        double t = clamp(v, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double oval(int x, int z, int cx, int cz, int rx, int rz) {
        return Math.sqrt(square((x - cx) / (double) rx) + square((z - cz) / (double) rz));
    }
}
