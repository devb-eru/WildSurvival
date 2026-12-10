package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.content.PrototypeContent;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class ItemCodexService implements Listener {
    private static final int[] ENTRY_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private final JavaPlugin plugin;
    private final RunService runs;
    private final PrototypeContent content;
    private final ProductionContentCatalog production;
    private final TelemetryService telemetry;
    private final GuiPresentation gui;
    private final NamespacedKey itemIdKey;
    private final List<CodexEntry> entries;
    private final Set<String> fixedCodexIds;
    private final Set<String> prototypeRuntimeItemIds;
    private final Map<UUID, Long> pendingNoticeAt = new ConcurrentHashMap<>();

    private static final Map<String, String> PROTOTYPE_ALIASES = Map.ofEntries(
            Map.entry("SWORD", "EQL-W01"), Map.entry("AXE", "EQL-W02"), Map.entry("BOW", "EQL-W03"),
            Map.entry("PICKAXE", "EQL-W08"), Map.entry("MACE", "EQL-W06"), Map.entry("TRIDENT", "EQL-W09"),
            Map.entry("RATION", "WSI-CONS-RATION_PACK"), Map.entry("BANDAGE", "WSI-CONS-BANDAGE"),
            Map.entry("ANTIDOTE", "WSI-CONS-ANTIDOTE_INJECTION"),
            Map.entry("COMMON_RESOURCE_DEPOT", "WSI-FAC-S16-KIT"),
            Map.entry("TOOL-CRUDE-PICKAXE", "EQL-UT-RI-PICKAXE"),
            Map.entry("TOOL-STONE-PICKAXE", "EQL-UT-RI-PICKAXE"),
            Map.entry("TOOL-IRON-PICKAXE", "EQL-UT-RI-PICKAXE"));

    public ItemCodexService(JavaPlugin plugin, RunService runs, PrototypeContent content,
                            ProductionContentCatalog production, TelemetryService telemetry, GuiPresentation gui) {
        this.plugin = plugin;
        this.runs = runs;
        this.content = content;
        this.production = production;
        this.telemetry = telemetry;
        this.gui = gui;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.entries = buildEntries(production);
        this.fixedCodexIds = entries.stream().map(CodexEntry::id)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        this.prototypeRuntimeItemIds = content.items().stream().map(PrototypeContent.ItemDefinition::id)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public ItemStack resourceItem(String rawId, int amount) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        ProductionContentCatalog.CatalogEntry resource = production.item(id);
        ProductionContentCatalog.MaterialEntry definition = production.materialsById().get(id);
        if (!"MATERIAL".equals(resource.domain()) || !id.startsWith("WSR-")) throw new IllegalArgumentException("Not a countable resource " + rawId);
        Material display = Material.matchMaterial(resource.displayMaterial());
        if (display == null || display.isAir()) display = resourceMaterial(id);
        ItemStack item = new ItemStack(display, Math.max(1, Math.min(display.getMaxStackSize(), amount)));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "[WS] " + resource.name());
        meta.setLore(List.of(
                ChatColor.GRAY + "개인 소지 자원",
                ChatColor.WHITE + "공용 보급 저장소에서 원장으로 전환 가능",
                ChatColor.GRAY + (definition == null ? "획득 정보 없음"
                        : definition.acquisitionKind() + " · " + definition.usageText()),
                ChatColor.DARK_GRAY + "ID: " + resource.id()
        ));
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, resource.id());
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack contentItem(String rawId, int amount) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        PrototypeContent.ItemDefinition prototype = content.items().stream().filter(value -> value.id().equals(id)).findFirst().orElse(null);
        ProductionContentCatalog.CatalogEntry productionEntry = prototype == null ? production.item(id) : null;
        ProductionContentCatalog.ItemEntry itemDefinition = prototype == null
                ? production.nonEquipmentItemsById().get(id) : null;
        String materialName = prototype == null ? productionEntry.displayMaterial() : prototype.material();
        Material material = Material.matchMaterial(materialName);
        if (material == null || material.isAir()) throw new IllegalArgumentException("Invalid item material " + materialName);
        int stackLimit = itemDefinition == null ? material.getMaxStackSize()
                : Math.min(material.getMaxStackSize(), itemDefinition.stackLimit());
        ItemStack item = new ItemStack(material, Math.max(1, Math.min(stackLimit, amount)));
        ItemMeta meta = item.getItemMeta();
        String name = prototype == null ? productionEntry.name() : prototype.name();
        String category = itemDefinition == null ? (prototype == null ? productionEntry.domain() : prototype.category())
                : itemDefinition.category();
        String description = itemDefinition == null ? (prototype == null ? "ws-content-r2 등록 아이템" : prototype.description())
                : itemDefinition.effectText();
        if (itemDefinition != null) meta.setMaxStackSize(stackLimit);
        meta.setDisplayName(ChatColor.GOLD + "[WS] " + name);
        meta.setLore(List.of(ChatColor.WHITE + description, ChatColor.GRAY + "분류: " + category,
                ChatColor.DARK_GRAY + "ID: " + id));
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack tagRegisteredItem(ItemStack item, String rawId) {
        if (item == null || item.getType().isAir()) throw new IllegalArgumentException("Cannot register an empty item");
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        if (!hasEntry(id)) throw new IllegalArgumentException("Unknown codex item " + rawId);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public void grantItem(Player player, String itemId, int amount) {
        String id = itemId.toUpperCase(java.util.Locale.ROOT);
        if (amount <= 0) return;
        int physicalBefore = countItem(player, id);
        RunSnapshot.PlayerState before = runs.playerState(player.getUniqueId()).orElseThrow();
        int targetBefore = before.pendingPhysicalItemCounts.getOrDefault(
                registeredCheckpoint(id), physicalBefore);
        runs.mutateAtomically(run -> CraftTransactionPolicy.queueRegisteredDelivery(
                run.players.get(player.getUniqueId().toString()), id, amount, targetBefore + amount));
        flushPending(player);
        recordQuickItemCount(player, id);
        discover(player, id, "ACQUIRE_ITEM");
    }

    public static void queueRegisteredDelivery(RunSnapshot.PlayerState state, String rawId,
                                               int amount, int expectedPhysicalCount) {
        CraftTransactionPolicy.queueRegisteredDelivery(state, rawId, amount, expectedPhysicalCount);
    }

    public int grantResource(Player player, String resourceId, int amount) {
        if (amount <= 0) {
            return 0;
        }
        String normalized = production.item(resourceId.toUpperCase(java.util.Locale.ROOT)).id();
        int physicalBefore = countPhysicalResource(player, normalized);
        Map<String, Integer> observed = physicalResourceCounts(player);
        int[] durableAfter = {0};
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            durableAfter[0] = PersonalResourcePolicy.credit(state, normalized, amount,
                    physicalBefore + amount, observed);
        });
        int remaining = amount;
        while (remaining > 0) {
            int stackAmount = Math.min(64, remaining);
            int overflow = addWithoutReservedSlot(player, resourceItem(normalized, stackAmount));
            remaining -= stackAmount - overflow;
            if (overflow > 0) break;
        }
        player.saveData();
        clearReachedResourceCheckpoint(player, normalized, physicalBefore + amount);
        discover(player, normalized, "ACQUIRE_RESOURCE");
        return durableAfter[0];
    }

    public boolean grantResourceOnce(Player player, String resourceId, int amount, String idempotencyKey) {
        return grantResourceOnceAtomically(player, resourceId, amount, idempotencyKey, ignored -> { });
    }

    public boolean grantResourceOnceAtomically(Player player, String resourceId, int amount, String idempotencyKey,
                                               java.util.function.Consumer<RunSnapshot> settleSource) {
        if (amount <= 0) return false;
        String normalized = production.item(resourceId.toUpperCase(java.util.Locale.ROOT)).id();
        int physicalBefore = countPhysicalResource(player, normalized);
        Map<String, Integer> observed = physicalResourceCounts(player);
        boolean committed = runs.commitOnceAtomically(idempotencyKey, "PERSONAL_RESOURCE_REWARD_COMMITTED",
                "{\"resourceId\":\"" + normalized + "\",\"amount\":" + amount + "}", run -> {
                    settleSource.accept(run);
                    RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                    PersonalResourcePolicy.credit(state, normalized, amount,
                            physicalBefore + amount, observed);
                });
        materializeCommittedResource(player, normalized);
        if (committed) discover(player, normalized, "ACTIVITY_REWARD");
        return committed;
    }

    public int countResource(Player player, String resourceId) {
        String normalized = resourceId.toUpperCase(java.util.Locale.ROOT);
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state != null && state.personalResourcesInitialized) {
            return state.personalResources.getOrDefault(normalized, 0);
        }
        return countPhysicalResource(player, normalized);
    }

    private int countPhysicalResource(Player player, String normalized) {
        if (com.lsc.corp.wsplugin.finale.FinalProgressionRules.KEY.equals(normalized)) return 0;
        int count = 0;
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (normalized.equals(itemId(item))) {
                count += item.getAmount();
            }
        }
        return count;
    }

    public boolean takeResource(Player player, String resourceId, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Resource amount cannot be negative");
        }
        String normalized = production.item(resourceId.toUpperCase(java.util.Locale.ROOT)).id();
        int physicalBefore = countPhysicalResource(player, normalized);
        if (countResource(player, normalized) < amount || physicalBefore < amount) {
            return false;
        }
        Map<String, Integer> observed = physicalResourceCounts(player);
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            PersonalResourcePolicy.debit(state, normalized, amount, physicalBefore - amount, observed);
        });
        boolean removed = takePhysicalResource(player, normalized, amount);
        player.saveData();
        if (removed) clearReachedResourceCheckpoint(player, normalized, physicalBefore - amount);
        else reconcilePersonalResources(player);
        return removed;
    }

    public void reconcilePersonalResources(String ownerUuid, Map<String, Integer> authoritative) {
        Player player;
        try {
            player = Bukkit.getPlayer(UUID.fromString(ownerUuid));
        } catch (IllegalArgumentException ignored) {
            return;
        }
        if (player == null || !player.isOnline()) return;
        reconcilePhysicalResources(player, authoritative);
    }

    public void reconcilePersonalResources(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        if (!state.personalResourcesInitialized) {
            Map<String, Integer> adopted = physicalResourceCounts(player);
            runs.mutateAtomically(run -> {
                RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
                mutable.personalResources.clear();
                mutable.personalResources.putAll(adopted);
                mutable.personalResourcesInitialized = true;
            });
            return;
        }
        reconcilePhysicalResources(player, Map.copyOf(state.personalResources));
    }

    public void materializeCommittedResource(Player player, String rawId) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        if (com.lsc.corp.wsplugin.finale.FinalProgressionRules.KEY.equals(id)) return;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        Integer expected = state.pendingPhysicalItemCounts.get(resourceCheckpoint(id));
        if (expected == null) return;
        int physical = countPhysicalResource(player, id);
        if (physical > expected) takePhysicalResource(player, id, physical - expected);
        int remaining = Math.max(0, expected - countPhysicalResource(player, id));
        while (remaining > 0) {
            int attempt = Math.min(64, remaining);
            int overflow = addWithoutReservedSlot(player, resourceItem(id, attempt));
            int moved = attempt - overflow;
            remaining -= moved;
            if (moved == 0) break;
        }
        player.saveData();
        clearReachedResourceCheckpoint(player, id, expected);
    }

    private void reconcilePhysicalResources(Player player, Map<String, Integer> authoritative) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof EconomyService.CraftHolder) return;
        boolean changed = false;
        Set<String> reached = new LinkedHashSet<>();
        RunSnapshot.PlayerState currentState = runs.playerState(player.getUniqueId()).orElse(null);
        Map<String, Integer> checkpoints = currentState == null || currentState.pendingPhysicalItemCounts == null
                ? Map.of() : currentState.pendingPhysicalItemCounts;
        for (String id : production.materialsById().keySet()) {
            if (com.lsc.corp.wsplugin.finale.FinalProgressionRules.KEY.equals(id)) continue;
            if (runs.isTestCraftOutputPaused(player.getUniqueId().toString(), "MATERIAL", id, null)) continue;
            int target = Math.max(0, authoritative.getOrDefault(id, 0));
            int physical = countPhysicalResource(player, id);
            if (physical > target) {
                changed |= takePhysicalResource(player, id, physical - target);
            } else if (physical < target) {
                int remaining = target - physical;
                while (remaining > 0) {
                    int attempt = Math.min(64, remaining);
                    int overflow = addWithoutReservedSlot(player, resourceItem(id, attempt));
                    int moved = attempt - overflow;
                    remaining -= moved;
                    changed |= moved > 0;
                    if (moved == 0) break;
                }
            }
            String checkpoint = resourceCheckpoint(id);
            if (checkpoints.containsKey(checkpoint) && countPhysicalResource(player, id) == target) {
                reached.add(checkpoint);
            }
        }
        if (changed) player.saveData();
        if (!reached.isEmpty()) runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            reached.forEach(state.pendingPhysicalItemCounts::remove);
        });
    }

    private void observeLegitimateResourceInventory(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof EconomyService.CraftHolder) return;
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        Map<String, Integer> observed = physicalResourceCounts(player);
        Map<String, Integer> pending = state.pendingPhysicalItemCounts == null
                ? Map.of() : state.pendingPhysicalItemCounts;
        Map<String, Integer> updates = new LinkedHashMap<>();
        for (String id : production.materialsById().keySet()) {
            if (pending.containsKey(resourceCheckpoint(id))) continue;
            int value = observed.getOrDefault(id, 0);
            if (!state.personalResourcesInitialized || state.personalResources.getOrDefault(id, 0) != value) {
                updates.put(id, value);
            }
        }
        if (updates.isEmpty() && state.personalResourcesInitialized) return;
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            mutable.personalResourcesInitialized = true;
            updates.forEach((id, value) -> {
                if (value == 0) mutable.personalResources.remove(id);
                else mutable.personalResources.put(id, value);
            });
        });
    }

    private Map<String, Integer> physicalResourceCounts(Player player) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String id : production.materialsById().keySet()) {
            int amount = countPhysicalResource(player, id);
            if (amount > 0) counts.put(id, amount);
        }
        return counts;
    }

    private boolean takePhysicalResource(Player player, String normalized, int amount) {
        int remaining = amount;
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (!normalized.equals(itemId(item))) continue;
            int removed = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - removed);
            if (item.getAmount() <= 0) player.getInventory().setItem(slot, null);
            remaining -= removed;
        }
        return remaining == 0;
    }

    private void clearReachedResourceCheckpoint(Player player, String id, int expectedPhysical) {
        if (countPhysicalResource(player, id) != expectedPhysical) return;
        runs.mutateAtomically(run -> run.players.get(player.getUniqueId().toString())
                .pendingPhysicalItemCounts.remove(resourceCheckpoint(id)));
    }

    public static String resourceCheckpoint(String id) {
        return CraftTransactionPolicy.resourceCheckpoint(id);
    }

    public int countItem(Player player, String rawId) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        int count = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (id.equals(itemId(item))) count += item.getAmount();
        }
        return count;
    }

    public boolean takeItem(Player player, String rawId, int amount) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        if (amount < 0 || countItem(player, id) < amount) return false;
        boolean removed = takeItemFromInventory(player, id, amount);
        if (removed) recordQuickItemCount(player, id);
        return removed;
    }

    public boolean takeRegisteredItemWithRunMutation(Player player, String rawId, int amount,
                                                     Consumer<RunSnapshot> runMutation) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        if (amount <= 0 || countItem(player, id) < amount) return false;
        int expected = countItem(player, id) - amount;
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            state.pendingPhysicalItemCounts.put(registeredCheckpoint(id), expected);
            runMutation.accept(run);
        });
        takeItemFromInventory(player, id, amount);
        player.saveData();
        clearReachedRegisteredCheckpoint(player, id, expected);
        return true;
    }

    /**
     * Commits a quick-item decrement and its durable run effect in one snapshot write. If player
     * data lags behind that checkpoint after a JVM kill, join reconciliation removes the excess
     * physical item instead of granting the effect twice.
     */
    public boolean takeQuickItemWithStateMutation(Player player, String rawId, int amount,
                                                   Consumer<RunSnapshot.PlayerState> stateMutation) {
        String playerId = player.getUniqueId().toString();
        return takeQuickItemWithRunMutation(player, rawId, amount,
                run -> stateMutation.accept(run.players.get(playerId)));
    }

    public boolean takeQuickItemWithRunMutation(Player player, String rawId, int amount,
                                                Consumer<RunSnapshot> runMutation) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        if (!isQuickConsumable(id) || amount <= 0 || countItem(player, id) < amount) return false;
        RunSnapshot.PlayerState current = runs.playerState(player.getUniqueId()).orElse(null);
        if (current == null) return false;
        int inventoryBefore = countItem(player, id);
        int durableBefore = current.quickItems == null ? inventoryBefore
                : current.quickItems.getOrDefault(id, inventoryBefore);
        if (durableBefore < amount) {
            reconcileQuickItems(player);
            return false;
        }
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
            if (state.quickItems == null) state.quickItems = new LinkedHashMap<>();
            state.quickItems.put(id, durableBefore - amount);
            runMutation.accept(run);
        });
        boolean removed = takeItemFromInventory(player, id, amount);
        if (!removed) {
            // The durable checkpoint already won. Enforce it immediately; join recovery repeats
            // the same idempotent repair if the process dies during this branch.
            reconcileQuickItems(player);
        }
        player.saveData();
        telemetry.event(runs.current().orElseThrow().runId, "QUICK_ITEM_TRANSACTION_COMMITTED",
                "{\"player\":\"" + player.getUniqueId() + "\",\"itemId\":\"" + id
                        + "\",\"before\":" + durableBefore + ",\"after\":"
                        + (durableBefore - amount) + "}");
        return true;
    }

    private boolean takeItemFromInventory(Player player, String id, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 1; slot < contents.length && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (!id.equals(itemId(item))) continue;
            int removed = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - removed);
            if (item.getAmount() <= 0) contents[slot] = null;
            remaining -= removed;
        }
        player.getInventory().setStorageContents(contents);
        return remaining == 0;
    }

    public boolean isResourceItem(ItemStack item) {
        String id = itemId(item);
        if (com.lsc.corp.wsplugin.finale.FinalProgressionRules.KEY.equals(id)) return false;
        ProductionContentCatalog.CatalogEntry entry = id == null ? null : production.itemsById().get(id);
        return entry != null && "MATERIAL".equals(entry.domain()) && id.startsWith("WSR-");
    }

    public String itemId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
    }

    public ItemStack registeredItem(String rawId, int amount) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        ProductionContentCatalog.CatalogEntry entry = production.itemsById().get(id);
        boolean resource = entry != null && "MATERIAL".equals(entry.domain()) && id.startsWith("WSR-");
        return resource ? resourceItem(id, Math.min(64, amount)) : contentItem(id, amount);
    }

    public void discover(Player player, String rawId, String source) {
        if (!runs.isMember(player)) {
            return;
        }
        String id = normalizeCodexId(rawId);
        CodexDiscoveryPolicy.Scope scope = CodexDiscoveryPolicy.scope(
                id, fixedCodexIds, prototypeRuntimeItemIds);
        if (scope == CodexDiscoveryPolicy.Scope.RUNTIME_ONLY) {
            return;
        }
        boolean added = runs.commitOnce("codex:" + player.getUniqueId() + ":" + id, "ITEM_CODEX_UNLOCKED",
                "{\"player\":\"" + player.getUniqueId() + "\",\"itemId\":\"" + id + "\",\"source\":\"" + source + "\"}",
                run -> run.players.get(player.getUniqueId().toString()).discoveredItemIds.add(id));
        if (added) {
            player.sendMessage(ChatColor.DARK_AQUA + "[아이템 도감] " + ChatColor.WHITE + entry(id).name + " 해금");
        }
    }

    public void reconcile(Player player) {
        reconcilePersonalResources(player);
        reconcileRegisteredCheckpoints(player);
        reconcileQuickItems(player);
        reconcileDiscoveries(player);
        flushPending(player);
    }

    private void reconcileDiscoveries(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) {
            return;
        }
        for (ItemStack item : player.getInventory().getStorageContents()) {
            String id = itemId(item);
            if (id != null && hasEntry(id)) {
                discover(player, id, "INVENTORY_RECONCILE");
            }
        }
        for (String equipment : state.ownedEquipment) {
            if (hasEntry(equipment)) {
                discover(player, equipment, "OWNED_EQUIPMENT_RECONCILE");
            }
        }
        state.quickItems.forEach((id, amount) -> {
            if (amount > 0 && hasEntry(id)) {
                discover(player, id, "QUICK_ITEM_RECONCILE");
            }
        });
    }

    public void flushPending(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null || state.pendingRegisteredItems == null || state.pendingRegisteredItems.isEmpty()) return;
        Map<String, Integer> remainingById = new LinkedHashMap<>();
        Set<String> quickItemsMoved = new LinkedHashSet<>();
        boolean capacityBacklog = false;
        for (Map.Entry<String, Integer> entry : new LinkedHashMap<>(state.pendingRegisteredItems).entrySet()) {
            String id = entry.getKey();
            if (runs.isTestCraftOutputPaused(player.getUniqueId().toString(), "ITEM", id, null)) {
                remainingById.put(id, entry.getValue());
                continue;
            }
            String checkpoint = registeredCheckpoint(id);
            int physicalBefore = countItem(player, id);
            int target = state.pendingPhysicalItemCounts.getOrDefault(
                    checkpoint, physicalBefore + Math.max(0, entry.getValue()));
            if (!state.pendingPhysicalItemCounts.containsKey(checkpoint)) {
                int persistedTarget = target;
                runs.mutateAtomically(run -> run.players.get(player.getUniqueId().toString())
                        .pendingPhysicalItemCounts.put(checkpoint, persistedTarget));
            }
            if (physicalBefore > target) {
                takeItemFromInventory(player, id, physicalBefore - target);
            }
            int remaining = Math.max(0, target - countItem(player, id));
            while (remaining > 0) {
                ItemStack item = registeredItem(id, remaining);
                int attempted = item.getAmount();
                int overflow = addWithoutReservedSlot(player, item);
                int moved = attempted - overflow;
                remaining -= moved;
                if (moved > 0 && isQuickConsumable(id)) quickItemsMoved.add(id);
                if (overflow == attempted) break;
            }
            if (remaining > 0) {
                remainingById.put(id, remaining);
                capacityBacklog = true;
            }
        }
        player.saveData();
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            mutable.pendingRegisteredItems = remainingById;
            for (String id : state.pendingRegisteredItems.keySet()) {
                if (!remainingById.containsKey(id)) {
                    mutable.pendingPhysicalItemCounts.remove(registeredCheckpoint(id));
                }
            }
        });
        quickItemsMoved.forEach(id -> recordQuickItemCount(player, id));
        if (capacityBacklog) {
            long now = System.currentTimeMillis();
            if (now - pendingNoticeAt.getOrDefault(player.getUniqueId(), 0L) >= 5_000L) {
                pendingNoticeAt.put(player.getUniqueId(), now);
                player.sendMessage(ChatColor.YELLOW + "인벤토리 공간이 없어 등록 아이템을 보관 중입니다. 공간을 비우면 자동 지급됩니다.");
            }
        } else {
            pendingNoticeAt.remove(player.getUniqueId());
        }
    }

    private void reconcileRegisteredCheckpoints(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null || state.pendingPhysicalItemCounts == null
                || state.pendingPhysicalItemCounts.isEmpty()) return;
        Map<String, Integer> pendingDeliveries = state.pendingRegisteredItems == null
                ? Map.of() : state.pendingRegisteredItems;
        Set<String> reached = new LinkedHashSet<>();
        boolean changed = false;
        for (Map.Entry<String, Integer> checkpoint : new LinkedHashMap<>(state.pendingPhysicalItemCounts).entrySet()) {
            if (!checkpoint.getKey().startsWith(CraftTransactionPolicy.registeredCheckpoint(""))) continue;
            String id = checkpoint.getKey().substring(CraftTransactionPolicy.registeredCheckpoint("").length());
            if (runs.isTestCraftOutputPaused(player.getUniqueId().toString(), "ITEM", id, null)) continue;
            if (pendingDeliveries.getOrDefault(id, 0) > 0) continue;
            int target = Math.max(0, checkpoint.getValue());
            int physical = countItem(player, id);
            if (physical > target) {
                changed |= takeItemFromInventory(player, id, physical - target);
            } else if (physical < target) {
                int remaining = target - physical;
                while (remaining > 0) {
                    ItemStack item = registeredItem(id, remaining);
                    int attempted = item.getAmount();
                    int overflow = addWithoutReservedSlot(player, item);
                    int moved = attempted - overflow;
                    remaining -= moved;
                    changed |= moved > 0;
                    if (moved == 0) break;
                }
            }
            if (countItem(player, id) == target) reached.add(checkpoint.getKey());
        }
        if (changed) player.saveData();
        if (!reached.isEmpty()) runs.mutateAtomically(run -> reached.forEach(run.players
                .get(player.getUniqueId().toString()).pendingPhysicalItemCounts::remove));
    }

    private void clearReachedRegisteredCheckpoint(Player player, String id, int expectedPhysical) {
        if (countItem(player, id) != expectedPhysical) return;
        runs.mutateAtomically(run -> run.players.get(player.getUniqueId().toString())
                .pendingPhysicalItemCounts.remove(registeredCheckpoint(id)));
    }

    public void reconcileQuickItems(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        Map<String, Integer> durable = state.quickItems == null
                ? Map.of() : new LinkedHashMap<>(state.quickItems);
        Map<String, Integer> repaired = new LinkedHashMap<>();
        boolean inventoryChanged = false;
        int correctionCount = 0;
        for (String id : quickConsumableIds()) {
            int inventoryCount = countItem(player, id);
            if (!durable.containsKey(id) && inventoryCount == 0) continue;
            QuickItemRecoveryPolicy.Decision decision = QuickItemRecoveryPolicy.reconcile(
                    durable.containsKey(id) ? durable.get(id) : null, inventoryCount);
            if (decision.removeCount() > 0) {
                takeItemFromInventory(player, id, decision.removeCount());
                inventoryChanged = true;
                correctionCount += decision.removeCount();
            } else if (decision.grantCount() > 0) {
                grantItem(player, id, decision.grantCount());
                inventoryChanged = true;
                correctionCount += decision.grantCount();
            }
            repaired.put(id, countItem(player, id));
        }
        boolean ledgerChanged = durable.entrySet().stream().anyMatch(entry ->
                isQuickConsumable(entry.getKey())
                        && repaired.getOrDefault(entry.getKey(), 0) != entry.getValue())
                || repaired.entrySet().stream().anyMatch(entry ->
                !durable.containsKey(entry.getKey()) || !durable.get(entry.getKey()).equals(entry.getValue()));
        if (ledgerChanged) {
            runs.mutate(run -> {
                RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
                if (mutable.quickItems == null) mutable.quickItems = new LinkedHashMap<>();
                mutable.quickItems.putAll(repaired);
            });
        }
        if (inventoryChanged) player.saveData();
        if (correctionCount > 0) {
            telemetry.event(runs.current().orElseThrow().runId, "QUICK_ITEM_RECOVERED",
                    "{\"player\":\"" + player.getUniqueId() + "\",\"corrected\":"
                            + correctionCount + "}");
        }
    }

    private Set<String> quickConsumableIds() {
        Set<String> ids = new LinkedHashSet<>();
        content.items().stream().filter(item -> "QUICK_ITEM".equals(item.category()))
                .map(PrototypeContent.ItemDefinition::id).forEach(ids::add);
        production.nonEquipmentItemsById().values().stream()
                .filter(ProductionContentCatalog.ItemEntry::quickConsumable)
                .map(ProductionContentCatalog.ItemEntry::id).forEach(ids::add);
        return ids;
    }

    private boolean isQuickConsumable(String id) {
        ProductionContentCatalog.ItemEntry productionItem = production.nonEquipmentItemsById().get(id);
        if (productionItem != null) return productionItem.quickConsumable();
        return content.items().stream().anyMatch(item -> item.id().equals(id)
                && "QUICK_ITEM".equals(item.category()));
    }

    private void recordQuickItemCount(Player player, String id) {
        if (!isQuickConsumable(id)) return;
        int count = countItem(player, id);
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null || state.quickItems != null && state.quickItems.getOrDefault(id, -1) == count) return;
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            if (mutable.quickItems == null) mutable.quickItems = new LinkedHashMap<>();
            mutable.quickItems.put(id, count);
        });
    }

    private void observeLegitimateQuickItemInventory(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null) return;
        Map<String, Integer> durable = state.quickItems == null
                ? Map.of() : new LinkedHashMap<>(state.quickItems);
        Map<String, Integer> updates = new LinkedHashMap<>();
        for (String id : quickConsumableIds()) {
            int inventoryCount = countItem(player, id);
            if (!durable.containsKey(id) && inventoryCount == 0) continue;
            QuickItemRecoveryPolicy.Observation observation =
                    QuickItemRecoveryPolicy.observeLegitimateInventory(durable.get(id), inventoryCount);
            if (observation.changed()) updates.put(id, observation.durableCount());
        }
        if (updates.isEmpty()) return;
        runs.mutateAtomically(run -> {
            RunSnapshot.PlayerState mutable = run.players.get(player.getUniqueId().toString());
            if (mutable.quickItems == null) mutable.quickItems = new LinkedHashMap<>();
            mutable.quickItems.putAll(updates);
        });
    }

    private void observeInventoryAndRefresh(Player player) {
        if (!player.isOnline() || !runs.isMember(player)) return;
        observeLegitimateResourceInventory(player);
        observeLegitimateQuickItemInventory(player);
        reconcileDiscoveries(player);
        flushPending(player);
    }

    public void open(Player player) {
        open(player, 0);
    }

    private void open(Player player, int requestedPage) {
        if (!runs.isMember(player)) {
            player.sendMessage(ChatColor.RED + "현재 회차 멤버가 아닙니다.");
            return;
        }
        reconcile(player);
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        int pageCount = Math.max(1, (entries.size() + ENTRY_SLOTS.length - 1) / ENTRY_SLOTS.length);
        int page = Math.max(0, Math.min(pageCount - 1, requestedPage));
        CodexHolder holder = new CodexHolder(player.getUniqueId(), page);
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.ITEM_CODEX,
                ChatColor.DARK_AQUA + "아이템 도감");
        int unlocked = (int) entries.stream().filter(entry -> state.discoveredItemIds.contains(entry.id)).count();
        int start = page * ENTRY_SLOTS.length;
        for (int localIndex = 0; localIndex < ENTRY_SLOTS.length && start + localIndex < entries.size(); localIndex++) {
            CodexEntry entry = entries.get(start + localIndex);
            boolean known = state.discoveredItemIds.contains(entry.id);
            ItemStack preview = known ? knownItem(entry, state.detailedTooltips)
                    : gui.icon(player, unknownItem(entry), "codex_undiscovered");
            inventory.setItem(ENTRY_SLOTS[localIndex], preview);
        }
        gui.setIcon(player, inventory, 4, named(Material.KNOWLEDGE_BOOK, ChatColor.AQUA + "아이템 도감 " + unlocked + "/" + entries.size(),
                List.of(ChatColor.GRAY + "항목 위치와 ID는 고정됩니다.", ChatColor.WHITE + "페이지 " + (page + 1) + "/" + pageCount)), "menu_codex");
        if (page > 0) gui.setIcon(player, inventory, 45, named(Material.ARROW, ChatColor.YELLOW + "이전 페이지", List.of()), "previous");
        gui.setIcon(player, inventory, 49, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()), "close");
        if (page + 1 < pageCount) gui.setIcon(player, inventory, 53, named(Material.ARROW, ChatColor.YELLOW + "다음 페이지", List.of()), "next");
        player.openInventory(inventory);
    }

    public List<String> entryIds() {
        return entries.stream().map(entry -> entry.id).toList();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Item item = event.getItem();
        String id = itemId(item.getItemStack());
        if (id != null && hasEntry(id)) {
            // The event fires before the inventory mutation. Reconcile on the next tick so a full
            // inventory or another pickup mutation cannot unlock an item the player never received.
            Bukkit.getScheduler().runTask(plugin, () -> observeInventoryAndRefresh(player));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            reconcilePersonalResources(event.getPlayer());
            reconcileRegisteredCheckpoints(event.getPlayer());
            reconcileQuickItems(event.getPlayer());
            flushPending(event.getPlayer());
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (runs.isMember(event.getPlayer())) {
            Bukkit.getScheduler().runTask(plugin, () -> observeInventoryAndRefresh(event.getPlayer()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnyInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && runs.isMember(player)) {
            Bukkit.getScheduler().runTask(plugin, () -> observeInventoryAndRefresh(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnyInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player && runs.isMember(player)) {
            Bukkit.getScheduler().runTask(plugin, () -> observeInventoryAndRefresh(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAnyInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player && runs.isMember(player)) {
            Bukkit.getScheduler().runTask(plugin, () -> observeInventoryAndRefresh(player));
        }
    }

    @EventHandler
    public void onPrepareVanillaCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (isResourceItem(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onCodexClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CodexHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player && player.getUniqueId().equals(holder.owner)) {
            if (event.getRawSlot() == 45) open(player, holder.page - 1);
            else if (event.getRawSlot() == 53) open(player, holder.page + 1);
            else if (event.getRawSlot() == 49) player.closeInventory();
        }
    }

    @EventHandler
    public void onCodexDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof CodexHolder) {
            event.setCancelled(true);
        }
    }

    private ItemStack knownItem(CodexEntry entry, boolean detailed) {
        ItemStack item = new ItemStack(entry.material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + entry.name);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "도감 " + String.format(java.util.Locale.ROOT, "%04d", entry.codexIndex) + " · ID: " + entry.id);
        lore.add(ChatColor.WHITE + "분류: " + entry.category);
        lore.addAll(entry.details.stream().map(line -> ChatColor.GRAY + line).toList());
        List<ProductionContentCatalog.RecipeEntry> recipes = production.recipesByOutput()
                .getOrDefault(entry.id, List.of());
        List<ProductionContentCatalog.RecipeEntry> uses = production.recipes().stream()
                .filter(recipe -> recipe.ingredients().stream().anyMatch(ingredient ->
                        "ITEM".equals(ingredient.kind()) && entry.id.equals(ingredient.key())))
                .toList();
        if (recipes.isEmpty()) lore.add(ChatColor.GRAY + "획득 전용 · 등록 조합법 없음");
        else {
            lore.add(ChatColor.YELLOW + "조합법 " + recipes.size() + "개 · "
                    + recipes.stream().limit(2).map(ProductionContentCatalog.RecipeEntry::id)
                    .collect(java.util.stream.Collectors.joining(", "))
                    + (recipes.size() > 2 ? " 외 " + (recipes.size() - 2) + "개" : ""));
        }
        if (uses.isEmpty()) lore.add(ChatColor.GRAY + "등록 사용처 없음");
        else lore.add(ChatColor.AQUA + "사용처 " + uses.size() + "개 · "
                + uses.stream().limit(2).map(ProductionContentCatalog.RecipeEntry::id)
                .collect(java.util.stream.Collectors.joining(", "))
                + (uses.size() > 2 ? " 외 " + (uses.size() - 2) + "개" : ""));
        if (detailed) {
            if (!recipes.isEmpty()) {
                lore.add(ChatColor.YELLOW + "등록 조합법 " + recipes.size() + "개:");
                for (ProductionContentCatalog.RecipeEntry recipe : recipes) {
                    lore.add(ChatColor.WHITE + "- " + recipe.id() + " [" + recipe.layout() + "] → ×" + recipe.outputAmount());
                    for (ProductionContentCatalog.IngredientEntry ingredient : recipe.ingredients()) {
                        if ("PROOF".equals(ingredient.kind())) {
                            lore.add(ChatColor.GRAY + "  격자 밖 자동 검사·비소비: "
                                    + ingredient.key() + " ×" + ingredient.amount());
                        } else {
                            String marker = "TAG".equals(ingredient.kind()) ? "대체 가치 " : "";
                            lore.add(ChatColor.GRAY + "  " + (ingredient.slot() + 1) + "번: " + marker
                                    + ingredient.key() + " ×" + ingredient.amount());
                        }
                    }
                }
            }
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack unknownItem(CodexEntry entry) {
        return named(Material.BLACK_DYE, ChatColor.BLACK + "???", List.of(
                ChatColor.DARK_GRAY + "도감 " + String.format(java.util.Locale.ROOT, "%04d", entry.codexIndex),
                ChatColor.GRAY + "처음 획득하면 정보가 해금됩니다."
        ));
    }

    private CodexEntry entry(String id) {
        String normalized = normalizeCodexId(id);
        return entries.stream().filter(entry -> entry.id.equals(normalized)).findFirst().orElseThrow();
    }

    private static List<CodexEntry> buildEntries(ProductionContentCatalog production) {
        return production.codexEntries().stream().map(entry -> {
            Material material = Material.matchMaterial(entry.displayMaterial());
            return new CodexEntry(entry.id(), entry.codexIndex(), entry.name(), entry.domain(),
                    material == null || material.isAir() ? Material.PAPER : material,
                    List.of("최초 Day " + entry.firstDay(), "고정 도감 위치 · ws-content-r2"));
        }).toList();
    }

    private String normalizeCodexId(String rawId) {
        String id = rawId.toUpperCase(java.util.Locale.ROOT);
        return PROTOTYPE_ALIASES.getOrDefault(id, id);
    }

    private boolean hasEntry(String rawId) {
        String id = normalizeCodexId(rawId);
        return fixedCodexIds.contains(id);
    }

    private static Material resourceMaterial(String id) {
        return switch (id) {
            case "WSR-WOOD" -> Material.OAK_LOG;
            case "WSR-STONE" -> Material.COBBLESTONE;
            case "WSR-FIBER" -> Material.STRING;
            case "WSR-IRON" -> Material.RAW_IRON;
            case "WSR-TISSUE" -> Material.FERMENTED_SPIDER_EYE;
            case "WSR-COAL" -> Material.COAL;
            default -> Material.PAPER;
        };
    }

    private int addWithoutReservedSlot(Player player, ItemStack offered) {
        ItemStack remaining = offered.clone();
        for (int slot = 1; slot <= 35 && remaining.getAmount() > 0; slot++) {
            ItemStack existing = player.getInventory().getItem(slot);
            if (existing == null || existing.getType().isAir() || !existing.isSimilar(remaining)) continue;
            int moved = Math.min(existing.getMaxStackSize() - existing.getAmount(), remaining.getAmount());
            if (moved <= 0) continue;
            existing.setAmount(existing.getAmount() + moved);
            remaining.setAmount(remaining.getAmount() - moved);
        }
        for (int slot = 1; slot <= 35 && remaining.getAmount() > 0; slot++) {
            ItemStack existing = player.getInventory().getItem(slot);
            if (existing != null && !existing.getType().isAir()) continue;
            int moved = Math.min(remaining.getMaxStackSize(), remaining.getAmount());
            ItemStack placed = remaining.clone(); placed.setAmount(moved);
            player.getInventory().setItem(slot, placed);
            remaining.setAmount(remaining.getAmount() - moved);
        }
        return remaining.getAmount();
    }

    public static String registeredCheckpoint(String id) {
        return CraftTransactionPolicy.registeredCheckpoint(id);
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private record CodexEntry(String id, int codexIndex, String name, String category, Material material, List<String> details) {
    }

    private static final class CodexHolder implements InventoryHolder {
        private final UUID owner;
        private final int page;

        private CodexHolder(UUID owner, int page) {
            this.owner = owner;
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
