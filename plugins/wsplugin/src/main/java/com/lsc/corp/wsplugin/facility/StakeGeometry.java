package com.lsc.corp.wsplugin.facility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class StakeGeometry {
    private StakeGeometry() { }

    enum Direction {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);

        private final int x;
        private final int z;
        Direction(int x, int z) { this.x = x; this.z = z; }
    }

    record Point(int x, int y, int z) {
        int horizontalDistanceSquared(Point other) {
            return square(x - other.x) + square(z - other.z);
        }
    }

    record Plan(Map<Direction, Point> physical, List<Direction> missing) { }

    static List<Direction> directions(long seed) {
        List<Direction> result = new ArrayList<>(List.of(Direction.values()));
        java.util.Collections.shuffle(result, new Random(seed));
        return result;
    }

    static boolean withinSector(Point origin, Point point, Direction direction, ReconstructionPolicy.Stakes limits) {
        int dx = point.x() - origin.x();
        int dz = point.z() - origin.z();
        int forward = dx * direction.x + dz * direction.z;
        int lateral = Math.abs(dx * direction.z - dz * direction.x);
        int distance = origin.horizontalDistanceSquared(point);
        return forward > 0 && distance >= square(limits.minimumDistance()) && distance <= square(limits.maximumDistance())
                && Math.abs(point.y() - origin.y()) <= limits.maximumElevation()
                && lateral <= forward * Math.tan(Math.toRadians(limits.sectorDegrees()));
    }

    static Plan select(Point origin, List<Direction> order, List<Point> candidates,
                       Map<Direction, Point> fixed, ReconstructionPolicy.Stakes limits, boolean fullySurveyed) {
        Map<Direction, List<Point>> byDirection = new LinkedHashMap<>();
        Comparator<Point> ranked = Comparator.comparingInt(origin::horizontalDistanceSquared)
                .thenComparingInt(Point::x).thenComparingInt(Point::y).thenComparingInt(Point::z);
        for (Direction direction : order) {
            Point retained = fixed.get(direction);
            byDirection.put(direction, retained != null ? List.of(retained) : candidates.stream()
                    .filter(point -> withinSector(origin, point, direction, limits)).sorted(ranked).toList());
        }
        for (int count = limits.count(); count >= (fullySurveyed ? fixed.size() : limits.count()); count--) {
            Map<Direction, Point> chosen = new LinkedHashMap<>();
            if (!choose(order, byDirection, fixed, limits, count, 0, chosen)) continue;
            List<Direction> missing = order.stream().filter(direction -> !chosen.containsKey(direction))
                    .limit(limits.count() - chosen.size()).toList();
            return new Plan(chosen, missing);
        }
        return null;
    }

    private static boolean choose(List<Direction> order, Map<Direction, List<Point>> candidates,
                                  Map<Direction, Point> fixed, ReconstructionPolicy.Stakes limits, int desired,
                                  int index, Map<Direction, Point> picked) {
        if (index == order.size()) return picked.size() == desired;
        if (picked.size() + order.size() - index < desired) return false;
        Direction direction = order.get(index);
        if (picked.size() < desired) {
            for (Point candidate : candidates.get(direction)) {
                if (picked.values().stream().anyMatch(point ->
                        point.horizontalDistanceSquared(candidate) < square(limits.minimumSpacing()))) continue;
                picked.put(direction, candidate);
                if (choose(order, candidates, fixed, limits, desired, index + 1, picked)) return true;
                picked.remove(direction);
            }
        }
        return !fixed.containsKey(direction) && choose(order, candidates, fixed, limits, desired, index + 1, picked);
    }

    private static int square(int value) {
        return value * value;
    }
}
