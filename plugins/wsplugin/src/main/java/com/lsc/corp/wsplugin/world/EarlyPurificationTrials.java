package com.lsc.corp.wsplugin.world;

import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.RULES;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.continueExposure;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.eligibleDay;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.prerequisites;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.qualifyingField;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.sampleKey;
import static com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.sustained;

import com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.Exposure;
import com.lsc.corp.wsplugin.world.EarlyPurificationPolicy.Sample;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.EnemyEntry;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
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

/** Registers verified sample, synthesis, and sustained purifier evidence for the Day 21 route. */
public final class EarlyPurificationTrials implements Listener {
    private static final String PORTABLE_KEY = "purification-portable-sustained";
    private static final String NETWORK_FIELD_KEY = "purification-network-field:";
    private static final int FIRST_SAMPLE_SLOT = 11;

    private final RunService runs;
    private final ItemCodexService codex;
    private final DiscoveryService discoveries;
    private final Map<UUID, Exposure> exposure = new HashMap<>();
    private int reconciliationTick;

    public EarlyPurificationTrials(RunService runs, ItemCodexService codex, DiscoveryService discoveries) {
        this.runs = runs;
        this.codex = codex;
        this.discoveries = discoveries;
    }

    public boolean rewardPressureSample(Player actor, String runId, String encounterId, Integer slot, UUID entityId,
                                        EnemyEntry enemy, String variant) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !run.runId.equals(runId) || !canAct(run, actor) || slot == null
                || !EarlyPurificationPolicy.eligiblePressureSample(run, encounterId, slot, entityId.toString(),
                enemy, variant)) return false;
        var source = RULES.pressureSamples();
        boolean committed = codex.grantResourceOnceAtomically(actor, source.resourceId(), source.amount(),
                EarlyPurificationPolicy.pressureSampleKey(encounterId), candidate -> {
                    var budget = candidate.seasonDay.lockedResourceBudgets;
                    budget.set(source.budgetLane(), budget.get(source.budgetLane()) - source.budgetCost());
                    candidate.encounters.get(encounterId).defeatedSpawnSlots.add(slot);
                });
        if (committed) actor.sendMessage(ChatColor.GREEN + "공세에서 변이 파편 1개를 확보했습니다.");
        return committed;
    }

    public void open(Player player) {
        RunSnapshot run = runs.current().orElse(null);
        if (!canAnalyze(run, player)) {
            player.sendMessage(ChatColor.YELLOW + "변이 표본 분석은 Day 21부터 가능합니다. Day 20 보스 격파와 휴대 분석기를 확인하세요.");
            return;
        }
        var holder = new SampleHolder(player.getUniqueId());
        holder.inventory = Bukkit.createInventory(holder, 27, ChatColor.DARK_AQUA + "변이 표본 분석");
        for (int index = 0; index < RULES.samples().size(); index++) {
            Sample sample = RULES.samples().get(index);
            ItemStack icon = new ItemStack(Material.valueOf(sample.display()));
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.AQUA + sample.label());
            String status = run.committedKeys.contains(sampleKey(sample))
                    ? "분석 완료" : "등록된 실물 1개를 보유한 상태에서 클릭";
            meta.setLore(List.of(ChatColor.GRAY + status));
            icon.setItemMeta(meta);
            holder.inventory.setItem(FIRST_SAMPLE_SLOT + index, icon);
        }
        player.openInventory(holder.inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof SampleHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
        RunSnapshot run = runs.current().orElse(null);
        int index = event.getRawSlot() - FIRST_SAMPLE_SLOT;
        if (index < 0 || index >= RULES.samples().size() || !canAnalyze(run, player)) return;
        Sample sample = RULES.samples().get(index);
        if (codex.countItem(player, sample.itemId()) < 1) {
            player.sendMessage(ChatColor.YELLOW + sample.label() + " 1개가 필요합니다.");
            return;
        }
        if (runs.commitOnceAtomically(sampleKey(sample), "MUTATION_SAMPLE_ANALYZED",
                "{\"category\":\"" + sample.category() + "\",\"itemId\":\"" + sample.itemId() + "\"}",
                candidate -> { })) {
            player.sendMessage(ChatColor.GREEN + sample.label() + " 분석을 기록했습니다.");
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SampleHolder) event.setCancelled(true);
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state) || !eligibleDay(run, "C14")) {
            exposure.clear();
            return;
        }
        if (reconciliationTick++ % 20 == 0) {
            reconcile(run, "C14", EarlyPurificationPolicy::analyzedSamples, "THREE_REGISTERED_MUTATION_SAMPLE_CLASSES");
            run = runs.current().orElseThrow();
            reconcile(run, "C15", EarlyPurificationPolicy::verifiedCatalystSynthesis, "WATER_AMETHYST_METAL_REACTION_COMPLETED");
            run = runs.current().orElseThrow();
        }
        boolean needsPortableProof = !run.committedKeys.contains(PORTABLE_KEY) && !run.discoveryIds.contains("C16");
        boolean needsNetworkProof = run.day >= 24 && run.discoveryIds.contains("C16")
                && !run.discoveryIds.contains("C17");
        if (needsPortableProof || needsNetworkProof) observePortable(run, needsPortableProof);
        run = runs.current().orElseThrow();
        reconcile(run, "C16",
                current -> current.committedKeys.contains(PORTABLE_KEY), "PORTABLE_FIELD_SUSTAINED");
        if (needsNetworkProof) observeNetwork(runs.current().orElseThrow());
    }

    private void reconcile(RunSnapshot run, String discovery, Predicate<RunSnapshot> verified, String evidence) {
        if (!run.discoveryIds.contains(discovery) && prerequisites(run, discovery) && verified.test(run)) {
            discoveries.recordEvidence(discovery, evidence, null, true);
        }
    }

    private void observePortable(RunSnapshot run, boolean primary) {
        long now = runs.clockNowMillis();
        long outputTime = runs.clockTick() * 50L;
        Set<UUID> present = new HashSet<>();
        for (Player player : runs.onlineMembers()) {
            UUID id = player.getUniqueId();
            if (!canAct(run, player)) continue;
            Location location = player.getLocation();
            Exposure previous = exposure.get(id);
            String preferred = previous != null && run.runId.equals(previous.runId()) ? previous.facilityId() : null;
            String purifier = qualifyingField(run, location.getWorld().getName(), location.getX(), location.getY(),
                    location.getZ(), now, preferred, facility -> primary
                            || !run.committedKeys.contains(NETWORK_FIELD_KEY + facility));
            if (purifier == null) continue;
            present.add(id);
            Exposure current = continueExposure(previous, run.runId, purifier, outputTime);
            exposure.put(id, current);
            if (sustained(current, outputTime)) {
                String key = primary ? PORTABLE_KEY : NETWORK_FIELD_KEY + purifier;
                runs.commitOnceAtomically(key, "PORTABLE_PURIFICATION_SUSTAINED",
                        "{\"facilityId\":\"" + purifier + "\",\"player\":\"" + id + "\"}", candidate -> { });
                exposure.clear();
                return;
            }
        }
        exposure.keySet().retainAll(present);
    }

    private void observeNetwork(RunSnapshot run) {
        long now = runs.clockNowMillis();
        var facilities = FacilityStateAccess.instances(run).values().stream()
                .filter(value -> "ACTIVE".equals(value.state) && value.hp > 0.0
                        && !FacilityStateAccess.expired(value, now))
                .toList();
        boolean portableReady = run.committedKeys.stream().filter(key -> key.startsWith(NETWORK_FIELD_KEY)).count() >= 3L;
        for (Player player : runs.onlineMembers()) {
            if (!canAct(run, player)) continue;
            Location location = player.getLocation();
            String world = location.getWorld().getName();
            for (RunSnapshot.FacilityInstanceState base : facilities) {
                if (!world.equals(base.world) || location.distanceSquared(
                        new Location(location.getWorld(), base.x + 0.5, base.y, base.z + 0.5)) > 25) continue;
                boolean linked = "FAC-S13".equals(base.facilityType) && base.networkId != null
                        && facilities.stream().anyMatch(neighbor -> neighbor != base
                                && world.equals(neighbor.world) && base.networkId.equals(neighbor.networkId));
                boolean analyzed = portableReady && Set.of("FAC-S06", "FAC-S07", "FAC-S20").contains(base.facilityType);
                if (!linked && !analyzed) continue;
                discoveries.recordEvidence("C17", linked ? "LIVE_PURIFIER_NETWORK:" + base.instanceId
                        : "THREE_PORTABLE_OUTPUTS_ANALYZED:" + base.instanceId, player, true);
                return;
            }
        }
    }

    private boolean canAnalyze(RunSnapshot run, Player player) {
        return run != null && prerequisites(run, "C14") && canAct(run, player)
                && codex.countItem(player, RULES.analyzerItemId()) > 0;
    }

    private static boolean canAct(RunSnapshot run, Player player) {
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        return "RUNNING".equals(run.state) && run.registeredPlayers.contains(player.getUniqueId().toString())
                && state != null && "ACTIVE".equals(state.lifeState);
    }

    private static final class SampleHolder implements InventoryHolder {
        private final UUID owner;
        private Inventory inventory;

        private SampleHolder(UUID owner) {
            this.owner = owner;
        }

        @Override public Inventory getInventory() {
            return inventory;
        }
    }
}
