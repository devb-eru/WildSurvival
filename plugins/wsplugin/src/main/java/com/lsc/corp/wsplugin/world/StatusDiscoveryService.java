package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

public final class StatusDiscoveryService implements Listener {
    private static final String HELP_REQUEST = "HELP_REQUEST:";
    private static final String C10 = "C10";
    private final JavaPlugin plugin;
    private final RunService runs;
    private final ProductionContentCatalog content;
    private final ItemCodexService codex;
    private final DiscoveryService discoveries;
    private final GuiPresentation gui;
    private final StatusDiscoveryRules rules = StatusDiscoveryRules.S1;
    private final StatusDiscoveryPolicy policy = new StatusDiscoveryPolicy(rules);
    private BooleanSupplier combatActive = () -> false;
    private Predicate<Player> activeManagedPoison = ignored -> false;

    public StatusDiscoveryService(JavaPlugin plugin, RunService runs, ProductionContentCatalog content,
                                  ItemCodexService codex, DiscoveryService discoveries, GuiPresentation gui) {
        this.plugin = plugin;
        this.runs = runs;
        this.content = content;
        this.codex = codex;
        this.discoveries = discoveries;
        this.gui = gui;
        rules.verify(content);
    }

    public void setCombatActive(BooleanSupplier combatActive) {
        this.combatActive = java.util.Objects.requireNonNull(combatActive);
    }

    public void setActiveManagedPoison(Predicate<Player> activeManagedPoison) {
        this.activeManagedPoison = java.util.Objects.requireNonNull(activeManagedPoison);
    }

    public void tick() {
        for (String id : StatusDiscoveryRules.NODES) reconcile(id, null);
    }

    public void survived(Player target, String status, String sourceId) {
        if ("TEST_LAB".equals(sourceId)) return;
        var definition = content.statusesById().get(status);
        if (definition == null || !definition.executableBaseline()) return;
        record("C08", StatusDiscoveryPolicy.SURVIVED + status, target);
    }

    public void resisted(Player target, String status, UUID source, String sourceId, String executionId) {
        RunSnapshot run = activeRun(target);
        if (run == null || "TEST_LAB".equals(sourceId) || executionId == null || executionId.isBlank()
                || (source != null && run.registeredPlayers.contains(source.toString()))) return;
        if (combatActive.getAsBoolean()) combatSuccess("RESIST", target, status + ":" + executionId);
    }

    public void cleared(Player target, String status, String action, String actionId, boolean duringCombat) {
        String method = rules.cleanseMethods().get(action);
        if (method == null) return;
        if (rules.neutralizableStatuses().contains(status)) {
            record("C09", StatusDiscoveryPolicy.NEUTRALIZED + status + ":" + method, target);
        }
        if (duringCombat) combatSuccess("CLEANSE", target, actionId);
    }

    public boolean combatActive() {
        return combatActive.getAsBoolean();
    }

    public void requestedHelp(Player target, long downedAt) {
        RunSnapshot run = runs.current().orElse(null);
        if (!c10Window(run) || !runs.isRunningMember(target) || downedAt <= 0L) return;
        var member = run.players.get(target.getUniqueId().toString());
        if (member != null && Set.of("DOWNED", "BEING_REVIVED").contains(member.lifeState)) {
            discoveries.recordEvidence(C10, helpProof(target, downedAt), target, false);
        }
    }

    public void rescued(Player rescuer, Player target, long downedAt) {
        RunSnapshot run = activeRun(rescuer);
        if (run == null || rescuer.getUniqueId().equals(target.getUniqueId()) || downedAt <= 0L
                || !run.registeredPlayers.contains(target.getUniqueId().toString())) return;
        String lifeProof = target.getUniqueId() + ":" + downedAt;
        if (combatActive.getAsBoolean()) combatSuccess("RESCUE", rescuer, lifeProof);
        if (c10Window(run) && policy.values(run, C10, HELP_REQUEST)
                .contains(lifeProof)) {
            discoveries.recordEvidence(C10, "LIVE_HELP_REQUEST_AND_RESCUE", rescuer, true);
        }
    }

    private static String helpProof(Player target, long downedAt) {
        return HELP_REQUEST + target.getUniqueId() + ":" + downedAt;
    }

    private static boolean c10Window(RunSnapshot run) {
        return run != null && "SEASON_1".equals(run.runType) && "RUNNING".equals(run.state)
                && run.day >= 11 && run.day <= 20 && run.discoveryIds.contains("C08") && !run.discoveryIds.contains(C10);
    }

    private void combatSuccess(String type, Player actor, String actionId) {
        var bytes = (actor.getUniqueId() + ":" + actionId).getBytes(StandardCharsets.UTF_8);
        record("C11", StatusDiscoveryPolicy.COMBAT + type + ":" + UUID.nameUUIDFromBytes(bytes), actor);
    }

    private void record(String id, String observation, Player actor) {
        var run = activeRun(actor);
        if (policy.available(run, content.discoveriesById().get(id))) {
            discoveries.recordEvidence(id, observation, actor, false);
            reconcile(id, actor);
        }
    }

    private void reconcile(String id, Player actor) {
        var run = runs.current().orElse(null);
        if (!policy.available(run, content.discoveriesById().get(id))) return;
        String conclusion = policy.conclusion(run, id);
        if (conclusion != null) discoveries.recordEvidence(id, conclusion, actor, true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHoney(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        var poison = player.getPotionEffect(PotionEffectType.POISON);
        if (event.getItem().getType() != Material.HONEY_BOTTLE || poison == null
                || poison.getDuration() == 1 || activeManagedPoison.test(player)) return;
        var run = activeRun(player);
        if (run == null) return;
        boolean duringCombat = combatActive.getAsBoolean();
        long consumedAt = runs.clockNowMillis();
        Bukkit.getScheduler().runTask(plugin, () -> {
            var current = activeRun(player);
            if (current != null && current.runId.equals(run.runId) && !player.hasPotionEffect(PotionEffectType.POISON)
                    && !activeManagedPoison.test(player)) {
                cleared(player, "POISON", "HONEY_BOTTLE", "honey:" + consumedAt, duringCombat);
            }
        });
    }

    /** Null station denotes the held portable analyzer, never a virtual research terminal. */
    public boolean open(Player player, RunSnapshot.FacilityInstanceState station) {
        var run = activeRun(player);
        String stationId = station == null ? null : station.instanceId;
        if (run == null || !validStation(run, player, stationId) || run.day < 11) return false;
        show(run, player, stationId);
        return true;
    }

    private void show(RunSnapshot run, Player player, String stationId) {
        var screen = new AnalysisScreen(run.runId, player.getUniqueId(), stationId);
        screen.inventory = gui.createInventory(player, screen, GuiPresentation.Screen.STATUS_OBSERVATION,
                ChatColor.DARK_AQUA + "상태 관측");
        var inventory = screen.inventory;
        inventory.setItem(20, button(player, run, "C08", Material.WRITABLE_BOOK, "신체 반응 기록",
                "world:research_specimen",
                "서로 다른 해로운 상태를 겪고 생존",
                "상태 표본 2종과 약초를 분석합니다."));
        inventory.setItem(22, button(player, run, "C09", Material.BREWING_STAND, "중화 원리",
                "world:research_purification",
                "독·화상·출혈 중 두 종류를 다른 방법으로 해제",
                "우유·꿀·약초·정화 표본 중 세 범주를 실험합니다."));
        inventory.setItem(24, button(player, run, "C11", Material.SPYGLASS, "상태 관측 배열",
                "discovery_observation_needed",
                "관측한 표본 " + policy.sampleCount(run, "C11", StatusDiscoveryPolicy.COMPARED) + "/" + rules.c11ComparedSamples()
                        + " · 전투 대응 " + policy.values(run, "C11", StatusDiscoveryPolicy.COMBAT).size()
                        + "/" + rules.c11CombatSuccesses(),
                stationId == null ? "휴대 분석기에서 표본을 한 번에 최대 2개 비교합니다." : "보유한 상태 표본을 비교합니다."));
        inventory.setItem(49, item(Material.BARRIER, "닫기", List.of()));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof AnalysisScreen screen)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !screen.owner.equals(player.getUniqueId())) return;
        int slot = event.getRawSlot();
        if (slot == 49) {
            Bukkit.getScheduler().runTask(plugin, () -> player.closeInventory());
            return;
        }
        if (slot != 20 && slot != 22 && slot != 24) return;
        Bukkit.getScheduler().runTask(plugin, () -> inspect(player, screen, slot));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AnalysisScreen) event.setCancelled(true);
    }

    private void inspect(Player player, AnalysisScreen screen, int slot) {
        var run = activeRun(player);
        if (run == null || !screen.runId.equals(run.runId) || player.getOpenInventory().getTopInventory() != screen.inventory
                || !validStation(run, player, screen.stationId)) return;
        if (combatActive.getAsBoolean()) {
            player.sendMessage(ChatColor.YELLOW + "전투가 끝난 뒤 상태 표본을 분석할 수 있습니다.");
            return;
        }
        String node = slot == 20 ? "C08" : slot == 22 ? "C09" : "C11";
        if (!policy.available(run, content.discoveriesById().get(node))) return;
        if (slot == 20) analyzeMedicalSamples(run, player);
        else if (slot == 22) combineRemedies(player);
        else compareSamples(run, player, screen.stationId == null ? rules.portableSampleCapacity() : rules.samples().size());
        show(runs.current().orElseThrow(), player, screen.stationId);
    }

    private void analyzeMedicalSamples(RunSnapshot run, Player player) {
        var samples = heldSamples(player);
        if (samples.size() < rules.c08AnalyzedSamples() || codex.countItem(player, rules.medicineItem()) <= 0) {
            player.sendMessage(ChatColor.YELLOW + "서로 다른 상태 표본 2종과 약초 1개를 준비하세요.");
            return;
        }
        for (String sample : policy.newSamples(run, "C08", StatusDiscoveryPolicy.ANALYZED,
                samples, rules.c08AnalyzedSamples())) {
            describeSample(player, sample);
            record("C08", StatusDiscoveryPolicy.ANALYZED + sample, player);
        }
    }

    private void combineRemedies(Player player) {
        Set<String> categories = new LinkedHashSet<>();
        if (player.getInventory().contains(Material.MILK_BUCKET)) categories.add("MILK");
        if (player.getInventory().contains(Material.HONEY_BOTTLE)) categories.add("HONEY");
        if (codex.countItem(player, rules.medicineItem()) > 0) categories.add("HERB");
        if (codex.countItem(player, rules.purificationSample()) > 0) categories.add("PURIFICATION");
        String trial = policy.combination(categories);
        if (trial == null) {
            player.sendMessage(ChatColor.YELLOW + "우유·꿀·약초·정화 표본 중 서로 다른 세 범주를 준비하세요.");
            return;
        }
        record("C09", StatusDiscoveryPolicy.COMBINATION + trial, player);
    }

    private void compareSamples(RunSnapshot run, Player player, int capacity) {
        var samples = policy.newSamples(run, "C11", StatusDiscoveryPolicy.COMPARED, heldSamples(player), capacity);
        if (samples.isEmpty()) player.sendMessage(ChatColor.YELLOW + "아직 비교하지 않은 상태 표본을 준비하세요.");
        for (String sample : samples) {
            describeSample(player, sample);
            record("C11", StatusDiscoveryPolicy.COMPARED + sample, player);
        }
    }

    private void describeSample(Player player, String sample) {
        var status = content.statusesById().get(rules.samples().get(sample));
        player.sendMessage(ChatColor.AQUA + status.name() + " · 강도 " + status.baseStrength()
                + " / 기본 지속시간 " + status.standardDurationSeconds() + "초");
    }

    private Set<String> heldSamples(Player player) {
        var samples = new LinkedHashSet<String>();
        for (String id : rules.samples().keySet()) {
            if (codex.countItem(player, id) > 0) samples.add(id);
        }
        return samples;
    }

    private RunSnapshot activeRun(Player player) {
        if (!player.isOnline() || player.isDead() || !runs.isRunningMember(player)) return null;
        var run = runs.current().orElse(null);
        if (run == null || !"SEASON_1".equals(run.runType)) return null;
        var member = run.players.get(player.getUniqueId().toString());
        return member != null && "ACTIVE".equals(member.lifeState) ? run : null;
    }

    private boolean validStation(RunSnapshot run, Player player, String stationId) {
        if (stationId == null) return codex.countItem(player, rules.portableItem()) > 0;
        var station = FacilityStateAccess.instances(run).get(stationId);
        return station != null && rules.researchFacility().equals(station.facilityType) && "ACTIVE".equals(station.state)
                && station.world.equals(player.getWorld().getName())
                && player.getWorld().isChunkLoaded(station.x >> 4, station.z >> 4)
                && player.getLocation().distanceSquared(new Location(player.getWorld(), station.x + 0.5,
                        station.y + 0.5, station.z + 0.5)) <= 64.0;
    }

    private ItemStack button(Player player, RunSnapshot run, String id, Material material, String name,
                             String availableGlyph, String... description) {
        var lore = new ArrayList<>(List.of(description));
        var node = content.discoveriesById().get(id);
        String glyph = availableGlyph;
        if (run.discoveryIds.contains(id)) {
            lore.add(ChatColor.GREEN + "발견 완료");
            glyph = "discovery_recorded";
        } else if (!policy.available(run, node)) {
            glyph = "world:state_locked";
            var missing = node.prerequisiteIds().stream().filter(prior -> !run.discoveryIds.contains(prior)).toList();
            lore.add(ChatColor.GRAY + "Day " + node.recommendedDayMin() + "+"
                    + (missing.isEmpty() ? "" : " · 선행 " + String.join(", ", missing)));
        } else lore.add(ChatColor.YELLOW + "클릭하여 분석");
        return gui.icon(player, item(material, name, lore), glyph);
    }

    private static ItemStack item(Material material, String name, List<String> lore) {
        var result = new ItemStack(material);
        var meta = result.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + name);
        meta.setLore(lore);
        result.setItemMeta(meta);
        return result;
    }

    private static final class AnalysisScreen implements InventoryHolder {
        private final String runId;
        private final UUID owner;
        private final String stationId;
        private Inventory inventory;

        private AnalysisScreen(String runId, UUID owner, String stationId) {
            this.runId = runId;
            this.owner = owner;
            this.stationId = stationId;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
