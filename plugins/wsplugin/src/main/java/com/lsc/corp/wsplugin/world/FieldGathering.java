package com.lsc.corp.wsplugin.world;

import com.google.gson.JsonParser;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;

final class FieldGathering {
    private static final Set<String> DESERT_BIOMES = Set.of("desert", "badlands", "eroded_badlands",
            "wooded_badlands", "savanna", "savanna_plateau", "windswept_savanna");
    private static final Set<Material> SHALLOW_VEGETATION = Set.of(Material.SHORT_GRASS,
            Material.TALL_GRASS, Material.MOSS_BLOCK, Material.FERN, Material.LARGE_FERN,
            Material.BROWN_MUSHROOM, Material.RED_MUSHROOM);
    private static final Set<Material> CRYSTALS = Set.of(Material.AMETHYST_BLOCK,
            Material.BUDDING_AMETHYST, Material.AMETHYST_CLUSTER, Material.SCULK, Material.COPPER_ORE,
            Material.DEEPSLATE_COPPER_ORE);
    private static final Set<Material> ROCKS = Set.of(Material.STONE, Material.DEEPSLATE,
            Material.TUFF, Material.CALCITE, Material.DRIPSTONE_BLOCK, Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE);
    private static final List<SessionTerrainSurvey.Kind> MAP_KINDS = List.of(SessionTerrainSurvey.Kind.GATHERING,
            SessionTerrainSurvey.Kind.ANOMALY, SessionTerrainSurvey.Kind.RECONSTRUCTION);

    enum Terrain { VEGETATION, WOODLAND, WET, HEAT, TRACE, CRYSTAL, SPRING, RIFT, PURIFICATION, ROCK }
    enum Hazard {
        NONE("", ""), POISON("POISON", "독성 안개"), NOISE("SLOW", "군락 반응"),
        BURN("BURN", "열 파동"), SILENCE("SILENCE", "공명 파동"),
        REFLUX("WEAKNESS", "정화 역류"), RIFT("WEAKNESS", "균열 파동"), FALLING_ROCK("STUN", "낙석");
        final String status;
        final String name;

        Hazard(String status, String name) {
            this.status = status;
            this.name = name;
        }
    }

    record Reward(String id, int amount, int budgetAxis, int unitValue) {}
    record Node(String id, String name, int firstDay, int lastDay, Terrain terrain, Material icon,
                String alternate, Material alternateIcon, int steps, int ticks, int warningTicks,
                Hazard hazard, List<Reward> rewards) {
        List<Integer> cost() {
            List<Integer> cost = new ArrayList<>(List.of(0, 0, 0, 0, 0));
            for (Reward reward : rewards) {
                int axis = reward.budgetAxis();
                cost.set(axis, cost.get(axis) + reward.amount() * reward.unitValue());
            }
            return cost;
        }

        boolean affordable(List<Integer> budget) {
            if (budget.size() < 5) return false;
            List<Integer> cost = cost();
            for (int axis = 0; axis < cost.size(); axis++) {
                if (budget.get(axis) < cost.get(axis)) return false;
            }
            return true;
        }
    }

    record Placement(Location location, boolean fallback) {}

    private final Map<String, Node> nodes;

    FieldGathering(ProductionContentCatalog production) {
        String path = "/season/field-gathering.json";
        try (var input = FieldGathering.class.getResourceAsStream(path)) {
            if (input == null) throw new IllegalStateException("Missing " + path);
            var records = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("nodes");
            Map<String, Node> definitions = new LinkedHashMap<>();
            for (var value : records) {
                var row = value.getAsJsonObject();
                List<Reward> rewards = new ArrayList<>();
                for (var reward : row.getAsJsonArray("rewards")) {
                    var columns = reward.getAsJsonArray();
                    rewards.add(new Reward(columns.get(0).getAsString(), columns.get(1).getAsInt(),
                            columns.get(2).getAsInt(), columns.get(3).getAsInt()));
                }
                Node node = new Node(row.get("id").getAsString(), row.get("name").getAsString(),
                        row.get("firstDay").getAsInt(), row.get("lastDay").getAsInt(),
                        Terrain.valueOf(row.get("terrain").getAsString()),
                        Material.valueOf(row.get("icon").getAsString()), row.get("alternate").getAsString(),
                        Material.valueOf(row.get("alternateIcon").getAsString()), row.get("steps").getAsInt(),
                        row.get("ticks").getAsInt(), row.get("warningTicks").getAsInt(),
                        Hazard.valueOf(row.get("hazard").getAsString()), List.copyOf(rewards));
                validate(node, production);
                if (definitions.putIfAbsent(node.id(), node) != null) throw new IllegalArgumentException(node.id());
            }
            nodes = Map.copyOf(definitions);
        } catch (Exception error) {
            throw new IllegalStateException("Invalid Season 1 gathering definitions in " + path, error);
        }
    }

    private static void validate(Node node, ProductionContentCatalog production) {
        if (node.firstDay() < 11 || node.lastDay() > 50 || node.firstDay() > node.lastDay()
                || node.steps() < 1 || node.ticks() < 1 || node.warningTicks() < 0
                || node.rewards().isEmpty() || !node.icon().isItem() || !node.alternateIcon().isItem()) {
            throw new IllegalArgumentException("Invalid gathering node " + node.id());
        }
        Set<String> items = new LinkedHashSet<>();
        for (Reward reward : node.rewards()) {
            var material = production.materialsById().get(reward.id());
            if (!items.add(reward.id()) || material == null || material.firstDay() > node.firstDay()
                    || reward.amount() < 1 || reward.budgetAxis() < 0 || reward.budgetAxis() > 4
                    || reward.unitValue() < 1) {
                throw new IllegalArgumentException("Invalid reward " + reward + " for " + node.id());
            }
        }
    }

    Node node(String id) {
        return nodes.get(id);
    }

    List<Node> available(RunSnapshot run) {
        return nodes.values().stream()
                .filter(node -> run.day >= node.firstDay() && run.day <= node.lastDay())
                .filter(node -> !run.resourceNodes.containsKey(instanceId(node, run.day)))
                .filter(node -> node.affordable(run.seasonDay.lockedResourceBudgets))
                .sorted(Comparator.comparing((Node node) -> node.firstDay() != run.day)
                        .thenComparingLong(node -> run.resourceNodes.values().stream()
                                .filter(state -> node.id().equals(state.eventId)).count())
                        .thenComparingInt(node -> Long.hashCode(run.seed ^ node.id().hashCode()))
                        .thenComparing(Node::id))
                .toList();
    }

    static String instanceId(Node node, int day) {
        return "field-node:" + day + ":" + node.id();
    }

    static Placement placement(RunSnapshot run, Location origin, Node node, Predicate<Location> open) {
        Set<Location> candidates = new LinkedHashSet<>();
        int rotation = node.id().hashCode() + run.day;
        for (SessionTerrainSurvey.Kind kind : MAP_KINDS) {
            candidates.addAll(SeasonSessionMaps.sites(run, kind, origin, 70, rotation));
        }
        for (SessionTerrainSurvey.Kind kind : MAP_KINDS.subList(0, 2)) {
            SessionTerrainSurvey.findNearby(run, origin, kind, run.day, 8).stream()
                    .map(site -> SessionTerrainSurvey.location(site, origin.getWorld()))
                    .forEach(candidates::add);
        }
        Location fallback = null;
        for (Location candidate : candidates) {
            if (!open.test(candidate)) continue;
            if (matches(run, candidate, node.terrain())) return new Placement(candidate, false);
            if (fallback == null) fallback = candidate;
        }
        return fallback == null ? null : new Placement(fallback, true);
    }

    static boolean clearOfFacilities(RunSnapshot run, Location point, double distance) {
        String world = point.getWorld().getName();
        var start = run.startSite;
        if (start != null && world.equals(start.world) && Math.hypot(point.getX() - start.x, point.getZ() - start.z) < 8) {
            return false;
        }
        var arena = run.arenaManifest;
        if (arena != null && world.equals(arena.world) && !run.defeatedBossIds.contains(arena.bossId)
                && Math.hypot(point.getX() - arena.x, point.getZ() - arena.z) <= arena.arenaRadius) return false;
        return FacilityStateAccess.instances(run).values().stream().noneMatch(facility -> world.equals(facility.world)
                && "ACTIVE".equals(facility.state)
                && Math.hypot(point.getX() - facility.x, point.getZ() - facility.z) < distance);
    }

    private static boolean matches(RunSnapshot run, Location point, Terrain terrain) {
        Block here = point.getBlock();
        Block ground = here.getRelative(0, -1, 0);
        String biome = ground.getBiome().getKey().getKey();
        return switch (terrain) {
            case VEGETATION -> !DESERT_BIOMES.contains(biome) && (near(here, FieldGathering::vegetation) ||
                    near(here, block -> block.getType() == Material.WATER));
            case WOODLAND -> near(here, block -> Tag.LOGS.isTagged(block.getType()) || Tag.LEAVES.isTagged(block.getType())
                    || block.getType() == Material.COBWEB || block.getType() == Material.SCULK
                    || block.getType() == Material.DEEPSLATE);
            case WET -> biome.contains("swamp") || near(here, block -> block.getType() == Material.WATER
                    || block.getType() == Material.CLAY || block.getType() == Material.DEEPSLATE);
            case HEAT -> DESERT_BIOMES.contains(biome) || near(here, block -> block.getType() == Material.MAGMA_BLOCK
                    || block.getType() == Material.LAVA || block.getType() == Material.DEEPSLATE);
            case TRACE -> run.encounters.values().stream().filter(encounter -> encounter.day >= run.day - 1)
                    .flatMap(encounter -> encounter.pressureSpawnSlots.values().stream())
                    .anyMatch(slot -> point.getWorld().getName().equals(slot.world)
                            && Math.hypot(point.getX() - slot.x, point.getZ() - slot.z) <= 18)
                    || near(here, block -> block.getType() == Material.SCULK || block.getType() == Material.SPORE_BLOSSOM);
            case CRYSTAL -> near(here, block -> CRYSTALS.contains(block.getType()));
            case SPRING -> isRift(ground) && near(here, block -> block.getType() == Material.WATER);
            case RIFT -> isRift(ground) || near(here, block -> block.getType() == Material.CRYING_OBSIDIAN)
                    || (run.midseasonRift != null && point.getWorld().getName().equals(run.midseasonRift.world)
                    && run.midseasonRift.sites.values().stream().anyMatch(site -> site.stabilized
                            && Math.hypot(point.getX() - site.x, point.getZ() - site.z) <= 12));
            case PURIFICATION -> protectedAt(run, point)
                    && List.of(point.clone().add(4, 0, 0), point.clone().add(-4, 0, 0),
                            point.clone().add(0, 0, 4), point.clone().add(0, 0, -4)).stream()
                    .anyMatch(outside -> !protectedAt(run, outside));
            case ROCK -> near(here, block -> ROCKS.contains(block.getType()));
        };
    }

    private static boolean protectedAt(RunSnapshot run, Location point) {
        return FacilityStateAccess.corruptionProtected(run, point.getWorld().getName(),
                point.getX(), point.getY(), point.getZ());
    }

    private static boolean isRift(Block block) {
        return block.getBiome().getKey().asString().equals("wildsurvival:rift_basin");
    }

    private static boolean vegetation(Block block) {
        return SHALLOW_VEGETATION.contains(block.getType()) || Tag.FLOWERS.isTagged(block.getType());
    }

    private static boolean near(Block origin, Predicate<Block> matches) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                int chunkX = (origin.getX() + x) >> 4;
                int chunkZ = (origin.getZ() + z) >> 4;
                if (!origin.getWorld().isChunkLoaded(chunkX, chunkZ)) continue;
                for (int y = -1; y <= 2; y++) {
                    if (matches.test(origin.getRelative(x, y, z))) return true;
                }
            }
        }
        return false;
    }
}
