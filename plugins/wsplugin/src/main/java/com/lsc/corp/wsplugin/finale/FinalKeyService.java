package com.lsc.corp.wsplugin.finale;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Projects the single committed, signed key into its owner's inventory. */
public final class FinalKeyService {
    private static final NamespacedKey SIGNATURE = new NamespacedKey("wsplugin", "final_signal_key");
    private final RunService runs;
    private final ItemCodexService codex;

    public FinalKeyService(RunService runs, ItemCodexService codex) {
        this.runs = runs;
        this.codex = codex;
    }

    public static boolean canIssue(RunSnapshot run, String currentTransaction) {
        return !run.finalObjective.signalKeyAvailable
                && !active(run.finalObjective.state)
                && run.resourceTransactions.values().stream().noneMatch(tx ->
                        FinalProgressionRules.KEY_RECIPE.equals(tx.costId)
                                && FinalProgressionRules.KEY.equals(tx.outputId)
                                && !tx.transactionId.equals(currentTransaction)
                                && ("RESERVED".equals(tx.state) || "PROCESSING".equals(tx.state)));
    }

    public static boolean active(String state) {
        return state != null && ("ACTIVATING".equals(state) || state.startsWith("ACTIVE_STAGE_")
                || "RESOLVING".equals(state));
    }

    public static void issue(RunSnapshot run, RunSnapshot.ResourceTransactionState transaction) {
        if (!canIssue(run, transaction.transactionId)) throw new IllegalStateException("A Final signal key already exists");
        run.finalObjective.signalKeyId = transaction.transactionId;
        run.finalObjective.signalKeyOwnerUuid = transaction.ownerUuid;
        run.finalObjective.signalKeyAvailable = true;
        run.finalObjective.signalKeyDeliveryPending = true;
    }

    public void recoverLegacyKey(RunSnapshot run) {
        if (run.finalObjective.signalKeyId != null) return;
        RunSnapshot.ResourceTransactionState receipt = run.resourceTransactions.values().stream().filter(tx ->
                        FinalProgressionRules.KEY_RECIPE.equals(tx.costId) && FinalProgressionRules.KEY.equals(tx.outputId)
                                && "COMMITTED".equals(tx.state) && run.players.containsKey(tx.ownerUuid))
                .max(java.util.Comparator.comparingLong(tx -> tx.committedAtEpochMs)).orElse(null);
        if (receipt == null) return;
        boolean consumed = run.finalObjective.uniqueInputReserved
                && run.committedKeys.contains("final-stage1:" + run.runId);
        runs.commitOnceAtomically("restore-final-key:" + run.runId, "FINAL_KEY_RECEIPT_RESTORED", "{}", candidate -> {
            RunSnapshot.FinalState state = candidate.finalObjective;
            state.signalKeyId = receipt.transactionId;
            state.signalKeyOwnerUuid = receipt.ownerUuid;
            state.signalKeyAvailable = !consumed;
            state.signalKeyDeliveryPending = !consumed;
        });
    }

    public boolean holds(Player player, RunSnapshot run) {
        RunSnapshot.FinalState state = run.finalObjective;
        if (!state.signalKeyAvailable || !player.getUniqueId().toString().equals(state.signalKeyOwnerUuid)) return false;
        return slot(player, signature(run)) >= 0;
    }

    /** The durable state is committed first. A retry observes the same signature in player data. */
    public void reconcile(Player player) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.finalObjective.signalKeyId == null
                || !player.getUniqueId().toString().equals(run.finalObjective.signalKeyOwnerUuid)) return;
        RunSnapshot.FinalState state = run.finalObjective;
        String signature = signature(run);
        if (!state.signalKeyAvailable) {
            boolean removed = false;
            for (int slot = 0; slot <= 35; slot++) {
                if (!matches(player.getInventory().getItem(slot), signature)) continue;
                player.getInventory().setItem(slot, null);
                removed = true;
            }
            if (removed) player.saveData();
            return;
        }
        if (!state.signalKeyDeliveryPending) return;
        if (slot(player, signature) < 0) {
            int empty = firstEmpty(player);
            if (empty < 0) return;
            var item = codex.registeredItem(FinalProgressionRules.KEY, 1);
            var meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(SIGNATURE, PersistentDataType.STRING, signature);
            item.setItemMeta(meta);
            player.getInventory().setItem(empty, item);
        }
        player.saveData();
        runs.mutateAtomically(candidate -> {
            if (state.signalKeyId.equals(candidate.finalObjective.signalKeyId)) {
                candidate.finalObjective.signalKeyDeliveryPending = false;
            }
        });
    }

    private static String signature(RunSnapshot run) {
        return run.runId + ":" + run.finalObjective.signalKeyId;
    }

    private int slot(Player player, String signature) {
        for (int slot = 0; slot <= 35; slot++) {
            if (matches(player.getInventory().getItem(slot), signature)) return slot;
        }
        return -1;
    }

    private boolean matches(ItemStack item, String signature) {
        return FinalProgressionRules.KEY.equals(codex.itemId(item))
                && signature.equals(item.getItemMeta().getPersistentDataContainer().get(SIGNATURE, PersistentDataType.STRING));
    }

    public boolean isSignedKey(ItemStack item) {
        return FinalProgressionRules.KEY.equals(codex.itemId(item))
                && item.getItemMeta().getPersistentDataContainer().has(SIGNATURE, PersistentDataType.STRING);
    }

    public void requestReprojection(Player player) {
        RunSnapshot run = runs.current().orElseThrow();
        if (!mayReproject(player, run) || isSignedKey(player.getItemOnCursor())) return;
        String owner = player.getUniqueId().toString();
        runs.mutateAtomically(candidate -> {
            candidate.finalObjective.signalKeyOwnerUuid = owner;
            candidate.finalObjective.signalKeyDeliveryPending = true;
        });
        reconcile(player);
    }

    public boolean mayReproject(Player player, RunSnapshot run) {
        RunSnapshot.FinalState state = run.finalObjective;
        if (!state.signalKeyAvailable || state.signalKeyId == null || !"RUNNING".equals(run.state)) return false;
        if (player.getUniqueId().toString().equals(state.signalKeyOwnerUuid)) return !holds(player, run);
        RunSnapshot.PlayerState priorOwner = run.players.get(state.signalKeyOwnerUuid);
        return priorOwner != null && "DEAD".equals(priorOwner.lifeState);
    }

    private static int firstEmpty(Player player) {
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack == null || stack.getType().isAir()) return slot;
        }
        return -1;
    }
}
