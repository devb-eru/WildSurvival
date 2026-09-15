package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.ChatColor;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Durable conversion of owned vanilla storage contents into one registered personal resource. */
final class RawNormalizationService {
    private static final String CHECKPOINT_PREFIX = "RAW:";
    private final RunService runs;
    private final ItemCodexService codex;

    RawNormalizationService(RunService runs, ItemCodexService codex) {
        this.runs = runs;
        this.codex = codex;
    }

    RawNormalizationPolicy.Plan plan(Player player, RawNormalizationPolicy.Definition definition) {
        List<RawNormalizationPolicy.InputStack> stacks = new ArrayList<>();
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            stacks.add(inputStack(slot, item, definition));
        }
        return RawNormalizationPolicy.plan(definition, stacks);
    }

    boolean hasPending(Player player) {
        RunSnapshot snapshot = runs.current().orElse(null);
        return snapshot != null && snapshot.resourceTransactions.values().stream()
                .anyMatch(tx -> player.getUniqueId().toString().equals(tx.ownerUuid)
                        && !tx.rawInputTargetCounts.isEmpty()
                        && ("RESERVED".equals(tx.state) || "PROCESSING".equals(tx.state)));
    }

    String reserve(Player player, RawNormalizationPolicy.Plan plan) {
        String transactionId = "normalize:" + player.getUniqueId() + ":" + UUID.randomUUID();
        String owner = player.getUniqueId().toString();
        ResourceLedger.ReserveResult result = runs.reserveResourceTransaction(transactionId, plan.buttonId(),
                plan.outputId(), ResourceLedger.Scope.PERSONAL, owner, Map.of(), run -> {
                    RunSnapshot.ResourceTransactionState tx = run.resourceTransactions.get(transactionId);
                    CraftTransactionPolicy.stamp(tx, "RAW:" + plan.buttonId() + ":" + plan.takenByMaterial(),
                            "MATERIAL", plan.outputId(), 1, null, null, 1.0);
                    tx.rawInputTargetCounts.putAll(plan.targetByMaterial());
                    tx.rawInputAmounts.putAll(plan.takenByMaterial());
                    RunSnapshot.PlayerState state = run.players.get(owner);
                    plan.targetByMaterial().forEach((material, target) ->
                            state.pendingPhysicalItemCounts.put(checkpoint(transactionId, material), target));
                });
        if (result != ResourceLedger.ReserveResult.RESERVED) {
            player.sendMessage(ChatColor.RED + "원자재 등록 예약 실패: " + result);
            return null;
        }
        return transactionId;
    }

    boolean reconcileInput(Player player, RunSnapshot.ResourceTransactionState tx) {
        if (tx == null || tx.rawInputTargetCounts == null || tx.rawInputTargetCounts.isEmpty()) return false;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return false;
        RawNormalizationPolicy.Definition definition = RawNormalizationPolicy.definition(tx.costId);
        Map<String, Integer> pending = new LinkedHashMap<>();
        for (var entry : tx.rawInputTargetCounts.entrySet()) {
            String key = checkpoint(tx.transactionId, entry.getKey());
            if (state.pendingPhysicalItemCounts.containsKey(key)) pending.put(entry.getKey(), entry.getValue());
        }
        if (pending.isEmpty()) return true;
        for (var entry : pending.entrySet()) {
            int actual = countEligible(player, definition, entry.getKey());
            if (actual < entry.getValue()) {
                player.sendMessage(ChatColor.RED + "원자재 등록 복구 대기: " + entry.getKey()
                        + " 현재 " + actual + " / 목표 " + entry.getValue());
                return false;
            }
        }
        for (var entry : pending.entrySet()) {
            int surplus = countEligible(player, definition, entry.getKey()) - entry.getValue();
            if (surplus > 0) takeEligible(player, definition, entry.getKey(), surplus);
        }
        player.saveData();
        for (var entry : pending.entrySet()) {
            if (countEligible(player, definition, entry.getKey()) != entry.getValue()) return false;
        }
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState owner = run.players.get(player.getUniqueId().toString());
            pending.keySet().forEach(material -> owner.pendingPhysicalItemCounts
                    .remove(checkpoint(tx.transactionId, material)));
        });
        return true;
    }

    private int countEligible(Player player, RawNormalizationPolicy.Definition definition, String material) {
        int count = 0;
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack != null && stack.getType().name().equals(material) && codex.itemId(stack) == null
                    && definition.accepts(inputStack(slot, stack, definition)))
                count += stack.getAmount();
        }
        return count;
    }

    private void takeEligible(Player player, RawNormalizationPolicy.Definition definition,
                              String material, int amount) {
        int remaining = amount;
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack == null || !stack.getType().name().equals(material) || codex.itemId(stack) != null
                    || !definition.accepts(inputStack(slot, stack, definition))) continue;
            int taken = Math.min(stack.getAmount(), remaining);
            stack.setAmount(stack.getAmount() - taken);
            if (stack.getAmount() == 0) player.getInventory().setItem(slot, null);
            remaining -= taken;
        }
        if (remaining != 0) throw new IllegalStateException("Reserved raw input disappeared: " + material);
    }

    private static String checkpoint(String transactionId, String material) {
        return CHECKPOINT_PREFIX + transactionId + ":" + material;
    }

    private RawNormalizationPolicy.InputStack inputStack(int slot, ItemStack item,
                                                         RawNormalizationPolicy.Definition definition) {
        int nutrition = 0;
        if (definition.food()) {
            FoodProperties food = item.getData(DataComponentTypes.FOOD);
            FoodProperties vanilla = new ItemStack(item.getType()).getData(DataComponentTypes.FOOD);
            if (food != null && vanilla != null && food.nutrition() == vanilla.nutrition())
                nutrition = Math.max(0, food.nutrition());
        }
        return new RawNormalizationPolicy.InputStack(slot, item.getType().name(), item.getAmount(),
                codex.itemId(item), Tag.LOGS.isTagged(item.getType()), nutrition);
    }
}
