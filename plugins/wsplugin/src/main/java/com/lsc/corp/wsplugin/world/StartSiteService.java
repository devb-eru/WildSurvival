package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** One shared, checked Overworld start point and bounded vanilla-only environment fallback. */
public final class StartSiteService implements Listener {
    private static final int[][] START_OFFSETS = {
            {0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8},
            {16, 16}, {-16, 16}, {16, -16}, {-16, -16},
            {32, 0}, {-32, 0}, {0, 32}
    };
    private static final int[][] CACHE_OFFSETS = {
            {32, 0}, {-32, 0}, {0, 32}, {0, -32},
            {24, 24}, {-24, 24}, {24, -24}, {-24, -24},
            {40, 0}, {-40, 0}, {0, 40}, {0, -40}
    };
    private static final Set<Material> STONE = Set.of(Material.STONE, Material.COBBLESTONE,
            Material.DEEPSLATE, Material.COBBLED_DEEPSLATE);
    private static final Set<EntityType> FOOD_MOBS = Set.of(EntityType.COW, EntityType.PIG,
            EntityType.SHEEP, EntityType.CHICKEN, EntityType.RABBIT);
    private final RunService runs;
    private final NamespacedKey crateKey;
    private final Map<UUID, BossBar> guidanceBars = new HashMap<>();
    private int guidanceTicks;

    public StartSiteService(JavaPlugin plugin, RunService runs) {
        this.runs = runs;
        this.crateKey = new NamespacedKey(plugin, "start_cache_run_id");
    }

    public RunSnapshot.StartSiteState select() {
        World world = Bukkit.getWorlds().stream()
                .filter(candidate -> candidate.getEnvironment() == World.Environment.NORMAL)
                .findFirst().orElseThrow(() -> new IllegalStateException("Overworld is not loaded"));
        return select(world.getSpawnLocation(), 1);
    }

    RunSnapshot.StartSiteState select(Location spawn, int partySize) {
        World world = spawn.getWorld();
        StartSitePolicy.Requirements requirements = StartSitePolicy.forPartySize(partySize);
        Probe selected = null;
        for (int i = 0; i < START_OFFSETS.length; i++) {
            int x = spawn.getBlockX() + START_OFFSETS[i][0];
            int z = spawn.getBlockZ() + START_OFFSETS[i][1];
            int y = safeY(world, x, z);
            if (y < world.getMinHeight()) continue;
            Probe probe = probe(world, x, y, z, i, requirements);
            if (probe.complete(requirements)) { selected = probe; break; }
            if (selected == null || probe.score(requirements) > selected.score(requirements)) selected = probe;
        }
        if (selected == null) throw new IllegalStateException("No safe Overworld spawn candidate among 12");
        RunSnapshot.StartSiteState site = planStart(world, selected, requirements);
        if (site == null) throw new IllegalStateException("No safe empty fallback-cache site at 24..48 blocks");
        return site;
    }

    RunSnapshot.StartSiteState inspectTemplateSpawn(Location spawn, int candidateIndex, int partySize) {
        World world = spawn.getWorld();
        int x = spawn.getBlockX();
        int y = spawn.getBlockY();
        int z = spawn.getBlockZ();
        if (safeY(world, x, z) != y) return null;
        StartSitePolicy.Requirements requirements = StartSitePolicy.forPartySize(partySize);
        return planStart(world, probe(world, x, y, z, candidateIndex, requirements), requirements);
    }

    private RunSnapshot.StartSiteState planStart(World world, Probe selected, StartSitePolicy.Requirements requirements) {
        RunSnapshot.StartSiteState site = new RunSnapshot.StartSiteState();
        site.world = world.getName();
        site.x = selected.x(); site.y = selected.y(); site.z = selected.z();
        site.candidateIndex = selected.index();
        site.visibleLogs = selected.logs();
        site.visibleStone = selected.stone();
        site.availableFiber = selected.fiber();
        site.foodSource = selected.food();
        StartSitePolicy.Guarantee guarantee = requirements.guarantee(
                selected.logs(), selected.stone(), selected.fiber(), selected.food());
        site.cacheLogs = guarantee.logs();
        site.cacheString = guarantee.string();
        site.cacheCobblestone = guarantee.cobblestone();
        site.cacheBread = guarantee.bread();
        if (!guarantee.needed()) {
            site.cachePlaced = true;
            return site;
        }
        for (int[] offset : CACHE_OFFSETS) {
            int x = site.x + offset[0];
            int z = site.z + offset[1];
            int y = safeY(world, x, z);
            if (y < world.getMinHeight() || world.getBlockAt(x, y, z).getType() != Material.AIR) continue;
            site.cacheX = x; site.cacheY = y; site.cacheZ = z;
            return site;
        }
        return null;
    }

    public Location location(RunSnapshot.StartSiteState site) {
        World world = Bukkit.getWorld(site.world);
        if (world == null) throw new IllegalStateException("Start-site world missing: " + site.world);
        return new Location(world, site.x + 0.5, site.y, site.z + 0.5);
    }

    /** Keeps the shared first-wave route visible even after the one-time chat message scrolls away. */
    public void tickGuidance() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state) || !"SEASON_1".equals(snapshot.runType)
                || snapshot.startSite == null || snapshot.seasonDay == null
                || snapshot.seasonDay.day != 1 || !"PREPARING".equals(snapshot.seasonDay.state)) {
            clearGuidance();
            return;
        }
        long now = DayClockPolicy.effectiveNow(snapshot.seasonDay, runs.clockNowMillis());
        if (now >= snapshot.seasonDay.pressureStartedAtEpochMs) {
            clearGuidance();
            return;
        }
        if (++guidanceTicks % 20 != 0) return;
        RunSnapshot.StartSiteState site = snapshot.startSite;
        boolean cacheNeeded = site.cacheLogs + site.cacheString + site.cacheCobblestone + site.cacheBread > 0;
        World cacheWorld = cacheNeeded ? Bukkit.getWorld(site.world) : null;
        Block cache = cacheWorld == null ? null : cacheWorld.getBlockAt(site.cacheX, site.cacheY, site.cacheZ);
        boolean cacheMissing = cacheNeeded && !isOurCache(cache, snapshot.runId);
        boolean cacheHasItems = !cacheMissing && cacheNeeded
                && !((Container) cache.getState()).getInventory().isEmpty();
        boolean activityPhase = snapshot.seasonDay.warningStartedAtEpochMs > 0L
                && now < snapshot.seasonDay.warningStartedAtEpochMs;
        long phaseStartedAt = activityPhase ? snapshot.seasonDay.startedAtEpochMs
                : snapshot.seasonDay.warningStartedAtEpochMs;
        long phaseEndsAt = activityPhase ? snapshot.seasonDay.warningStartedAtEpochMs
                : snapshot.seasonDay.pressureStartedAtEpochMs;
        int remaining = StartGuidancePolicy.remainingSeconds(now, phaseEndsAt);
        double progress = StartGuidancePolicy.preparationProgress(now, phaseStartedAt, phaseEndsAt);
        Set<UUID> active = new HashSet<>();
        for (Player player : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = snapshot.players.get(player.getUniqueId().toString());
            if (state == null || !"ACTIVE".equals(state.lifeState)) continue;
            active.add(player.getUniqueId());
            BossBar bar = guidanceBars.computeIfAbsent(player.getUniqueId(), ignored -> {
                BossBar created = Bukkit.createBossBar("Day 1 준비", BarColor.YELLOW, BarStyle.SEGMENTED_10);
                created.addPlayer(player);
                return created;
            });
            String title;
            if (cacheMissing) {
                title = "Day 1 회수함 이상 · 운영자 확인 필요";
                bar.setColor(BarColor.RED);
            } else if (cacheHasItems) {
                title = "Day 1 회수함 " + StartGuidancePolicy.direction(player.getX(), player.getZ(),
                        site.cacheX, site.cacheZ) + " "
                        + StartGuidancePolicy.distanceBlocks(player.getX(), player.getZ(), site.cacheX, site.cacheZ)
                        + "블록 · 원자재 회수";
                bar.setColor(BarColor.YELLOW);
            } else if (!snapshot.craftUnlocked) {
                title = "Day 1 원목 4개 → Shift+F / Craft 해금";
                bar.setColor(BarColor.YELLOW);
            } else {
                title = "Day 1 원자재 등록 → 곡괭이·전투 도끼 제작";
                bar.setColor(BarColor.GREEN);
            }
            bar.setTitle(title + " · " + (activityPhase ? "활동" : "경고") + " " + remaining + "초");
            bar.setProgress(progress);
        }
        for (UUID playerId : new HashSet<>(guidanceBars.keySet())) {
            if (!active.contains(playerId)) removeGuidance(playerId);
        }
    }

    public void clearGuidance() {
        for (UUID playerId : new HashSet<>(guidanceBars.keySet())) removeGuidance(playerId);
    }

    private void removeGuidance(UUID playerId) {
        BossBar bar = guidanceBars.remove(playerId);
        if (bar != null) bar.removeAll();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeGuidance(event.getPlayer().getUniqueId());
    }

    public void restoreCache() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.startSite == null || "TEST".equals(snapshot.runType)) return;
        RunSnapshot.StartSiteState site = snapshot.startSite;
        if (site.cacheLogs + site.cacheString + site.cacheCobblestone + site.cacheBread == 0) return;
        World world = Bukkit.getWorld(site.world);
        if (world == null) throw new IllegalStateException("Start-cache world missing: " + site.world);
        Block block = world.getBlockAt(site.cacheX, site.cacheY, site.cacheZ);
        if (isOurCache(block, snapshot.runId)) {
            if (!site.cachePlaced) {
                Container existing = (Container) block.getState();
                if (!hasExpectedContent(existing, site)) {
                    if (!existing.getInventory().isEmpty())
                        throw new IllegalStateException("Start cache has partial contents before durable placement");
                    fillSnapshot(existing, site);
                    existing.update(true, false);
                    if (!hasExpectedContent((Container) block.getState(), site))
                        throw new IllegalStateException("Start cache contents did not materialize after recovery");
                    world.save();
                }
                runs.mutateAtomically(run -> run.startSite.cachePlaced = true);
            }
            return;
        }
        if (site.cachePlaced) {
            Bukkit.getLogger().warning("[WildSurvival] Start cache missing after deployment; not recreating consumed vanilla items for run "
                    + snapshot.runId);
            return;
        }
        if (!block.getType().isAir()) throw new IllegalStateException("Start-cache position changed before deployment");
        block.setType(Material.BARREL, false);
        if (!(block.getState() instanceof Container container))
            throw new IllegalStateException("Start cache did not become a container");
        fillSnapshot(container, site);
        container.getPersistentDataContainer().set(crateKey, PersistentDataType.STRING, snapshot.runId);
        container.update(true, false);
        if (!isOurCache(block, snapshot.runId)
                || !hasExpectedContent((Container) block.getState(), site))
            throw new IllegalStateException("Start cache contents did not materialize after placement");
        world.save();
        runs.mutateAtomically(run -> run.startSite.cachePlaced = true);
        runs.broadcast(ChatColor.YELLOW + "Day 1 부족 원자재를 담은 야전 회수함: "
                + site.cacheX + ", " + site.cacheY + ", " + site.cacheZ
                + " (시작점에서 " + StartGuidancePolicy.direction(site.x + 0.5, site.z + 0.5,
                        site.cacheX, site.cacheZ) + " "
                + StartGuidancePolicy.distanceBlocks(site.x + 0.5, site.z + 0.5,
                        site.cacheX, site.cacheZ) + "블록)");
    }

    void prepareCache() {
        restoreCache();
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.StartSiteState site = run.startSite;
        if (site.cacheLogs + site.cacheString + site.cacheCobblestone + site.cacheBread == 0) return;
        World world = Bukkit.getWorld(site.world);
        Block block = world == null ? null : world.getBlockAt(site.cacheX, site.cacheY, site.cacheZ);
        if (!site.cachePlaced || !isOurCache(block, run.runId)
                || !hasExpectedContent((Container) block.getState(), site)) {
            throw new IllegalStateException("Day 1 회수함의 부족분이 채워졌는지 확인할 수 없습니다.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCacheBreak(BlockBreakEvent event) {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot != null && "RUNNING".equals(snapshot.state) && snapshot.startSite != null
                && isOurCache(event.getBlock(), snapshot.runId)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "회차의 야전 회수함은 파괴할 수 없습니다. 내용물은 가져갈 수 있습니다.");
        }
    }

    private static ItemStack stack(Material material, int quantity) {
        return quantity <= 0 ? null : new ItemStack(material, quantity);
    }

    private static void fillSnapshot(Container container, RunSnapshot.StartSiteState site) {
        container.getSnapshotInventory().setItem(0, stack(Material.OAK_LOG, site.cacheLogs));
        container.getSnapshotInventory().setItem(1, stack(Material.STRING, site.cacheString));
        container.getSnapshotInventory().setItem(2, stack(Material.COBBLESTONE, site.cacheCobblestone));
        container.getSnapshotInventory().setItem(3, stack(Material.BREAD, site.cacheBread));
    }

    private static boolean hasExpectedContent(Container container, RunSnapshot.StartSiteState site) {
        ItemStack[] expected = {stack(Material.OAK_LOG, site.cacheLogs),
                stack(Material.STRING, site.cacheString), stack(Material.COBBLESTONE, site.cacheCobblestone),
                stack(Material.BREAD, site.cacheBread)};
        for (int slot = 0; slot < container.getInventory().getSize(); slot++) {
            ItemStack actual = container.getInventory().getItem(slot);
            ItemStack wanted = slot < expected.length ? expected[slot] : null;
            if (wanted == null) {
                if (actual != null && !actual.getType().isAir()) return false;
            } else if (actual == null || actual.getAmount() != wanted.getAmount()
                    || !actual.isSimilar(wanted)) return false;
        }
        return true;
    }

    private boolean isOurCache(Block block, String runId) {
        return block != null && block.getType() == Material.BARREL && block.getState() instanceof Container container
                && runId.equals(container.getPersistentDataContainer().get(crateKey, PersistentDataType.STRING));
    }

    private static int safeY(World world, int x, int z) {
        int groundY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (groundY < world.getMinHeight() || groundY + 2 >= world.getMaxHeight()) return world.getMinHeight() - 1;
        Material ground = world.getBlockAt(x, groundY, z).getType();
        if (!ground.isSolid() || Tag.LEAVES.isTagged(ground) || Tag.LOGS.isTagged(ground)
                || ground == Material.MAGMA_BLOCK || ground == Material.CACTUS || ground == Material.POWDER_SNOW)
            return world.getMinHeight() - 1;
        int feetY = groundY + 1;
        if (!world.getWorldBorder().isInside(new Location(world, x + 0.5, feetY, z + 0.5)))
            return world.getMinHeight() - 1;
        if (!world.getBlockAt(x, feetY, z).getType().isAir()
                || !world.getBlockAt(x, feetY + 1, z).getType().isAir()) return world.getMinHeight() - 1;
        for (int[] offset : List.of(new int[]{1, 0}, new int[]{-1, 0}, new int[]{0, 1}, new int[]{0, -1})) {
            int nx = x + offset[0], nz = z + offset[1];
            if (world.getBlockAt(nx, feetY - 1, nz).getType().isSolid()
                    && world.getBlockAt(nx, feetY, nz).getType().isAir()
                    && world.getBlockAt(nx, feetY + 1, nz).getType().isAir()) return feetY;
        }
        return world.getMinHeight() - 1;
    }

    private static Probe probe(World world, int x, int y, int z, int index, StartSitePolicy.Requirements requirements) {
        int logs = 0, stone = 0;
        search: for (int dx = -48; dx <= 48; dx++) for (int dz = -48; dz <= 48; dz++) {
            if (dx * dx + dz * dz > 48 * 48) continue;
            int px = x + dx, pz = z + dz;
            int high = world.getHighestBlockYAt(px, pz);
            int low = Math.max(world.getMinHeight(), Math.max(high - 12, y - 8));
            int upper = Math.min(high, y + 12);
            for (int py = low; py <= upper; py++) {
                Block block = world.getBlockAt(px, py, pz);
                Material type = block.getType();
                if (logs < requirements.logs() && Tag.LOGS.isTagged(type)) logs++;
                if (stone < requirements.stone() && STONE.contains(type) && exposed(block)) stone++;
                if (logs >= requirements.logs() && stone >= requirements.stone()) break search;
            }
        }
        Location center = new Location(world, x + 0.5, y, z + 0.5);
        int fiber = world.getNearbyEntities(center, 48, 16, 48).stream()
                .filter(Item.class::isInstance).map(Item.class::cast)
                .filter(item -> item.getItemStack().getType() == Material.STRING)
                .mapToInt(item -> item.getItemStack().getAmount()).sum();
        boolean food = world.getNearbyEntities(center, 128, 32, 128).stream()
                .anyMatch(entity -> FOOD_MOBS.contains(entity.getType()));
        return new Probe(x, y, z, index, logs, stone, Math.min(requirements.fiber(), fiber), food);
    }

    private static boolean exposed(Block block) {
        return block.getRelative(0, 1, 0).getType().isAir()
                || block.getRelative(1, 0, 0).getType().isAir()
                || block.getRelative(-1, 0, 0).getType().isAir()
                || block.getRelative(0, 0, 1).getType().isAir()
                || block.getRelative(0, 0, -1).getType().isAir();
    }

    private record Probe(int x, int y, int z, int index, int logs, int stone, int fiber, boolean food) {
        boolean complete(StartSitePolicy.Requirements requirements) {
            return requirements.complete(logs, stone, fiber, food);
        }
        int score(StartSitePolicy.Requirements requirements) {
            return requirements.score(logs, stone, fiber, food);
        }
    }
}
