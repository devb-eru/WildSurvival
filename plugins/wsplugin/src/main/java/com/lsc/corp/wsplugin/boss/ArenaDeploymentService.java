package com.lsc.corp.wsplugin.boss;

import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.RunSnapshot.ArenaBlockState;
import com.lsc.corp.wsplugin.run.RunSnapshot.ArenaDeploymentState;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

/** Applies and unwinds the arena's durable block ledger on the server thread. */
public final class ArenaDeploymentService implements Listener {
    private static final NamespacedKey OWNERSHIP = new NamespacedKey("wildsurvival", "arena_block_owner");
    private static final Set<String> PROTECTED = Set.of("PLACING", "ACTIVE", "CLEANING");
    private final RunService runs;

    public ArenaDeploymentService(RunService runs) {
        this.runs = runs;
    }

    public static boolean protectedPlacement(RunSnapshot run, Location location) {
        World world = location.getWorld();
        if (world == null) return false;
        for (ArenaDeploymentState deployment : run.arenaDeployments.values()) {
            if (!PROTECTED.contains(deployment.state) || !world.getName().equals(deployment.world)) continue;
            double dx = location.getX() - (deployment.x + 0.5);
            double dz = location.getZ() - (deployment.z + 0.5);
            if (!"CLEANING".equals(deployment.state) && Math.abs(location.getBlockY() - deployment.y) <= 18
                    && dx * dx + dz * dz <= (double) deployment.radius * deployment.radius) return true;
            if (deployment.blocks.stream().anyMatch(block -> matches(block, location))) return true;
        }
        return false;
    }

    public static ArenaBlockState plan(Location location, Material type, String role) {
        World world = location.getWorld();
        if (world == null || !world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)
                || !world.getWorldBorder().isInside(location) || !location.getBlock().getType().isAir()) return null;
        ArenaBlockState current = new ArenaBlockState();
        current.x = location.getBlockX();
        current.y = location.getBlockY();
        current.z = location.getBlockZ();
        current.role = role;
        current.material = type.name();
        current.originalData = location.getBlock().getBlockData().getAsString();
        return current;
    }

    public void activate(String id) {
        ArenaDeploymentState field = require(id);
        World world = requireWorld(field);
        if (!Set.of("PLANNED", "PLACING", "ACTIVE").contains(field.state)) {
            throw new IllegalStateException("Arena deployment cannot activate from " + field.state);
        }
        if ("PLANNED".equals(field.state)) {
            for (ArenaBlockState site : field.blocks) {
                if (!resident(world, site)) throw new IllegalStateException("Arena chunk unloaded before deployment");
                if (!canApply(site, world)) throw new IllegalStateException("Arena block occupied before deployment");
            }
            state(id, "PLACING");
            field = require(id);
        }
        for (ArenaBlockState site : field.blocks) {
            if (!site.enabled) continue;
            if (resident(world, site)) apply(field, site, world);
            else if (!"ACTIVE".equals(field.state)) {
                throw new IllegalStateException("Arena chunk unloaded during deployment");
            }
        }
        if (!"ACTIVE".equals(field.state)) state(id, "ACTIVE");
    }

    public void prepareResume(String id, Runnable ready, Consumer<Throwable> failed) {
        ArenaDeploymentState field = require(id);
        World world = requireWorld(field);
        List<CompletableFuture<Chunk>> loading = field.blocks.stream()
                .map(site -> new ChunkCoordinate(site.x >> 4, site.z >> 4)).distinct()
                .map(chunk -> world.getChunkAtAsync(chunk.x, chunk.z, false)).toList();
        CompletableFuture.allOf(loading.toArray(CompletableFuture[]::new)).whenComplete((ignored, failure) -> {
            if (failure != null) failed.accept(failure);
            else if (loading.stream().anyMatch(chunk -> chunk.getNow(null) == null)) {
                failed.accept(new IllegalStateException("Saved arena chunk is absent"));
            } else ready.run();
        });
    }

    public static boolean resident(ArenaDeploymentState field, World world) {
        return world != null && field.world.equals(world.getName())
                && field.blocks.stream().allMatch(site -> resident(world, site));
    }

    public void retire(String id) {
        if (id == null) return;
        ArenaDeploymentState field = runs.current().map(run -> run.arenaDeployments.get(id)).orElse(null);
        if (field == null || "CLEANED".equals(field.state)) return;
        if (!"CLEANING".equals(field.state)) state(id, "CLEANING");
        revertLoaded(require(id));
    }

    public void removeFeature(String deploymentId, String role) {
        disableFeature(deploymentId, role, false);
    }

    public void consumeFeature(String deploymentId, String role) {
        disableFeature(deploymentId, role, true);
    }

    private void disableFeature(String deploymentId, String role, boolean consumed) {
        runs.mutateAtomically(run -> {
            ArenaDeploymentState field = run.arenaDeployments.get(deploymentId);
            if (consumed) field.usedFeatures.add(role);
            field.blocks.stream().filter(block -> role.equals(block.role)).forEach(block -> block.enabled = false);
        });
        ArenaDeploymentState field = require(deploymentId);
        World world = Bukkit.getWorld(field.world);
        if (world != null) for (ArenaBlockState site : field.blocks) {
            if (!site.enabled && resident(world, site)) revert(field, site, world);
        }
    }

    public boolean restoreFeature(String deploymentId, String role) {
        ArenaDeploymentState field = require(deploymentId);
        if (!"ACTIVE".equals(field.state)) return false;
        World world = Bukkit.getWorld(field.world);
        if (world == null) return false;
        List<ArenaBlockState> feature = field.blocks.stream().filter(site -> role.equals(site.role)).toList();
        if (feature.isEmpty() || feature.stream().anyMatch(site -> !resident(world, site)
                || !(owns(block(world, site), field.id) || canApply(site, world)))) return false;
        runs.mutateAtomically(run -> run.arenaDeployments.get(deploymentId).blocks.stream()
                .filter(site -> role.equals(site.role)).forEach(site -> site.enabled = true));
        for (ArenaBlockState site : feature) apply(field, site, world);
        return true;
    }

    public static ArenaBlockState feature(ArenaDeploymentState field, Block block) {
        if (field == null || !"ACTIVE".equals(field.state) || !field.world.equals(block.getWorld().getName())
                || !owns(block, field.id)) return null;
        return field.blocks.stream().filter(site -> site.enabled && matches(site, block.getLocation()))
                .findFirst().orElse(null);
    }

    /** Leaves retired records available so a later chunk load can finish a previous rollback. */
    public void reconcile() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null) return;
        for (ArenaDeploymentState field : List.copyOf(run.arenaDeployments.values())) {
            if (Set.of("PLACING", "ACTIVE").contains(field.state) && !inUse(run, field)) {
                retire(field.id);
            } else if (Set.of("CLEANING", "CLEANED").contains(field.state)) {
                revertLoaded(field);
            } else if ("ACTIVE".equals(field.state)) {
                World world = Bukkit.getWorld(field.world);
                if (world == null) continue;
                for (ArenaBlockState site : field.blocks) {
                    if (!resident(world, site)) continue;
                    if (!site.enabled) revert(field, site, world);
                    else if (canApply(site, world)) apply(field, site, world);
                }
            }
        }
    }

    private static boolean inUse(RunSnapshot run, ArenaDeploymentState field) {
        if (!"RUNNING".equals(run.state)) return false;
        if (run.arenaManifest != null && field.id.equals(run.arenaManifest.manifestId)
                && Set.of("RESERVED", "ACTIVE").contains(run.arenaManifest.state)
                && (run.boss == null || Set.of("SPAWNING", "ACTIVE").contains(run.boss.state))) return true;
        return run.finalObjective != null && field.id.equals(run.finalObjective.arenaManifestId)
                && ("ACTIVATING".equals(run.finalObjective.state) || run.finalObjective.state.startsWith("ACTIVE_STAGE_"));
    }

    private void revertLoaded(ArenaDeploymentState field) {
        World world = Bukkit.getWorld(field.world);
        if (world == null) return;
        boolean allResident = true;
        for (ArenaBlockState site : field.blocks) {
            if (resident(world, site)) revert(field, site, world);
            else allResident = false;
        }
        if (allResident && "CLEANING".equals(field.state)) state(field.id, "CLEANED");
    }

    private static Block block(World world, ArenaBlockState site) {
        return world.getBlockAt(site.x, site.y, site.z);
    }

    private static boolean resident(World world, ArenaBlockState site) {
        return world.isChunkLoaded(site.x >> 4, site.z >> 4);
    }

    private static void apply(ArenaDeploymentState field, ArenaBlockState site, World world) {
        Block block = block(world, site);
        if (owns(block, field.id)) return;
        if (!canApply(site, world)) {
            throw new IllegalStateException("Arena deployment would replace an occupied block");
        }
        block.setType(Material.valueOf(site.material), false);
        if (block.getState() instanceof TileState state) {
            state.getPersistentDataContainer().set(OWNERSHIP, PersistentDataType.STRING, field.id);
            if (state.update(true, false) && owns(block, field.id)) return;
        }
        block.setBlockData(Bukkit.createBlockData(site.originalData), false);
        throw new IllegalStateException("Temporary arena block could not record ownership");
    }

    private static boolean canApply(ArenaBlockState site, World world) {
        Block block = block(world, site);
        return site.originalData.equals(block.getBlockData().getAsString())
                && world.getNearbyEntities(BoundingBox.of(block), LivingEntity.class::isInstance).isEmpty();
    }

    private static void revert(ArenaDeploymentState field, ArenaBlockState site, World world) {
        Block block = block(world, site);
        if (owns(block, field.id)) block.setBlockData(Bukkit.createBlockData(site.originalData), false);
    }

    private static boolean owns(Block block, String id) {
        return block.getState(false) instanceof TileState state
                && id.equals(state.getPersistentDataContainer().get(OWNERSHIP, PersistentDataType.STRING));
    }

    private static boolean matches(ArenaBlockState site, Location location) {
        return site.x == location.getBlockX() && site.y == location.getBlockY() && site.z == location.getBlockZ();
    }

    private World requireWorld(ArenaDeploymentState field) {
        World world = Bukkit.getWorld(field.world);
        if (world == null) throw new IllegalStateException("Arena world is unavailable: " + field.world);
        return world;
    }

    private ArenaDeploymentState require(String id) {
        ArenaDeploymentState field = runs.current().map(run -> run.arenaDeployments.get(id)).orElse(null);
        if (field == null) throw new IllegalStateException("Arena deployment missing: " + id);
        return field;
    }

    private void state(String id, String state) {
        runs.mutateAtomically(run -> run.arenaDeployments.get(id).state = state);
    }

    private boolean protects(Block block) {
        if (block.getState(false) instanceof TileState tile
                && tile.getPersistentDataContainer().has(OWNERSHIP, PersistentDataType.STRING)) return true;
        return runs.current().map(run -> protectedPlacement(run, block.getLocation())).orElse(false);
    }

    private record ChunkCoordinate(int x, int z) { }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (protects(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (protects(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (protects(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (protects(event.getToBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityBlock(EntityChangeBlockEvent event) {
        if (protects(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> protects(block) || protects(block.getRelative(event.getDirection())))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> protects(block)
                || protects(block.getRelative(event.getDirection().getOppositeFace())))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::protects);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::protects);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block != null && event.getAction().isRightClick() && block.getState(false) instanceof TileState state
                && state.getPersistentDataContainer().has(OWNERSHIP, PersistentDataType.STRING)) event.setCancelled(true);
    }
}
