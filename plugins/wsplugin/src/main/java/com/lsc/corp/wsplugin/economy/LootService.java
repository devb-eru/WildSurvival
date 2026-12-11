package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.growth.NaturalEnemyRewardPolicy;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class LootService implements Listener {
    private final JavaPlugin plugin;
    private final RunService runs;
    private final ProductionContentCatalog content;
    private final ItemCodexService codex;
    private final EquipmentService equipment;
    private final GrowthService growth;
    private final TelemetryService telemetry;
    private final GuiPresentation gui;

    public LootService(JavaPlugin plugin, RunService runs, ProductionContentCatalog content, ItemCodexService codex,
                       EquipmentService equipment, GrowthService growth, TelemetryService telemetry, GuiPresentation gui) {
        this.plugin = plugin;
        this.runs = runs;
        this.content = content;
        this.codex = codex;
        this.equipment = equipment;
        this.growth = growth;
        this.telemetry = telemetry;
        this.gui = gui;
    }

    public boolean rewardEnemy(String transactionId, ProductionContentCatalog.EnemyEntry enemy,
                               Collection<Player> contributors) {
        ProductionContentCatalog.LootEntry table = requireTable(enemy.lootTableId());
        if (!enemy.rewardsPlayers() || table.noReward()) return false;
        RunSnapshot before = runs.current().orElseThrow();
        boolean naturalSource = transactionId.startsWith("natural-enemy:");
        if (naturalSource && before.naturalEnemyLootRollsByDay.getOrDefault(before.day, 0)
                >= NaturalEnemyRewardPolicy.lootRollBudget(before.day)) return false;
        List<String> eligible = eligibleContributors(before, contributors);
        if (eligible.isEmpty()) return false;
        List<String> owners = eligible.stream().sorted(Comparator
                .comparingInt((String id) -> before.players.get(id).lootValueReceived)
                .thenComparing(Comparator.naturalOrder())).toList();
        int day = before.day;
        List<String> guaranteedPool = table.guaranteedPool();
        List<String> specialtyPool = table.specialtyPool();
        if ("ELITE".equals(table.profile())) {
            ProductionContentCatalog.LootEntry dayTable = representativeDayTable(day);
            guaranteedPool = dayTable.guaranteedPool();
            specialtyPool = dayTable.specialtyPool();
        }
        int pity = before.lootPityCounters == null ? 0
                : before.lootPityCounters.getOrDefault(table.profile(), 0);
        long seed = LootRollPolicy.transactionSeed(before.seed, transactionId);
        LootRollPolicy.RollResult result = LootRollPolicy.roll(
                table, seed, guaranteedPool, specialtyPool, pity, day);
        List<PendingRoll> rolls = createRolls(result, owners, day, seed);
        boolean committed = runs.commitOnce("loot-roll:" + transactionId, "LOOT_ROLLED",
                "{\"transactionId\":\"" + transactionId + "\",\"lootTableId\":\""
                        + table.id() + "\",\"entries\":" + rolls.size() + "}", run -> {
                    if (run.lootTransactions == null) run.lootTransactions = new LinkedHashMap<>();
                    if (run.lootPityCounters == null) run.lootPityCounters = new LinkedHashMap<>();
                    RunSnapshot.LootTransactionState transaction = new RunSnapshot.LootTransactionState();
                    transaction.transactionId = transactionId;
                    transaction.sourceId = enemy.id();
                    transaction.lootTableId = table.id();
                    transaction.eligibleContributors.addAll(eligible);
                    transaction.rolledAtEpochMs = System.currentTimeMillis();
                    for (PendingRoll roll : rolls) queueRoll(run, transaction, roll);
                    transaction.claimed = transaction.rolledEntries.stream().allMatch(entry -> entry.queued);
                    run.lootTransactions.put(transactionId, transaction);
                    run.lootPityCounters.put(table.profile(), result.nextPityCounter());
                    if (naturalSource) run.naturalEnemyLootRollsByDay.merge(day, 1, Integer::sum);
                });
        if (!committed) return false;
        deliverOnline(eligible);
        telemetry.event(before.runId, "LOOT_CLAIM_QUEUED", "{\"transactionId\":\"" + transactionId
                + "\",\"owners\":" + eligible.size() + "}");
        return true;
    }

    public boolean rewardBoss(String transactionId, ProductionContentCatalog.BossEntry boss,
                              Collection<Player> contributors) {
        ProductionContentCatalog.LootEntry table = requireTable(boss.lootTableId());
        if (table.noReward()) return false;
        RunSnapshot before = runs.current().orElseThrow();
        List<String> eligible = eligibleBossRecipients(before);
        if (eligible.isEmpty()) return false;
        List<String> owners = eligible.stream().sorted(Comparator
                .comparingInt((String id) -> before.players.get(id).lootValueReceived)
                .thenComparing(Comparator.naturalOrder())).toList();
        int partySize = Math.max(1, runs.effectivePartySize());
        List<PendingRoll> awards = new ArrayList<>();
        int cursor = 0;
        for (ProductionContentCatalog.LootFixedEntry fixed : table.fixedEntries()) {
            int amount = fixed.amountForPartySize(partySize);
            if ("RUN_PROOF".equals(fixed.scope())) {
                awards.add(new PendingRoll("ITEM", fixed.itemId(), amount, owners.getFirst(), 100));
            } else {
                for (int index = 0; index < amount; index++) {
                    awards.add(new PendingRoll("RESOURCE", fixed.itemId(), 1,
                            owners.get(cursor++ % owners.size()), 1));
                }
            }
        }
        List<String> equipmentChoices = chooseBossEquipmentChoices(table.equipmentSelectionProfile(), before.day,
                LootRollPolicy.transactionSeed(before.seed, transactionId));
        boolean committed = runs.commitOnce("loot-roll:" + transactionId, "BOSS_LOOT_ROLLED",
                "{\"transactionId\":\"" + transactionId + "\",\"lootTableId\":\""
                        + table.id() + "\",\"entries\":" + awards.size() + "}", run -> {
                    RunSnapshot.LootTransactionState transaction = new RunSnapshot.LootTransactionState();
                    transaction.transactionId = transactionId;
                    transaction.sourceId = boss.id();
                    transaction.lootTableId = table.id();
                    transaction.eligibleContributors.addAll(eligible);
                    transaction.equipmentChoiceIds.addAll(equipmentChoices);
                    transaction.equipmentChoiceResolved = equipmentChoices.isEmpty();
                    transaction.rolledAtEpochMs = System.currentTimeMillis();
                    for (ProductionContentCatalog.LootFixedEntry fixed : table.fixedEntries()) {
                        if (!"RUN_PROOF".equals(fixed.scope())) continue;
                        run.committedKeys.add("proof:" + fixed.itemId());
                        if (fixed.itemId().matches("WSP-REBUILD-PART-[A-D]")) {
                            run.reconstructionPartIds.add(fixed.itemId().substring(fixed.itemId().length() - 1));
                        }
                    }
                    for (PendingRoll award : awards) queueRoll(run, transaction, award);
                    transaction.claimed = transaction.rolledEntries.stream().allMatch(entry -> entry.queued);
                    run.lootTransactions.put(transactionId, transaction);
                });
        if (!committed) return false;
        deliverOnline(eligible);
        openBossChoiceForOnline(transactionId);
        telemetry.event(before.runId, "BOSS_LOOT_CLAIM_QUEUED", "{\"transactionId\":\""
                + transactionId + "\",\"owners\":" + eligible.size() + "}");
        return true;
    }

    public void deliverPending(Player player) {
        codex.flushPending(player);
        equipment.reconcilePendingRewards(player);
        unresolvedBossChoiceFor(player).ifPresent(transaction -> openBossChoice(player, transaction));
    }

    private void queueRoll(RunSnapshot run, RunSnapshot.LootTransactionState transaction, PendingRoll roll) {
        RunSnapshot.PlayerState owner = run.players.get(roll.ownerUuid);
        if (owner == null) return;
        if (owner.pendingRegisteredItems == null) owner.pendingRegisteredItems = new LinkedHashMap<>();
        if (owner.pendingEquipmentRewards == null) owner.pendingEquipmentRewards = new ArrayList<>();
        if (owner.pendingBlueprintUnlocks == null) owner.pendingBlueprintUnlocks = new LinkedHashSet<>();
        switch (roll.kind) {
            case "RESOURCE", "ITEM" -> owner.pendingRegisteredItems.merge(roll.itemId, roll.amount, Integer::sum);
            case "EQUIPMENT" -> owner.pendingEquipmentRewards.add(roll.itemId);
            case "BLUEPRINT" -> owner.pendingBlueprintUnlocks.add(roll.itemId);
            default -> throw new IllegalStateException("Unknown queued loot kind " + roll.kind);
        }
        owner.lootValueReceived += roll.value;
        RunSnapshot.LootRollState stored = new RunSnapshot.LootRollState();
        stored.kind = roll.kind;
        stored.itemId = roll.itemId;
        stored.amount = roll.amount;
        stored.ownerUuid = roll.ownerUuid;
        stored.queued = true;
        transaction.rolledEntries.add(stored);
    }

    private List<PendingRoll> createRolls(LootRollPolicy.RollResult result, List<String> owners,
                                          int day, long seed) {
        List<PendingRoll> rolls = new ArrayList<>();
        int cursor = 0;
        for (Map.Entry<String, Integer> resource : result.resources().entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList()) {
            String owner = owners.get(cursor++ % owners.size());
            double multiplier = player(owner).map(growth::resourceMultiplier).orElse(1.0);
            int amount = Math.max(1, (int) Math.floor(resource.getValue() * multiplier));
            rolls.add(new PendingRoll("RESOURCE", resource.getKey(), amount, owner, amount));
        }
        if (!result.equipmentRarity().isBlank()) {
            String equipmentId = chooseEquipment(result.equipmentRarity(), day, seed);
            if (equipmentId != null) {
                String owner = owners.get(cursor % owners.size());
                rolls.add(new PendingRoll(result.blueprint() ? "BLUEPRINT" : "EQUIPMENT",
                        equipmentId, 1, owner, result.blueprint() ? 30 : 50));
            }
        }
        return List.copyOf(rolls);
    }

    private String chooseEquipment(String requestedRarity, int day, long seed) {
        List<String> rarityOrder = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "ABYSSAL");
        int requested = Math.max(0, rarityOrder.indexOf(requestedRarity));
        for (int rarityIndex = requested; rarityIndex >= 0; rarityIndex--) {
            String rarity = rarityOrder.get(rarityIndex);
            List<String> candidates = content.equipmentById().values().stream()
                    .filter(entry -> !entry.utility() && entry.firstDay() <= day && rarity.equals(entry.rarity()))
                    .map(ProductionContentCatalog.EquipmentEntry::id).sorted().toList();
            if (!candidates.isEmpty()) {
                return candidates.get(new SplittableRandom(seed ^ rarity.hashCode()).nextInt(candidates.size()));
            }
        }
        return null;
    }

    private List<String> chooseBossEquipmentChoices(String profile, int day, long seed) {
        if (profile == null || profile.isBlank()) return List.of();
        List<String> candidates = content.equipmentById().values().stream()
                .filter(entry -> entry.firstDay() <= day)
                .filter(entry -> entry.id().startsWith(profile))
                .map(ProductionContentCatalog.EquipmentEntry::id).sorted().toList();
        if (candidates.isEmpty()) return List.of();
        return BossRewardChoicePolicy.draw(candidates, seed ^ profile.hashCode(), 3);
    }

    @EventHandler
    public void onBossChoiceClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof BossEquipmentChoiceHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !player.getUniqueId().equals(holder.playerId)) return;
        int index = switch (event.getRawSlot()) { case 11 -> 0; case 13 -> 1; case 15 -> 2; default -> -1; };
        RunSnapshot snapshot = runs.current().orElse(null);
        RunSnapshot.LootTransactionState transaction = snapshot == null ? null
                : snapshot.lootTransactions.get(holder.transactionId);
        if (transaction == null || transaction.equipmentChoiceResolved || index < 0
                || index >= transaction.equipmentChoiceIds.size()) return;
        runs.mutate(run -> run.lootTransactions.get(holder.transactionId).equipmentVotes
                .put(player.getUniqueId().toString(), index));
        player.sendMessage(ChatColor.AQUA + "보스 장비 투표: "
                + equipmentName(transaction.equipmentChoiceIds.get(index)));
        player.closeInventory();
        resolveBossChoiceIfReady(holder.transactionId);
    }

    @EventHandler
    public void onBossChoiceDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof BossEquipmentChoiceHolder) event.setCancelled(true);
    }

    @EventHandler
    public void onBossChoiceClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof BossEquipmentChoiceHolder holder)
                || !(event.getPlayer() instanceof Player player)) return;
        Bukkit.getScheduler().runTask(plugin, () -> unresolvedBossChoiceFor(player)
                .filter(transaction -> transaction.transactionId.equals(holder.transactionId))
                .ifPresent(transaction -> openBossChoice(player, transaction)));
    }

    private void openBossChoiceForOnline(String transactionId) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        RunSnapshot.LootTransactionState transaction = snapshot.lootTransactions.get(transactionId);
        if (transaction == null || transaction.equipmentChoiceResolved) return;
        for (Player player : runs.onlineMembers()) {
            if (transaction.eligibleContributors.contains(player.getUniqueId().toString())) {
                openBossChoice(player, transaction);
            }
        }
    }

    private void openBossChoice(Player player, RunSnapshot.LootTransactionState transaction) {
        if (transaction.equipmentVotes.containsKey(player.getUniqueId().toString())) return;
        Inventory inventory = gui.createInventory(player, new BossEquipmentChoiceHolder(player.getUniqueId(), transaction.transactionId), GuiPresentation.Screen.BOSS_LOOT_VOTE,
                ChatColor.DARK_RED + "보스 장비 3개 중 파티 투표");
        int[] slots = {11, 13, 15};
        for (int index = 0; index < transaction.equipmentChoiceIds.size(); index++) {
            String id = transaction.equipmentChoiceIds.get(index);
            ProductionContentCatalog.EquipmentEntry entry = content.equipmentById().get(id);
            Material material = entry == null ? Material.BARRIER : Material.matchMaterial(entry.displayMaterial());
            ItemStack icon = new ItemStack(material == null ? Material.BARRIER : material);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + equipmentName(id));
            meta.setLore(List.of(ChatColor.GRAY + id, ChatColor.YELLOW + "클릭하여 파티 투표"));
            icon.setItemMeta(meta);
            inventory.setItem(slots[index], icon);
        }
        player.openInventory(inventory);
    }

    private java.util.Optional<RunSnapshot.LootTransactionState> unresolvedBossChoiceFor(Player player) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null) return java.util.Optional.empty();
        String id = player.getUniqueId().toString();
        return run.lootTransactions.values().stream()
                .filter(transaction -> !transaction.equipmentChoiceResolved
                        && transaction.eligibleContributors.contains(id)
                        && !transaction.equipmentVotes.containsKey(id))
                .findFirst();
    }

    private void resolveBossChoiceIfReady(String transactionId) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        RunSnapshot.LootTransactionState transaction = snapshot.lootTransactions.get(transactionId);
        if (transaction == null || transaction.equipmentChoiceResolved) return;
        Set<String> eligibleOnline = transaction.eligibleContributors.stream()
                .filter(id -> player(id).map(Player::isOnline).orElse(false)).collect(java.util.stream.Collectors.toSet());
        if (eligibleOnline.isEmpty() || !transaction.equipmentVotes.keySet().containsAll(eligibleOnline)) return;
        int winner = BossRewardChoicePolicy.winner(transaction.equipmentVotes,
                transaction.equipmentChoiceIds.size());
        String selected = transaction.equipmentChoiceIds.get(Math.min(winner, transaction.equipmentChoiceIds.size() - 1));
        String owner = transaction.eligibleContributors.stream().filter(snapshot.players::containsKey)
                .min(Comparator.comparingInt((String id) -> snapshot.players.get(id).lootValueReceived)
                        .thenComparing(Comparator.naturalOrder())).orElseThrow();
        boolean committed = runs.commitOnce("boss-equipment-choice:" + transactionId,
                "BOSS_EQUIPMENT_CHOICE_COMMITTED", "{\"transactionId\":\"" + transactionId
                        + "\",\"equipmentId\":\"" + selected + "\"}", run -> {
                    RunSnapshot.LootTransactionState stored = run.lootTransactions.get(transactionId);
                    queueRoll(run, stored, new PendingRoll("EQUIPMENT", selected, 1, owner, 50));
                    stored.equipmentChoiceResolved = true;
                    stored.claimed = stored.rolledEntries.stream().allMatch(entry -> entry.queued);
                });
        if (!committed) return;
        deliverOnline(transaction.eligibleContributors);
        runs.broadcast(ChatColor.GOLD + "보스 장비 투표 확정: " + equipmentName(selected));
    }

    private String equipmentName(String id) {
        ProductionContentCatalog.EquipmentEntry entry = content.equipmentById().get(id);
        return entry == null ? id : entry.name();
    }

    private ProductionContentCatalog.LootEntry representativeDayTable(int day) {
        String profile = day >= 41 ? "COMBAT-D50" : day >= 31 ? "COMBAT-D40"
                : day >= 21 ? "COMBAT-D30" : day >= 11 ? "COMBAT-D20" : "COMBAT-D10";
        return content.lootById().values().stream().filter(entry -> profile.equals(entry.profile()))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing loot profile " + profile));
    }

    private List<String> eligibleContributors(RunSnapshot run, Collection<Player> contributors) {
        Set<String> result = new LinkedHashSet<>();
        for (Player player : contributors) {
            String id = player.getUniqueId().toString();
            if (run.registeredPlayers.contains(id) && run.players.containsKey(id)) result.add(id);
        }
        return List.copyOf(result);
    }

    private static List<String> eligibleBossRecipients(RunSnapshot run) {
        return run.registeredPlayers.stream().filter(run.players::containsKey)
                .filter(id -> !Set.of("DEAD", "DEAD_PENDING").contains(run.players.get(id).lifeState))
                .distinct().toList();
    }

    private void deliverOnline(List<String> eligible) {
        for (String owner : eligible) player(owner).ifPresent(player -> {
            deliverPending(player);
            player.sendMessage(ChatColor.GREEN + "전투 전리품이 개인 보상함에 정산되었습니다.");
        });
    }

    private java.util.Optional<Player> player(String uuid) {
        try {
            return java.util.Optional.ofNullable(org.bukkit.Bukkit.getPlayer(UUID.fromString(uuid)));
        } catch (IllegalArgumentException ignored) {
            return java.util.Optional.empty();
        }
    }

    private ProductionContentCatalog.LootEntry requireTable(String id) {
        ProductionContentCatalog.LootEntry table = content.lootById().get(id);
        if (table == null) throw new IllegalArgumentException("Unknown loot table " + id);
        return table;
    }

    private static final class BossEquipmentChoiceHolder implements InventoryHolder {
        private final UUID playerId;
        private final String transactionId;

        private BossEquipmentChoiceHolder(UUID playerId, String transactionId) {
            this.playerId = playerId;
            this.transactionId = transactionId;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private record PendingRoll(String kind, String itemId, int amount, String ownerUuid, int value) { }
}
