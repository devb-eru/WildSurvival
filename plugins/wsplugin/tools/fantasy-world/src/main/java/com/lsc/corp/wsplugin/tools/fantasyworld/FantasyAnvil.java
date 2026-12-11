package com.lsc.corp.wsplugin.tools.fantasyworld;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;

final class FantasyAnvil {
    static final int DATA_VERSION = 4903;
    static final int CHUNK_SIZE = 16;
    private static final int SECTION_VOLUME = 4096;
    private static final int SECTIONS = 24;
    private static final int SECTOR_SIZE = 4096;

    private FantasyAnvil() {}

    record State(String key, Map<String, String> properties, boolean fluid, boolean leaves, boolean solid, String entity) {}
    record Creature(String type, int x, int y, int z, int salt) {}

    static final class Blocks {
        private final List<State> states = new ArrayList<>();
        private final Map<String, Short> ids = new HashMap<>();

        Blocks() { id("air"); }

        short id(String raw) {
            String spec = raw.startsWith("minecraft:") ? raw.substring(10) : raw;
            Short known = ids.get(spec);
            if (known != null) return known;
            int propertyStart = spec.indexOf('[');
            String block = propertyStart < 0 ? spec : spec.substring(0, propertyStart);
            Map<String, String> properties = new TreeMap<>();
            if (propertyStart >= 0) {
                for (String part : spec.substring(propertyStart + 1, spec.length() - 1).split(",")) {
                    String[] parts = part.trim().split("=", 2);
                    properties.put(parts[0].trim(), parts[1].trim());
                }
            }
            String key = block.indexOf(':') >= 0 ? block : "minecraft:" + block;
            boolean leaves = block.endsWith("_leaves");
            boolean fluid = block.equals("water") || block.equals("lava") || "true".equals(properties.get("waterlogged"));
            boolean solid = !block.equals("air") && !block.equals("cave_air") && !block.equals("water") && !block.equals("lava")
                    && !block.endsWith("_tulip") && !block.endsWith("flower") && !block.endsWith("_grass")
                    && !block.endsWith("fern") && !block.endsWith("_sapling") && !block.endsWith("_bush")
                    && !List.of("poppy", "dandelion", "azure_bluet", "lily_pad", "moss_carpet", "wheat", "sugar_cane",
                    "cobweb", "torch", "wall_torch", "small_amethyst_bud", "medium_amethyst_bud", "amethyst_cluster").contains(block);
            String entity = switch (block) {
                case "chest", "trapped_chest" -> "chest";
                case "barrel", "furnace", "blast_furnace", "smoker", "brewing_stand", "lectern", "campfire",
                     "soul_campfire", "bell", "beacon", "ender_chest", "chiseled_bookshelf", "decorated_pot",
                     "jukebox", "enchanting_table", "loom", "spawner" -> block;
                case "skeleton_skull", "skeleton_wall_skull", "player_head", "player_wall_head", "dragon_head" -> "skull";
                default -> block.endsWith("_banner") ? "banner"
                        : block.endsWith("_hanging_sign") ? "hanging_sign"
                        : block.endsWith("_sign") ? "sign" : null;
            };
            if (block.equals("soul_campfire")) entity = "campfire";
            if (block.equals("loom")) entity = null;
            short index = (short) states.size();
            ids.put(spec, index);
            states.add(new State(key, properties, fluid, leaves, solid, entity));
            return index;
        }

        State state(short id) { return states.get(id); }
        int size() { return states.size(); }
    }

    static final class Chunk {
        final int x;
        final int z;
        final short[][] sections = new short[SECTIONS][];
        final short[] uniform = new short[SECTIONS];
        final String[] biomes = new String[16];
        final Map<Integer, String> blockEntities = new HashMap<>();
        final List<Creature> entities = new ArrayList<>();
        private final Blocks blocks;
        private int highest = 0;

        Chunk(int x, int z, Blocks blocks) {
            this.x = x;
            this.z = z;
            this.blocks = blocks;
        }

        void uniform(int section, short state) {
            if (sections[section] != null) throw new IllegalStateException("Cannot replace a filled section");
            uniform[section] = state;
            if (state != 0) highest = Math.max(highest, section);
        }

        short get(int dx, int y, int dz) {
            if (y < FantasyTerrain.MIN_Y || y > FantasyTerrain.MAX_Y) return 0;
            int dy = y - FantasyTerrain.MIN_Y;
            short[] data = sections[dy >> 4];
            return data == null ? uniform[dy >> 4] : data[((dy & 15) << 8) | (dz << 4) | dx];
        }

        void set(int dx, int y, int dz, short state) {
            int dy = y - FantasyTerrain.MIN_Y;
            if (dy < 0 || dy >= SECTIONS * 16) return;
            int section = dy >> 4;
            short[] data = sections[section];
            if (data == null) {
                if (uniform[section] == state) return;
                data = new short[SECTION_VOLUME];
                if (uniform[section] != 0) Arrays.fill(data, uniform[section]);
                sections[section] = data;
            }
            data[((dy & 15) << 8) | (dz << 4) | dx] = state;
            if (state != 0) highest = Math.max(highest, section);
        }

        void setStructure(int dx, int y, int dz, short state) {
            set(dx, y, dz, state);
            int pos = (y - FantasyTerrain.MIN_Y) << 8 | (dz << 4) | dx;
            String entity = blocks.state(state).entity();
            if (entity != null) blockEntities.put(pos, entity);
            else if (!blockEntities.isEmpty()) blockEntities.remove(pos);
        }
    }

    static final class Region implements Closeable {
        private final RandomAccessFile file;
        private final int[] locations = new int[1024];
        private int sector = 2;

        Region(Path path) throws IOException {
            file = new RandomAccessFile(path.toFile(), "rw");
            file.setLength(0);
            file.seek(8192);
        }

        void write(int x, int z, byte[] bytes) throws IOException {
            int sectors = (bytes.length + 5 + SECTOR_SIZE - 1) / SECTOR_SIZE;
            if (sectors >= 256) throw new IOException("Chunk is too large for the Anvil region");
            locations[(z & 31) * 32 + (x & 31)] = sector << 8 | sectors;
            file.writeInt(bytes.length + 1);
            file.writeByte(2);
            file.write(bytes);
            sector += sectors;
            file.seek((long) sector * SECTOR_SIZE);
        }

        @Override public void close() throws IOException {
            try {
                file.setLength((long) sector * SECTOR_SIZE);
                file.seek(0);
                for (int entry : locations) file.writeInt(entry);
                // The second header sector is reserved for timestamps. Zero records
                // indicate untouched chunks and keep generated files reproducible.
            } finally {
                file.close();
            }
        }
    }

    static final class Encoder implements Closeable {
        private final Deflater compressor = new Deflater(Deflater.BEST_SPEED);
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream(12288);
        private final int[] lookup;
        private final short[] palette;
        private final Blocks blocks;

        Encoder(Blocks blocks) {
            this.blocks = blocks;
            lookup = new int[blocks.size()];
            palette = new short[blocks.size()];
        }

        byte[] terrain(Chunk chunk) throws IOException {
            compressor.reset();
            bytes.reset();
            var stream = new DeflaterOutputStream(bytes, compressor, 8192);
            Nbt nbt = new Nbt(new DataOutputStream(stream));
            nbt.root();
            nbt.integer("DataVersion", DATA_VERSION);
            nbt.integer("xPos", chunk.x);
            nbt.integer("yPos", -4);
            nbt.integer("zPos", chunk.z);
            nbt.string("Status", "minecraft:full");
            nbt.longValue("InhabitedTime", 0);
            nbt.longValue("LastUpdate", 0);
            nbt.byteValue("isLightOn", 0);
            nbt.list("sections", 10, SECTIONS);
            List<String> biomePalette = List.copyOf(Arrays.stream(chunk.biomes).distinct().toList());
            long[] biomeData = biomePalette.size() == 1 ? null : pack(64, bits(biomePalette.size()),
                    i -> biomePalette.indexOf(chunk.biomes[i & 15]));
            for (int i = 0; i < SECTIONS; i++) {
                nbt.byteValue("Y", i - 4);
                blockStates(nbt, chunk.sections[i], chunk.uniform[i]);
                nbt.compound("biomes");
                nbt.list("palette", 8, biomePalette.size());
                for (String biome : biomePalette) nbt.rawString(biome);
                if (biomeData != null) nbt.longs("data", biomeData);
                nbt.end();
                nbt.end();
            }
            nbt.list("block_entities", 10, chunk.blockEntities.size());
            for (var entry : chunk.blockEntities.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                int index = entry.getKey();
                nbt.string("id", "minecraft:" + entry.getValue());
                nbt.integer("x", 16 * chunk.x + (index & 15));
                nbt.integer("y", FantasyTerrain.MIN_Y + (index >> 8));
                nbt.integer("z", 16 * chunk.z + (index >> 4 & 15));
                nbt.byteValue("keepPacked", 0);
                nbt.end();
            }
            nbt.list("block_ticks", 10, 0);
            nbt.list("fluid_ticks", 10, 0);
            nbt.list("PostProcessing", 9, SECTIONS);
            for (int i = 0; i < SECTIONS; i++) nbt.listPayload(2, 0);
            nbt.compound("structures");
            nbt.compound("References"); nbt.end();
            nbt.compound("starts"); nbt.end();
            nbt.end();
            heightmaps(nbt, chunk);
            nbt.end();
            stream.finish();
            return bytes.toByteArray();
        }

        byte[] entities(Chunk chunk) throws IOException {
            compressor.reset();
            bytes.reset();
            var stream = new DeflaterOutputStream(bytes, compressor, 8192);
            Nbt nbt = new Nbt(new DataOutputStream(stream));
            nbt.root();
            nbt.integer("DataVersion", DATA_VERSION);
            nbt.ints("Position", chunk.x, chunk.z);
            nbt.list("Entities", 10, chunk.entities.size());
            for (Creature animal : chunk.entities) {
                nbt.string("id", "minecraft:" + animal.type());
                nbt.doubleList("Pos", animal.x() + 0.5, animal.y(), animal.z() + 0.5);
                nbt.doubleList("Motion", 0, 0, 0);
                nbt.floatList("Rotation", (float) FantasyTerrain.random(
                        FantasyTerrain.hash(animal.x(), animal.z(), animal.salt()), 360), 0);
                nbt.byteValue("OnGround", 1);
                nbt.byteValue("PersistenceRequired", 1);
                long most = FantasyTerrain.hash(animal.x(), animal.z(), animal.salt());
                long least = FantasyTerrain.hash(animal.z(), animal.x(), animal.salt() + 1);
                nbt.ints("UUID", (int) (most >>> 32), (int) most, (int) (least >>> 32), (int) least);
                nbt.end();
            }
            nbt.end();
            stream.finish();
            return bytes.toByteArray();
        }

        private void blockStates(Nbt nbt, short[] values, short defaultValue) throws IOException {
            nbt.compound("block_states");
            if (values == null) {
                nbt.list("palette", 10, 1);
                state(nbt, blocks.state(defaultValue));
            } else {
                Arrays.fill(lookup, -1);
                int n = 0;
                for (short value : values) {
                    if (lookup[value] != -1) continue;
                    lookup[value] = n;
                    palette[n++] = value;
                }
                nbt.list("palette", 10, n);
                for (int i = 0; i < n; i++) state(nbt, blocks.state(palette[i]));
                if (n > 1) nbt.longs("data", pack(SECTION_VOLUME, Math.max(4, bits(n)), i -> lookup[values[i]]));
            }
            nbt.end();
        }

        private static void state(Nbt nbt, State state) throws IOException {
            nbt.string("Name", state.key());
            if (!state.properties().isEmpty()) {
                nbt.compound("Properties");
                for (var property : state.properties().entrySet()) nbt.string(property.getKey(), property.getValue());
                nbt.end();
            }
            nbt.end();
        }

        private void heightmaps(Nbt nbt, Chunk chunk) throws IOException {
            int[] surface = new int[256], ocean = new int[256], motion = new int[256], noLeaves = new int[256];
            for (int i = 0; i < 256; i++) {
                int x = i & 15, z = i >> 4;
                for (int y = FantasyTerrain.MIN_Y + (chunk.highest + 1) * 16 - 1; y >= FantasyTerrain.MIN_Y; y--) {
                    short id = chunk.get(x, y, z);
                    if (id == 0) continue;
                    State state = blocks.state(id);
                    int value = y - FantasyTerrain.MIN_Y + 1;
                    if (surface[i] == 0) surface[i] = value;
                    if (ocean[i] == 0 && state.solid()) ocean[i] = value;
                    if (motion[i] == 0 && (state.solid() || state.fluid())) motion[i] = value;
                    if (noLeaves[i] == 0 && !state.leaves() && (state.solid() || state.fluid())) noLeaves[i] = value;
                    if (surface[i] > 0 && ocean[i] > 0 && motion[i] > 0 && noLeaves[i] > 0) break;
                }
            }
            nbt.compound("Heightmaps");
            nbt.longs("WORLD_SURFACE", pack(256, 9, i -> surface[i]));
            nbt.longs("OCEAN_FLOOR", pack(256, 9, i -> ocean[i]));
            nbt.longs("MOTION_BLOCKING", pack(256, 9, i -> motion[i]));
            nbt.longs("MOTION_BLOCKING_NO_LEAVES", pack(256, 9, i -> noLeaves[i]));
            nbt.end();
        }

        @Override public void close() { compressor.end(); }
    }

    private static int bits(int largest) { return Integer.SIZE - Integer.numberOfLeadingZeros(largest - 1); }

    private static long[] pack(int count, int bits, java.util.function.IntUnaryOperator value) {
        int perLong = 64 / bits;
        long[] packed = new long[(count + perLong - 1) / perLong];
        int position = 0;
        for (int i = 0; i < packed.length; i++) {
            int take = Math.min(perLong, count - position);
            long word = 0;
            for (int j = 0; j < take; j++) word |= (long) value.applyAsInt(position++) << (j * bits);
            packed[i] = word;
        }
        return packed;
    }

    static void writeMetadata(Path world, FantasyLayout layout, String datapack) throws IOException {
        Files.createDirectories(world);
        try (var file = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(world.resolve("level.dat"))))) {
            Nbt n = new Nbt(file);
            n.root();
            n.compound("Data");
            n.integer("DataVersion", DATA_VERSION);
            n.compound("Version");
            n.integer("Id", DATA_VERSION);
            n.string("Name", "26.2");
            n.string("Series", "main");
            n.byteValue("Snapshot", 0);
            n.end();
            n.string("LevelName", layout.name);
            n.integer("version", 19133);
            n.byteValue("initialized", 1);
            n.integer("GameType", 0);
            n.longValue("Time", 1000);
            n.longValue("LastPlayed", 0);
            n.byteValue("allowCommands", 0);
            n.compound("difficulty_settings");
            n.string("difficulty", "normal");
            n.byteValue("hardcore", 0);
            n.byteValue("locked", 0);
            n.end();
            n.compound("spawn");
            n.string("dimension", "minecraft:overworld");
            FantasyLayout.Place start = layout.spawns.get(2);
            n.ints("pos", start.x(), start.feet(), start.z());
            n.floatValue("yaw", 0);
            n.floatValue("pitch", 0);
            n.end();
            n.compound("DataPacks");
            n.list("Enabled", 8, 2);
            n.rawString("vanilla");
            n.rawString("file/" + datapack);
            n.list("Disabled", 8, 0);
            n.end();
            n.end();
            n.end();
        }

        Path directory = world.resolve("dimensions/minecraft/overworld/data/minecraft");
        Files.createDirectories(directory);
        try (var file = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(directory.resolve("world_gen_settings.dat"))))) {
            Nbt n = new Nbt(file);
            n.root();
            n.integer("DataVersion", DATA_VERSION);
            n.compound("data");
            n.longValue("seed", FantasyLayout.SEED);
            n.byteValue("generate_structures", 0);
            n.byteValue("bonus_chest", 0);
            n.compound("dimensions");
            dimension(n, "overworld", "multi_noise", "overworld");
            dimension(n, "the_nether", "multi_noise", "nether");
            dimension(n, "the_end", "the_end", "end");
            n.end();
            n.end();
            n.end();
        }
        try (var file = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(directory.resolve("world_border.dat"))))) {
            Nbt n = new Nbt(file);
            n.root();
            n.integer("DataVersion", DATA_VERSION);
            n.compound("data");
            n.doubleValue("center_x", 0);
            n.doubleValue("center_z", 0);
            n.doubleValue("damage_per_block", .2);
            n.doubleValue("lerp_target", 10000);
            n.longValue("lerp_time", 0);
            n.doubleValue("safe_zone", 5);
            n.doubleValue("size", 10000);
            n.integer("warning_blocks", 5);
            n.integer("warning_time", 300);
            n.end();
            n.end();
        }
    }

    private static void dimension(Nbt n, String key, String source, String preset) throws IOException {
        n.compound("minecraft:" + key);
        n.string("type", "minecraft:" + key);
        n.compound("generator");
        n.string("type", "minecraft:noise");
        n.string("settings", "minecraft:" + preset);
        n.compound("biome_source");
        n.string("type", "minecraft:" + source);
        if (source.equals("multi_noise")) n.string("preset", "minecraft:" + preset);
        n.end();
        n.end();
        n.end();
    }

    private static final class Nbt {
        private final DataOutputStream out;

        Nbt(DataOutputStream out) { this.out = out; }
        void root() throws IOException { compound(""); }
        void compound(String name) throws IOException { header(10, name); }
        void end() throws IOException { out.writeByte(0); }
        void byteValue(String name, int value) throws IOException { header(1, name); out.writeByte(value); }
        void integer(String name, int value) throws IOException { header(3, name); out.writeInt(value); }
        void longValue(String name, long value) throws IOException { header(4, name); out.writeLong(value); }
        void floatValue(String name, float value) throws IOException { header(5, name); out.writeFloat(value); }
        void doubleValue(String name, double value) throws IOException { header(6, name); out.writeDouble(value); }
        void string(String name, String value) throws IOException { header(8, name); rawString(value); }
        void rawString(String value) throws IOException { out.writeUTF(value); }
        void list(String name, int type, int size) throws IOException { header(9, name); listPayload(type, size); }
        void listPayload(int type, int size) throws IOException { out.writeByte(type); out.writeInt(size); }
        void ints(String name, int... values) throws IOException {
            header(11, name); out.writeInt(values.length);
            for (int v : values) out.writeInt(v);
        }
        void longs(String name, long[] values) throws IOException {
            header(12, name); out.writeInt(values.length);
            for (long v : values) out.writeLong(v);
        }
        void doubleList(String name, double... values) throws IOException {
            list(name, 6, values.length);
            for (double v : values) out.writeDouble(v);
        }
        void floatList(String name, float... values) throws IOException {
            list(name, 5, values.length);
            for (float v : values) out.writeFloat(v);
        }
        private void header(int tag, String name) throws IOException { out.writeByte(tag); out.writeUTF(name); }
    }
}
