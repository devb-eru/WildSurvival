package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey.ChunkPosition;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey.Kind;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey.Manifest;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey.Site;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

/** Prepares real chunks and persists a field survey before the session's Day clock can start. */
public final class SeasonSessionMaps {
    private static final long RETRY_DELAY_MS = 15_000L;
    private static final int OPENING_PROBE_RADIUS = 82;
    private static final int TEMPLATE_PROBE_RADIUS = 128;
    private final JavaPlugin plugin;
    private final RunService runs;
    private final StartSiteService startSites;
    private Preparation pending;
    private Preparation lastFailure;
    private long retryAt;

    public SeasonSessionMaps(JavaPlugin plugin, RunService runs, StartSiteService startSites) {
        this.plugin = plugin;
        this.runs = runs;
        this.startSites = startSites;
    }

    public void prepareOpening(RunSnapshot run, Runnable start) {
        Preparation request = new Preparation(run.runId, 1, run.day, "LOBBY");
        if (request.equals(pending)) throw new IllegalStateException("Day 1 맵을 준비하고 있습니다.");
        begin(request, "Day 1 맵을 준비하고 있습니다.");
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!isCurrent(request)) return;
            try {
                String directory = plugin.getConfig().getString("season.world-template", "").trim();
                if (run.startSite == null && !directory.isBlank()) {
                    copyTemplate(request, run, directory, start);
                } else {
                    openOpening(request, run, start);
                }
            } catch (RuntimeException error) {
                fail(request, error);
            }
        });
    }

    private void copyTemplate(Preparation request, RunSnapshot run, String directory, Runnable start) {
        var dimension = SeasonRunWorlds.storagePath(SeasonRunWorlds.key(run.runId));
        var data = plugin.getDataFolder().toPath();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Runnable finished;
            try {
                SeasonWorldTemplate.installIfNeeded(dimension, data, directory);
                finished = () -> openOpening(request, run, start);
            } catch (RuntimeException error) {
                finished = () -> fail(request, error);
            }
            if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, finished);
        });
    }

    private void openOpening(Preparation request, RunSnapshot run, Runnable start) {
        if (!isCurrent(request)) return;
        try {
            if (run.startSite != null) {
                World world = SeasonRunWorlds.restore(run.runId, run.seed, run.startSite);
                checkWorld(world, run);
                survey(request, startSites.location(run.startSite), false, start);
                return;
            }
            var dimension = SeasonRunWorlds.storagePath(SeasonRunWorlds.key(run.runId));
            SeasonWorldTemplate template = SeasonWorldTemplate.existing(dimension);
            World world = SeasonRunWorlds.openForPreparation(run.runId, run.seed, template);
            if (template != null) {
                selectTemplateStart(request, run, world, template, template.spawnOrder(run.seed), start);
                return;
            }
            Set<ChunkPosition> chunks = openingChunks(SeasonRunWorlds.openingCoordinates(world), OPENING_PROBE_RADIUS);
            chunks.addAll(SessionTerrainSurvey.riftChunks(SeasonRunWorlds.riftCoordinates(world, null)));
            preload(request, world, chunks, true, release -> {
                RunSnapshot.StartSiteState site = startSites.select(SeasonRunWorlds.openingAnchor(world),
                        run.registeredPlayers.size());
                // The first save can briefly close the dimension. Release the chunk tickets first.
                release.run();
                saveOpening(request, world, site, start);
            });
        } catch (RuntimeException error) {
            fail(request, error);
        }
    }

    private void selectTemplateStart(Preparation request, RunSnapshot run, World world, SeasonWorldTemplate template,
                                     List<SeasonWorldTemplate.Point> remaining, Runnable start) {
        if (remaining.isEmpty()) throw new IllegalStateException("S1~S6 시작 지점에 안전한 시작 경로가 없습니다.");
        SeasonWorldTemplate.Point point = remaining.getFirst();
        Location anchor = SeasonRunWorlds.templateLocation(world, point);
        Set<ChunkPosition> chunks = openingChunks(anchor, TEMPLATE_PROBE_RADIUS);
        chunks.addAll(SessionTerrainSurvey.riftChunks(SeasonRunWorlds.riftCoordinates(world, template)));
        preload(request, world, chunks, false, release -> {
            RunSnapshot.StartSiteState site = startSites.inspectTemplateSpawn(anchor, point.index(), run.registeredPlayers.size());
            Location basin = SeasonRunWorlds.riftBasin(world, template);
            Manifest manifest = site == null ? null : SessionTerrainSurvey.survey(run, anchor, basin, request.day(), site);
            release.run();
            if (manifest == null || !manifest.ready()) {
                plugin.getLogger().warning("Skipping Season 1 start " + point.id() + " for " + request.runId()
                        + (manifest == null ? ": unsafe spawn or supply route" : ": " + manifest.missing()));
                selectTemplateStart(request, run, world, template, remaining.subList(1, remaining.size()), start);
                return;
            }
            site.templateSpawn = point.id();
            SeasonRunWorlds.commitTemplateOpening(world, template, site);
            persistMap(request, manifest, site, start);
        });
    }

    private void saveOpening(Preparation request, World world, RunSnapshot.StartSiteState site, Runnable start) {
        if (!isCurrent(request)) return;
        try {
            World persisted = SeasonRunWorlds.commitOpening(world);
            if (!persisted.getName().equals(site.world)) {
                throw new IllegalStateException("저장한 월드와 시작 지점의 월드가 일치하지 않습니다.");
            }
            runs.mutateAtomically(current -> current.startSite = site);
            survey(request, startSites.location(site), false, start);
        } catch (RuntimeException error) {
            fail(request, error);
        }
    }

    void prepareNext(RunSnapshot run, int day, Location preferred, Runnable advance) {
        Preparation request = new Preparation(run.runId, day, run.day, "RUNNING");
        if (request.equals(pending) || (request.equals(lastFailure) && runs.clockNowMillis() < retryAt)) return;
        begin(request, "Day " + day + " 맵을 준비하고 있습니다.");
        try {
            World world = Bukkit.getWorld(SeasonRunWorlds.key(run.runId));
            checkWorld(world, run);
            Location anchor = preferred != null && world.equals(preferred.getWorld())
                    ? preferred : startSites.location(run.startSite);
            survey(request, anchor, true, advance);
        } catch (RuntimeException error) {
            fail(request, error);
        }
    }

    public void restore(RunSnapshot run) {
        World world = SeasonRunWorlds.restore(run.runId, run.seed, run.startSite);
        checkWorld(world, run);
        if (!ready(run, run.day)) {
            throw new IllegalStateException("저장된 세션 맵이 없거나 완료되지 않았습니다. " + run.runId);
        }
    }

    static boolean requiresPreparation(RunSnapshot run, int day) {
        return run.dedicatedWorld && day == sessionStart(day) && !ready(run, day);
    }

    public static int sessionStart(int day) {
        return 1 + 10 * ((Math.clamp(day, 1, 50) - 1) / 10);
    }

    private static boolean ready(RunSnapshot run, int day) {
        Manifest manifest = run.sessionMaps.get(sessionStart(day));
        return manifest != null && manifest.ready() && run.startSite != null
                && run.startSite.world.equals(manifest.world());
    }

    /** Looks up usable candidates in the active session. A feature still applies its own placement rules. */
    public static List<Location> sites(RunSnapshot run, Kind kind, Location near, int range, int rotation) {
        Manifest manifest = run.sessionMaps.get(sessionStart(run.day));
        World world = near.getWorld();
        if (manifest == null || !world.getName().equals(manifest.world())) return List.of();
        List<Site> candidates = manifest.sites(kind);
        List<Location> usable = new ArrayList<>(candidates.size());
        for (int index = 0; index < candidates.size(); index++) {
            Site site = candidates.get(Math.floorMod(index + rotation, candidates.size()));
            Location point = SessionTerrainSurvey.location(site, world);
            if (range > 0 && near.distanceSquared(point) > (double) range * range) continue;
            int chunkX = site.x() >> 4;
            int chunkZ = site.z() >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ) && !world.loadChunk(chunkX, chunkZ, false)) continue;
            if (SessionTerrainSurvey.usable(site, world, run)) usable.add(point);
        }
        return List.copyOf(usable);
    }

    static Location marker(RunSnapshot run, Kind kind, Location origin, int rotation) {
        List<Location> candidates = sites(run, kind, origin, 56, rotation);
        if (!candidates.isEmpty()) return candidates.getFirst();
        List<Site> nearby = SessionTerrainSurvey.findNearby(run, origin, kind, run.day, 1);
        if (!nearby.isEmpty()) return SessionTerrainSurvey.location(nearby.getFirst(), origin.getWorld());
        candidates = sites(run, kind, origin, 0, rotation);
        return candidates.isEmpty() ? null : candidates.getFirst();
    }

    private void scheduleSurvey(Preparation request, Location anchor, boolean tryStartSite, Runnable onReady) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!isCurrent(request)) return;
            try {
                survey(request, anchor, tryStartSite, onReady);
            } catch (RuntimeException error) {
                fail(request, error);
            }
        });
    }

    private void survey(Preparation request, Location anchor, boolean tryStartSite, Runnable onReady) {
        RunSnapshot run = runs.current().orElseThrow();
        if (ready(run, request.day())) {
            complete(request, onReady);
            return;
        }
        World world = anchor.getWorld();
        SeasonWorldTemplate template = SeasonWorldTemplate.existing(SeasonRunWorlds.storagePath(world.getKey()));
        Set<ChunkPosition> chunks = new LinkedHashSet<>(SessionTerrainSurvey.chunks(anchor));
        chunks.addAll(SessionTerrainSurvey.riftChunks(SeasonRunWorlds.riftCoordinates(world, template)));
        preload(request, world, chunks, () -> {
            RunSnapshot current = runs.current().orElseThrow();
            Location basin = basinForSurvey(world, template, request.day());
            Manifest manifest = SessionTerrainSurvey.survey(current, anchor, basin, request.day());
            if (!manifest.ready()) {
                Location start = startSites.location(current.startSite);
                if (tryStartSite && anchor.distanceSquared(start) > 16.0 * 16.0) {
                    scheduleSurvey(request, start, false, onReady);
                    return;
                }
                throw new IllegalStateException("안전한 필드 후보 부족 " + manifest.missing());
            }
            world.save();
            persistMap(request, manifest, null, onReady);
        });
    }

    private void persistMap(Preparation request, Manifest manifest, RunSnapshot.StartSiteState site, Runnable onReady) {
        runs.commitOnceAtomically("session-map:" + request.day(), "SESSION_MAP_READY",
                "{\"day\":" + request.day() + ",\"sites\":" + manifest.candidates().size() + "}", candidate -> {
                    if (site != null) candidate.startSite = site;
                    candidate.sessionMaps.put(request.day(), manifest);
                });
        if (!ready(runs.current().orElseThrow(), request.day())) {
            throw new IllegalStateException("세션 맵 저장을 확인할 수 없습니다.");
        }
        complete(request, onReady);
    }

    private Location basinForSurvey(World world, SeasonWorldTemplate template, int day) {
        try {
            return SeasonRunWorlds.riftBasin(world, template);
        } catch (IllegalStateException changedTerrain) {
            if (day == 1) throw changedTerrain;
            plugin.getLogger().fine("Using local anomaly candidates for Day " + day + ": " + changedTerrain.getMessage());
            return null;
        }
    }

    private void preload(Preparation request, World world, Set<ChunkPosition> positions, Runnable onLoaded) {
        preload(request, world, positions, true, ignored -> onLoaded.run());
    }

    private void preload(Preparation request, World world, Set<ChunkPosition> positions, boolean generate,
                         Consumer<Runnable> onLoaded) {
        List<CompletableFuture<Chunk>> loading = new ArrayList<>(positions.size());
        Set<ChunkPosition> held = new LinkedHashSet<>();
        Runnable release = () -> {
            for (ChunkPosition position : held) world.removePluginChunkTicket(position.x(), position.z(), plugin);
            held.clear();
        };
        for (ChunkPosition position : positions) {
            loading.add(world.getChunkAtAsync(position.x(), position.z(), generate).thenApply(chunk -> {
                if (chunk == null) throw new IllegalStateException("필드 청크가 없습니다. " + position);
                if (world.addPluginChunkTicket(position.x(), position.z(), plugin)) held.add(position);
                return chunk;
            }));
        }
        CompletableFuture.allOf(loading.toArray(CompletableFuture[]::new)).whenComplete((ignored, error) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                if (!isCurrent(request)) return;
                if (error != null) throw new IllegalStateException("필드 청크를 불러오지 못했습니다.", error);
                onLoaded.accept(release);
            } catch (RuntimeException exception) {
                fail(request, exception);
            } finally {
                release.run();
            }
        }));
    }

    private static Set<ChunkPosition> openingChunks(Location anchor, int radius) {
        Set<ChunkPosition> positions = new LinkedHashSet<>();
        int x = anchor.getBlockX();
        int z = anchor.getBlockZ();
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++) {
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
                positions.add(new ChunkPosition(cx, cz));
            }
        }
        return positions;
    }

    private void begin(Preparation request, String message) {
        pending = request;
        runs.broadcast(ChatColor.YELLOW + message);
    }

    private boolean isCurrent(Preparation request) {
        return request.equals(pending) && runs.current().filter(run ->
                request.runId().equals(run.runId) && request.state().equals(run.state)
                        && request.priorDay() == run.day).isPresent();
    }

    private void complete(Preparation request, Runnable action) {
        if (!isCurrent(request)) return;
        action.run();
        pending = null;
    }

    private void fail(Preparation request, RuntimeException error) {
        if (!request.equals(pending)) return;
        pending = null;
        lastFailure = request;
        retryAt = runs.clockNowMillis() + RETRY_DELAY_MS;
        plugin.getLogger().log(java.util.logging.Level.WARNING,
                "Day " + request.day() + " map preparation failed for " + request.runId(), error);
        runs.broadcast(ChatColor.RED + "Day " + request.day() + " 시작 보류 · " + error.getMessage());
    }

    private static void checkWorld(World world, RunSnapshot run) {
        if (world == null || run.startSite == null || !world.getName().equals(run.startSite.world)) {
            throw new IllegalStateException("회차의 전용 월드와 저장 위치가 일치하지 않습니다.");
        }
    }

    private record Preparation(String runId, int day, int priorDay, String state) { }
}
