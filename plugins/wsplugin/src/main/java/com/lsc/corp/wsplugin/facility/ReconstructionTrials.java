package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ReconstructionTrials implements Listener {
    private static final int[] DISPLAY_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final List<String> PARTS = List.of("A", "B", "C", "D");
    private static final Set<String> OBSERVATION_STATIONS = Set.of("FAC-S06", "FAC-S13");
    private static final String PORTABLE_ANALYZER = "WSI-PORTABLE-ANALYZER";
    private static final String FRAME = "FAC-R01";
    private static final String POWER = "FAC-R02";
    private static final String LENS = "FAC-R03";
    private static final String PURIFIER = "FAC-R04";
    private static final String STAKE = "FAC-R05";
    private static final String SCAN = "C27_PART_SCAN";

    private final RunService runs;
    private final ItemCodexService codex;
    private final GuiPresentation gui;
    private final ReconstructionPolicy policy = ReconstructionPolicy.standard();
    private final EnvironmentCoverage environmentCoverage = new EnvironmentCoverage();
    private String surveyRunId;
    private long lastTick;

    public ReconstructionTrials(RunService runs, ItemCodexService codex, GuiPresentation gui) {
        this.runs = runs;
        this.codex = codex;
        this.gui = gui;
    }

    public boolean hasObservationScreen(String type) {
        return runs.current().filter(run -> run.day >= 41 && OBSERVATION_STATIONS.contains(type)).isPresent();
    }

    public void openPortableAnalyzer(Player player) {
        open(player, null);
    }

    public void openStation(Player player, RunSnapshot.FacilityInstanceState station) {
        open(player, station.instanceId);
    }

    private void open(Player player, String stationId) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !eligible(run, player)) return;
        RunSnapshot.FacilityInstanceState station = stationId == null ? null : run.facilities.get(stationId);
        if (!canUse(player, stationId, station)) {
            player.sendMessage(ChatColor.RED + "가동 중인 재건 시험 시설에 가까이 가세요.");
            return;
        }
        GuiPresentation.Screen skin = reconstructionSkin(run, station);
        if (skin == null) return;
        Screen screen = new Screen(player.getUniqueId(), stationId);
        Inventory view = gui.createInventory(player, screen, skin, ChatColor.DARK_AQUA + "재건 관측·시험");
        switch (skin) {
            case REBUILD_LOCKED, REBUILD_SAMPLE, REBUILD_SCAN, REBUILD_OBSERVATION ->
                    showObservation(run, player, station, view, screen);
            case REBUILD_FRAME -> showFrame(run, station, view, screen);
            case REBUILD_POWER -> showOutput(station, view, screen);
            case REBUILD_LENS -> showLens(player, run, station, view, screen);
            case REBUILD_PURIFIER -> showPurifier(run, player, station, view, screen);
            case REBUILD_STAKE -> showStake(player, run, station, view, screen);
            default -> throw new IllegalStateException("Invalid reconstruction skin: " + skin);
        }
        ReconstructionState.Experiment work = run.reconstruction.experiments.get(experimentKey(player, stationId));
        if (work != null) {
            gui.setIcon(player, view, 4, preview(Material.CLOCK, "진행 중 · " + work.processedMillis / 1000 + "/"
                    + work.durationMillis / 1000 + "초", List.of()), "world:state_active");
        }
        for (var entry : screen.actions.entrySet()) {
            String glyph = actionGlyph(entry.getValue().operation());
            if (glyph != null) {
                int slot = entry.getKey();
                gui.setIcon(player, view, slot, view.getItem(slot), glyph);
            }
        }
        item(view, 49, Material.OAK_DOOR, "닫기", List.of());
        player.openInventory(view);
    }

    private static GuiPresentation.Screen reconstructionSkin(RunSnapshot run, RunSnapshot.FacilityInstanceState station) {
        if (station == null || OBSERVATION_STATIONS.contains(station.facilityType)) {
            if (run.day < 41 || !run.reconstructionPartIds.containsAll(PARTS)) return GuiPresentation.Screen.REBUILD_LOCKED;
            if (station != null && "FAC-S13".equals(station.facilityType)) return GuiPresentation.Screen.REBUILD_SAMPLE;
            return run.discoveryIds.contains("C27") ? GuiPresentation.Screen.REBUILD_OBSERVATION
                    : GuiPresentation.Screen.REBUILD_SCAN;
        }
        return switch (station.facilityType) {
            case FRAME -> GuiPresentation.Screen.REBUILD_FRAME;
            case POWER -> GuiPresentation.Screen.REBUILD_POWER;
            case LENS -> GuiPresentation.Screen.REBUILD_LENS;
            case PURIFIER -> GuiPresentation.Screen.REBUILD_PURIFIER;
            case STAKE -> GuiPresentation.Screen.REBUILD_STAKE;
            default -> null;
        };
    }

    private void showObservation(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState station,
                                 Inventory view, Screen screen) {
        if (run.day < 41 || !run.reconstructionPartIds.containsAll(PARTS)) {
            gui.setIcon(player, view, 13, preview(Material.BARRIER, "재건 관측 잠금",
                    List.of("Day 41 이후 · 재건 부품 A~D 필요")), "world:state_locked");
            return;
        }
        if (station != null && "FAC-S13".equals(station.facilityType)) {
            showSamples(view, screen, player, station);
            return;
        }
        if (!run.discoveryIds.contains("C27")) {
            for (int index = 0; index < PARTS.size(); index++) {
                String part = PARTS.get(index);
                button(view, screen, DISPLAY_SLOTS[index], Material.AMETHYST_SHARD, "부품 " + part + " 등록",
                        "SCAN", part, 0);
            }
            return;
        }
        for (int index = 0; index < 3; index++) {
            String specimen = "C27-SPECIMEN-" + (index + 1);
            boolean damaged = run.reconstruction.observations.getOrDefault("STRUCTURAL_PULSE", Set.of()).contains(specimen);
            if (run.reconstruction.observations.getOrDefault("STRUCTURAL_TEST", Set.of()).contains(specimen)) {
                gui.setIcon(player, view, DISPLAY_SLOTS[index], preview(Material.SMITHING_TABLE,
                        "구조 시편 " + (index + 1) + " 검증 완료", List.of()), "world:state_complete");
            } else {
                button(view, screen, DISPLAY_SLOTS[index], Material.SMITHING_TABLE,
                        "구조 시편 " + (index + 1) + (damaged ? " 수리" : " 손상 펄스"),
                        damaged ? "STRUCTURE_REPAIR" : "STRUCTURE_DAMAGE", specimen, 0);
            }
        }
        for (int index = 0; index < 5; index++) {
            String source = index < 4 ? PARTS.get(index) : "SITE";
            button(view, screen, DISPLAY_SLOTS[7 + index], Material.SPYGLASS,
                    "공명 판독 · " + (index < 4 ? "부품 " + source : "현장"), "RESONANCE", source, 0);
        }
        if (station == null && portablePurifierNear(run, player)) showSamples(view, screen, player, null);
    }

    private void showSamples(Inventory view, Screen screen, Player player, RunSnapshot.FacilityInstanceState station) {
        String category = sampleCategory(player.getInventory().getItemInOffHand().getType());
        List<String> lore = List.of("보조 손에 물통, 암석·광물 또는 잎·씨앗 표본을 드세요.");
        if (category == null) {
            gui.setIcon(player, view, 40, preview(Material.GLASS_BOTTLE, "정화 반응 표본", lore),
                    "world:research_specimen");
        } else {
            button(view, screen, 40, Material.GLASS_BOTTLE, "정화 반응 검사 · " + category,
                    "SAMPLE", category, station == null ? 0 : 1);
        }
    }

    private void showFrame(RunSnapshot run, RunSnapshot.FacilityInstanceState frame, Inventory view, Screen screen) {
        if (run.committedKeys.contains(policy.proofKey(frame.instanceId, policy.assembly().get(FRAME).test()))) return;
        if (run.committedKeys.contains(policy.proofKey(frame.instanceId, "R01-STRUCTURE-DAMAGED"))) {
            button(view, screen, 22, Material.ANVIL, "시험 프레임 수리 · 실제 체력 유지", "FRAME_REPAIR", "", 0);
        } else if (run.committedKeys.contains(policy.proofKey(frame.instanceId, "R01-JOINED"))) {
            button(view, screen, 22, Material.REDSTONE, "시험 프레임에 손상 펄스 적용", "FRAME_DAMAGE", "", 0);
        } else {
            button(view, screen, 22, Material.SMITHING_TABLE, "구조 결합 시작 · 120초", "FRAME_JOIN", "", 0);
        }
    }

    private void showOutput(RunSnapshot.FacilityInstanceState station, Inventory view, Screen screen) {
        if (runs.current().orElseThrow().committedKeys.contains(policy.proofKey(station.instanceId,
                policy.assembly().get(POWER).test()))) {
            if (!actualOutput(station)) button(view, screen, 22, Material.REDSTONE_LAMP,
                    "동력 출력 복구", "POWER_RECONNECT", "", 0);
            return;
        }
        button(view, screen, 22, Material.REDSTONE_LAMP, "연속 동력 출력 시험 · 60초", "POWER", "", 0);
    }

    private void showLens(Player player, RunSnapshot run, RunSnapshot.FacilityInstanceState station, Inventory view,
                          Screen screen) {
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(station.instanceId);
        if (!poweredByReconstruction(run, station)) {
            gui.setIcon(player, view, 22, preview(Material.REDSTONE_LAMP,
                    "같은 시설망에 시험을 마친 동력 핵이 필요합니다", List.of()), "facility_disconnected");
            return;
        }
        button(view, screen, 48, Material.COMPASS, "지형 검증 및 방향 재계산", "PLAN", "", 0);
        if (run.facilities.values().stream().anyMatch(value -> STAKE.equals(value.facilityType))) {
            button(view, screen, 47, Material.LODESTONE, "기존 말뚝 연결 재검사", "REBIND", "", 0);
        }
        if (plan == null) return;
        for (StakeGeometry.Direction directionChoice : StakeGeometry.Direction.values()) {
            String direction = directionChoice.name();
            ReconstructionState.DirectionTrial trial = plan.directions.get(direction);
            String target = direction.equals(plan.currentDirection) ? " · 선택" : "";
            if (trial != null && trial.validated) target += " · 완료";
            button(view, screen, 10 + directionChoice.ordinal(), Material.COMPASS, direction + target, "DIRECTION", direction, 0);
            if (trial != null) {
                List<String> nearby = new ArrayList<>();
                if (plan.failedAttempts >= 3) nearby.add("보정값 " + trial.offset + " · 오차 허용 0");
                if (trial.temporary) nearby.add("유료 말뚝을 연결할 임시 관측점");
                for (StakeGeometry.Point site : plan.nearbySites.getOrDefault(direction, List.of())) {
                    nearby.add(site.x() + ", " + site.y() + ", " + site.z());
                }
                item(view, 37 + directionChoice.ordinal(), Material.LODESTONE, direction + " 배치 후보", nearby);
            }
        }
        showInput(view, screen, plan, "LENS_SUBMIT");
    }

    private void showPurifier(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState station,
                              Inventory view, Screen screen) {
        if (!poweredByReconstruction(run, station) || environmentCount(run, station) >= 2) return;
        int index = 0;
        for (String visited : run.reconstruction.visits.keySet()) {
            if (index >= DISPLAY_SLOTS.length) break;
            button(view, screen, DISPLAY_SLOTS[index++], Material.GRASS_BLOCK, visited, "ENVIRONMENT", visited, 0);
        }
        if (run.reconstruction.visits.size() == 1) {
            if (!run.runId.equals(surveyRunId)) environmentCoverage.clear();
            surveyRunId = run.runId;
            String known = run.reconstruction.visits.keySet().iterator().next();
            environmentCoverage.request(known, player.getLocation());
            button(view, screen, 45, Material.MAP, environmentCoverage.status(known), "ENV_REFRESH", "", 0);
        }
        if (verifiedSingleEnvironment(run)) {
            for (String category : ReconstructionPolicy.PURIFICATION_CONTEXTS.stream().sorted().toList()) {
                if (index >= DISPLAY_SLOTS.length) break;
                button(view, screen, DISPLAY_SLOTS[index++], Material.GLASS_BOTTLE, "모의 반응 · " + category,
                        "ENVIRONMENT", "SIMULATED:" + category, 0);
            }
        }
    }

    private void showStake(Player player, RunSnapshot run, RunSnapshot.FacilityInstanceState station, Inventory view,
                           Screen screen) {
        RunSnapshot.FacilityInstanceState lens = ReconstructionPolicy.readyFacility(run, LENS);
        if (lens == null) return;
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        if (plan == null) return;
        for (Map.Entry<String, ReconstructionState.DirectionTrial> row : plan.directions.entrySet()) {
            if (!station.instanceId.equals(row.getValue().stakeId)) continue;
            String type = row.getValue().temporary ? "임시 관측점에 연결" : "실물 배치 완료";
            gui.setIcon(player, view, 13, preview(Material.COMPASS, row.getKey() + " · " + type,
                    plan.failedAttempts >= 3 ? List.of("보정값 " + row.getValue().offset + " · 오차 허용 0") : List.of()),
                    row.getValue().validated ? "world:state_complete" : "facility_network");
            showInput(view, screen, plan, "STAKE_SUBMIT");
            break;
        }
    }

    private static void showInput(Inventory view, Screen screen, ReconstructionState.CalibrationPlan plan, String operation) {
        button(view, screen, 20, Material.REDSTONE, "−1", "OFFSET", "", -1);
        item(view, 22, Material.PAPER, "입력 " + plan.currentValue, List.of());
        button(view, screen, 24, Material.GLOWSTONE_DUST, "+1", "OFFSET", "", 1);
        button(view, screen, 31, Material.LIME_DYE, "보정값 제출", operation, "", 0);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Screen screen)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !screen.owner.equals(player.getUniqueId())) return;
        if (event.getRawSlot() == 49) { player.closeInventory(); return; }
        Action action = screen.actions.get(event.getRawSlot());
        RunSnapshot run = runs.current().orElse(null);
        if (action == null || run == null || !eligible(run, player)) return;
        RunSnapshot.FacilityInstanceState station = screen.stationId == null ? null : run.facilities.get(screen.stationId);
        if (!canUse(player, screen.stationId, station)) return;
        execute(run, player, station, action);
        open(player, screen.stationId);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Screen) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() != null && (!event.getFrom().getWorld().equals(event.getTo().getWorld())
                || event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockY() != event.getTo().getBlockY()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ())) {
            observeVisit(event.getPlayer(), event.getTo());
        }
    }

    private void observeVisit(Player player, Location location) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !eligible(run, player) || !location.getWorld().getWorldBorder().isInside(location)) return;
        if (player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) return;
        String id = environmentAt(location);
        if (run.reconstruction.visits.containsKey(id)) return;
        runs.mutateAtomically(snapshot -> {
            ReconstructionState.Visit visit = new ReconstructionState.Visit();
            visit.playerUuid = player.getUniqueId().toString();
            visit.firstVisitedTick = Integer.toUnsignedLong(Bukkit.getCurrentTick());
            snapshot.reconstruction.visits.putIfAbsent(id, visit);
        });
    }

    private void execute(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState station, Action action) {
        switch (action.operation) {
            case "SCAN" -> scanPart(run, player, station, action.context);
            case "STRUCTURE_DAMAGE" -> {
                observe("STRUCTURAL_PULSE", action.context);
                player.sendMessage(ChatColor.YELLOW + "시험 시편에 손상 펄스를 적용했습니다.");
            }
            case "STRUCTURE_REPAIR" -> observe("STRUCTURAL_TEST", action.context);
            case "RESONANCE" -> start(player, station, "RESONANCE", action.context, 0, 5);
            case "SAMPLE" -> start(player, station, "SAMPLE", action.context, 0, 4);
            case "FRAME_JOIN" -> start(player, station, "FRAME_JOIN", "", 0, policy.assembly().get(FRAME).seconds());
            case "FRAME_DAMAGE" -> proof(station.instanceId, "R01-STRUCTURE-DAMAGED", null);
            case "FRAME_REPAIR" -> proof(station.instanceId, policy.assembly().get(FRAME).test(), "READY");
            case "POWER" -> {
                if (run.committedKeys.contains(policy.proofKey(station.instanceId, policy.assembly().get(POWER).test()))
                        || !enableOutput(station)) return;
                start(player, station, "POWER", "", 0, policy.assembly().get(POWER).seconds());
            }
            case "POWER_RECONNECT" -> {
                if ("READY".equals(station.state)) enableOutput(station);
            }
            case "PLAN" -> refreshPlan(player, station);
            case "REBIND" -> rebindExistingStakes(player, station);
            case "DIRECTION", "OFFSET" -> changeInput(run, station, action);
            case "LENS_SUBMIT" -> submitLens(run, player, station);
            case "STAKE_SUBMIT" -> submitStake(run, player, station);
            case "ENVIRONMENT" -> {
                if (validEnvironment(run, station, action.context)) {
                    start(player, station, "ENVIRONMENT", action.context, 0, policy.assembly().get(PURIFIER).seconds());
                }
            }
            case "ENV_REFRESH" -> { }
            default -> throw new IllegalArgumentException("Unknown reconstruction action " + action.operation);
        }
    }

    private void scanPart(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState station, String part) {
        if (run.day < 41 || !run.reconstructionPartIds.containsAll(PARTS)
                || run.reconstruction.observations.getOrDefault(SCAN, Set.of()).contains(part)) return;
        Location point = player.getLocation();
        String position = point.getWorld().getName() + ":" + point.getBlockX() + ":" + point.getBlockY() + ":" + point.getBlockZ();
        if (station == null && run.reconstruction.observations.getOrDefault("PORTABLE_SCAN_POSITION", Set.of()).contains(position)) {
            player.sendMessage(ChatColor.YELLOW + "휴대 분석기를 다른 위치에서 사용하세요.");
            return;
        }
        runs.mutateAtomically(candidate -> {
            candidate.reconstruction.observe(SCAN, part);
            if (station == null) candidate.reconstruction.observe("PORTABLE_SCAN_POSITION", position);
        });
        player.sendMessage(ChatColor.GREEN + "재건 부품 " + part + " 공명 등록");
    }

    private void start(Player player, RunSnapshot.FacilityInstanceState station, String operation, String context,
                       int value, int seconds) {
        String stationId = station == null ? null : station.instanceId;
        String key = experimentKey(player, stationId);
        RunSnapshot run = runs.current().orElseThrow();
        if (run.reconstruction.experiments.containsKey(key)) {
            player.sendMessage(ChatColor.YELLOW + "이 시험이 진행 중입니다.");
            return;
        }
        ReconstructionState.Experiment work = new ReconstructionState.Experiment();
        work.operation = operation;
        work.facilityId = stationId;
        work.owner = player.getUniqueId().toString();
        work.context = context;
        work.value = value;
        work.durationMillis = seconds * 1_000L;
        runs.mutateAtomically(candidate -> {
            candidate.reconstruction.experiments.put(key, work);
            if ("POWER".equals(operation) || "ENVIRONMENT".equals(operation)) {
                candidate.facilities.get(stationId).state = "TESTING";
            }
        });
    }

    public void tick() {
        long now = runs.clockNowMillis();
        long delta = lastTick == 0L ? 0L : Math.max(0L, Math.min(2_000L, now - lastTick));
        lastTick = now;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) return;
        for (Player player : runs.onlineMembers()) observeVisit(player, player.getLocation());
        if (delta == 0L) return;
        for (String key : List.copyOf(runs.current().orElseThrow().reconstruction.experiments.keySet())) {
            tickExperiment(key, delta);
        }
    }

    public void surveyEnvironment() {
        if (surveyRunId == null) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || !surveyRunId.equals(run.runId)
                || run.reconstruction.visits.size() != 1) {
            environmentCoverage.clear();
            surveyRunId = null;
            return;
        }
        environmentCoverage.tick();
    }

    private void tickExperiment(String key, long delta) {
        RunSnapshot run = runs.current().orElseThrow();
        ReconstructionState.Experiment work = run.reconstruction.experiments.get(key);
        RunSnapshot.FacilityInstanceState station = work.facilityId == null ? null : run.facilities.get(work.facilityId);
        Player owner = Bukkit.getPlayer(UUID.fromString(work.owner));
        if (work.facilityId != null && station == null) { removeWork(key); return; }
        if ("POWER".equals(work.operation) && station != null && loaded(station) && !actualOutput(station)) {
            removeWork(key);
            if (owner != null) owner.sendMessage(ChatColor.RED + "유효한 동력 출력이 끊겼습니다. 60초 시험을 다시 시작하세요.");
            return;
        }
        if (owner == null || !eligible(run, owner) || (station != null && !loaded(station))) return;
        if (work.facilityId == null && codex.countItem(owner, PORTABLE_ANALYZER) == 0) return;
        if ("SAMPLE".equals(work.operation) && (!Objects.equals(work.context,
                sampleCategory(owner.getInventory().getItemInOffHand().getType()))
                || (station == null && !portablePurifierNear(run, owner))
                || (station != null && (!"ACTIVE".equals(station.state) || !near(owner, station, 8.0))))) {
            removeWork(key);
            return;
        }
        if ("ENVIRONMENT".equals(work.operation) && !validEnvironment(run, station, work.context)) {
            if (run.committedKeys.contains(policy.proofKey(station.instanceId,
                    policy.assembly().get(PURIFIER).test() + ":" + work.context))
                    || work.context.startsWith("SIMULATED:") && !verifiedSingleEnvironment(run)) removeWork(key);
            return;
        }
        if (work.processedMillis + delta < work.durationMillis) {
            runs.mutateAtomically(candidate -> candidate.reconstruction.experiments.get(key).processedMillis += delta);
            return;
        }
        switch (work.operation) {
            case "FRAME_JOIN" -> proof(station.instanceId, "R01-JOINED", null);
            case "POWER" -> proof(station.instanceId, policy.assembly().get(POWER).test(), "READY");
            case "RESONANCE" -> observe("RESONANCE_BEARING", work.context);
            case "SAMPLE" -> observe("PURIFY_REACTION", work.context);
            case "ENVIRONMENT" -> finishEnvironment(station, work.context);
            case "LENS_SUBMIT" -> finishLens(owner, station, work);
            case "STAKE_SUBMIT" -> finishStake(owner, station, work);
            default -> throw new IllegalStateException("Unknown reconstruction experiment " + work.operation);
        }
        removeWork(key);
        owner.sendMessage(ChatColor.GREEN + "재건 시험 결과가 기록되었습니다.");
    }

    private void removeWork(String key) {
        runs.mutateAtomically(run -> run.reconstruction.experiments.remove(key));
    }

    private void observe(String kind, String context) {
        runs.commitOnceAtomically("reconstruction-observation:" + kind + ":" + context, "RECONSTRUCTION_OBSERVED",
                "{}", snapshot -> snapshot.reconstruction.observe(kind, context));
    }

    private void proof(String instanceId, String test, String newState) {
        runs.commitOnceAtomically(policy.proofKey(instanceId, test), "RECONSTRUCTION_TEST_PASSED", "{}", run -> {
            if (newState != null) run.facilities.get(instanceId).state = newState;
        });
    }

    private void finishEnvironment(RunSnapshot.FacilityInstanceState station, String environment) {
        runs.commitOnceAtomically(policy.proofKey(station.instanceId, policy.assembly().get(PURIFIER).test() + ":" + environment),
                "RECONSTRUCTION_TEST_PASSED", "{}", run -> {
                    run.reconstruction.observe("R04_ENV_REACTION", station.instanceId + "|" + environment);
                    if (environmentCount(run, station) >= 2) run.facilities.get(station.instanceId).state = "READY";
                });
    }

    private boolean validEnvironment(RunSnapshot run, RunSnapshot.FacilityInstanceState station, String context) {
        if (!poweredByReconstruction(run, station)) return false;
        Set<String> evidence = run.reconstruction.observations.getOrDefault("R04_ENV_REACTION", Set.of());
        if (evidence.contains(station.instanceId + "|" + context)) return false;
        if (!context.startsWith("SIMULATED:")) return run.reconstruction.visits.containsKey(context);
        return ReconstructionPolicy.PURIFICATION_CONTEXTS.contains(context.substring("SIMULATED:".length()))
                && verifiedSingleEnvironment(run)
                && evidence.stream().noneMatch(value -> value.startsWith(station.instanceId + "|SIMULATED:"));
    }

    private static long environmentCount(RunSnapshot run, RunSnapshot.FacilityInstanceState station) {
        return run.reconstruction.observations.getOrDefault("R04_ENV_REACTION", Set.of()).stream()
                .filter(value -> value.startsWith(station.instanceId + "|")).count();
    }

    private boolean verifiedSingleEnvironment(RunSnapshot run) {
        return run.runId.equals(surveyRunId) && run.reconstruction.visits.size() == 1
                && environmentCoverage.onlyEnvironment(run.reconstruction.visits.keySet().iterator().next());
    }

    private boolean poweredByReconstruction(RunSnapshot run, RunSnapshot.FacilityInstanceState consumer) {
        RunSnapshot.FacilityInstanceState power = ReconstructionPolicy.readyFacility(run, POWER);
        return power != null && consumer != null && consumer.hp > 0.0 && consumer.networkId != null
                && consumer.networkId.equals(power.networkId) && consumer.world.equals(power.world)
                && run.committedKeys.contains(policy.proofKey(power.instanceId, policy.assembly().get(POWER).test()))
                && actualOutput(power);
    }

    private static boolean enableOutput(RunSnapshot.FacilityInstanceState station) {
        if (!loaded(station) || station.hp <= station.maxHp * 0.25) return false;
        Block core = Bukkit.getWorld(station.world).getBlockAt(station.x, station.y, station.z);
        if (!(core.getBlockData() instanceof Lightable frame) || core.getType() != Material.REDSTONE_LAMP) return false;
        frame.setLit(true);
        core.setBlockData(frame, false);
        return true;
    }

    public void restore() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) return;
        for (RunSnapshot.FacilityInstanceState station : run.facilities.values()) {
            if (POWER.equals(station.facilityType) && "READY".equals(station.state)
                    && run.committedKeys.contains(policy.proofKey(station.instanceId, policy.assembly().get(POWER).test()))) {
                enableOutput(station);
            }
        }
    }

    private static boolean actualOutput(RunSnapshot.FacilityInstanceState station) {
        if (!loaded(station) || station.hp <= station.maxHp * 0.25 || Set.of("DAMAGED", "DISABLED").contains(station.state)) return false;
        Block core = Bukkit.getWorld(station.world).getBlockAt(station.x, station.y, station.z);
        return core.getType() == Material.REDSTONE_LAMP && core.getBlockData() instanceof Lightable lamp && lamp.isLit();
    }

    private static boolean portablePurifierNear(RunSnapshot run, Player player) {
        return FacilityStateAccess.activeNear(run, "FAC-P05", player.getWorld().getName(),
                player.getLocation().getX(), player.getLocation().getY(), player.getLocation().getZ(), 5.0);
    }

    public static String sampleCategory(Material sample) {
        if (sample == Material.WATER_BUCKET) return "WATER";
        if (Tag.BASE_STONE_OVERWORLD.isTagged(sample) || sample == Material.AMETHYST_SHARD
                || sample == Material.RAW_IRON || sample == Material.RAW_COPPER || sample == Material.RAW_GOLD) return "MINERAL";
        if (Tag.LEAVES.isTagged(sample) || Tag.SAPLINGS.isTagged(sample) || sample == Material.WHEAT_SEEDS
                || sample == Material.BEETROOT_SEEDS) return "BIOLOGICAL";
        return null;
    }

    private boolean canUse(Player player, String stationId, RunSnapshot.FacilityInstanceState station) {
        if (stationId == null) return codex.countItem(player, PORTABLE_ANALYZER) > 0;
        return station != null && station.hp > 0 && loaded(station) && near(player, station, 8.0)
                && (!OBSERVATION_STATIONS.contains(station.facilityType) || "ACTIVE".equals(station.state));
    }

    private static boolean eligible(RunSnapshot run, Player player) {
        RunSnapshot.PlayerState member = run.players.get(player.getUniqueId().toString());
        return player.isOnline() && "RUNNING".equals(run.state) && member != null && "ACTIVE".equals(member.lifeState);
    }

    private static String environmentAt(Location location) {
        return location.getWorld().getKey() + "|" + location.getBlock().getBiome().getKey();
    }

    private static boolean loaded(RunSnapshot.FacilityInstanceState instance) {
        World world = Bukkit.getWorld(instance.world);
        return world != null && world.isChunkLoaded(instance.x >> 4, instance.z >> 4);
    }

    private static boolean near(Player player, RunSnapshot.FacilityInstanceState instance, double range) {
        return player.getWorld().getName().equals(instance.world) && player.getLocation().distanceSquared(
                new Location(player.getWorld(), instance.x + 0.5, instance.y + 0.5, instance.z + 0.5)) <= range * range;
    }

    private boolean refreshPlan(Player viewer, RunSnapshot.FacilityInstanceState lens) {
        RunSnapshot run = runs.current().orElseThrow();
        if (lens == null || !poweredByReconstruction(run, lens)) return false;
        ReconstructionState.CalibrationPlan previous = run.reconstruction.plans.get(lens.instanceId);
        World siteWorld = Bukkit.getWorld(lens.world);
        if (siteWorld == null) return false;
        if (previous != null && previous.directions.values().stream().anyMatch(trial ->
                !trial.temporary && !siteWorld.isChunkLoaded(trial.x >> 4, trial.z >> 4))) {
            viewer.sendMessage(ChatColor.YELLOW + "기존 배치 방향의 청크가 로드되면 다시 검증할 수 있습니다.");
            return false;
        }
        StakeTerrain.Survey survey = StakeTerrain.survey(run, lens, policy.stakes());
        long seed = ((long) Objects.hash(run.runId, lens.instanceId, run.contentRevision) << 32)
                ^ Objects.hash(run.contentRevision, lens.instanceId, run.runId);
        List<StakeGeometry.Direction> order = StakeGeometry.directions(seed);
        Map<StakeGeometry.Direction, StakeGeometry.Point> fixed = new EnumMap<>(StakeGeometry.Direction.class);
        if (previous != null && policy.revision().equals(previous.revision)) {
            for (Map.Entry<String, ReconstructionState.DirectionTrial> row : previous.directions.entrySet()) {
                ReconstructionState.DirectionTrial trial = row.getValue();
                StakeGeometry.Point position = new StakeGeometry.Point(trial.x, trial.y, trial.z);
                if (!trial.temporary && survey.reachable().contains(position)) {
                    fixed.put(StakeGeometry.Direction.valueOf(row.getKey()), position);
                }
            }
        }
        StakeGeometry.Point origin = StakeTerrain.point(lens);
        StakeGeometry.Plan selected = StakeGeometry.select(origin, order, survey.reachable(), fixed, policy.stakes(), false);
        if (selected == null && survey.complete()) {
            StakeGeometry.Plan possible = StakeGeometry.select(origin, order, survey.possible(), fixed, policy.stakes(), true);
            StakeGeometry.Plan reachable = StakeGeometry.select(origin, order, survey.reachable(), fixed, policy.stakes(), true);
            if (possible != null && reachable != null && possible.physical().size() == reachable.physical().size()) {
                selected = reachable;
            }
        }
        if (selected == null) {
            viewer.sendMessage(ChatColor.YELLOW + "세 방향을 확인할 수 없습니다. 주변 청크와 안전한 지면을 먼저 확인하세요.");
            return false;
        }
        ReconstructionState.CalibrationPlan next = new ReconstructionState.CalibrationPlan();
        next.revision = policy.revision();
        if (previous != null) {
            next.currentDirection = previous.currentDirection;
            next.currentValue = previous.currentValue;
            next.lastFeedbackTick = previous.lastFeedbackTick;
            next.failedAttempts = previous.failedAttempts;
        }
        for (StakeGeometry.Direction direction : order) {
            StakeGeometry.Point location = selected.physical().get(direction);
            if (location == null && !selected.missing().contains(direction)) continue;
            ReconstructionState.DirectionTrial trial = new ReconstructionState.DirectionTrial();
            String id = direction.name();
            trial.offset = new java.util.Random(seed ^ (0x9E3779B97F4A7C15L * (direction.ordinal() + 1)))
                    .nextInt(policy.stakes().minimumOffset(), policy.stakes().maximumOffset() + 1);
            trial.temporary = location == null;
            trial.world = lens.world;
            if (location != null) {
                trial.x = location.x();
                trial.y = location.y();
                trial.z = location.z();
            }
            ReconstructionState.DirectionTrial old = previous == null ? null : previous.directions.get(id);
            if (old != null && old.offset == trial.offset && old.temporary == trial.temporary
                    && (trial.temporary || old.x == trial.x && old.y == trial.y && old.z == trial.z)) {
                RunSnapshot.FacilityInstanceState stake = old.stakeId == null ? null : run.facilities.get(old.stakeId);
                if (stake != null && (!loaded(stake) || validStake(run, lens, stake, old))) trial.stakeId = old.stakeId;
                trial.validated = old.validated;
            }
            next.directions.put(id, trial);
            next.nearbySites.put(id, survey.reachable().stream()
                    .filter(candidate -> StakeGeometry.withinSector(origin, candidate, direction, policy.stakes()))
                    .sorted(Comparator.comparingInt(origin::horizontalDistanceSquared)
                            .thenComparingInt(StakeGeometry.Point::x).thenComparingInt(StakeGeometry.Point::y)
                            .thenComparingInt(StakeGeometry.Point::z))
                    .limit(5).toList());
        }
        if (next.currentDirection == null) next.currentDirection = next.directions.keySet().iterator().next();
        runs.mutateAtomically(candidate -> {
            candidate.reconstruction.plans.put(lens.instanceId, next);
            RunSnapshot.FacilityInstanceState storedLens = candidate.facilities.get(lens.instanceId);
            if ("ASSEMBLED".equals(storedLens.state)) storedLens.state = "CALIBRATING";
            if (previous == null) return;
            for (Map.Entry<String, ReconstructionState.DirectionTrial> old : previous.directions.entrySet()) {
                ReconstructionState.DirectionTrial replacement = next.directions.get(old.getKey());
                String direction = old.getKey();
                if (replacement == null || !replacement.validated) {
                    Set<String> lensProofs = candidate.reconstruction.observations.get("R03_DIRECTION_MATCH");
                    if (lensProofs != null) lensProofs.remove(lens.instanceId + "|" + direction);
                    candidate.committedKeys.remove(policy.proofKey(lens.instanceId, policy.assembly().get(LENS).test() + ":" + direction));
                    if ("READY".equals(storedLens.state)) storedLens.state = "CALIBRATING";
                }
                if (old.getValue().stakeId != null
                        && (replacement == null || !old.getValue().stakeId.equals(replacement.stakeId))) {
                    String stakeId = old.getValue().stakeId;
                    RunSnapshot.FacilityInstanceState existing = candidate.facilities.get(stakeId);
                    if (existing != null) existing.state = "PLACED";
                    Set<String> stakeProofs = candidate.reconstruction.observations.get("R05_STAKE_CALIBRATED");
                    if (stakeProofs != null) stakeProofs.remove(stakeId + "|" + direction);
                    candidate.committedKeys.remove(policy.proofKey(stakeId, policy.stakes().test() + ":" + direction));
                }
            }
        });
        return true;
    }

    public List<Location> stakePlacementTargets(Player player) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.FacilityInstanceState lens = ReconstructionPolicy.readyFacility(run, LENS);
        if (lens == null || !near(player, lens, 16.0) || !refreshPlan(player, lens)) return List.of();
        run = runs.current().orElseThrow();
        if (ReconstructionPolicy.readyFacility(run, LENS) == null) return List.of();
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        World world = Bukkit.getWorld(lens.world);
        if (world == null) return List.of();
        Map<StakeGeometry.Point, String> buildings = buildingLocations(run, lens.world);
        List<Location> targets = new ArrayList<>();
        int temporaryCount = 0;
        for (ReconstructionState.DirectionTrial trial : plan.directions.values()) {
            if (trial.temporary) { temporaryCount++; continue; }
            StakeGeometry.Point point = new StakeGeometry.Point(trial.x, trial.y, trial.z);
            if (buildings.containsKey(point) || !StakeTerrain.buildable(run, world, point, buildings)) return List.of();
            targets.add(new Location(world, point.x(), point.y(), point.z()));
            buildings.put(point, STAKE);
        }
        for (int radius = 1; radius <= 8 && temporaryCount > 0; radius++) {
            for (int x = -radius; x <= radius && temporaryCount > 0; x++) {
                for (int z = -radius; z <= radius && temporaryCount > 0; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    for (int y = -1; y <= 1 && temporaryCount > 0; y++) {
                        StakeGeometry.Point point = new StakeGeometry.Point(lens.x + x, lens.y + y, lens.z + z);
                        if (buildings.containsKey(point) || !StakeTerrain.buildable(run, world, point, buildings)) continue;
                        targets.add(new Location(world, point.x(), point.y(), point.z()));
                        buildings.put(point, STAKE);
                        temporaryCount--;
                    }
                }
            }
        }
        return temporaryCount == 0 ? targets : List.of();
    }

    public void bindStakes(List<RunSnapshot.FacilityInstanceState> stakes) {
        runs.mutateAtomically(run -> {
            RunSnapshot.FacilityInstanceState lens = ReconstructionPolicy.readyFacility(run, LENS);
            ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
            Map<String, RunSnapshot.FacilityInstanceState> unbound = new LinkedHashMap<>();
            for (RunSnapshot.FacilityInstanceState stake : stakes) unbound.put(stake.instanceId, stake);
            for (ReconstructionState.DirectionTrial trial : plan.directions.values()) {
                if (trial.temporary) continue;
                RunSnapshot.FacilityInstanceState stake = unbound.values().stream().filter(value ->
                        value.x == trial.x && value.y == trial.y && value.z == trial.z).findFirst().orElseThrow();
                trial.stakeId = stake.instanceId;
                unbound.remove(stake.instanceId);
            }
            for (ReconstructionState.DirectionTrial trial : plan.directions.values()) {
                if (!trial.temporary) continue;
                trial.stakeId = unbound.keySet().iterator().next();
                unbound.remove(trial.stakeId);
            }
        });
    }

    private void rebindExistingStakes(Player player, RunSnapshot.FacilityInstanceState lens) {
        RunSnapshot run = runs.current().orElseThrow();
        if (!run.discoveryIds.contains("C28") || !poweredByReconstruction(run, lens)
                || run.boss != null && "ACTIVE".equals(run.boss.state)
                || runs.clockNowMillis() - run.players.get(player.getUniqueId().toString()).lastDamageAtEpochMs < 10_000L
                || !refreshPlan(player, lens)) return;
        run = runs.current().orElseThrow();
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        Set<String> held = new java.util.HashSet<>();
        for (ReconstructionState.DirectionTrial row : plan.directions.values()) {
            if (row.stakeId != null) held.add(row.stakeId);
        }
        List<RunSnapshot.FacilityInstanceState> unused = run.facilities.values().stream()
                .filter(stake -> STAKE.equals(stake.facilityType) && !held.contains(stake.instanceId)
                        && lens.world.equals(stake.world) && loaded(stake) && stake.hp > 0)
                .sorted(Comparator.comparing(stake -> stake.instanceId)).toList();
        World world = Bukkit.getWorld(lens.world);
        Map<StakeGeometry.Point, String> buildings = buildingLocations(run, lens.world);
        int next = 0;
        for (Map.Entry<String, ReconstructionState.DirectionTrial> binding : plan.directions.entrySet()) {
            ReconstructionState.DirectionTrial row = binding.getValue();
            if (row.stakeId != null || next >= unused.size()) continue;
            RunSnapshot.FacilityInstanceState stake = unused.get(next++);
            StakeGeometry.Point here = StakeTerrain.point(stake);
            StakeGeometry.Point target = row.temporary ? here : new StakeGeometry.Point(row.x, row.y, row.z);
            if (!StakeTerrain.buildable(run, world, target, buildings)
                    || !here.equals(target) && buildings.containsKey(target)) continue;
            Block before = world.getBlockAt(here.x(), here.y(), here.z());
            Block after = world.getBlockAt(target.x(), target.y(), target.z());
            if (before.getType() != Material.LODESTONE) continue;
            // Determine the replacement under the same validations as initial deployment.
            if (!here.equals(target)) after.setType(Material.LODESTONE, false);
            try {
                runs.mutateAtomically(candidate -> {
                    RunSnapshot.FacilityInstanceState current = candidate.facilities.get(stake.instanceId);
                    current.x = target.x();
                    current.y = target.y();
                    current.z = target.z();
                    current.networkId = lens.networkId;
                    current.state = "PLACED";
                    candidate.reconstruction.plans.get(lens.instanceId).directions.get(binding.getKey()).stakeId = current.instanceId;
                });
            } catch (RuntimeException error) {
                if (!here.equals(target)) after.setType(Material.AIR, false);
                throw error;
            }
            if (!here.equals(target)) before.setType(Material.AIR, false);
            buildings.remove(here);
            buildings.put(target, STAKE);
        }
    }

    private static Map<StakeGeometry.Point, String> buildingLocations(RunSnapshot run, String world) {
        Map<StakeGeometry.Point, String> buildings = new HashMap<>();
        for (RunSnapshot.FacilityInstanceState instance : run.facilities.values()) {
            if (world.equals(instance.world)) buildings.put(StakeTerrain.point(instance), instance.facilityType);
        }
        return buildings;
    }

    private RunSnapshot.FacilityInstanceState lensFor(RunSnapshot run, RunSnapshot.FacilityInstanceState station) {
        if (LENS.equals(station.facilityType)) return station;
        return ReconstructionPolicy.readyFacility(run, LENS);
    }

    private void changeInput(RunSnapshot run, RunSnapshot.FacilityInstanceState station, Action action) {
        RunSnapshot.FacilityInstanceState lens = lensFor(run, station);
        if (lens == null || !run.reconstruction.plans.containsKey(lens.instanceId)) return;
        runs.mutateAtomically(candidate -> {
            ReconstructionState.CalibrationPlan plan = candidate.reconstruction.plans.get(lens.instanceId);
            if ("DIRECTION".equals(action.operation)) plan.currentDirection = action.context;
            else plan.currentValue = Math.clamp(plan.currentValue + action.value,
                    policy.stakes().minimumOffset(), policy.stakes().maximumOffset());
        });
    }

    private void submitLens(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState lens) {
        if (!poweredByReconstruction(run, lens)) return;
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        if (plan == null) return;
        start(player, lens, "LENS_SUBMIT", plan.currentDirection, plan.currentValue, policy.assembly().get(LENS).seconds());
    }

    private void finishLens(Player player, RunSnapshot.FacilityInstanceState lens, ReconstructionState.Experiment work) {
        if (!refreshPlan(player, lens)) return;
        RunSnapshot run = runs.current().orElseThrow();
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        ReconstructionState.DirectionTrial trial = plan.directions.get(work.context);
        int feedbackTick = Bukkit.getCurrentTick();
        if (trial == null || trial.offset != work.value) {
            runs.mutateAtomically(candidate -> candidate.reconstruction.plans.get(lens.instanceId).lastFeedbackTick =
                    Integer.toUnsignedLong(feedbackTick));
            player.sendMessage(ChatColor.YELLOW + (trial == null ? "이 방향에는 교정 신호가 없습니다."
                    : "방향 " + work.context + " · 잔차 " + (trial.offset - work.value)));
            return;
        }
        runs.mutateAtomically(candidate -> {
            ReconstructionState.CalibrationPlan stored = candidate.reconstruction.plans.get(lens.instanceId);
            stored.directions.get(work.context).validated = true;
            if (stored.directions.values().stream().allMatch(direction -> direction.validated)) {
                candidate.facilities.get(lens.instanceId).state = "READY";
                for (String direction : stored.directions.keySet()) {
                    candidate.committedKeys.add(policy.proofKey(lens.instanceId, policy.assembly().get(LENS).test() + ":" + direction));
                    candidate.reconstruction.observe("R03_DIRECTION_MATCH", lens.instanceId + "|" + direction);
                }
            }
        });
    }

    private void submitStake(RunSnapshot run, Player player, RunSnapshot.FacilityInstanceState stake) {
        RunSnapshot.FacilityInstanceState lens = ReconstructionPolicy.readyFacility(run, LENS);
        if (lens == null || !run.discoveryIds.contains("C28") || "CALIBRATED".equals(stake.state)) return;
        if (run.reconstruction.experiments.values().stream().anyMatch(work -> "STAKE_SUBMIT".equals(work.operation))) {
            player.sendMessage(ChatColor.YELLOW + "현재 말뚝 교정이 끝난 후 다음 말뚝을 시험하세요.");
            return;
        }
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        if (plan == null) return;
        for (Map.Entry<String, ReconstructionState.DirectionTrial> row : plan.directions.entrySet()) {
            if (stake.instanceId.equals(row.getValue().stakeId) && validStake(run, lens, stake, row.getValue())) {
                start(player, stake, "STAKE_SUBMIT", row.getKey(), plan.currentValue, policy.stakes().seconds());
                return;
            }
        }
        player.sendMessage(ChatColor.RED + "이 말뚝의 유효한 방향 연결을 확인할 수 없습니다.");
    }

    private void finishStake(Player player, RunSnapshot.FacilityInstanceState stake, ReconstructionState.Experiment work) {
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.FacilityInstanceState lens = ReconstructionPolicy.readyFacility(run, LENS);
        if (lens == null || !refreshPlan(player, lens)) return;
        run = runs.current().orElseThrow();
        if (ReconstructionPolicy.readyFacility(run, LENS) == null) return;
        ReconstructionState.CalibrationPlan plan = run.reconstruction.plans.get(lens.instanceId);
        ReconstructionState.DirectionTrial trial = plan.directions.get(work.context);
        if (trial == null || !validStake(run, lens, stake, trial)) return;
        if (trial.offset != work.value) {
            runs.mutateAtomically(candidate -> candidate.reconstruction.plans.get(lens.instanceId).failedAttempts++);
            player.sendMessage(ChatColor.YELLOW + work.context + " · 잔차 " + (trial.offset - work.value));
            return;
        }
        runs.commitOnceAtomically(policy.proofKey(stake.instanceId, policy.stakes().test() + ":" + work.context),
                "RECONSTRUCTION_TEST_PASSED", "{}", candidate -> {
                    candidate.facilities.get(stake.instanceId).state = "CALIBRATED";
                    candidate.reconstruction.observe("R05_STAKE_CALIBRATED", stake.instanceId + "|" + work.context);
                });
    }

    private boolean validStake(RunSnapshot run, RunSnapshot.FacilityInstanceState lens,
                               RunSnapshot.FacilityInstanceState stake, ReconstructionState.DirectionTrial trial) {
        if (!stake.instanceId.equals(trial.stakeId) || !lens.world.equals(stake.world)
                || !Objects.equals(lens.networkId, stake.networkId) || !poweredByReconstruction(run, lens)
                || !loaded(stake) || stake.hp <= 0.0) return false;
        StakeGeometry.Point point = StakeTerrain.point(stake);
        if (!StakeTerrain.buildable(run, Bukkit.getWorld(stake.world), point, buildingLocations(run, lens.world))) return false;
        return trial.temporary || stake.x == trial.x && stake.y == trial.y && stake.z == trial.z;
    }

    private static String experimentKey(Player player, String instanceId) {
        return instanceId == null ? "portable-analyzer:" + player.getUniqueId() : instanceId;
    }

    private static String actionGlyph(String operation) {
        return switch (operation) {
            case "SCAN" -> "world:research_reconstruction";
            case "RESONANCE", "ENV_REFRESH" -> "discovery_observation_needed";
            case "SAMPLE", "ENVIRONMENT" -> "world:research_specimen";
            case "STRUCTURE_REPAIR", "FRAME_REPAIR" -> "facility_repair";
            case "STRUCTURE_DAMAGE", "FRAME_DAMAGE" -> "facility_damage";
            case "FRAME_JOIN", "PLAN", "LENS_SUBMIT", "STAKE_SUBMIT" -> "world:research_calibration";
            case "POWER" -> "facility_power";
            case "POWER_RECONNECT" -> "facility_disconnected";
            case "REBIND" -> "facility_network";
            default -> null;
        };
    }

    private static void item(Inventory inventory, int slot, Material material, String title, List<String> lore) {
        inventory.setItem(slot, preview(material, title, lore));
    }

    private static ItemStack preview(Material material, String title, List<String> lore) {
        ItemStack icon = new ItemStack(material);
        ItemMeta meta = icon.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + title);
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    private static void button(Inventory inventory, Screen screen, int slot, Material material, String title,
                               String operation, String context, int value) {
        item(inventory, slot, material, title, List.of());
        screen.actions.put(slot, new Action(operation, context, value));
    }

    private record Action(String operation, String context, int value) { }

    private static final class Screen implements InventoryHolder {
        private final UUID owner;
        private final String stationId;
        private final Map<Integer, Action> actions = new HashMap<>();

        private Screen(UUID owner, String stationId) {
            this.owner = owner;
            this.stationId = stationId;
        }

        @Override public Inventory getInventory() { return null; }
    }
}
