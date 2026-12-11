package com.lsc.corp.wsplugin.tools.fantasyworld;

import java.util.HashMap;
import java.util.Map;

/** Block-by-block construction of the nine sites in the Season 1 map. */
public final class FantasyStructures {
    public interface Sink {
        /** The highest solid terrain block in a column before structures are applied. */
        int ground(int x, int z);

        void set(int x, int y, int z, String blockState);
    }

    private static final String AIR = "air";
    private static final String LIGHT = "lantern[hanging=false,waterlogged=false]";
    private static final String SOUL_LIGHT = "soul_lantern[hanging=false,waterlogged=false]";
    private static final String CHAIN = "iron_chain[axis=y,waterlogged=false]";
    private static final String STONE = "stone_bricks";
    private static final String OAK = "oak_planks";
    private static final String DARK = "dark_oak_planks";

    private static final Palette WATERFALL = new Palette(
            STONE, "polished_andesite", "spruce_planks", "orange_stained_glass", "bricks", "brick_stairs");
    private static final Palette SEAFORT = new Palette(
            "smooth_sandstone", "polished_diorite", "birch_planks", "light_blue_stained_glass",
            "cut_copper", "cut_copper_stairs");
    private static final Palette AQUA = new Palette(
            "white_terracotta", "smooth_quartz", OAK, "cyan_stained_glass",
            "waxed_oxidized_cut_copper", "waxed_oxidized_cut_copper_stairs");
    private static final Palette PINK = new Palette(
            "pink_terracotta", "smooth_quartz", OAK, "pink_stained_glass",
            "purpur_block", "purpur_stairs");
    private static final Palette OCHRE = new Palette(
            "sandstone", "smooth_quartz", OAK, "orange_stained_glass", "bricks", "brick_stairs");
    private static final Palette BELL = new Palette(
            "pink_terracotta", "calcite", DARK, "purple_stained_glass",
            "purpur_block", "purpur_stairs");

    private final Sink sink;
    private final Map<String, String> blockStates = new HashMap<>();

    private FantasyStructures(Sink sink) {
        this.sink = sink;
    }

    public static void build(Sink sink) {
        FantasyStructures site = new FantasyStructures(sink);
        site.pavilions();
        site.waterfallKeep();
        site.harbor();
        site.floatingBelfry();
        site.islandPier();
        site.islandCitadel();
        site.arena();
    }

    private void pavilions() {
        pavilion(-2370, -2570, 141, "spruce_planks", "spruce_log", "cobblestone", "spruce_stairs", true);
        pavilion(1810, -2370, 202, "smooth_quartz", "quartz_pillar", "smooth_sandstone", "birch_stairs", true);
        pavilion(-2590, 2230, 131, "polished_deepslate", "polished_basalt",
                "deepslate_tiles", "deepslate_tile_stairs", true);

        // D stays open south of the spring. The garden is a few steps north of the through road.
        int x = 530;
        int z = 2939;
        int floor = 82;
        terrace(new Rect(x - 10, z - 8, x + 10, z + 7), floor, 6, "polished_andesite");
        box(x - 4, floor, z - 4, x + 4, floor, z + 4, "calcite");
        box(x - 3, floor, z - 3, x + 3, floor, z + 3, "water[level=0]");
        put(x, floor, z, "amethyst_block");
        put(x, floor + 1, z, "amethyst_cluster[facing=up,waterlogged=false]");
        for (int dx : new int[] {-5, 5}) {
            postLamp(x + dx, floor, z - 5, "polished_deepslate");
            postLamp(x + dx, floor, z + 5, "polished_deepslate");
            put(x + dx, floor + 3, z - 5, SOUL_LIGHT);
        }
        box(x - 1, floor, z + 8, x + 1, floor, z + 11, "polished_andesite");
    }

    private void pavilion(int x, int z, int floor, String deck, String pillar, String trim,
                          String stairs, boolean grounded) {
        Rect platform = new Rect(x - 7, z - 7, x + 7, z + 7);
        if (grounded) {
            terrace(platform, floor, 8, deck);
        } else {
            box(platform.x0(), floor, platform.z0(), platform.x1(), floor, platform.z1(), deck);
        }
        for (int dx : new int[] {-5, 5}) {
            for (int dz : new int[] {-5, 5}) {
                box(x + dx, floor + 1, z + dz, x + dx, floor + 5, z + dz, pillar);
            }
        }
        box(x - 6, floor + 5, z - 6, x + 6, floor + 5, z + 6, trim);
        for (int dz = -5; dz <= 5; dz++) {
            int height = floor + 6 + (5 - Math.abs(dz)) / 2;
            stripX(x - 6, x + 6, height, z + dz, deck);
        }
        for (int dx = -7; dx <= 7; dx++) {
            put(x + dx, floor + 1, z - 7, trim);
        }
        for (int dx = -4; dx <= 4; dx++) {
            put(x + dx, floor + 1, z - 5, stair(stairs, "south"));
        }
        hangingLamp(x, floor + 4, floor + 4, z);
    }

    private void waterfallKeep() {
        int x = -2640;
        int z = -1030;
        int floor = 173;
        Rect ward = new Rect(x - 51, z - 54, x + 51, z + 27);
        terrace(ward, floor, 7, "cobblestone");
        curtain(ward, floor, WATERFALL, z + 20, x);
        // The hillside trail enters through the western arch and joins the south approach here.
        radialAvenue(new Rect(x - 56, z + 17, x + 1, z + 23), floor, "polished_andesite");
        radialAvenue(new Rect(x - 4, z - 15, x + 4, z + 31), floor, "polished_andesite");
        radialAvenue(new Rect(x - 36, z + 3, x + 36, z + 8), floor, "polished_andesite");

        Rect keep = new Rect(x - 27, z - 47, x + 27, z - 12);
        hall(keep, floor, WATERFALL, 3, true, Furnishing.KEEP, Side.SOUTH);
        Rect westWing = new Rect(x - 46, z - 16, x - 28, z + 12);
        Rect eastWing = new Rect(x + 30, z - 15, x + 46, z + 12);
        hall(westWing, floor, WATERFALL, 2, false, Furnishing.ARMORY, Side.EAST);
        hall(eastWing, floor, WATERFALL, 2, false, Furnishing.GUEST, Side.WEST);
        for (int dx : new int[] {-15, 15}) {
            planter(x + dx, floor, z + 11, "mossy_stone_bricks", "azalea");
            postLamp(x + dx, floor, z + 17, "polished_andesite");
        }
        lookoutBalcony(new Rect(x + 37, z - 27, x + 54, z - 18), floor, z - 24, WATERFALL.trim());
        box(x + 50, floor + 1, z - 25, x + 51, floor + 4, z - 22, AIR);
    }

    private void islandCitadel() {
        int x = 4170;
        int z = 386;
        int floor = 105;
        Rect ward = new Rect(x - 52, z - 46, x + 50, z + 45);
        terrace(ward, floor, 7, "sandstone");
        curtain(ward, floor, SEAFORT, z + 23, x);
        radialAvenue(new Rect(x - 4, z - 13, x + 4, z + 55), floor, "smooth_sandstone");
        radialAvenue(new Rect(x - 54, z + 20, x + 39, z + 26), floor, "smooth_sandstone");

        hall(new Rect(x - 22, z - 39, x + 27, z - 10),
                floor, SEAFORT, 3, true, Furnishing.KEEP, Side.SOUTH);
        hall(new Rect(x - 45, z - 10, x - 28, z + 16),
                floor, SEAFORT, 2, false, Furnishing.ARMORY, Side.EAST);
        hall(new Rect(x + 27, z - 1, x + 44, z + 25),
                floor, SEAFORT, 2, false, Furnishing.ARCHIVE, Side.WEST);
        basin(x - 17, z + 18, floor, 5, "smooth_sandstone", "sea_lantern");
        planter(x + 14, floor, z + 25, "smooth_sandstone", "flowering_azalea");
        postLamp(x - 6, floor, z + 36, SEAFORT.trim());
        postLamp(x + 6, floor, z + 36, SEAFORT.trim());
    }

    private void islandPier() {
        int x = 3827;
        int z = 420;
        int floor = 66;
        int coastFloor = sink.ground(x + 29, z);
        for (int step = -9; step <= 29; step++) {
            int height = step <= 0 ? floor : lerp(floor, coastFloor, step / 29.0);
            int px = x + step;
            for (int dz = -4; dz <= 4; dz++) {
                if (step < 7) {
                    put(px, height, z + dz, DARK);
                    fillColumn(px, z + dz, height + 1, height + 3, AIR);
                } else {
                    prepareColumn(px, z + dz, height, 3, "smooth_sandstone");
                }
                if (Math.abs(dz) == 4 && step % 5 == 0) {
                    if (step < 7) {
                        fillColumn(px, z + dz, sink.ground(px, z + dz) + 1, height - 1, "stripped_spruce_wood");
                    }
                    postLamp(px, height, z + dz, "stripped_spruce_wood");
                }
            }
        }
        box(x - 13, floor - 2, z - 3, x - 10, floor - 2, z + 3, DARK);
        stripZ(z - 3, z + 3, x - 9, floor - 1, stair("dark_oak_stairs", "east"));

        int shelterFloor = sink.ground(x + 31, z);
        Rect shelter = new Rect(x + 24, z - 16, x + 42, z - 5);
        terrace(shelter, shelterFloor, 7, "smooth_sandstone");
        hall(shelter, shelterFloor, SEAFORT, 1, true, Furnishing.WAREHOUSE, Side.SOUTH);
    }

    private void curtain(Rect ward, int floor, Palette palette, int westGateZ, int southGateX) {
        for (int x = ward.x0(); x <= ward.x1(); x++) {
            curtainColumn(x, ward.z0(), floor, Integer.MAX_VALUE, palette);
            curtainColumn(x, ward.z1(), floor, Math.abs(x - southGateX), palette);
            put(x, floor + 7, ward.z0() + 1, palette.trim());
            put(x, floor + 7, ward.z1() - 1, palette.trim());
            if (Math.floorMod(x, 4) < 2) {
                put(x, floor + 9, ward.z0(), palette.trim());
                put(x, floor + 9, ward.z1(), palette.trim());
            }
        }
        for (int z = ward.z0(); z <= ward.z1(); z++) {
            curtainColumn(ward.x0(), z, floor, Math.abs(z - westGateZ), palette);
            curtainColumn(ward.x1(), z, floor, Integer.MAX_VALUE, palette);
            put(ward.x0() + 1, floor + 7, z, palette.trim());
            put(ward.x1() - 1, floor + 7, z, palette.trim());
            if (Math.floorMod(z, 4) < 2) {
                put(ward.x0(), floor + 9, z, palette.trim());
                put(ward.x1(), floor + 9, z, palette.trim());
            }
        }
        for (int x : new int[] {ward.x0(), ward.x1()}) {
            for (int z : new int[] {ward.z0(), ward.z1()}) {
                watchTower(x, z, floor, palette);
            }
        }

        // The two inside wall walks have independent access to the towers and parapet circuit.
        stairsUpX(ward.x0() + 8, ward.z1() - 4, floor, 7, 2, -1, "stone_brick_stairs");
        stairsUpX(ward.x1() - 8, ward.z0() + 4, floor, 7, 2, 1, "stone_brick_stairs");
    }

    private void curtainColumn(int x, int z, int floor, int gateDistance, Palette palette) {
        for (int y = 1; y <= 8; y++) {
            int aperture = gateDistance <= 3 ? 6 : gateDistance <= 5 ? 4 : 0;
            if (y <= aperture) {
                put(x, floor + y, z, AIR);
            } else {
                put(x, floor + y, z, y == 1 || y == 7 || gateDistance == 6 ? palette.trim() : palette.wall());
            }
        }
    }

    private void watchTower(int x, int z, int floor, Palette palette) {
        Rect plan = new Rect(x - 6, z - 6, x + 6, z + 6);
        terrace(plan, floor, 6, palette.trim());
        hall(plan, floor, palette, 2, false, Furnishing.WATCH, Side.SOUTH);
        // Sandstone and slate tower doors retain clear joins to the curtain and public court.
        opening(plan, floor, Side.NORTH, 3, 4);
        opening(plan, floor, Side.EAST, 3, 4);
        opening(plan, floor, Side.WEST, 3, 4);
        for (Side side : Side.values()) {
            opening(plan, floor + 7, side, 3, 4);
        }
        for (int dx : new int[] {-5, 5}) {
            for (int dz : new int[] {-5, 5}) {
                fillColumn(x + dx, z + dz, floor + 15, floor + 18, palette.wall());
            }
        }
        for (int radius = 6; radius >= 2; radius--) {
            int roof = floor + 19 + (6 - radius);
            stripX(x - radius, x + radius, roof, z - radius, palette.roof());
            stripX(x - radius, x + radius, roof, z + radius, palette.roof());
            stripZ(z - radius, z + radius, x - radius, roof, palette.roof());
            stripZ(z - radius, z + radius, x + radius, roof, palette.roof());
        }
        box(x - 1, floor + 24, z - 1, x + 1, floor + 24, z + 1, palette.roof());
        fillColumn(x, z, floor + 25, floor + 29, "stripped_spruce_wood");
        stripX(x + 1, x + 4, floor + 29, z, palette == SEAFORT ? "cyan_wool" : "red_wool");
        stripX(x + 1, x + 3, floor + 28, z, "white_wool");
    }

    private void harbor() {
        int x = 2770;
        int z = 780;
        int floor = 78;
        terrace(new Rect(x - 100, z - 86, x + 106, z + 86), floor, 8, "smooth_sandstone");
        radialAvenue(new Rect(x - 103, z - 4, x + 108, z + 5), floor, "polished_diorite");
        radialAvenue(new Rect(x - 6, z - 69, x + 6, z + 70), floor, "polished_diorite");
        radialAvenue(new Rect(x - 31, z - 17, x + 31, z + 25), floor, "smooth_quartz");
        radialAvenue(new Rect(x - 33, z - 3, x + 105, z + 5), floor, "polished_diorite");
        basin(x, z + 16, floor, 6, "prismarine_bricks", "sea_lantern");

        hall(new Rect(x - 24, z - 70, x + 24, z - 29), floor, AQUA, 3, true, Furnishing.CIVIC, Side.SOUTH);
        hall(new Rect(x + 33, z - 57, x + 74, z - 21), floor, PINK, 2, true, Furnishing.ARCHIVE, Side.SOUTH);
        hall(new Rect(x - 72, z - 53, x - 33, z - 21), floor, OCHRE, 2, true, Furnishing.MARKET, Side.SOUTH);
        hall(new Rect(x - 75, z + 26, x - 40, z + 60), floor, PINK, 2, true, Furnishing.GUEST, Side.NORTH);
        hall(new Rect(x + 35, z + 22, x + 65, z + 54), floor, AQUA, 2, true, Furnishing.WORKSHOP, Side.NORTH);
        hall(new Rect(x + 72, z + 18, x + 100, z + 56), floor, OCHRE, 2, false, Furnishing.WAREHOUSE, Side.NORTH);

        for (int index = 0; index < 5; index++) {
            int booth = x - 32 + index * 16;
            marketStall(booth, z + 42, floor, index % 2 == 0 ? "cyan_wool" : "pink_wool");
            if (index < 4) {
                postLamp(booth + 8, floor, z + 52, "polished_diorite");
            }
        }
        for (int dx : new int[] {-82, -28, 28, 83}) {
            planter(x + dx, floor, z - 10, "smooth_quartz", "flowering_azalea");
            postLamp(x + dx, floor, z + 11, "polished_diorite");
        }
        for (int index = 0; index < 4; index++) {
            int houseX = x - 78 + index * 53;
            Palette palette = index % 2 == 0 ? PINK : AQUA;
            hall(new Rect(houseX - 12, z + 63, houseX + 12, z + 82),
                    floor, palette, 2, true, Furnishing.GUEST, Side.NORTH);
        }
        harborQuay();
    }

    private void harborQuay() {
        int floor = 65;
        terrace(new Rect(3587, 888, 3668, 950), floor, 7, "stone_bricks");
        radialAvenue(new Rect(3585, 913, 3668, 925), floor, "dark_oak_planks");
        hall(new Rect(3595, 890, 3621, 910), floor, AQUA, 2, false, Furnishing.WAREHOUSE, Side.SOUTH);
        hall(new Rect(3595, 929, 3627, 949), floor, OCHRE, 2, false, Furnishing.WAREHOUSE, Side.NORTH);
        hall(new Rect(3640, 931, 3656, 947), floor, SEAFORT, 2, false, Furnishing.GUEST, Side.NORTH);

        // Bollards and a stair down to the water make a boat transfer possible without jumping the quay wall.
        box(3664, floor, 916, 3671, floor, 924, DARK);
        box(3672, floor - 1, 916, 3675, floor - 1, 924, DARK);
        stripZ(916, 924, 3672, floor - 1, stair("dark_oak_stairs", "west"));
        for (int x : new int[] {3648, 3656, 3665}) {
            postLamp(x, floor, 914, "stripped_spruce_wood");
            put(x, floor + 1, 926, "stripped_spruce_wood");
        }
    }

    private void marketStall(int x, int z, int floor, String canopy) {
        for (int dx : new int[] {-4, 4}) {
            for (int dz : new int[] {-3, 3}) {
                box(x + dx, floor + 1, z + dz, x + dx, floor + 4, z + dz, "stripped_oak_wood");
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            box(x + dx, floor + 4, z - 4, x + dx, floor + 4, z + 3,
                    Math.floorMod(dx, 2) == 0 ? canopy : "white_wool");
        }
        box(x - 3, floor + 1, z - 2, x + 3, floor + 1, z - 2, "spruce_planks");
        put(x - 2, floor + 2, z - 2, "flower_pot");
        put(x, floor + 2, z - 2, "melon");
        put(x + 2, floor + 2, z - 2, "pumpkin");
    }

    private void floatingBelfry() {
        island(725, -1710, 212, 20, 22, 31);
        island(800, -1850, 252, 33, 33, 47);
        island(759, -1826, 247, 10, 13, 20);
        island(844, -1832, 250, 12, 11, 24);

        int approachGround = sink.ground(800, -1580);
        skywalk(new Waypoint(800, approachGround, -1580), new Waypoint(725, 212, -1710), 3);
        skywalk(new Waypoint(725, 212, -1710), new Waypoint(800, 252, -1843), 3);
        skywalk(new Waypoint(759, 247, -1826), new Waypoint(777, 252, -1834), 2);
        skywalk(new Waypoint(825, 252, -1838), new Waypoint(844, 250, -1832), 2);

        pavilion(714, -1723, 212, "smooth_sandstone", "calcite", "pink_terracotta",
                "quartz_stairs", false);
        hall(new Rect(786, -1873, 814, -1841), 252, BELL, 4, false, Furnishing.BELL, Side.SOUTH);
        octagonalTurret(800, -1857, 289);
        hall(new Rect(840, -1838, 850, -1827), 250, BELL, 2, true, Furnishing.ARCHIVE, Side.WEST);
        postLamp(765, 247, -1824, "calcite");
        postLamp(752, 247, -1829, "calcite");
        for (int dx : new int[] {-24, 24}) {
            planter(800 + dx, 252, -1851, "smooth_quartz", "flowering_azalea");
        }
    }

    private void island(int x, int z, int floor, int radiusX, int radiusZ, int depth) {
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                double r = Math.hypot(dx / (double) radiusX, dz / (double) radiusZ);
                double edge = 0.92 + Math.sin(dx * 0.63 + dz * 0.81) * 0.055;
                if (r > edge) {
                    continue;
                }
                int thickness = 2 + (int) ((1 - r) * depth);
                for (int down = 0; down <= thickness; down++) {
                    String stone = down == 0 ? (r < 0.75 ? "moss_block" : "stone")
                            : down % 6 == 0 ? "calcite" : down >= thickness - 1 ? "tuff" : "stone";
                    put(x + dx, floor - down, z + dz, stone);
                }
            }
        }
    }

    private void skywalk(Waypoint start, Waypoint end, int halfWidth) {
        int steps = Math.max(Math.abs(end.x() - start.x()), Math.abs(end.z() - start.z()));
        boolean acrossX = Math.abs(end.z() - start.z()) >= Math.abs(end.x() - start.x());
        for (int step = 0; step <= steps; step++) {
            double t = step / (double) Math.max(1, steps);
            int x = lerp(start.x(), end.x(), t);
            int z = lerp(start.z(), end.z(), t);
            int y = lerp(start.y(), end.y(), t);
            double delta = 1.0 / Math.max(1, steps);
            int previous = lerp(start.y(), end.y(), Math.max(0.0, t - delta));
            int next = lerp(start.y(), end.y(), Math.min(1.0, t + delta));
            String direction = acrossX
                    ? (start.z() < end.z() ? "south" : "north")
                    : (start.x() < end.x() ? "east" : "west");
            if (y > next && y <= previous) {
                direction = switch (direction) {
                    case "south" -> "north";
                    case "north" -> "south";
                    case "east" -> "west";
                    default -> "east";
                };
            }
            for (int shift = -halfWidth; shift <= halfWidth; shift++) {
                int px = x + (acrossX ? shift : 0);
                int pz = z + (acrossX ? 0 : shift);
                int ceiling = Math.max(y + 4, sink.ground(px, pz) + 5);
                fillColumn(px, pz, y + 1, ceiling, AIR);
                put(px, y - 1, pz, "tuff_bricks");
                put(px, y, pz, y > previous || y > next
                        ? stair("polished_tuff_stairs", direction) : "polished_tuff");
                if (Math.abs(shift) == halfWidth && step > 3 && step < steps - 3) {
                    put(px, y + 1, pz, "tuff_bricks");
                    if (step % 16 == 0) {
                        put(px, y + 2, pz, LIGHT);
                    }
                }
            }
            if (step % 13 == 8) {
                fillColumn(x, z, y - Math.min(9, 2 + step / 4), y - 2, "tuff_bricks");
            }
        }
    }

    private void octagonalTurret(int x, int z, int floor) {
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                int r = Math.abs(dx) + Math.abs(dz) + Math.max(Math.abs(dx), Math.abs(dz));
                if (r >= 19 && r <= 22) {
                    if (Math.floorMod(dx + 2 * dz, 6) <= 2) {
                        fillColumn(x + dx, z + dz, floor, floor + 7, "calcite");
                    }
                    put(x + dx, floor + 8, z + dz, "purpur_pillar");
                }
                if (r <= 22) {
                    int roof = floor + 9 + (22 - r) / 3;
                    put(x + dx, roof, z + dz, "purpur_block");
                }
            }
        }
        // A sculpted bell hangs under the cupola above the public upper gallery.
        fillColumn(x, z, floor + 5, floor + 16, CHAIN);
        box(x - 1, floor + 4, z - 1, x + 1, floor + 5, z + 1, "gold_block");
        box(x - 2, floor + 3, z - 2, x + 2, floor + 3, z + 2, "raw_gold_block");
        put(x, floor + 2, z, "lightning_rod[facing=down,powered=false,waterlogged=false]");
        put(x, floor + 17, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
    }

    private void arena() {
        int cx = 4380;
        int cz = 345;
        int floor = 106;
        int rx = 50;
        int rz = 43;
        for (int dx = -rx - 2; dx <= rx + 2; dx++) {
            for (int dz = -rz - 2; dz <= rz + 2; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                double norm = Math.hypot(dx / (double) rx, dz / (double) rz);
                if (norm > 1.04) {
                    continue;
                }
                double theta = Math.atan2(dz / (double) rz, dx / (double) rx);
                boolean entry = arenaEntry(theta);
                prepareColumn(x, z, floor, 22, norm < 0.59 ? "smooth_sandstone" : "polished_diorite");
                if (norm < 0.59) {
                    put(x, floor, z, norm > 0.55 ? "chiseled_sandstone" : "sand");
                    arenaAisle(x, z, floor, norm, theta, entry);
                } else if (norm < 0.93 && !entry) {
                    arenaSeating(x, z, floor, norm, theta);
                }
                if (norm >= 0.93 && norm <= 1.0) {
                    arenaFacade(x, z, floor, theta, entry);
                }
                if (norm > 0.98 && norm <= 1.04 && !entry) {
                    put(x, floor + 17, z, "smooth_quartz");
                }
            }
        }
        for (int index = 0; index < 16; index++) {
            double angle = (index + 0.5) * Math.PI / 8;
            if (arenaEntry(angle)) {
                continue;
            }
            int vx = cx + (int) Math.round(Math.cos(angle) * 39);
            int vz = cz + (int) Math.round(Math.sin(angle) * 34);
            box(vx - 1, floor + 1, vz - 1, vx + 1, floor + 1, vz + 1, "cut_sandstone");
            put(vx, floor + 2, vz, LIGHT);
        }
        // The southwest approach uses the same axis as route H at the last wall crossing.
        for (int dx : new int[] {-16, 16}) {
            postLamp(cx + dx, floor, cz, "smooth_sandstone");
        }
    }

    private void arenaSeating(int x, int z, int floor, double norm, double theta) {
        int tier = (int) ((norm - 0.59) * 25);
        int y = floor + 3 + tier;
        double spoke = Math.abs(theta - Math.rint(theta / (Math.PI / 4)) * Math.PI / 4);
        boolean aisle = spoke < 0.05;
        // Rows sit above a continuous undercroft with periodic masonry support bays.
        put(x, y, z, aisle ? STONE : tier % 2 == 0 ? "smooth_sandstone" : "cut_sandstone");
        put(x, y - 1, z, "smooth_sandstone");
        if ((Math.floorMod(x, 11) <= 1 && Math.floorMod(z, 12) <= 1) || (norm < 0.61 && !aisle)) {
            fillColumn(x, z, floor + 1, y - 2, "smooth_sandstone");
        }
    }

    private void arenaAisle(int x, int z, int floor, double norm, double theta, boolean entry) {
        double spoke = Math.abs(theta - Math.rint(theta / (Math.PI / 4)) * Math.PI / 4);
        if (entry || spoke >= 0.055 || norm < 0.52) {
            return;
        }
        int step = Math.min(2, 1 + (int) ((norm - 0.52) * 27));
        boolean eastWest = Math.abs(Math.cos(theta)) >= Math.abs(Math.sin(theta));
        String facing = eastWest ? (Math.cos(theta) >= 0 ? "east" : "west")
                : (Math.sin(theta) >= 0 ? "south" : "north");
        fillColumn(x, z, floor + 1, floor + step - 1, "smooth_sandstone");
        put(x, floor + step, z, stair("sandstone_stairs", facing));
    }

    private void arenaFacade(int x, int z, int floor, double theta, boolean entry) {
        double nearestPier = Math.abs(theta - Math.rint(theta / (Math.PI / 13)) * Math.PI / 13);
        for (int dy = 1; dy <= 16; dy++) {
            int storey = (dy - 1) % 8 + 1;
            double archHalfWidth = storey == 7 ? 0.028 : storey == 6 ? 0.054 : 0.085;
            boolean trim = storey == 8 || storey == 1 && dy > 8;
            if (entry && dy <= 7) {
                continue;
            }
            if (trim || nearestPier >= archHalfWidth) {
                put(x, floor + dy, z, trim || nearestPier > 0.103 ? "smooth_quartz" : "smooth_sandstone");
            }
        }
    }

    private static boolean arenaEntry(double theta) {
        return angleDistance(theta, 2.66) < 0.15
                || angleDistance(theta, 0.09) < 0.10
                || angleDistance(theta, -Math.PI / 2) < 0.10
                || angleDistance(theta, Math.PI / 2) < 0.11;
    }

    private static double angleDistance(double first, double second) {
        return Math.abs(Math.IEEEremainder(first - second, 2 * Math.PI));
    }

    private void hall(Rect plan, int floor, Palette palette, int storeys,
                      boolean gable, Furnishing role, Side front) {
        int rise = role == Furnishing.WATCH ? 7 : role == Furnishing.BELL ? 9 : 8;
        int top = floor + storeys * rise;
        box(plan.x0() + 1, floor + 1, plan.z0() + 1, plan.x1() - 1, top - 1, plan.z1() - 1, AIR);
        for (int level = 0; level < storeys; level++) {
            int y = floor + level * rise;
            patternedFloor(plan, y, palette);
            facade(plan, y, rise, palette);
            furnish(plan, y, level, palette, role, front);
        }
        if (gable) {
            gable(plan, top, palette);
        } else {
            flatRoof(plan, top, palette);
        }
        opening(plan, floor, front, role == Furnishing.KEEP || role == Furnishing.CIVIC ? 5 : 3, 4);
        int stairX = plan.x0() + 2;
        for (int level = 0; level < storeys - 1; level++) {
            int stairY = floor + level * rise;
            stairsUpZ(stairX, plan.z1() - 2, stairY, rise, 2, -1, "spruce_stairs");
        }
        if (!gable) {
            stairsUpZ(stairX, plan.z1() - 2, top - rise, rise, 2, -1, "spruce_stairs");
        }
    }

    private void patternedFloor(Rect plan, int floor, Palette palette) {
        for (int x = plan.x0(); x <= plan.x1(); x++) {
            for (int z = plan.z0(); z <= plan.z1(); z++) {
                boolean border = x <= plan.x0() + 1 || x >= plan.x1() - 1
                        || z <= plan.z0() + 1 || z >= plan.z1() - 1;
                String material = border ? palette.trim() : palette.floor();
                if (!border && Math.floorMod(x + z, 13) == 0) {
                    material = palette.wall();
                }
                put(x, floor, z, material);
            }
        }
    }

    private void facade(Rect plan, int floor, int rise, Palette palette) {
        for (int x = plan.x0(); x <= plan.x1(); x++) {
            int fromCorner = Math.min(x - plan.x0(), plan.x1() - x);
            facadeColumn(x, plan.z0(), floor, rise, fromCorner, palette);
            facadeColumn(x, plan.z1(), floor, rise, fromCorner, palette);
        }
        for (int z = plan.z0(); z <= plan.z1(); z++) {
            int fromCorner = Math.min(z - plan.z0(), plan.z1() - z);
            facadeColumn(plan.x0(), z, floor, rise, fromCorner, palette);
            facadeColumn(plan.x1(), z, floor, rise, fromCorner, palette);
        }
    }

    private void facadeColumn(int x, int z, int floor, int rise, int fromCorner, Palette palette) {
        for (int step = 1; step < rise; step++) {
            int bay = fromCorner % 8;
            boolean stile = bay == 0 || fromCorner == 1;
            boolean window = (bay >= 3 && bay <= 5 && step >= 3 && step <= rise - 3)
                    || bay == 4 && step == rise - 2;
            String block = stile || step == 1 || step == rise - 1 ? palette.trim()
                    : window ? palette.window() : palette.wall();
            put(x, floor + step, z, block);
        }
    }

    private void gable(Rect plan, int roofY, Palette palette) {
        int mid = plan.cx();
        for (int x = plan.x0() - 1; x <= plan.x1() + 1; x++) {
            int lift = Math.min(x - plan.x0() + 1, plan.x1() + 1 - x) / 2;
            int y = roofY + lift;
            String face = x < mid ? "east" : "west";
            for (int z = plan.z0() - 1; z <= plan.z1() + 1; z++) {
                put(x, y, z, x == mid ? palette.roof() : stair(palette.roofStairs(), face));
                if ((x >= plan.x0() && x <= plan.x1()) && (z == plan.z0() || z == plan.z1())) {
                    fillColumn(x, z, roofY - 1, y - 1, lift > 3 && (x + z) % 7 == 0
                            ? palette.window() : palette.wall());
                }
            }
        }
        stripZ(plan.z0() - 1, plan.z1() + 1, mid, roofY + (mid - plan.x0() + 1) / 2, palette.roof());
    }

    private void flatRoof(Rect plan, int roofY, Palette palette) {
        box(plan.x0(), roofY, plan.z0(), plan.x1(), roofY, plan.z1(), palette.roof());
        for (int x = plan.x0(); x <= plan.x1(); x++) {
            int cap = Math.floorMod(x, 4) <= 1 ? 2 : 1;
            fillColumn(x, plan.z0(), roofY + 1, roofY + cap, palette.trim());
            fillColumn(x, plan.z1(), roofY + 1, roofY + cap, palette.trim());
        }
        for (int z = plan.z0(); z <= plan.z1(); z++) {
            int cap = Math.floorMod(z, 4) <= 1 ? 2 : 1;
            fillColumn(plan.x0(), z, roofY + 1, roofY + cap, palette.trim());
            fillColumn(plan.x1(), z, roofY + 1, roofY + cap, palette.trim());
        }
        for (int x : new int[] {plan.x0() + 3, plan.x1() - 3}) {
            for (int z : new int[] {plan.z0() + 3, plan.z1() - 3}) {
                put(x, roofY + 1, z, LIGHT);
            }
        }
    }

    private void furnish(Rect plan, int y, int level, Palette palette, Furnishing role, Side front) {
        int x = plan.cx();
        int z = plan.cz();
        boolean wide = plan.x1() - plan.x0() > 20;
        boolean deep = plan.z1() - plan.z0() > 20;
        if (role == Furnishing.KEEP && level == 0 && wide && deep) {
            audienceChamber(plan, y, palette);
        } else if (role == Furnishing.CIVIC && level == 0 && wide) {
            meetingChamber(plan, y, palette);
        } else if (role == Furnishing.WAREHOUSE || role == Furnishing.ARMORY) {
            storage(plan, y, palette, role == Furnishing.ARMORY);
        } else if (role == Furnishing.ARCHIVE || role == Furnishing.KEEP && level == 1
                || role == Furnishing.CIVIC && level >= 1 || role == Furnishing.BELL && level == 1) {
            archive(plan, y, palette);
        } else if (role == Furnishing.MARKET || role == Furnishing.WORKSHOP) {
            workshop(plan, y, role == Furnishing.MARKET, level);
        } else if (wide && deep && (role == Furnishing.KEEP || role == Furnishing.GUEST)) {
            lodging(plan, y, palette);
        } else {
            guestRoom(plan, y, role, level, front);
        }
        if (wide && deep) {
            for (int dx : new int[] {-7, 7}) {
                hangingLamp(x + dx, y + 5, y + 7, z);
            }
        } else {
            hangingLamp(x, y + 5, y + 6, z);
        }
    }

    private void audienceChamber(Rect plan, int y, Palette palette) {
        int x = plan.cx();
        for (int z = plan.z0() + 7; z <= plan.z1() - 6; z++) {
            put(x, y + 1, z, "red_carpet");
            put(x - 1, y + 1, z, "red_carpet");
            put(x + 1, y + 1, z, "red_carpet");
            if (z % 5 == 0) {
                stripX(x - 14, x - 5, y + 1, z, stair("dark_oak_stairs", "north"));
                stripX(x + 5, x + 14, y + 1, z, stair("dark_oak_stairs", "north"));
            }
        }
        for (int dx : new int[] {-17, 17}) {
            for (int z = plan.z0() + 8; z <= plan.z1() - 7; z += 7) {
                fillColumn(x + dx, z, y + 1, y + 7, palette.trim());
            }
        }
        box(x - 5, y + 1, plan.z0() + 3, x + 5, y + 1, plan.z0() + 6, palette.trim());
        stripX(x - 3, x + 3, y + 2, plan.z0() + 4, stair("dark_oak_stairs", "south"));
        put(x, y + 3, plan.z0() + 3, "gold_block");
    }

    private void meetingChamber(Rect plan, int y, Palette palette) {
        int x = plan.cx();
        int z = plan.cz();
        box(x - 7, y + 1, z - 2, x + 7, y + 1, z + 2, "stripped_dark_oak_wood");
        for (int dx = -6; dx <= 6; dx += 3) {
            put(x + dx, y + 1, z - 4, stair("birch_stairs", "south"));
            put(x + dx, y + 1, z + 4, stair("birch_stairs", "north"));
        }
        for (int dx = -9; dx <= 9; dx += 9) {
            planter(x + dx, y, plan.z0() + 3, palette.trim(), "flowering_azalea");
        }
    }

    private void storage(Rect plan, int y, Palette palette, boolean armory) {
        for (int z = plan.z0() + 3; z <= plan.z1() - 3; z += 4) {
            if (Math.abs(z - plan.cz()) < 3) {
                continue;
            }
            box(plan.x1() - 4, y + 1, z, plan.x1() - 2, y + 2, z + 1, "stripped_spruce_wood");
            put(plan.x1() - 3, y + 3, z, armory ? "grindstone[face=floor,facing=east]" : "hay_block");
            if (plan.x1() - plan.x0() >= 16) {
                box(plan.cx() - 1, y + 1, z, plan.cx() + 1, y + 1, z + 1, palette.floor());
                put(plan.cx(), y + 2, z, armory ? "anvil[facing=north]" : "melon");
            }
        }
    }

    private void archive(Rect plan, int y, Palette palette) {
        for (int z = plan.z0() + 3; z <= plan.z1() - 3; z += 4) {
            if (Math.abs(z - plan.cz()) < 3) {
                continue;
            }
            box(plan.x1() - 2, y + 1, z, plan.x1() - 2, y + 3, z + 2, "bookshelf");
        }
        int x = plan.cx();
        int z = plan.cz();
        box(x, y + 1, z - 2, x + 2, y + 1, z + 2, palette.floor());
        put(x + 1, y + 2, z, "flower_pot");
        put(x - 1, y + 1, z, stair("birch_stairs", "east"));
        put(x + 3, y + 1, z, stair("birch_stairs", "west"));
        if (plan.x1() - plan.x0() >= 28 && plan.z1() - plan.z0() >= 25) {
            for (int dx : new int[] {-7, 8}) {
                for (int dz : new int[] {-7, 7}) {
                    box(x + dx, y + 1, z + dz - 3, x + dx + 1, y + 3, z + dz + 3, "bookshelf");
                    put(x + dx, y + 4, z + dz, LIGHT);
                }
            }
            for (int dz : new int[] {-9, 9}) {
                box(x - 2, y + 1, z + dz - 1, x + 2, y + 1, z + dz + 1, "stripped_dark_oak_wood");
                put(x, y + 2, z + dz, "bookshelf");
            }
        }
    }

    private void workshop(Rect plan, int y, boolean market, int level) {
        for (int x = plan.x0() + 5; x <= plan.x1() - 3; x += 4) {
            int z = plan.z0() + 3;
            put(x, y + 1, z, market ? "spruce_planks" : "crafting_table");
            put(x, y + 2, z, market && level == 0 ? "potted_poppy" : "flower_pot");
        }
        for (int z = plan.z0() + 8; z <= plan.z1() - 4; z += 5) {
            put(plan.x1() - 2, y + 1, z, "smithing_table");
            put(plan.x1() - 3, y + 1, z, "cartography_table");
        }
    }

    private void lodging(Rect plan, int y, Palette palette) {
        int x = plan.cx();
        for (int z = plan.z0() + 3; z + 6 <= plan.z1() - 2; z += 8) {
            for (int sign : new int[] {-1, 1}) {
                int wallX = x + sign * 4;
                int outerX = sign < 0 ? plan.x0() + 5 : plan.x1() - 1;
                int innerEdge = Math.min(wallX, outerX);
                int outerEdge = Math.max(wallX, outerX);
                box(innerEdge, y + 1, z, outerEdge, y + 3, z, palette.wall());
                fillColumn(wallX, z + 1, y + 1, y + 3, palette.trim());
                fillColumn(wallX, z + 5, y + 1, y + 3, palette.trim());
                fillColumn(wallX, z + 6, y + 1, y + 3, palette.wall());

                int bedX = sign < 0 ? outerX + 1 : outerX - 1;
                box(bedX, y + 1, z + 2, bedX, y + 1, z + 3, "stripped_spruce_wood");
                put(bedX, y + 2, z + 2, "white_carpet");
                put(bedX, y + 2, z + 3, "light_blue_carpet");
                put(bedX, y + 1, z + 5, "bookshelf");
                put(bedX, y + 2, z + 5, LIGHT);
                put(wallX - sign * 2, y + 1, z + 3, "blue_carpet");
            }
        }
    }

    private void guestRoom(Rect plan, int y, Furnishing role, int level, Side front) {
        int z = plan.cz();
        int x = plan.cx();
        if (role == Furnishing.BELL && level == 3) {
            put(x, y + 1, z + 3, "red_carpet");
            postLamp(x + 4, y, z - 2, "calcite");
            postLamp(x - 1, y, z - 2, "calcite");
            return;
        }
        for (int zz : new int[] {plan.z0() + 3, plan.z1() - 3}) {
            if (front == Side.EAST && Math.abs(zz - z) < 3) {
                continue;
            }
            put(plan.x1() - 2, y + 1, zz, "stripped_spruce_wood");
            put(plan.x1() - 2, y + 2, zz, "white_carpet");
            put(plan.x1() - 3, y + 1, zz, stair("spruce_stairs", "east"));
        }
        if (plan.x1() - plan.x0() > 16) {
            put(x + 1, y + 1, z + 3, stair("dark_oak_stairs", "north"));
            put(x + 3, y + 1, z + 3, stair("dark_oak_stairs", "north"));
            put(x + 2, y + 1, z + 1, "stripped_oak_wood");
        }
    }

    private void opening(Rect plan, int floor, Side side, int width, int height) {
        int half = width / 2;
        for (int offset = -half; offset <= half; offset++) {
            int top = Math.abs(offset) == half ? height - 1 : height;
            if (side == Side.NORTH || side == Side.SOUTH) {
                int z = side == Side.NORTH ? plan.z0() : plan.z1();
                fillColumn(plan.cx() + offset, z, floor + 1, floor + top, AIR);
            } else {
                int x = side == Side.WEST ? plan.x0() : plan.x1();
                fillColumn(x, plan.cz() + offset, floor + 1, floor + top, AIR);
            }
        }
    }

    private void stairsUpZ(int x, int z, int floor, int rise, int width, int sign, String block) {
        String facing = sign > 0 ? "south" : "north";
        for (int i = 1; i <= rise; i++) {
            int stepZ = z + sign * i;
            for (int dx = 0; dx < width; dx++) {
                fillColumn(x + dx, stepZ, floor + i + 1, floor + i + 3, AIR);
                put(x + dx, floor + i - 1, stepZ, "spruce_planks");
                put(x + dx, floor + i, stepZ, stair(block, facing));
            }
        }
    }

    private void stairsUpX(int x, int z, int floor, int rise, int width, int sign, String block) {
        String facing = sign > 0 ? "east" : "west";
        for (int i = 1; i <= rise; i++) {
            for (int dz = 0; dz < width; dz++) {
                int stepX = x + sign * i;
                fillColumn(stepX, z + dz, floor + i + 1, floor + i + 3, AIR);
                put(stepX, floor + i - 1, z + dz, STONE);
                put(stepX, floor + i, z + dz, stair(block, facing));
            }
        }
    }

    private void lookoutBalcony(Rect plan, int floor, int entranceZ, String trim) {
        box(plan.x0(), floor, plan.z0(), plan.x1(), floor, plan.z1(), trim);
        stripX(plan.x0(), plan.x1(), floor + 1, plan.z0(), trim);
        stripX(plan.x0(), plan.x1(), floor + 1, plan.z1(), trim);
        stripZ(plan.z0(), plan.z1(), plan.x1(), floor + 1, trim);
        postLamp(plan.x1() - 2, floor, plan.z0() + 2, trim);
        postLamp(plan.x1() - 2, floor, plan.z1() - 2, trim);
        put(plan.x0(), floor + 1, entranceZ, AIR);
    }

    private void basin(int x, int z, int y, int radius, String rim, String centerpiece) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > radius + 0.35) {
                    continue;
                }
                put(x + dx, y - 1, z + dz, rim);
                if (distance >= radius - 1) {
                    put(x + dx, y, z + dz, rim);
                    put(x + dx, y + 1, z + dz, rim);
                } else {
                    put(x + dx, y, z + dz, "water[level=0]");
                }
            }
        }
        fillColumn(x, z, y, y + 2, rim);
        put(x, y + 3, z, centerpiece);
    }

    private void planter(int x, int y, int z, String block, String plant) {
        put(x - 1, y + 1, z, block);
        put(x + 1, y + 1, z, block);
        put(x, y + 1, z - 1, block);
        put(x, y + 1, z + 1, block);
        put(x, y + 1, z, "rooted_dirt");
        put(x, y + 2, z, plant);
    }

    private void postLamp(int x, int y, int z, String post) {
        fillColumn(x, z, y + 1, y + 2, post);
        put(x, y + 3, z, LIGHT);
    }

    private void hangingLamp(int x, int y, int ceiling, int z) {
        fillColumn(x, z, y + 1, ceiling, CHAIN);
        put(x, y, z, "lantern[hanging=true,waterlogged=false]");
    }

    private void terrace(Rect area, int floor, int clearHeight, String material) {
        for (int x = area.x0(); x <= area.x1(); x++) {
            for (int z = area.z0(); z <= area.z1(); z++) {
                prepareColumn(x, z, floor, clearHeight, material);
            }
        }
    }

    private void prepareColumn(int x, int z, int floor, int clearHeight, String material) {
        int surface = sink.ground(x, z);
        fillColumn(x, z, Math.min(floor - 2, surface + 1), floor - 1, "stone");
        put(x, floor, z, material);
        fillColumn(x, z, floor + 1, Math.max(floor + clearHeight, surface + 5), AIR);
    }

    private void radialAvenue(Rect road, int floor, String material) {
        box(road.x0(), floor, road.z0(), road.x1(), floor, road.z1(), material);
        box(road.x0(), floor + 1, road.z0(), road.x1(), floor + 3, road.z1(), AIR);
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                fillColumn(x, z, y0, y1, block);
            }
        }
    }

    private void stripX(int x0, int x1, int y, int z, String material) {
        for (int x = x0; x <= x1; x++) {
            put(x, y, z, material);
        }
    }

    private void stripZ(int z0, int z1, int x, int y, String material) {
        for (int z = z0; z <= z1; z++) {
            put(x, y, z, material);
        }
    }

    private void fillColumn(int x, int z, int bottom, int top, String block) {
        String namespaced = blockStates.computeIfAbsent(block, name -> "minecraft:" + name);
        for (int y = bottom; y <= top; y++) {
            sink.set(x, y, z, namespaced);
        }
    }

    private void put(int x, int y, int z, String block) {
        sink.set(x, y, z, blockStates.computeIfAbsent(block, name -> "minecraft:" + name));
    }

    private static String stair(String block, String facing) {
        return block + "[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
    }

    private static int lerp(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }

    private enum Side { NORTH, EAST, SOUTH, WEST }

    private enum Furnishing { KEEP, CIVIC, GUEST, WATCH, ARCHIVE, ARMORY, MARKET, WORKSHOP, WAREHOUSE, BELL }

    private record Rect(int x0, int z0, int x1, int z1) {
        int cx() { return (x0 + x1) >> 1; }
        int cz() { return (z0 + z1) >> 1; }
    }

    private record Palette(String wall, String trim, String floor, String window, String roof, String roofStairs) {
    }

    private record Waypoint(int x, int y, int z) {
    }
}
