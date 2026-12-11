package com.lsc.corp.wsplugin.research;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.CostValuePolicy;
import com.lsc.corp.wsplugin.economy.ResourceLedger;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.HashMap;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Party research journal with persisted RCOST reservation and active-time processing. */
public final class ResearchService implements Listener {
    private final RunService runs;
    private final GuiPresentation gui;
    private final Map<String, ProductionContentCatalog.ResearchEntry> researchById;
    private final List<ProductionContentCatalog.ResearchEntry> ordered;
    private final ReconstructionPolicy reconstruction = ReconstructionPolicy.standard();
    private Predicate<Player> portableAnalyzer = ignored -> false;
    private long lastWorkTick;

    public ResearchService(RunService runs, ProductionContentCatalog production, GuiPresentation gui) {
        this.runs = runs;
        this.gui = gui;
        this.researchById = Map.copyOf(production.researchById());
        this.ordered = researchById.values().stream()
                .sorted(Comparator.comparingInt(ProductionContentCatalog.ResearchEntry::minimumDay)
                        .thenComparing(ProductionContentCatalog.ResearchEntry::id))
                .toList();
    }

    public void setPortableAnalyzer(Predicate<Player> predicate) {
        portableAnalyzer = java.util.Objects.requireNonNull(predicate);
    }

    public void restore() {
        if (runs.current().isEmpty()) return;
        runs.mutate(run -> {
            for (ProductionContentCatalog.ResearchEntry entry : ordered) {
                run.researchNodes.computeIfAbsent(entry.id(), id -> {
                    RunSnapshot.ResearchNodeState state = new RunSnapshot.ResearchNodeState();
                    state.researchId = id;
                    return state;
                });
            }
            ResearchTransactionRecovery.reconcile(run, researchById);
            refreshAvailability(run);
        });
        if (!"RUNNING".equals(runs.current().orElseThrow().state)) return;
        for (String transactionId : ResearchTransactionRecovery.refundableOrphanIds(
                runs.current().orElseThrow(), researchById)) {
            runs.cancelResourceReservation(transactionId, "RESEARCH_TARGET_MISSING_DURING_RECOVERY");
        }
        List<String> reserved = runs.current().orElseThrow().resourceTransactions.values().stream()
                .filter(transaction -> transaction.costId != null && transaction.costId.startsWith("RCOST-")
                        && "RESERVED".equals(transaction.state))
                .map(transaction -> transaction.transactionId).toList();
        for (String transactionId : reserved) {
            runs.beginResourceTransaction(transactionId, run -> {
                RunSnapshot.ResourceTransactionState transaction = run.resourceTransactions.get(transactionId);
                RunSnapshot.ResearchNodeState state = run.researchNodes.get(transaction.targetId);
                if (state != null) state.state = "PROCESSING";
            });
        }
    }

    public void tick() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !"RUNNING".equals(snapshot.state)) return;
        long now = runs.clockNowMillis();
        long delta = lastWorkTick == 0L ? 0L : Math.max(0L, Math.min(2_000L, now - lastWorkTick));
        lastWorkTick = now;
        if (delta > 0L) processResearch(delta, now);
        snapshot = runs.current().orElse(null);
        if (snapshot == null) return;
        if (needsRefresh(snapshot)) runs.mutate(this::refreshAvailability);
    }

    public void open(Player player) {
        if (!runs.isMember(player)) return;
        restore();
        RunSnapshot snapshot = runs.current().orElseThrow();
        Inventory inventory = gui.createInventory(player, new ResearchHolder(player.getUniqueId()), GuiPresentation.Screen.RESEARCH,
                ChatColor.DARK_GREEN + "파티 연구 원장");
        ItemStack border = gui.icon(player, named(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()), "blank");
        for (int slot = 0; slot < 9; slot++) inventory.setItem(slot, border);
        inventory.setItem(4, named(Material.LECTERN, ChatColor.GREEN + "Season 1 연구",
                List.of(ChatColor.WHITE + "공용 연구 " + ordered.size() + "개",
                        ChatColor.GRAY + "좌클릭: 개인 원장 · 우클릭: 공용 원장",
                        ChatColor.GRAY + "공용 원장은 활성 FAC-S16이 필요합니다.")));
        int slot = 9;
        for (ProductionContentCatalog.ResearchEntry entry : ordered) {
            RunSnapshot.ResearchNodeState state = snapshot.researchNodes.get(entry.id());
            String phase = state == null ? "HIDDEN" : state.state;
            gui.setIcon(player, inventory, slot++, icon(entry, phase), glyph(entry, phase));
        }
        inventory.setItem(49, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ResearchHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
        if (event.getRawSlot() == 49) {
            player.closeInventory();
            return;
        }
        int index = event.getRawSlot() - 9;
        if (index < 0 || index >= ordered.size()) return;
        ProductionContentCatalog.ResearchEntry entry = ordered.get(index);
        RunSnapshot.ResearchNodeState state = runs.current().orElseThrow().researchNodes.get(entry.id());
        if (state == null) return;
        if ("HIDDEN".equals(state.state)) {
            player.sendMessage(ChatColor.YELLOW + "최소 Day " + entry.minimumDay() + " · " + entry.prerequisiteText());
            return;
        }
        if (!"READY".equals(state.state)) {
            if (Set.of("QUEUED", "PROCESSING", "PAUSED", "ANALYZED").contains(state.state)) {
                if (resumeAtAvailableStation(player, entry, state)) return;
                player.sendMessage(ChatColor.YELLOW + entry.id() + " 진행 " + progress(state) + "% · " + state.state);
            } else if (Set.of("UNLOCKED", "MASTERED").contains(state.state)) {
                player.sendMessage(ChatColor.GREEN + entry.id() + " 연구 완료");
            } else {
                player.sendMessage(ChatColor.RED + "연구 증거가 부족합니다: " + entry.comparisonInput());
            }
            return;
        }
        startResearch(player, entry, event.isRightClick() ? ResourceLedger.Scope.SHARED : ResourceLedger.Scope.PERSONAL);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ResearchHolder) event.setCancelled(true);
    }

    private void refreshAvailability(RunSnapshot run) {
        Set<String> completed = new LinkedHashSet<>();
        run.researchNodes.values().stream()
                .filter(value -> "UNLOCKED".equals(value.state) || "MASTERED".equals(value.state))
                .forEach(value -> completed.add(value.researchId));
        Set<String> discoveries = new LinkedHashSet<>(run.discoveryIds);
        run.discoveryNodes.values().stream()
                .filter(value -> "DISCOVERED".equals(value.state) || "MASTERED".equals(value.state))
                .forEach(value -> discoveries.add(value.discoveryId));
        for (ProductionContentCatalog.ResearchEntry entry : ordered) {
            RunSnapshot.ResearchNodeState state = run.researchNodes.get(entry.id());
            if (state == null || !ResearchPolicy.refreshableState(state.state)) continue;
            state.state = availability(run, entry, discoveries, completed);
        }
    }

    private void startResearch(Player player, ProductionContentCatalog.ResearchEntry entry, ResourceLedger.Scope scope) {
        RunSnapshot run = runs.current().orElseThrow();
        ReconstructionPolicy.Research definition = reconstruction.research().get(entry.id());
        if (definition != null && !"READY".equals(ResearchPolicy.reconstructionAvailability(run, definition))) {
            player.sendMessage(ChatColor.RED + "재건 연구의 선행 조건과 비교 증거를 확인하세요.");
            return;
        }
        String owner = player.getUniqueId().toString();
        if (!runs.isRunningMember(player) || !"ACTIVE".equals(run.players.get(owner).lifeState)) return;
        String station = definition == null ? null : chooseStation(run, player);
        if (definition != null && station == null) {
            player.sendMessage(ChatColor.RED + "가동 중인 연구 단말에 접근하거나 휴대 분석기를 보유하세요.");
            return;
        }
        long baseDuration = entry.durationSeconds() * 1_000L;
        long duration = portable(station) ? baseDuration * 3 / 2 : baseDuration;
        if (scope == ResourceLedger.Scope.SHARED && (!run.sharedLedgerUnlocked
                || !FacilityStateAccess.active(run, "FAC-S16"))) {
            player.sendMessage(ChatColor.RED + "공용 결제에는 활성 FAC-S16이 필요합니다.");
            return;
        }
        Map<String, Integer> balance = scope == ResourceLedger.Scope.SHARED
                ? run.resources : run.players.get(owner).personalResources;
        Map<String, Integer> planned = CostValuePolicy.plan(entry.cost(), runs.effectivePartySize(), balance);
        if (planned == null) {
            player.sendMessage(ChatColor.RED + "정확한 RCOST 동가치 조합이 부족합니다: " + entry.costId());
            return;
        }
        String transactionId = "cost:research:" + entry.costId();
        ResourceLedger.ReserveResult reserved = runs.reserveResourceTransaction(transactionId, entry.costId(),
                entry.id(), scope, scope == ResourceLedger.Scope.PERSONAL ? owner : null, planned, snapshot -> {
                    RunSnapshot.ResearchNodeState state = snapshot.researchNodes.get(entry.id());
                    state.state = "QUEUED";
                    state.startedByUuid = owner;
                    state.startedAtEpochMs = runs.clockNowMillis();
                    state.durationMillis = duration;
                    if (station != null) snapshot.reconstruction.researchStations.put(entry.id(), station);
                    state.processedMillis = 0L;
                    state.reservedCost.clear();
                    state.reservedCost.putAll(planned);
                });
        if (reserved == ResourceLedger.ReserveResult.ALREADY_COMMITTED) {
            player.sendMessage(ChatColor.GREEN + "이미 완료된 연구입니다.");
            return;
        }
        if (reserved != ResourceLedger.ReserveResult.RESERVED) {
            player.sendMessage(ChatColor.RED + "연구 비용 예약 실패: " + reserved);
            return;
        }
        boolean processingStarted = runs.beginResourceTransaction(transactionId, snapshot -> {
            RunSnapshot.ResearchNodeState state = snapshot.researchNodes.get(entry.id());
            state.state = "PROCESSING";
            state.completesAtEpochMs = 0L;
        });
        if (processingStarted) {
            player.sendMessage(ChatColor.GREEN + entry.id() + " 연구 시작 · " + duration / 1_000L + "초");
        } else {
            player.sendMessage(ChatColor.YELLOW + entry.id()
                    + " 연구 비용이 예약되었습니다. 처리 재개를 기다리는 중입니다.");
        }
    }

    private void processResearch(long deltaMillis, long now) {
        List<String> completed = new ArrayList<>();
        Map<String, Integer> occupied = new HashMap<>();
        runs.mutateTransient(run -> {
            for (ProductionContentCatalog.ResearchEntry entry : ordered) {
                RunSnapshot.ResearchNodeState state = run.researchNodes.get(entry.id());
                if (state == null || !"PROCESSING".equals(state.state) || state.durationMillis <= 0L) continue;
                RunSnapshot.ResourceTransactionState transaction = run.resourceTransactions.values().stream()
                        .filter(value -> entry.id().equals(value.targetId) && "PROCESSING".equals(value.state))
                        .findFirst().orElse(null);
                if (transaction == null) continue;
                String station = run.reconstruction.researchStations.get(entry.id());
                if (station != null && !availableResearchSlot(run, station, occupied)) continue;
                state.processedMillis = Math.min(state.durationMillis, state.processedMillis + deltaMillis);
                if (state.processedMillis >= state.durationMillis) completed.add(entry.id());
            }
        });
        for (String researchId : completed) {
            ProductionContentCatalog.ResearchEntry entry = ordered.stream()
                    .filter(value -> value.id().equals(researchId)).findFirst().orElseThrow();
            String transactionId = "cost:research:" + entry.costId();
            boolean committed = runs.commitResourceTransaction(transactionId, "RESEARCH_UNLOCKED",
                    "{\"researchId\":\"" + researchId + "\",\"costId\":\"" + entry.costId() + "\"}", run -> {
                        RunSnapshot.ResearchNodeState state = run.researchNodes.get(researchId);
                        state.state = "UNLOCKED";
                        state.completedAtEpochMs = now;
                        state.unlockCommitted = true;
                        run.reconstruction.researchStations.remove(researchId);
                    });
            if (committed) runs.broadcast(ChatColor.GREEN + "연구 완료: " + researchId);
        }
    }

    private String chooseStation(RunSnapshot run, Player player) {
        for (RunSnapshot.FacilityInstanceState station : run.facilities.values()) {
            if (!usableTerminal(station) || !station.world.equals(player.getWorld().getName())) continue;
            if (player.getLocation().distanceSquared(new org.bukkit.Location(
                    player.getWorld(), station.x + 0.5, station.y + 0.5, station.z + 0.5)) <= 64.0) return station.instanceId;
        }
        return portableAnalyzer.test(player) ? "portable:" + player.getUniqueId() : null;
    }

    private boolean availableResearchSlot(RunSnapshot run, String station, Map<String, Integer> occupied) {
        if (portable(station)) {
            String owner = station.substring("portable:".length());
            Player player = Bukkit.getPlayer(UUID.fromString(owner));
            RunSnapshot.PlayerState state = run.players.get(owner);
            return player != null && state != null && "ACTIVE".equals(state.lifeState) && portableAnalyzer.test(player)
                    && occupied.merge(station, 1, Integer::sum) <= 1;
        }
        RunSnapshot.FacilityInstanceState terminal = run.facilities.get(station);
        return usableTerminal(terminal) && occupied.merge(station, 1, Integer::sum)
                <= com.lsc.corp.wsplugin.facility.FacilityPolicy.workSlots(2, terminal.level);
    }

    private boolean resumeAtAvailableStation(Player player, ProductionContentCatalog.ResearchEntry entry,
                                             RunSnapshot.ResearchNodeState state) {
        if (!reconstruction.research().containsKey(entry.id())
                || !player.getUniqueId().toString().equals(state.startedByUuid)) return false;
        RunSnapshot run = runs.current().orElseThrow();
        String original = run.reconstruction.researchStations.get(entry.id());
        if (original != null && availableResearchSlot(run, original, new HashMap<>())) return false;
        String candidateStation = chooseStation(run, player);
        if (candidateStation == null) return false;
        long baseDuration = entry.durationSeconds() * 1_000L;
        long newDuration = portable(candidateStation) ? baseDuration * 3 / 2 : baseDuration;
        runs.mutateAtomically(candidate -> {
            RunSnapshot.ResearchNodeState work = candidate.researchNodes.get(entry.id());
            if (work.durationMillis > 0) work.processedMillis = work.processedMillis * newDuration / work.durationMillis;
            work.durationMillis = newDuration;
            candidate.reconstruction.researchStations.put(entry.id(), candidateStation);
        });
        player.sendMessage(ChatColor.GREEN + "가용한 연구 장치에서 기존 비용과 진행률로 재개합니다.");
        return true;
    }

    private static boolean portable(String station) {
        return station != null && station.startsWith("portable:");
    }

    private static boolean usableTerminal(RunSnapshot.FacilityInstanceState station) {
        if (station == null || !"FAC-S06".equals(station.facilityType) || !"ACTIVE".equals(station.state)) return false;
        org.bukkit.World world = Bukkit.getWorld(station.world);
        return world != null && world.isChunkLoaded(station.x >> 4, station.z >> 4);
    }

    private static int progress(RunSnapshot.ResearchNodeState state) {
        return state.durationMillis <= 0L ? 0
                : (int) Math.min(100L, Math.round(state.processedMillis * 100.0 / state.durationMillis));
    }

    private boolean needsRefresh(RunSnapshot run) {
        Set<String> completed = new LinkedHashSet<>();
        run.researchNodes.values().stream()
                .filter(value -> "UNLOCKED".equals(value.state) || "MASTERED".equals(value.state))
                .forEach(value -> completed.add(value.researchId));
        Set<String> discoveries = new LinkedHashSet<>(run.discoveryIds);
        run.discoveryNodes.values().stream()
                .filter(value -> "DISCOVERED".equals(value.state) || "MASTERED".equals(value.state))
                .forEach(value -> discoveries.add(value.discoveryId));
        for (ProductionContentCatalog.ResearchEntry entry : ordered) {
            RunSnapshot.ResearchNodeState state = run.researchNodes.get(entry.id());
            if (state == null) return true;
            if (!ResearchPolicy.refreshableState(state.state)) continue;
            String expected = availability(run, entry, discoveries, completed);
            if (!expected.equals(state.state)) return true;
        }
        return false;
    }

    private String availability(RunSnapshot run, ProductionContentCatalog.ResearchEntry entry,
                                Set<String> discoveries, Set<String> completed) {
        var survival = com.lsc.corp.wsplugin.world.SurvivalProgressionRules.standard();
        if (survival.interruptCore().requiredResearchId().equals(entry.id())) {
            return ResearchPolicy.availability(run.day, survival.interruptCore().minimumDay(),
                    survival.interruptCore().researchInputs().requiredDiscovery(), discoveries, completed,
                    survival.dayThirtyNineObserved(run));
        }
        ReconstructionPolicy.Research definition = reconstruction.research().get(entry.id());
        return definition == null
                ? ResearchPolicy.availability(run.day, entry.minimumDay(), entry.prerequisiteText(), discoveries, completed, false)
                : ResearchPolicy.reconstructionAvailability(run, definition);
    }

    private static String glyph(ProductionContentCatalog.ResearchEntry entry, String state) {
        return switch (state) {
            case "UNLOCKED", "MASTERED" -> "world:state_complete";
            case "QUEUED", "PROCESSING", "PAUSED", "ANALYZED" -> "world:state_active";
            case "READY" -> "world:input";
            case "HYPOTHESIZED" -> "world:research_hypothesis";
            case "OBSERVABLE" -> observationGlyph(entry.id());
            default -> "world:state_locked";
        };
    }

    private static String observationGlyph(String id) {
        return switch (id) {
            case "RS-D01-SAMPLE" -> "world:research_specimen";
            case "RS-D03-SEPARATION", "RS-D13-TOXIN", "RS-D21-MOBILE-PURIFY" -> "world:research_purification";
            case "RS-D05-DOCTRINE-I", "RS-D15-DOCTRINE-II" -> "world:research_doctrine";
            case "RS-D07-FIELD-REPAIR" -> "world:research_facility";
            case "RS-D41-REBUILD-A", "RS-D42-REBUILD-B", "RS-D43-REBUILD-C", "RS-D44-REBUILD-D" ->
                    "world:research_reconstruction";
            case "RS-D49-CALIBRATION" -> "world:research_calibration";
            default -> "discovery_observation_needed";
        };
    }

    private static ItemStack icon(ProductionContentCatalog.ResearchEntry entry, String state) {
        Material material = switch (state) {
            case "UNLOCKED", "MASTERED" -> Material.LIME_DYE;
            case "QUEUED", "PROCESSING", "PAUSED", "ANALYZED" -> Material.CLOCK;
            case "READY" -> Material.REDSTONE_TORCH;
            case "HYPOTHESIZED" -> Material.WRITABLE_BOOK;
            case "OBSERVABLE" -> Material.PAPER;
            default -> Material.BLACK_DYE;
        };
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.WHITE + "상태: " + state + " · 최소 Day " + entry.minimumDay());
        lore.add(ChatColor.GRAY + "선행: " + entry.prerequisiteText());
        lore.add(ChatColor.GRAY + "비교: " + entry.comparisonInput());
        lore.add(ChatColor.GRAY + "비용 G/M/S/X: " + entry.cost().get("general") + "/"
                + entry.cost().get("metal") + "/" + entry.cost().get("signal") + "/"
                + entry.cost().get("specialist"));
        lore.add(ChatColor.GRAY + "시간 " + entry.durationSeconds() + "초");
        lore.add(ChatColor.AQUA + "해금: " + entry.unlockText());
        if ("READY".equals(state)) lore.add(ChatColor.YELLOW + "좌클릭 개인 / 우클릭 공용 결제");
        if ("HYPOTHESIZED".equals(state)) lore.add(ChatColor.RED + "정확한 비교 증거가 더 필요합니다.");
        return named(material, color(state) + entry.id(), lore);
    }

    private static ChatColor color(String state) {
        return switch (state) {
            case "UNLOCKED", "MASTERED" -> ChatColor.GREEN;
            case "QUEUED", "PROCESSING", "PAUSED", "ANALYZED" -> ChatColor.GOLD;
            case "READY", "HYPOTHESIZED" -> ChatColor.YELLOW;
            case "OBSERVABLE" -> ChatColor.WHITE;
            default -> ChatColor.DARK_GRAY;
        };
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static final class ResearchHolder implements InventoryHolder {
        private final UUID owner;
        private ResearchHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return null; }
    }
}
