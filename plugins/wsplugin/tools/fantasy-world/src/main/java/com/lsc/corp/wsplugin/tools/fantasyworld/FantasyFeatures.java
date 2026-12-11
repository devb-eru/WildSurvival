package com.lsc.corp.wsplugin.tools.fantasyworld;

import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyAnvil.Blocks;
import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyAnvil.Chunk;
import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyAnvil.Creature;
import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyTerrain.Column;
import com.lsc.corp.wsplugin.tools.fantasyworld.FantasyTerrain.Zone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class FantasyFeatures implements FantasyStructures.Sink {
    private static final int OFFSET = -FantasyTerrain.MIN_Y;
    private static final short AIR = 0;
    private static final int[][] TREE_SITES = {
        {-19,-17},{-25,-5},{-25,11},{-14,25},{3,27},{15,26},{22,-12},{-13,-30},{-31,-13}
    };
    private static final int[][] CAVES = {
        {-2160,2400,1,0,115}, {1670,-1480,-1,0,101}, {-3190,-2210,0,-1,83},
        {-2670,-1550,0,1,82}, {-2370,740,0,-1,77}, {-120,224,1,0,75},
        {1250,2540,0,-1,84}, {2920,-1940,-1,0,88}, {1340,-3180,0,1,83},
        {620,729,-1,0,94}, {-2970,3000,1,0,78}, {2520,1530,-1,0,83}
    };

    private record Soil(short top, short subsurface, short stone) {}

    private static final class Edits {
        int size;
        int[] positions = new int[64];
        short[] materials = new short[64];

        void append(int position, short material) {
            if (size == positions.length) {
                positions = Arrays.copyOf(positions, size * 2);
                materials = Arrays.copyOf(materials, size * 2);
            }
            positions[size] = position;
            materials[size++] = material;
        }

        void apply(Chunk chunk) {
            for (int i = 0; i < size; i++) {
                int position = positions[i];
                chunk.setStructure(position & 15, (position >> 8) - OFFSET, position >> 4 & 15, materials[i]);
            }
        }
    }

    final Blocks blocks = new Blocks();
    private final FantasyTerrain terrain;
    private final Map<Long, Edits> patches = new HashMap<>();
    private final Map<Long, List<Creature>> livestock = new HashMap<>();
    private final Soil[] soils = new Soil[Zone.values().length];
    private final short bedrock = blocks.id("bedrock");
    private final short deepslate = blocks.id("deepslate");
    private final short stone = blocks.id("stone");
    private final short water = blocks.id("water[level=0]");
    private final short gravel = blocks.id("gravel");
    private final short sand = blocks.id("sand");
    private final short calcite = blocks.id("calcite");
    private final short moss = blocks.id("moss_block");
    private final short amethyst = blocks.id("amethyst_block");
    private final short grass = blocks.id("grass_block");
    private final short tuff = blocks.id("tuff");
    private final short basalt = blocks.id("basalt");
    private final short andesite = blocks.id("andesite");
    private final short brick = blocks.id("stone_bricks");
    private final short road = blocks.id("coarse_dirt");
    private final short path = blocks.id("dirt_path");
    private final short plaster = blocks.id("smooth_stone");
    private final short deck = blocks.id("stone_bricks");
    private final short trim = blocks.id("polished_andesite");
    private final short rail = blocks.id("stone_brick_wall");
    private final short oak = blocks.id("oak_log[axis=y]");
    private final short spruce = blocks.id("spruce_log[axis=y]");
    private final short oakLeaves = blocks.id("oak_leaves[distance=1,persistent=true,waterlogged=false]");
    private final short spruceLeaves = blocks.id("spruce_leaves[distance=1,persistent=true,waterlogged=false]");
    private final short[] herbs = ids("short_grass", "short_grass", "fern", "poppy", "azure_bluet", "cornflower");
    private final short[] ores = ids("coal_ore", "copper_ore", "iron_ore", "gold_ore",
            "deepslate_redstone_ore", "deepslate_lapis_ore", "deepslate_diamond_ore", "deepslate_iron_ore");

    FantasyFeatures(FantasyLayout layout, FantasyTerrain terrain) {
        this.terrain = terrain;
        soil(Zone.OCEAN, "gravel", "sand", "stone");
        soil(Zone.BEACH, "gravel", "sand", "stone");
        soil(Zone.PINES, "podzol", "dirt", "stone");
        soil(Zone.GORGE, "grass_block", "dirt", "stone");
        soil(Zone.WHITE, "calcite", "calcite", "calcite");
        soil(Zone.UPLAND, "grass_block", "dirt", "stone");
        soil(Zone.GRASS, "grass_block", "dirt", "stone");
        soil(Zone.NEEDLES, "grass_block", "coarse_dirt", "stone");
        soil(Zone.RIFT, "tuff", "cobbled_deepslate", "stone");
        soil(Zone.MARSH, "grass_block", "mud", "stone");
        soil(Zone.DRY_SLOPE, "coarse_dirt", "terracotta", "stone");
        soil(Zone.PORT, "grass_block", "dirt", "stone");
        soil(Zone.ISLAND, "grass_block", "dirt", "stone");
        soil(Zone.LAKE, "gravel", "clay", "stone");

        for (int[] spec : CAVES) cave(spec);
        preplaceResources(layout);
        fallingWater();
        riverWreck();
        FantasyStructures.build(this);
        System.out.printf("Authored overlays in %,d chunks, with %,d livestock chunks%n", patches.size(), livestock.size());
    }

    private short[] ids(String... names) {
        short[] result = new short[names.length];
        for (int i = 0; i < names.length; i++) result[i] = blocks.id(names[i]);
        return result;
    }

    private void soil(Zone zone, String top, String below, String rock) {
        soils[zone.ordinal()] = new Soil(blocks.id(top), blocks.id(below), blocks.id(rock));
    }

    @Override public int ground(int x, int z) { return terrain.ground(x, z); }

    @Override public void set(int x, int y, int z, String blockState) {
        if (y < FantasyTerrain.MIN_Y || y > FantasyTerrain.MAX_Y) {
            throw new IllegalArgumentException("Feature block outside the height limit: " + y + " at " + x + "," + z);
        }
        long key = key(x >> 4, z >> 4);
        patches.computeIfAbsent(key, unused -> new Edits()).append(((y + OFFSET) << 8) | ((z & 15) << 4) | (x & 15),
                blocks.id(blockState));
    }

    private void preplaceResources(FantasyLayout layout) {
        for (int i = 0; i < layout.spawns.size(); i++) starter(layout.spawns.get(i), i);
        wetland(2050, 990);
        exposedVein(-2500,-1770,"copper_ore");
        exposedVein(1690,-2110,"iron_ore");
        exposedVein(-2216,2398,"copper_ore");
        exposedVein(1832,-632,"coal_ore");
        exposedVein(1505,2366,"copper_ore");
        exposedVein(-2913,121,"iron_ore");
        // Surface-level freshwater and loose rock for the dry and foothill starts.
        spring(1092, -1686);
        spring(-3070, 255);
    }

    private void starter(FantasyLayout.Place start, int index) {
        int x = start.x(), z = start.z(), y = start.floor();
        for (int dz = -8; dz <= 8; dz++) {
            for (int dx = -8; dx <= 8; dx++) {
                int actual = ground(x + dx, z + dz);
                for (int offset = Math.min(y, actual); offset < y; offset++) set(x + dx, offset, z + dz, "stone");
                set(x + dx, y, z + dz, Math.abs(dx) <= 2 || Math.abs(dz) <= 2 ? "coarse_dirt" : "grass_block");
                for (int clear = y + 1; clear <= Math.max(y + 2, actual); clear++) set(x + dx, clear, z + dz, "air");
            }
        }
        for (int[] offset : TREE_SITES) {
            int tx = x + offset[0], tz = z + offset[1];
            Column at = terrain.column(tx, tz);
            if (at.road() || at.water() > at.surface() || Math.abs(y - at.surface()) > 8) continue;
            authoredTree(tx, at.surface(), tz, index == 0 || index == 5 ? "spruce" : "oak", index == 0 ? 8 : 7);
        }
        for (int shift = 15; shift <= 33; shift += 9) {
            int bx = x + shift, bz = z + 16;
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    if (Math.abs(dx) + Math.abs(dz) > 5) continue;
                    Column c = terrain.column(bx + dx, bz + dz);
                    if (!c.road() && c.water() < c.surface() && Math.abs(c.surface() - y) <= 8) {
                        set(bx + dx, c.surface(), bz + dz, "stone");
                        if (Math.abs(dx) + Math.abs(dz) < 3) set(bx + dx, c.surface() + 1, bz + dz, "cobblestone");
                    }
                }
            }
        }
        farm(x + 13, z - 17, y, index);
        // The shed is small enough to leave space for the field survey and is
        // open on its south side. Its loose webs are optional extra fiber.
        for (int dx = -2; dx <= 2; dx++) {
            int sx = x - 3 + dx, sz = z + 21;
            int floor = ground(sx, sz);
            set(sx, floor + 1, sz, "cobblestone");
            set(sx, floor + 2, sz, "cobweb");
            set(sx, floor + 3, sz, "spruce_planks");
        }
        for (int direction : new int[] {-1, 1}) {
            int px = x + direction * 7;
            int pz = z + 7;
            set(px, y + 1, pz, "oak_fence");
            set(px, y + 2, pz, "lantern[hanging=false,waterlogged=false]");
        }
    }

    private void farm(int x, int z, int floor, int index) {
        String[] animals = {"sheep","pig","chicken","cow","pig","sheep"};
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = -7; dx <= 7; dx++) {
                int px = x + dx, pz = z + dz;
                int actual = ground(px, pz);
                if (Math.abs(actual - floor) > 10 || terrain.column(px, pz).road()) continue;
                for (int y = Math.min(actual, floor); y <= floor - 1; y++) set(px, y, pz, "dirt");
                if (dx == -7 || dz == -6 || dz == 6 || dx == 7) {
                    set(px, floor, pz, "grass_block");
                    if (!(dz == 6 && Math.abs(dx) <= 1)) set(px, floor + 1, pz, "oak_fence");
                } else if (dx >= 0) {
                    set(px, floor, pz, dx == 3 ? "water[level=0]" : "farmland[moisture=7]");
                    if (dx != 3) set(px, floor + 1, pz, "wheat[age=7]");
                } else {
                    set(px, floor, pz, "grass_block");
                    for (int yy = floor + 1; yy <= Math.max(actual, floor + 2); yy++) set(px, yy, pz, "air");
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            int px = x - 5 + i % 2, pz = z - 3 + 2 * i;
            int y = Math.abs(ground(px, pz) - floor) <= 10 ? floor + 1 : ground(px, pz) + 1;
            livestock.computeIfAbsent(key(px >> 4, pz >> 4), unused -> new ArrayList<>())
                    .add(new Creature(animals[index], px, y, pz, index * 23 + i));
        }
    }

    private void authoredTree(int x, int y, int z, String species, int height) {
        for (int level = 1; level <= height; level++) set(x, y + level, z, species + "_log[axis=y]");
        for (int level = height - 3; level <= height + 1; level++) {
            int radius = level >= height ? 1 : 3;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if ((dx == 0 && dz == 0 && level <= height) || Math.abs(dx) + Math.abs(dz) > radius + 1) continue;
                    set(x + dx, y + level, z + dz, species + "_leaves[distance=1,persistent=true,waterlogged=false]");
                }
            }
        }
    }

    private void exposedVein(int x, int z, String material) {
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = -7; dx <= 7; dx++) {
                Column c = terrain.column(x + dx, z + dz);
                if (c.road() || c.water() > c.surface() || Math.abs(dx) + Math.abs(dz) > 9) continue;
                set(x + dx, c.surface(), z + dz, (dx + 2 * dz) % 4 == 0 ? material : "stone");
                if (Math.abs(dx) + Math.abs(dz) < 4) set(x + dx, c.surface() + 1, z + dz, material);
            }
        }
    }

    private void wetland(int x, int z) {
        for (int dz = -28; dz <= 28; dz++) {
            for (int dx = -31; dx <= 31; dx++) {
                double r = FantasyTerrain.square(dx / 28.0) + FantasyTerrain.square(dz / 24.0);
                if (r > 1 || terrain.column(x + dx, z + dz).road()) continue;
                int ground = terrain.ground(x + dx, z + dz);
                if (r < 0.72 && (Math.abs(dx) + Math.abs(dz)) % 8 != 0) {
                    set(x + dx, ground - 1, z + dz, "mud");
                    set(x + dx, ground, z + dz, "water[level=0]");
                    if ((dx + 3 * dz) % 17 == 0) set(x + dx, ground + 1, z + dz, "lily_pad");
                } else {
                    set(x + dx, ground, z + dz, "grass_block");
                    if ((dz - dx) % 13 == 0) set(x + dx, ground + 1, z + dz, "sugar_cane[age=0]");
                }
            }
        }
        // Two firm routes around the wetland pool leave a return route during
        // the moving fog and enough room to carry a rescued player.
        for (int dz = -32; dz <= 32; dz++) {
            for (int side : new int[] {-1, 1}) {
                for (int dx = -1; dx <= 1; dx++) {
                    wetlandPathColumn(x + side * 26 + dx, z + dz);
                }
            }
        }
        for (int dx = -26; dx <= 26; dx++) {
            for (int dz : new int[] {-32, -31, -30, 30, 31, 32}) wetlandPathColumn(x + dx, z + dz);
        }
    }

    private void wetlandPathColumn(int x, int z) {
        int floor = 71;
        for (int y = Math.min(ground(x,z), floor); y < floor; y++) set(x, y, z, "mud_bricks");
        set(x, floor, z, "spruce_planks");
        for (int y = floor + 1; y <= Math.max(ground(x,z), floor + 2); y++) set(x, y, z, "air");
    }

    private void fallingWater() {
        for (var drop : terrain.waterfalls) {
            int cx = drop.foot().x(), cz = drop.foot().z();
            for (int dz = -38; dz <= 38; dz++) {
                for (int dx = -38; dx <= 38; dx++) {
                    int x = cx + dx, z = cz + dz;
                    Column low = terrain.column(x, z);
                    if (low.water() < drop.low() || low.water() >= drop.high() - 2 || low.road()) continue;
                    int high = Math.max(
                            Math.max(terrain.column(x - 1,z).water(), terrain.column(x + 1,z).water()),
                            Math.max(terrain.column(x,z - 1).water(), terrain.column(x,z + 1).water()));
                    if (high - low.water() < 3) continue;
                    for (int y = low.water() + 1; y < high; y++) set(x, y, z, "water[level=8]");
                }
            }
        }
    }

    private void riverWreck() {
        int x = 2925, z = 1280;
        int floor = ground(x, z) + 1;
        for (int dx = -14; dx <= 14; dx++) {
            int beam = Math.min(5, 2 + (14 - Math.abs(dx)) / 4);
            for (int dz = -beam; dz <= beam; dz++) {
                if (dx > 1 && dx < 6 && dz > 0) continue;
                set(x + dx, floor, z + dz, "dark_oak_planks");
                if (Math.abs(dz) == beam && dx % 4 != 1) set(x + dx, floor + 1, z + dz, "stripped_spruce_log[axis=x]");
                if (Math.abs(dz) == beam && dx % 6 == 0) set(x + dx, floor + 2, z + dz, "dark_oak_stairs[facing=west,half=bottom,shape=straight,waterlogged=true]");
            }
        }
        for (int y = floor + 1; y <= floor + 6; y++) set(x - 7, y, z, "stripped_spruce_log[axis=y]");
        set(x + 6, floor + 1, z - 2, "raw_copper_block");
        set(x - 4, floor + 1, z + 2, "barrel[facing=up,open=false]");
        set(x - 5, floor + 1, z + 2, "oxidized_cut_copper");
    }

    private void spring(int x, int z) {
        int level = ground(x, z) - 1;
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = -6; dx <= 6; dx++) {
                if (dx * dx + dz * dz > 34 || terrain.column(x + dx, z + dz).road()) continue;
                int top = ground(x + dx, z + dz);
                for (int h = level + 1; h <= top + 1; h++) set(x + dx, h, z + dz, "air");
                set(x + dx, level - 1, z + dz, "clay");
                set(x + dx, level, z + dz, dx * dx + dz * dz < 21 ? "water[level=0]" : "moss_block");
            }
        }
    }

    private void cave(int[] spec) {
        int x = spec[0], z = spec[1], directionX = spec[2], directionZ = spec[3], length = spec[4];
        int top = ground(x, z) - 1;
        for (int step = 0; step < length; step++) {
            int side = (int) (Math.sin(step / 12.0) * Math.min(10, step / 5));
            int px = x + step * directionX + side * directionZ;
            int pz = z + step * directionZ + side * directionX;
            int level = top - step / 3;
            int room = step > 18 && step % 37 >= 12 && step % 37 <= 26 ? 5 : 3;
            for (int w = -room; w <= room; w++) {
                int xx = px + w * directionZ, zz = pz + w * directionX;
                Column natural = terrain.column(xx, zz);
                if (natural.road() && natural.surface() - level < 12) continue;
                set(xx, level, zz, step % 29 == 0 ? "tuff" : "stone");
                for (int yy = 1; yy <= (room == 5 ? 5 : 4); yy++) set(xx, level + yy, zz, "air");
                if (Math.abs(w) == room && step % 7 == 0) {
                    set(xx, level + 1, zz, step % 3 == 0 ? "iron_ore" : "copper_ore");
                }
            }
            if (step % 17 == 7) set(px + (room - 1) * directionZ, level + 1, pz + (room - 1) * directionX, "torch");
        }
    }

    Chunk build(int cx, int cz) {
        Chunk chunk = new Chunk(cx, cz, blocks);
        int originX = cx << 4, originZ = cz << 4;
        Column[] columns = new Column[256];
        int lowestSolid = FantasyTerrain.MAX_Y;
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                Column column = terrain.column(originX + dx, originZ + dz);
                columns[dz * 16 + dx] = column;
                lowestSolid = Math.min(lowestSolid, column.surface() - 5);
                if ((dx & 3) == 2 && (dz & 3) == 2) chunk.biomes[(dz >> 2) * 4 + (dx >> 2)] = column.zone().biome;
            }
        }
        int solidSections = Math.max(0, (lowestSolid + OFFSET + 1) >> 4);
        for (int i = 1; i < solidSections; i++) chunk.uniform(i, i < 4 ? deepslate : stone);
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                int x = originX + dx, z = originZ + dz;
                Column c = columns[dz * 16 + dx];
                fillColumn(chunk, c, dx, dz, x, z, solidSections);
            }
        }
        oreVeins(chunk, columns);
        foliage(chunk, columns);
        long address = key(cx, cz);
        Edits edits = patches.get(address);
        if (edits != null) edits.apply(chunk);
        List<Creature> herd = livestock.get(address);
        if (herd != null) chunk.entities.addAll(herd);
        return chunk;
    }

    private void fillColumn(Chunk chunk, Column c, int dx, int dz, int x, int z, int solidSections) {
        int surface = c.surface();
        long hash = FantasyTerrain.hash(x, z, 340);
        if (solidSections > 0) {
            for (int y = FantasyTerrain.MIN_Y; y < -48; y++) {
                chunk.set(dx, y, dz, y == FantasyTerrain.MIN_Y || (y < -60 && (hash >>> (y + 64) & 7) > y + 64) ? bedrock : deepslate);
            }
        }
        int from = solidSections > 0 ? FantasyTerrain.MIN_Y + 16 * solidSections : FantasyTerrain.MIN_Y;
        for (int y = from; y <= surface - 5; y++) {
            chunk.set(dx, y, dz, y == FantasyTerrain.MIN_Y ? bedrock : y < 0 ? deepslate : stone);
        }
        Soil soil = soils[c.zone().ordinal()];
        short top = soil.top(), subsurface = soil.subsurface(), rock = soil.stone();
        if (c.zone() == Zone.OCEAN && (hash & 7) < 3) top = sand;
        if (c.zone() == Zone.LAKE && (hash & 7) < 3) top = sand;
        if (c.zone() == Zone.WHITE) {
            if ((hash & 15) < 2) top = moss;
            rock = (hash & 15) <= 11 ? calcite : andesite;
        }
        if (c.zone() == Zone.RIFT) {
            if ((hash & 31) < 3) top = amethyst;
            rock = (hash & 3) >= 2 ? basalt : tuff;
        }
        if (c.zone() == Zone.NEEDLES && surface > 130) {
            top = (hash & 7) < 3 ? gravel : andesite;
            rock = andesite;
        }
        if (c.road() && c.bridge() == null) top = c.zone() == Zone.PORT || c.zone() == Zone.ISLAND ? plaster
                : (hash & 3) == 0 ? road : path;
        for (int y = Math.max(FantasyTerrain.MIN_Y + 1, surface - 4); y < surface - 1; y++) chunk.set(dx, y, dz, rock);
        chunk.set(dx, surface - 1, dz, subsurface);
        chunk.set(dx, surface, dz, top);
        for (int y = surface + 1; y <= c.water(); y++) chunk.set(dx, y, dz, water);
        if (c.bridge() != null) bridgeColumn(chunk, c, dx, dz, x, z);
        if (c.zone() == Zone.RIFT && !c.reserved() && !c.road() && c.water() < c.surface() && (hash & 255) == 1) {
            chunk.set(dx, surface + 1, dz, amethyst);
            if ((hash & 4095) == 1) chunk.set(dx, surface + 2, dz, amethyst);
        }
    }

    private void bridgeColumn(Chunk chunk, Column c, int dx, int dz, int x, int z) {
        var site = c.bridge();
        int floor = c.bridgeFloor();
        double longitudinal = site.position().distance(x, z);
        int baySize = site.course().equals("A") ? 22 : 12;
        double bay = longitudinal % baySize;
        double opening = Math.sin(Math.PI * bay / baySize);
        int bottom = Math.max(c.surface() + 1, Math.min(floor - 1, floor - (int) (2 + (1 - opening) * 19)));
        if (bay < 2.2 || bay > baySize - 2.2) bottom = c.surface() + 1;
        for (int yy = bottom; yy < floor; yy++) chunk.set(dx, yy, dz, yy == floor - 1 ? trim : brick);
        chunk.set(dx, floor, dz, deck);
        if (c.roadDistance() >= site.width() - 0.25 && longitudinal < site.span() - 3) {
            chunk.set(dx, floor + 1, dz, rail);
        }
    }

    private void oreVeins(Chunk chunk, Column[] columns) {
        for (int i = 0; i < ores.length; i++) {
            long bits = FantasyTerrain.hash(chunk.x, chunk.z, 17 + i);
            int dx = (int) (bits & 15), dz = (int) (bits >>> 4 & 15);
            int surface = columns[dz * 16 + dx].surface();
            int lo = i < 3 ? -4 : i == 3 ? -24 : -52;
            int hi = i < 3 ? Math.min(surface - 7, i == 0 ? 137 : 78) : i == 3 ? Math.min(29, surface - 7) : -4;
            if (hi <= lo) continue;
            int y = lo + FantasyTerrain.random(bits >>> 8, hi - lo);
            int length = i < 3 ? 8 : i == 6 ? 2 : 4;
            if (i == 6 && ((bits >>> 22) & 15) > 4) continue;
            for (int j = 0; j < length; j++) {
                long n = FantasyTerrain.hash(dx + j, dz + y, i + 64);
                dx = Math.clamp(dx + ((int) n & 3) - 1, 0, 15);
                dz = Math.clamp(dz + ((int) (n >>> 8) & 3) - 1, 0, 15);
                if (chunk.get(dx, y, dz) == stone || chunk.get(dx, y, dz) == deepslate) {
                    chunk.set(dx, y, dz, ores[i]);
                    chunk.set(dx, y - 1, dz, ores[i]);
                }
            }
        }
    }

    private void foliage(Chunk chunk, Column[] columns) {
        int x0 = chunk.x << 4, z0 = chunk.z << 4;
        for (int tz = Math.floorDiv(z0 - 5, 10); tz <= Math.floorDiv(z0 + 20, 10); tz++) {
            for (int tx = Math.floorDiv(x0 - 5, 10); tx <= Math.floorDiv(x0 + 20, 10); tx++) {
                long bits = FantasyTerrain.hash(tx, tz, 603);
                int x = tx * 10 + FantasyTerrain.random(bits, 9);
                int z = tz * 10 + FantasyTerrain.random(bits >>> 7, 9);
                if (x + 4 < x0 || z + 4 < z0 || x - 4 > x0 + 15 || z - 4 > z0 + 15) continue;
                Column c = x >= x0 && z >= z0 && x < x0 + 16 && z < z0 + 16
                        ? columns[(z - z0) * 16 + x - x0] : terrain.column(x, z);
                if (c.reserved() || c.roadDistance() < 6 || c.water() >= c.surface()) continue;
                int chance = switch (c.zone()) {
                    case PINES -> 67;
                    case GORGE, ISLAND -> 48;
                    case UPLAND -> 41;
                    case WHITE, NEEDLES -> 31;
                    case GRASS, MARSH -> 20;
                    case PORT, DRY_SLOPE -> 12;
                    default -> 0;
                };
                if (FantasyTerrain.random(bits >>> 18, 100) >= chance
                        || Math.max(Math.abs(terrain.ground(x - 3, z) - terrain.ground(x + 3, z)),
                        Math.abs(terrain.ground(x, z + 3) - terrain.ground(x, z - 3))) > 5) continue;
                boolean conifer = c.zone() == Zone.PINES || c.zone() == Zone.WHITE || c.zone() == Zone.NEEDLES
                        || c.zone() == Zone.UPLAND && (bits & 3) == 0;
                int height = conifer ? 8 + FantasyTerrain.random(bits >>> 25, 6) : 5 + FantasyTerrain.random(bits >>> 25, 4);
                stampTree(chunk, x - x0, c.surface(), z - z0, height, conifer);
            }
        }
        for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
            Column c = columns[dz * 16 + dx];
            if (c.reserved() || c.road() || c.water() >= c.surface()) continue;
            short top = chunk.get(dx, c.surface(), dz);
            if (top != grass && top != moss) continue;
            long bits = FantasyTerrain.hash(x0 + dx, z0 + dz, 932);
            if ((bits & 31) < 4 && chunk.get(dx, c.surface() + 1, dz) == AIR) {
                chunk.set(dx, c.surface() + 1, dz, herbs[FantasyTerrain.random(bits >>> 5, herbs.length)]);
            }
        }
    }

    private void stampTree(Chunk chunk, int x, int y, int z, int height, boolean conifer) {
        short log = conifer ? spruce : oak;
        short leaves = conifer ? spruceLeaves : oakLeaves;
        if (x >= 0 && x < 16 && z >= 0 && z < 16) {
            for (int h = 1; h <= height; h++) chunk.set(x, y + h, z, log);
        }
        for (int h = height - (conifer ? 6 : 3); h <= height + 1; h++) {
            int radius = conifer ? Math.clamp((height + 1 - h) / 2, 0, 3) : (h >= height ? 2 : 3);
            for (int dz = Math.max(-radius, -z); dz <= Math.min(radius, 15 - z); dz++) {
                for (int dx = Math.max(-radius, -x); dx <= Math.min(radius, 15 - x); dx++) {
                    if (Math.abs(dx) + Math.abs(dz) > radius + 1 || chunk.get(x + dx, y + h, z + dz) != AIR) continue;
                    chunk.set(x + dx, y + h, z + dz, leaves);
                }
            }
        }
    }

    private static long key(int x, int z) { return (long) x << 32 | (z & 0xffffffffL); }
}
