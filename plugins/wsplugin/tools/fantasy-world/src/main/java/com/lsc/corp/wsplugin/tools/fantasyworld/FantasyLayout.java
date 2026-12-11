package com.lsc.corp.wsplugin.tools.fantasyworld;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class FantasyLayout {
    static final int MIN = -5000;
    static final int MAX = 5000;
    static final int RIFT_X = 500;
    static final int RIFT_Z = 2260;
    static final int RIFT_FEET = 76;
    static final long SEED = 274601491389045211L;

    record Point(int x, int z) {
        static Point parse(JsonArray array) {
            return new Point(array.get(0).getAsInt(), array.get(1).getAsInt());
        }

        double distance(int px, int pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    record Place(String id, String name, Point at, int feet) {
        int x() { return at.x(); }
        int z() { return at.z(); }
        int floor() { return feet - 1; }
    }

    record Course(String id, String mode, List<Point> points) {}
    record Crossing(String course, Point position) {}

    final JsonObject original;
    final String name;
    final List<List<Point>> coast;
    final List<Point> lake;
    final List<List<Point>> rivers;
    final List<Course> courses;
    final List<Crossing> crossings;
    final List<Place> spawns;
    final Map<String, Place> landmarks;

    private FantasyLayout(JsonObject original) {
        this.original = original;
        JsonObject world = original.getAsJsonObject("world");
        name = world.get("name").getAsString();
        if (!Point.parse(world.getAsJsonArray("minInclusive")).equals(new Point(MIN, MIN))
                || !Point.parse(world.getAsJsonArray("maxExclusive")).equals(new Point(MAX, MAX))) {
            throw new IllegalArgumentException("Unexpected world extent in the Season 1 layout");
        }
        coast = new ArrayList<>();
        original.getAsJsonArray("coastline").forEach(value -> coast.add(points(value.getAsJsonArray())));
        lake = points(original.getAsJsonArray("lake"));
        rivers = new ArrayList<>();
        original.getAsJsonArray("rivers").forEach(value ->
                rivers.add(points(value.getAsJsonObject().getAsJsonArray("points"))));

        courses = new ArrayList<>();
        original.getAsJsonArray("routes").forEach(value -> {
            JsonObject item = value.getAsJsonObject();
            String id = item.get("id").getAsString();
            List<Point> planned = points(referencePoints(item));
            courses.add(new Course(id, item.get("mode").getAsString(), buildingApproaches(id, planned)));
        });
        original.getAsJsonArray("localTrails").forEach(value -> {
            JsonObject item = value.getAsJsonObject();
            courses.add(new Course(item.get("landmark").getAsString(), "trail", points(item.getAsJsonArray("points"))));
        });
        crossings = new ArrayList<>();
        original.getAsJsonArray("crossings").forEach(value -> {
            JsonObject item = value.getAsJsonObject();
            crossings.add(new Crossing(item.get("route").getAsString(), Point.parse(item.getAsJsonArray("xz"))));
        });
        spawns = new ArrayList<>();
        original.getAsJsonArray("spawns").forEach(value -> spawns.add(place(value.getAsJsonObject())));
        if (spawns.size() != 6) throw new IllegalArgumentException("The Season 1 layout must supply six starts");
        landmarks = new HashMap<>();
        original.getAsJsonArray("landmarks").forEach(value -> {
            Place place = place(value.getAsJsonObject());
            landmarks.put(place.id(), place);
        });
    }

    static FantasyLayout read(Path source) throws IOException {
        try (var reader = Files.newBufferedReader(source)) {
            return new FantasyLayout(new Gson().fromJson(reader, JsonObject.class));
        }
    }

    private static Place place(JsonObject item) {
        return new Place(item.get("id").getAsString(), item.get("name").getAsString(),
                Point.parse(item.getAsJsonArray("xz")), item.get("y").getAsInt());
    }

    private static List<Point> points(JsonArray source) {
        List<Point> result = new ArrayList<>(source.size());
        source.forEach(value -> result.add(Point.parse(value.getAsJsonArray())));
        return List.copyOf(result);
    }

    private static JsonArray referencePoints(JsonObject route) {
        return route.getAsJsonArray(route.has("designPoints") ? "designPoints" : "points");
    }

    /** Surveyed turns thread the large-scale route through the actual building entrances. */
    private static List<Point> buildingApproaches(String id, List<Point> points) {
        List<Point> result = new ArrayList<>(points.size() + 5);
        for (Point point : points) {
            if (id.equals("A") && point.equals(new Point(2770, 780))) {
                result.add(new Point(2638, 744));
                result.add(new Point(2667, 780));
                result.add(point);
                result.add(new Point(2885, 781));
            } else if (id.equals("A") && point.equals(new Point(3666, 920))) {
                result.add(new Point(3565, 905));
                result.add(new Point(3594, 919));
                result.add(point);
            } else if (id.equals("E") && point.equals(new Point(1810, -2370))) {
                result.add(new Point(1810, -2350));
                result.add(point);
            } else if (id.equals("H") && point.equals(new Point(4170, 440))) {
                result.add(new Point(4080, 441));
                result.add(new Point(4134, 444));
                result.add(point);
            } else {
                result.add(point);
            }
        }
        return List.copyOf(result);
    }

    void writeManifest(Path path) throws IOException {
        JsonObject manifest = original.deepCopy();
        manifest.getAsJsonArray("routes").forEach(value -> {
            JsonObject route = value.getAsJsonObject();
            String id = route.get("id").getAsString();
            JsonArray reference = referencePoints(route);
            List<Point> planned = points(reference);
            List<Point> built = buildingApproaches(id, planned);
            if (planned.equals(built)) return;
            JsonArray actual = new JsonArray();
            for (Point p : built) {
                JsonArray pair = new JsonArray();
                pair.add(p.x());
                pair.add(p.z());
                actual.add(pair);
            }
            route.add("designPoints", reference.deepCopy());
            route.add("points", actual);
        });
        JsonObject rift = new JsonObject();
        JsonArray at = new JsonArray();
        at.add(RIFT_X);
        at.add(RIFT_Z);
        rift.add("xz", at);
        rift.addProperty("y", RIFT_FEET);
        manifest.add("riftBasin", rift);
        try (var writer = Files.newBufferedWriter(path)) {
            new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(manifest, writer);
        }
    }
}
