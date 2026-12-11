package com.lsc.corp.wsplugin.economy;

import com.lsc.corp.wsplugin.content.PrototypeContent;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.finale.FinalKeyService;
import com.lsc.corp.wsplugin.finale.FinalProgressionRules;
import com.lsc.corp.wsplugin.content.RecipeTagCatalog;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.run.DayClockPolicy;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import com.lsc.corp.wsplugin.facility.FacilityPolicy;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.facility.ReconstructionState;
import com.lsc.corp.wsplugin.world.SurvivalProgressionRules;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class EconomyService implements Listener {
    private static final int[] INPUTS = {11, 12, 13, 20, 21, 22, 29, 30, 31};
    private static final Set<Integer> INPUT_SET = Set.of(11, 12, 13, 20, 21, 22, 29, 30, 31);
    private static final int RESULT = 24;
    private static final int RAW_TAB = 47;
    private static final int[] RAW_BUTTON_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22};
    private static final String CRAFT_UNLOCK_LOG_CHECKPOINT = "VANILLA:ANY_LOG";
    private static final int[] LEDGER_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    };
    private final JavaPlugin plugin;
    private final RunService runs;
    private final PrototypeContent content;
    private final ProductionContentCatalog production;
    private final EquipmentService equipment;
    private final GrowthService growth;
    private final ItemCodexService codex;
    private final GuiPresentation gui;
    private final FinalKeyService finalKeys;
    private final List<ProductionContentCatalog.RecipeEntry> productionRecipes;
    private final RawNormalizationService rawNormalization;
    private final NamespacedKey facilityKey;
    private final NamespacedKey portableStationKey;
    private final ReconstructionPolicy reconstruction = ReconstructionPolicy.standard();
    private final SurvivalProgressionRules survival = SurvivalProgressionRules.standard();
    private long lastTimedCraftTick;
    private BiPredicate<Player, String> virtualPreflight = (player, outputId) -> true;
    private BiConsumer<Player, String> virtualCommit;

    public EconomyService(JavaPlugin plugin, RunService runs, PrototypeContent content,
                          ProductionContentCatalog production, EquipmentService equipment,
                          GrowthService growth, ItemCodexService codex, GuiPresentation gui) {
        this.plugin = plugin;
        this.runs = runs;
        this.content = content;
        this.production = production;
        this.equipment = equipment;
        this.growth = growth;
        this.codex = codex;
        this.gui = gui;
        this.finalKeys = new FinalKeyService(runs, codex);
        this.productionRecipes = survival.recipes(production.recipes()).stream().map(FinalProgressionRules.S1::keyRecipe).toList();
        this.rawNormalization = new RawNormalizationService(runs, codex);
        this.facilityKey = new NamespacedKey(plugin, "facility_id");
        this.portableStationKey = new NamespacedKey(plugin, "portable_instance_id");
        this.virtualCommit = (player, outputId) -> runs.commitOnce("virtual-output:" + outputId,
                "VIRTUAL_RECIPE_COMMITTED", "{\"outputId\":\"" + outputId + "\"}",
                run -> run.committedKeys.add("proof:" + outputId));
    }

    public void setVirtualFacilityHandler(BiPredicate<Player, String> preflight,
                                          BiConsumer<Player, String> commit) {
        this.virtualPreflight = java.util.Objects.requireNonNull(preflight);
        this.virtualCommit = java.util.Objects.requireNonNull(commit);
    }

    public void openCraft(Player player) {
        openCraftAt(player, null, null);
    }

    public void openCraftAt(Player player, String stationType, String stationId) {
        if (!runs.isRunningMember(player)) {
            player.sendMessage(ChatColor.RED + "진행 중인 회차에서만 제작할 수 있습니다.");
            return;
        }
        codex.reconcilePersonalResources(player);
        if (!runs.current().orElseThrow().craftUnlocked) {
            Inventory inventory = gui.createInventory(player, new UnlockHolder(player.getUniqueId()), GuiPresentation.Screen.CRAFT_UNLOCK,
                ChatColor.DARK_AQUA + "Craft 잠금 해제");
            inventory.setItem(13, named(Material.CRAFTING_TABLE, ChatColor.GOLD + "Craft 해금",
                    List.of(ChatColor.WHITE + "아무 나무 원목 4개 필요", ChatColor.GRAY + "클릭하면 파티 전체에 해금됩니다.")));
            player.openInventory(inventory);
            return;
        }
        CraftHolder holder = new CraftHolder(player.getUniqueId(), stationType, stationId);
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.CRAFT,
                ChatColor.DARK_AQUA + "WildSurvival Craft");
        ItemStack border = gui.icon(player, named(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()), "blank");
        for (int slot = 0; slot < inventory.getSize(); slot++) inventory.setItem(slot, border);
        gui.setIcon(player, inventory, 4, named(Material.CRAFTING_TABLE, ChatColor.AQUA + "3×3 조합 제작",
                List.of(ChatColor.GRAY + "칸별 요구 수량·대체 태그 가치를 정확히 검사합니다.",
                        ChatColor.GRAY + "도감에서 고정 조합법을 확인하세요.")), "menu_craft");
        gui.setIcon(player, inventory, 23, named(Material.ARROW, ChatColor.GRAY + "→", List.of()), "craft_arrow");
        gui.setIcon(player, inventory, 49, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()), "close");
        gui.setIcon(player, inventory, RAW_TAB, named(Material.CHEST, ChatColor.GOLD + "원자재 등록",
                List.of(ChatColor.GRAY + "바닐라 원자재를 개인 등록 자원으로 변환합니다.",
                        ChatColor.GRAY + "보유 재료 차감 · 3×3 장비 제작은 이 화면")), "menu_ledger");
        for (int slot : INPUTS) inventory.setItem(slot, null);
        player.openInventory(inventory);
        renderCraft(player, inventory);
    }

    private void openRawNormalization(Player player) {
        if (!runs.isRunningMember(player) || !runs.current().orElseThrow().craftUnlocked) {
            player.sendMessage(ChatColor.RED + "Craft 해금 후에 원자재를 등록할 수 있습니다.");
            return;
        }
        RawHolder holder = new RawHolder(player.getUniqueId());
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.RAW_NORMALIZATION,
                ChatColor.DARK_AQUA + "원자재 등록");
        inventory.setItem(4, named(Material.CHEST, ChatColor.AQUA + "보유 원자재 → 개인 자원",
                List.of(ChatColor.GRAY + "slot 1~35의 바닐라 원자재만 차감합니다.",
                        ChatColor.GRAY + "전투 슬롯 0 · 보조 슬롯은 사용하지 않습니다.")));
        inventory.setItem(31, named(Material.CRAFTING_TABLE, ChatColor.YELLOW + "3×3 제작으로", List.of()));
        inventory.setItem(35, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()));
        for (int i = 0; i < RAW_BUTTON_SLOTS.length; i++)
            holder.bySlot.put(RAW_BUTTON_SLOTS[i], RawNormalizationPolicy.definitions().get(i));
        renderRawNormalization(player, inventory);
        player.openInventory(inventory);
    }

    private void renderRawNormalization(Player player, Inventory inventory) {
        if (!(inventory.getHolder() instanceof RawHolder holder)) return;
        int day = runs.current().orElseThrow().day;
        for (var entry : holder.bySlot.entrySet()) {
            RawNormalizationPolicy.Definition definition = entry.getValue();
            boolean dayReady = day >= definition.firstDay();
            RawNormalizationPolicy.Plan plan = dayReady ? rawNormalization.plan(player, definition) : null;
            Material icon = dayReady ? codex.resourceItem(definition.outputId(), 1).getType() : Material.GRAY_DYE;
            String cost = definition.food() ? "안전한 음식 허기값 합계 " + definition.requiredValue()
                    : "바닐라 원자재 " + definition.requiredValue() + "개";
            inventory.setItem(entry.getKey(), named(icon,
                    (plan == null ? ChatColor.GRAY : ChatColor.GOLD) + definition.outputId(),
                    List.of(ChatColor.WHITE + cost + " → 개인 자원 1개",
                            dayReady ? (plan == null ? ChatColor.RED + "재료 부족" : ChatColor.GREEN + "클릭하여 등록")
                                    : ChatColor.RED + "Day " + definition.firstDay() + "부터 가능",
                            ChatColor.DARK_GRAY + definition.id())));
        }
    }

    private void normalizeRaw(Player player, RawNormalizationPolicy.Definition definition) {
        if (rawNormalization.hasPending(player)) {
            player.sendMessage(ChatColor.YELLOW + "이전 원자재 등록 거래의 복구가 끝나야 합니다.");
            return;
        }
        if (runs.current().orElseThrow().day < definition.firstDay()) {
            player.sendMessage(ChatColor.RED + "Day " + definition.firstDay() + "부터 등록할 수 있습니다.");
            return;
        }
        RawNormalizationPolicy.Plan plan = rawNormalization.plan(player, definition);
        if (plan == null) { player.sendMessage(ChatColor.RED + "등록할 원자재가 부족합니다."); return; }
        if (!canReceiveRawOutput(player, plan)) {
            player.sendMessage(ChatColor.RED + "등록 자원을 받을 인벤토리 공간이 없습니다.");
            return;
        }
        String transactionId = rawNormalization.reserve(player, plan);
        if (transactionId == null) return;
        RunSnapshot.ResourceTransactionState tx = runs.current().orElseThrow().resourceTransactions.get(transactionId);
        if (!rawNormalization.reconcileInput(player, tx) || !runs.beginResourceTransaction(transactionId)) {
            player.sendMessage(ChatColor.YELLOW + "원자재가 예약되었습니다. 재접속 시 같은 등록 결과로 재개됩니다.");
            return;
        }
        commitCraftOutput(player, runs.current().orElseThrow().resourceTransactions.get(transactionId));
    }

    private boolean canReceiveRawOutput(Player player, RawNormalizationPolicy.Plan plan) {
        ItemStack output = codex.resourceItem(plan.outputId(), 1);
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack present = player.getInventory().getItem(slot);
            if (present == null || present.getType().isAir()) return true;
            if (present.isSimilar(output) && present.getAmount() < present.getMaxStackSize()) return true;
            if (plan.takenBySlot().getOrDefault(slot, 0) == present.getAmount()) return true;
        }
        return false;
    }

    public void openLedger(Player player) {
        openLedger(player, 0);
    }

    private void openLedger(Player player, int requestedPage) {
        codex.reconcilePersonalResources(player);
        RunSnapshot run = runs.current().orElse(null);
        boolean prototypeDepot = run != null && run.facility != null && run.facility.active;
        boolean productionDepot = run != null && FacilityStateAccess.active(run, "FAC-S16");
        if (!runs.isRunningMember(player) || run == null || !run.sharedLedgerUnlocked
                || (!prototypeDepot && !productionDepot)) {
            player.sendMessage(ChatColor.RED + "FAC-S16 공용 물류고를 활성 상태로 설치해야 합니다.");
            return;
        }
        List<ProductionContentCatalog.MaterialEntry> visible = production.materialsById().values().stream()
                .filter(resource -> resource.firstDay() <= run.day)
                .sorted(Comparator.comparingInt(resource -> production.item(resource.id()).codexIndex()))
                .toList();
        int pageCount = Math.max(1, (visible.size() + LEDGER_SLOTS.length - 1) / LEDGER_SLOTS.length);
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        LedgerHolder holder = new LedgerHolder(player.getUniqueId(), page);
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.SHARED_LEDGER,
                ChatColor.DARK_GREEN + "공용 자원 원장 " + (page + 1) + "/" + pageCount);
        int offset = page * LEDGER_SLOTS.length;
        for (int i = 0; i < LEDGER_SLOTS.length && offset + i < visible.size(); i++) {
            ProductionContentCatalog.MaterialEntry resource = visible.get(offset + i);
            int slot = LEDGER_SLOTS[i];
            holder.resourceBySlot.put(slot, resource.id());
            int personal = codex.countResource(player, resource.id());
            int shared = run.resources.getOrDefault(resource.id(), 0);
            ItemStack icon = codex.resourceItem(resource.id(), Math.max(1, Math.min(64, personal)));
            ItemMeta meta = icon.getItemMeta();
            meta.setLore(List.of(ChatColor.WHITE + "개인 " + personal + " / 공용 " + shared,
                    ChatColor.GRAY + "좌클릭: 개인→공용 1", ChatColor.GRAY + "Shift+좌클릭: 전량 입금",
                    ChatColor.GRAY + "우클릭: 공용→개인 1", ChatColor.GRAY + "Shift+우클릭: 최대 64 출금"));
            icon.setItemMeta(meta);
            inventory.setItem(slot, icon);
        }
        if (page > 0) inventory.setItem(45, named(Material.ARROW, ChatColor.YELLOW + "이전 페이지", List.of()));
        inventory.setItem(49, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()));
        if (page + 1 < pageCount) inventory.setItem(53, named(Material.ARROW, ChatColor.YELLOW + "다음 페이지", List.of()));
        player.openInventory(inventory);
    }

    public void grantPersonalResource(Player player, String resourceId, int amount) {
        codex.grantResource(player, resourceId, amount);
    }

    public void grantPersonalItem(Player player, String itemId, int amount) {
        codex.grantItem(player, itemId, amount);
    }

    public void prepareCraftTest(Player player, int amountPerResource) {
        if (!runs.isTestRun()) throw new IllegalStateException("Test Lab run required");
        runs.mutate(run -> run.craftUnlocked = true);
        for (PrototypeContent.ResourceDefinition resource : content.resources()) {
            codex.grantResource(player, resource.id(), amountPerResource);
        }
    }

    public void prepareCraftUnlockTest(Player player) {
        if (!runs.isTestRun()) throw new IllegalStateException("Test Lab run required");
        if (runs.current().orElseThrow().craftUnlocked) {
            throw new IllegalStateException("Reset the Test Lab run before preparing Craft unlock");
        }
        // Reuse the production recovery path: slot 0 is authoritative combat state and never pays Craft costs.
        addRecoveryLogs(player, 4);
        player.saveData();
    }

    public void prepareRawNormalizationTest(Player player) {
        if (!runs.isTestRun()) throw new IllegalStateException("Test Lab run required");
        runs.mutate(run -> run.craftUnlocked = true);
        putRawTest(player, Material.OAK_LOG, 12);
        putRawTest(player, Material.STRING, 4);
        putRawTest(player, Material.COBBLESTONE, 8);
        player.saveData();
    }

    private void putRawTest(Player player, Material material, int amount) {
        int remaining = amount;
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack == null || stack.getType() != material || codex.itemId(stack) != null) continue;
            int moved = Math.min(stack.getMaxStackSize() - stack.getAmount(), remaining);
            stack.setAmount(stack.getAmount() + moved);
            remaining -= moved;
        }
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack != null && !stack.getType().isAir()) continue;
            int moved = Math.min(material.getMaxStackSize(), remaining);
            player.getInventory().setItem(slot, new ItemStack(material, moved));
            remaining -= moved;
        }
        if (remaining != 0) throw new IllegalStateException("Test Lab raw inventory full");
    }

    public void restoreFacility() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.facility == null || !snapshot.facility.active) return;
        if (!"COMMON_RESOURCE_DEPOT".equals(snapshot.facility.id)
                || !snapshot.sharedLedgerUnlocked || !snapshot.craftUnlocked) {
            runs.mutate(run -> {
                run.facility.id = "COMMON_RESOURCE_DEPOT";
                run.sharedLedgerUnlocked = true;
                run.craftUnlocked = true;
            });
        }
        org.bukkit.World world = Bukkit.getWorld(snapshot.facility.world);
        if (world != null) markFacility(world.getBlockAt(snapshot.facility.x, snapshot.facility.y, snapshot.facility.z));
    }

    public void restore() {
        for (Player player : runs.onlineMembers()) recoverCraftTransactions(player);
    }

    public void removeFacility() {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || snapshot.facility == null || !snapshot.facility.active) return;
        org.bukkit.World world = Bukkit.getWorld(snapshot.facility.world);
        if (world != null) {
            Block block = world.getBlockAt(snapshot.facility.x, snapshot.facility.y, snapshot.facility.z);
            if (isFacility(block)) block.setType(Material.AIR, false);
        }
        snapshot.facility.active = false;
    }

    public void placeFacility(Player player, Block target) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (snapshot.facility != null && snapshot.facility.active) {
            player.sendMessage(ChatColor.RED + "공용 보급 저장소는 회차당 하나만 설치할 수 있습니다.");
            return;
        }
        if (target == null || !target.getType().isAir()) {
            player.sendMessage(ChatColor.RED + "선택한 위치에 저장소를 설치할 수 없습니다.");
            return;
        }
        boolean consumed = codex.takeRegisteredItemWithRunMutation(player, "COMMON_RESOURCE_DEPOT", 1, run -> {
            RunSnapshot.FacilityState facility = new RunSnapshot.FacilityState();
            facility.id = "COMMON_RESOURCE_DEPOT";
            facility.world = target.getWorld().getName();
            facility.x = target.getX(); facility.y = target.getY(); facility.z = target.getZ(); facility.active = true;
            run.facility = facility;
            run.sharedLedgerUnlocked = true;
        });
        if (!consumed) {
            player.sendMessage(ChatColor.RED + "공용 보급 저장소 아이템이 필요합니다.");
            return;
        }
        markFacility(target);
        codex.discover(player, "COMMON_RESOURCE_DEPOT", "PLACE");
        runs.broadcast(ChatColor.GREEN + "공용 보급 저장소 설치: " + target.getX() + ", " + target.getY() + ", " + target.getZ());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onResourceBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!runs.isRunningMember(player)) return;
        RunSnapshot snapshot = runs.current().orElseThrow();
        Material blockMaterial = event.getBlock().getType();
        // Ordinary blocks always keep their vanilla drops. Registered units are only created in Craft.
        ProductionContentCatalog.MaterialEntry resource = findNaturalResource(blockMaterial, snapshot.day);
        if (resource == null) return;
        if (!canHarvest(player, resource, blockMaterial)) {
            event.setCancelled(true);
            ActionBarService.notice(player, net.kyori.adventure.text.Component.text(
                    requiredToolMessage(resource), net.kyori.adventure.text.format.NamedTextColor.RED), 40);
            return;
        }
        String key = "node:" + event.getBlock().getWorld().getUID() + ":" + event.getBlock().getX() + ":"
                + event.getBlock().getY() + ":" + event.getBlock().getZ();
        int beforeExp = runs.playerState(player.getUniqueId()).map(state -> state.exp).orElse(0);
        int activityExp = content.resources().stream().filter(value -> value.id().equals(resource.id()))
                .map(PrototypeContent.ResourceDefinition::activityExp).findFirst().orElse(0);
        if (activityExp > 0) growth.awardExp(player, activityExp, "node-exp:" + key + ":" + player.getUniqueId());
        int gainedExp = Math.max(0, runs.playerState(player.getUniqueId()).map(state -> state.exp).orElse(beforeExp) - beforeExp);
        ActionBarService.show(player, net.kyori.adventure.text.Component.text(
                "바닐라 원자재 채집 · EXP +" + gainedExp + " · Craft에서 " + resource.name() + " 등록",
                net.kyori.adventure.text.format.NamedTextColor.GREEN), 45, 25);
    }

    private boolean canHarvest(Player player, ProductionContentCatalog.MaterialEntry resource, Material source) {
        int requiredTier = resourceTier(resource.tier());
        if (requiredTier == 0 && !requiresPickaxe(source)) return true;
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!toolMatchesSource(tool, source)) return false;
        return toolTier(tool) >= requiredTier;
    }

    private String requiredToolMessage(ProductionContentCatalog.MaterialEntry resource) {
        return resource.name() + " 채집에는 " + toolTierName(resourceTier(resource.tier())) + " 등급의 알맞은 도구가 필요합니다.";
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFacilityBreak(BlockBreakEvent event) {
        if (isFacility(event.getBlock())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "공용 보급 저장소는 직접 파괴할 수 없습니다.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFacilityInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null && isFacility(event.getClickedBlock()) && runs.isRunningMember(event.getPlayer())) {
            event.setCancelled(true);
            openLedger(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRegisteredItemUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !runs.isRunningMember(event.getPlayer())) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String itemId = codex.itemId(event.getItem());
        if ("SURVIVAL-CLOCK".equals(itemId)) {
            event.setCancelled(true);
            showClock(event.getPlayer());
            return;
        }
        if (!"COMMON_RESOURCE_DEPOT".equals(itemId) || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null) return;
        event.setCancelled(true);
        if (runs.current().orElseThrow().facility != null && runs.current().orElseThrow().facility.active) {
            event.getPlayer().sendMessage(ChatColor.RED + "공용 보급 저장소는 회차당 하나만 설치할 수 있습니다.");
            return;
        }
        Block target = event.getClickedBlock().getRelative(event.getBlockFace());
        if (!target.getType().isAir()) {
            event.getPlayer().sendMessage(ChatColor.RED + "선택한 면에 저장소를 설치할 빈 공간이 없습니다.");
            return;
        }
        placeFacility(event.getPlayer(), target);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onKeyItemDrop(PlayerDropItemEvent event) {
        if (runs.isRunningMember(event.getPlayer())
                && "SURVIVAL-CLOCK".equals(codex.itemId(event.getItemDrop().getItemStack()))) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.YELLOW + "생존 시계는 버릴 수 없습니다.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof UnlockHolder holder) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && holder.owner.equals(player.getUniqueId()) && event.getRawSlot() == 13) unlockCraft(player);
            return;
        }
        if (top.getHolder() instanceof LedgerHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
            if (event.getRawSlot() == 45) { openLedger(player, holder.page - 1); return; }
            if (event.getRawSlot() == 49) { player.closeInventory(); return; }
            if (event.getRawSlot() == 53) { openLedger(player, holder.page + 1); return; }
            String id = holder.resourceBySlot.get(event.getRawSlot());
            if (id != null) transferLedger(player, id, event.getClick(), holder.page);
            return;
        }
        if (top.getHolder() instanceof RawHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
            if (event.getRawSlot() == 31) { openCraft(player); return; }
            if (event.getRawSlot() == 35) { player.closeInventory(); return; }
            RawNormalizationPolicy.Definition definition = holder.bySlot.get(event.getRawSlot());
            if (definition != null) {
                normalizeRaw(player, definition);
                renderRawNormalization(player, top);
            }
            return;
        }
        if (!(top.getHolder() instanceof CraftHolder holder)) return;
        if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) {
            event.setCancelled(true); return;
        }
        int raw = event.getRawSlot();
        if (raw == RESULT) {
            event.setCancelled(true);
            if (event.isRightClick()) {
                holder.selectedRecipeIndex++;
                holder.selectedRecipeId = null;
            }
            else craft(player, top);
            renderCraft(player, top);
            return;
        }
        if (raw == 49) { event.setCancelled(true); player.closeInventory(); return; }
        if (raw == RAW_TAB) { event.setCancelled(true); openRawNormalization(player); return; }
        if (raw < top.getSize()) {
            if (!INPUT_SET.contains(raw)) { event.setCancelled(true); return; }
            if (event.getClick() == ClickType.NUMBER_KEY) { event.setCancelled(true); return; }
            Bukkit.getScheduler().runTask(plugin, () -> renderCraft(player, top));
            return;
        }
        if (event.isShiftClick() || event.getClick() == ClickType.NUMBER_KEY || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof UnlockHolder || top.getHolder() instanceof LedgerHolder
                || top.getHolder() instanceof RawHolder) { event.setCancelled(true); return; }
        if (!(top.getHolder() instanceof CraftHolder)) return;
        Set<Integer> topSlots = new HashSet<>();
        for (int raw : event.getRawSlots()) if (raw < top.getSize()) topSlots.add(raw);
        if (topSlots.isEmpty()) return;
        if (!INPUT_SET.containsAll(topSlots)) {
            event.setCancelled(true); return;
        }
        Player player = (Player) event.getWhoClicked();
        Bukkit.getScheduler().runTask(plugin, () -> renderCraft(player, top));
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof CraftHolder)) return;
        Player player = (Player) event.getPlayer();
        boolean dropped = false;
        for (int slot : INPUTS) {
            ItemStack item = event.getInventory().getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            dropped |= returnCraftInput(player, item);
            event.getInventory().setItem(slot, null);
        }
        if (dropped) {
            player.sendMessage(ChatColor.YELLOW + "인벤토리가 가득 차 일부 제작 입력을 발밑에 본인 전용으로 반환했습니다.");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            reconcileCraftUnlockLogs(event.getPlayer());
            recoverCraftTransactions(event.getPlayer());
        });
    }

    private void recoverCraftTransactions(Player player) {
        RunSnapshot snapshot = runs.current().orElse(null);
        if (snapshot == null || !runs.isMember(player)) return;
        List<String> transactionIds = snapshot.resourceTransactions.values().stream()
                .filter(transaction -> CraftTransactionPolicy.KIND.equals(transaction.transactionKind))
                .filter(transaction -> player.getUniqueId().toString().equals(transaction.ownerUuid))
                .filter(transaction -> Set.of("RESERVED", "PROCESSING", "COMMITTED").contains(transaction.state))
                .map(transaction -> transaction.transactionId).toList();
        for (String transactionId : transactionIds) {
            RunSnapshot.ResourceTransactionState transaction = runs.current().orElseThrow()
                    .resourceTransactions.get(transactionId);
            if (transaction == null) continue;
            if (transaction.rawInputTargetCounts != null && !transaction.rawInputTargetCounts.isEmpty()
                    && !rawNormalization.reconcileInput(player, transaction)) continue;
            if ("RESERVED".equals(transaction.state)) {
                if (!runs.beginResourceTransaction(transactionId)) continue;
                transaction = runs.current().orElseThrow().resourceTransactions.get(transactionId);
            }
            if ("PROCESSING".equals(transaction.state)) commitCraftOutput(player, transaction);
            else if ("COMMITTED".equals(transaction.state)) {
                materializeCommittedCraftOutput(player, transaction);
                codex.discover(player, transaction.outputId,
                        transaction.rawInputTargetCounts.isEmpty() ? "CRAFT_RECOVERY" : "RAW_RECOVERY");
            }
        }
    }

    private void reconcileCraftUnlockLogs(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElse(null);
        if (state == null || state.pendingPhysicalItemCounts == null
                || !state.pendingPhysicalItemCounts.containsKey(CRAFT_UNLOCK_LOG_CHECKPOINT)) return;
        int target = Math.max(0, state.pendingPhysicalItemCounts.get(CRAFT_UNLOCK_LOG_CHECKPOINT));
        int physical = countLogs(player);
        if (physical > target) {
            takeLogs(player, physical - target);
        } else if (physical < target) {
            addRecoveryLogs(player, target - physical);
        }
        player.saveData();
        if (countLogs(player) == target) {
            runs.mutateAtomically(run -> run.players.get(player.getUniqueId().toString())
                    .pendingPhysicalItemCounts.remove(CRAFT_UNLOCK_LOG_CHECKPOINT));
        }
    }

    private void addRecoveryLogs(Player player, int amount) {
        int remaining = amount;
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || item.getType().isAir() || item.getType() != Material.OAK_LOG) continue;
            int moved = Math.min(item.getMaxStackSize() - item.getAmount(), remaining);
            item.setAmount(item.getAmount() + moved);
            remaining -= moved;
        }
        for (int slot = 1; slot <= 35 && remaining > 0; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != null && !item.getType().isAir()) continue;
            int moved = Math.min(64, remaining);
            player.getInventory().setItem(slot, new ItemStack(Material.OAK_LOG, moved));
            remaining -= moved;
        }
    }

    private void unlockCraft(Player player) {
        if (runs.current().orElseThrow().craftUnlocked) { openCraft(player); return; }
        int before = countLogs(player);
        if (before < 4) { player.sendMessage(ChatColor.RED + "원목이 4개 필요합니다."); return; }
        RunSnapshot snapshot = runs.current().orElseThrow();
        boolean committed = runs.commitOnceAtomically("craft-unlock:" + snapshot.runId,
                "CRAFT_UNLOCKED", "{\"cost\":\"ANY_LOG:4\"}", run -> {
                    run.craftUnlocked = true;
                    RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                    state.pendingPhysicalItemCounts.put(CRAFT_UNLOCK_LOG_CHECKPOINT, before - 4);
                });
        if (!committed && !runs.current().orElseThrow().craftUnlocked) {
            player.sendMessage(ChatColor.RED + "Craft 해금 저장에 실패했습니다.");
            return;
        }
        takeLogs(player, 4);
        player.saveData();
        reconcileCraftUnlockLogs(player);
        runs.broadcast(ChatColor.GREEN + player.getName() + "이(가) Craft를 해금했습니다.");
        openCraft(player);
    }

    private void craft(Player player, Inventory inventory) {
        PrototypeContent.RecipeDefinition recipe = RecipeGridPolicy.match(content.recipes(), grid(inventory)).orElse(null);
        if (recipe == null) { craftProduction(player, inventory); return; }
        RunSnapshot snapshot = runs.current().orElseThrow();
        if ("COMMON_RESOURCE_DEPOT".equals(recipe.rewardId()) && snapshot.facility != null && snapshot.facility.active) {
            player.sendMessage(ChatColor.RED + "공용 보급 저장소는 하나만 설치할 수 있습니다."); return;
        }
        if ("EQUIPMENT".equals(recipe.rewardType()) && !equipment.canGrantEquipment(player)) {
            player.sendMessage(ChatColor.RED + "장비를 받을 인벤토리 공간이 없습니다.");
            return;
        }
        Map<Integer, Integer> consumed = new java.util.LinkedHashMap<>();
        for (int index = 0; index < INPUTS.length; index++) {
            ItemStack item = inventory.getItem(INPUTS[index]);
            if (item != null && !item.getType().isAir()) consumed.put(index, 1);
        }
        String outputType = "EQUIPMENT".equals(recipe.rewardType()) ? "EQUIPMENT" : "ITEM";
        executeCraftTransaction(player, inventory, recipe.id(), outputType,
                recipe.rewardId(), recipe.rewardAmount(), consumed, null);
    }

    private void renderCraft(Player player, Inventory inventory) {
        PrototypeContent.RecipeDefinition recipe = RecipeGridPolicy.match(content.recipes(), grid(inventory)).orElse(null);
        if (recipe != null) {
            inventory.setItem(RESULT, named(rewardMaterial(recipe), ChatColor.GOLD + recipe.name(),
                    List.of(ChatColor.YELLOW + "좌클릭하여 제작", ChatColor.DARK_GRAY + recipe.id())));
            return;
        }
        ProductionRecipePolicy.Match match = productionMatch(player, inventory).orElse(null);
        if (match == null) {
            gui.setIcon(player, inventory, RESULT,
                    named(Material.GRAY_DYE, ChatColor.GRAY + "조합 결과 없음", List.of()), "craft_empty");
            return;
        }
        ProductionContentCatalog.RecipeEntry productionRecipe = match.recipe();
        boolean dayReady = recipeFirstDay(productionRecipe) <= runs.current().orElseThrow().day;
        List<String> lore = new ArrayList<>();
        lore.add(dayReady ? ChatColor.YELLOW + "좌클릭하여 제작" : ChatColor.RED + "Day " + recipeFirstDay(productionRecipe) + "부터 제작 가능");
        if (match.candidateCount() > 1) lore.add(ChatColor.AQUA + "우클릭: 같은 배열 결과 순환 (" + match.candidateCount() + "개)");
        lore.add(ChatColor.DARK_GRAY + productionRecipe.id());
        inventory.setItem(RESULT, named(productionRewardMaterial(productionRecipe),
                (dayReady ? ChatColor.GOLD : ChatColor.RED) + productionName(productionRecipe.outputId()), lore));
    }

    private void craftProduction(Player player, Inventory inventory) {
        ProductionRecipePolicy.Match match = productionMatch(player, inventory).orElse(null);
        if (match == null) {
            ActionBarService.notice(player, net.kyori.adventure.text.Component.text("유효한 조합법이 아닙니다."), 35);
            return;
        }
        ProductionContentCatalog.RecipeEntry recipe = match.recipe();
        RunSnapshot snapshot = runs.current().orElseThrow();
        int firstDay = recipeFirstDay(recipe);
        if (snapshot.day < firstDay) {
            player.sendMessage(ChatColor.RED + "이 조합법은 Day " + firstDay + "부터 실행할 수 있습니다.");
            return;
        }
        if (!survival.matchesGate(snapshot, recipe)) {
            player.sendMessage(ChatColor.RED + "이 제작의 선행 발견·부품·연구를 확인하세요.");
            return;
        }
        if (!recipe.progressionReservePolicy().isBlank()) {
            Map<String, Integer> shortages = revivalReserveShortages(snapshot, recipe);
            if (!shortages.isEmpty()) {
                player.sendMessage(ChatColor.RED + "진행 예비가 부족합니다 · " + shortages);
                return;
            }
        }
        if (FinalProgressionRules.KEY_RECIPE.equals(recipe.id())) {
            if (!snapshot.discoveryIds.contains("C29")
                    || !ReconstructionPolicy.researchComplete(snapshot, FinalProgressionRules.S1.keyResearchId())) {
                player.sendMessage(ChatColor.RED + "세 말뚝의 교정과 Day 49 연구를 먼저 완료하세요.");
                return;
            }
            if (!FinalKeyService.canIssue(snapshot, null)) {
                player.sendMessage(ChatColor.RED + "회차에 유효한 최종 신호 키나 제작 예약이 있습니다.");
                return;
            }
        }
        ReconstructionPolicy.Processing processing = reconstruction.processing().get(recipe.id());
        if (processing == null) processing = survival.processing(recipe.id());
        if (FinalProgressionRules.KEY_RECIPE.equals(recipe.id())) {
            processing = new ReconstructionPolicy.Processing(recipe.requiredResearchId(),
                    Map.of(recipe.requiredFacilityId(), recipe.processTicks() / 20));
        }
        ReconstructionState.TimedCraft timedCraft = null;
        if (processing != null) {
            timedCraft = reconstructionCraft(player, (CraftHolder) inventory.getHolder(), snapshot, processing);
            if (timedCraft == null) return;
        }
        ProductionContentCatalog.CatalogEntry output = production.itemsById().get(recipe.outputId());
        if (output == null && !virtualPreflight.test(player, recipe.outputId())) return;
        if (output != null && output.equipment() && !equipment.canGrantEquipment(player)) {
            player.sendMessage(ChatColor.RED + "장비 결과를 받을 인벤토리 공간이 없습니다.");
            return;
        }
        ItemStack baseEquipment = null;
        for (ProductionContentCatalog.IngredientEntry ingredient : recipe.ingredients()) {
            if (!"ITEM".equals(ingredient.kind())) continue;
            ProductionContentCatalog.CatalogEntry input = production.itemsById().get(ingredient.key());
            if (input != null && input.equipment()) {
                baseEquipment = inventory.getItem(INPUTS[ingredient.slot()]).clone();
                break;
            }
        }
        String outputType = output == null ? "VIRTUAL" : output.equipment() ? "EQUIPMENT"
                : "MATERIAL".equals(output.domain()) ? "MATERIAL" : "ITEM";
        executeCraftTransaction(player, inventory, recipe.id(), outputType, recipe.outputId(),
                recipe.outputAmount(), match.consumedBySlot(), baseEquipment, timedCraft);
    }

    private Map<String, Integer> revivalReserveShortages(RunSnapshot run, ProductionContentCatalog.RecipeEntry recipe) {
        Map<String, Integer> stock = new java.util.LinkedHashMap<>();
        if (run.sharedLedgerUnlocked && FacilityStateAccess.active(run, "FAC-S16")) stock.putAll(run.resources);
        for (Player member : runs.onlineMembers()) {
            RunSnapshot.PlayerState state = run.players.get(member.getUniqueId().toString());
            if (state == null || !"ACTIVE".equals(state.lifeState)) continue;
            state.personalResources.forEach((id, count) -> stock.merge(id, count, Integer::sum));
            int kitCount = codex.countItem(member, "WSI-CALL-D40");
            if (kitCount > 0) stock.merge("WSI-CALL-D40", kitCount, Integer::sum);
        }
        for (var tx : run.resourceTransactions.values()) {
            if ("PROCESSING".equals(tx.state) && "MATERIAL".equals(tx.outputType)) {
                stock.merge(tx.outputId, tx.outputAmount, Integer::sum);
            }
        }
        for (var node : run.resourceNodes.values()) {
            if (node.rewardCommitted || !("COMPLETED".equals(node.state)
                    || node.day == run.day && "ACTIVE".equals(node.state))) continue;
            var event = production.eventsById().get(node.eventId);
            if (event == null || event.payload() == null || !event.payload().has("capacityText")) continue;
            com.lsc.corp.wsplugin.world.ResourceNodePolicy.capacity(event.payload().get("capacityText").getAsString())
                    .forEach((id, count) -> {
                        if (!run.committedKeys.contains("resource-node-reward:" + node.nodeInstanceId + ":" + id)) {
                            stock.merge(id, count, Integer::sum);
                        }
                    });
        }
        Map<String, Integer> costs = new java.util.LinkedHashMap<>();
        recipe.ingredients().stream().filter(input -> input.consume() && "ITEM".equals(input.kind()))
                .forEach(input -> costs.merge(input.key(), input.amount(), Integer::sum));
        Map<String, ProductionContentCatalog.RecipeEntry> byId = productionRecipes.stream().collect(
                java.util.stream.Collectors.toUnmodifiableMap(ProductionContentCatalog.RecipeEntry::id, value -> value));
        return ProgressionCraftReserve.addedShortages(run, byId::get, stock, costs);
    }

    private void executeCraftTransaction(Player player, Inventory inventory, String recipeId,
                                         String outputType, String outputId, int outputAmount,
                                         Map<Integer, Integer> consumedByGridSlot,
                                         ItemStack baseEquipment) {
        executeCraftTransaction(player, inventory, recipeId, outputType, outputId, outputAmount,
                consumedByGridSlot, baseEquipment, null);
    }

    private void executeCraftTransaction(Player player, Inventory inventory, String recipeId,
                                         String outputType, String outputId, int outputAmount,
                                         Map<Integer, Integer> consumedByGridSlot, ItemStack baseEquipment,
                                         ReconstructionState.TimedCraft timedCraft) {
        Map<String, Integer> resourceCosts = new java.util.LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> consumed : consumedByGridSlot.entrySet()) {
            ItemStack item = inventory.getItem(INPUTS[consumed.getKey()]);
            if (item == null || item.getAmount() < consumed.getValue()) {
                throw new IllegalStateException("검증 이후 조합 입력이 변경되었습니다.");
            }
            String itemId = codex.itemId(item);
            if (itemId != null && production.materialsById().containsKey(itemId)) {
                resourceCosts.merge(itemId, consumed.getValue(), Math::addExact);
            }
        }
        String owner = player.getUniqueId().toString();
        RunSnapshot.PlayerState playerState = runs.playerState(player.getUniqueId()).orElseThrow();
        for (Map.Entry<String, Integer> cost : resourceCosts.entrySet()) {
            if (playerState.personalResources.getOrDefault(cost.getKey(), 0) < cost.getValue()) {
                player.sendMessage(ChatColor.RED + "개인 자원 원장과 제작 입력이 일치하지 않습니다: " + cost.getKey());
                codex.reconcilePersonalResources(player);
                return;
            }
        }
        String transactionId = "craft:" + player.getUniqueId() + ":" + UUID.randomUUID();
        String inputSignature = ProductionRecipePolicy.fingerprint(productionGrid(inventory));
        String baseInstanceId = equipment.equipmentInstanceId(baseEquipment);
        String outputInstanceId = "EQUIPMENT".equals(outputType)
                ? (baseInstanceId == null ? UUID.randomUUID().toString() : baseInstanceId) : null;
        double durabilityRatio = 1.0;
        if (baseInstanceId != null) {
            RunSnapshot.EquipmentInstanceState base = playerState.equipmentInstances.get(baseInstanceId);
            if (base != null && base.maxDurability > 0) {
                durabilityRatio = Math.max(0.0, Math.min(1.0,
                        base.currentDurability / (double) base.maxDurability));
            }
        }
        String outputSignature = CraftTransactionPolicy.outputSignature(recipeId, outputType, outputId,
                outputAmount, outputInstanceId);
        double savedDurabilityRatio = durabilityRatio;
        ResourceLedger.ReserveResult reserved = runs.reserveResourceTransaction(transactionId,
                recipeId, outputId, ResourceLedger.Scope.PERSONAL, owner, resourceCosts, run -> {
                    RunSnapshot.ResourceTransactionState transaction = run.resourceTransactions.get(transactionId);
                    CraftTransactionPolicy.stamp(transaction, inputSignature, outputType, outputId,
                            outputAmount, outputInstanceId, baseInstanceId, savedDurabilityRatio);
                    if (timedCraft != null) run.reconstruction.crafting.put(transactionId, timedCraft);
                });
        if (reserved != ResourceLedger.ReserveResult.RESERVED) {
            player.sendMessage(ChatColor.RED + "제작 재료 예약 실패: " + reserved);
            return;
        }
        removeCraftInputs(inventory, consumedByGridSlot);
        player.saveData();
        if (!runs.beginResourceTransaction(transactionId)) {
            player.sendMessage(ChatColor.YELLOW + "제작 재료가 예약되었습니다. 재접속 시 같은 출력으로 재개됩니다.");
            return;
        }
        if (timedCraft != null) {
            player.sendMessage(ChatColor.GREEN + recipeId + " 가공 예약 · " + timedCraft.durationMillis / 1_000L + "초");
            return;
        }
        RunSnapshot.ResourceTransactionState transaction = runs.current().orElseThrow()
                .resourceTransactions.get(transactionId);
        if (!commitCraftOutput(player, transaction)) return;
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
    }

    private boolean commitCraftOutput(Player player, RunSnapshot.ResourceTransactionState transaction) {
        if (transaction == null || !CraftTransactionPolicy.KIND.equals(transaction.transactionKind)) return false;
        if ("COMMITTED".equals(transaction.state)) {
            materializeCommittedCraftOutput(player, transaction);
            return true;
        }
        if (!"PROCESSING".equals(transaction.state)) return false;
        ReconstructionState.TimedCraft timedCraft = runs.current().orElseThrow()
                .reconstruction.crafting.get(transaction.transactionId);
        if (timedCraft != null && timedCraft.processedMillis < timedCraft.durationMillis) return false;
        if ("VIRTUAL".equals(transaction.outputType)) {
            RunSnapshot run = runs.current().orElseThrow();
            if (!run.committedKeys.contains("proof:" + transaction.outputId)) {
                if (!virtualPreflight.test(player, transaction.outputId)) return false;
                virtualCommit.accept(player, transaction.outputId);
            }
        }
        int physicalBefore = codex.countItem(player, transaction.outputId);
        RunSnapshot.EquipmentInstanceState prepared = null;
        if ("EQUIPMENT".equals(transaction.outputType)) {
            prepared = equipment.prepareCraftedInstance(transaction.outputId,
                    transaction.outputInstanceId, transaction.outputDurabilityRatio);
        }
        RunSnapshot.EquipmentInstanceState equipmentOutput = prepared;
        boolean rawOutput = transaction.rawInputTargetCounts != null && !transaction.rawInputTargetCounts.isEmpty();
        boolean committed = runs.commitResourceTransaction(transaction.transactionId,
                rawOutput ? "RAW_NORMALIZED" : "CRAFT_COMMITTED",
                "{\"recipeId\":\"" + transaction.costId
                        + "\",\"transactionId\":\"" + transaction.transactionId
                        + "\",\"outputSignature\":\"" + transaction.outputSignature + "\"}", run -> {
                    RunSnapshot.ResourceTransactionState candidateTransaction = run.resourceTransactions
                            .get(transaction.transactionId);
                    if (FinalProgressionRules.KEY_RECIPE.equals(candidateTransaction.costId)) {
                        FinalKeyService.issue(run, candidateTransaction);
                    } else {
                        CraftTransactionPolicy.applyOutput(run.players.get(candidateTransaction.ownerUuid),
                                candidateTransaction, physicalBefore, equipmentOutput);
                    }
                    run.reconstruction.crafting.remove(candidateTransaction.transactionId);
                });
        if (!committed) {
            player.sendMessage(ChatColor.YELLOW + "제작 출력이 처리 중입니다. 재접속 시 자동 복구됩니다.");
            return false;
        }
        RunSnapshot.ResourceTransactionState saved = runs.current().orElseThrow()
                .resourceTransactions.get(transaction.transactionId);
        if (runs.isTestTransactionPaused(transaction.transactionId)) {
            player.sendMessage(ChatColor.YELLOW
                    + "제작 출력이 내구 COMMITTED 상태에서 일시 정지됐습니다. 실물 지급 전 JVM 종료 검증 지점입니다.");
            return false;
        }
        materializeCommittedCraftOutput(player, saved);
        codex.discover(player, transaction.outputId, rawOutput ? "RAW_NORMALIZE" : "CRAFT");
        return true;
    }

    private ReconstructionState.TimedCraft reconstructionCraft(Player player, CraftHolder holder, RunSnapshot run,
                                                                 ReconstructionPolicy.Processing processing) {
        Integer seconds = holder.stationType == null ? null : processing.stations().get(holder.stationType);
        if (seconds == null || !validCraftStation(run, player, holder.stationType, holder.stationId, true)) {
            player.sendMessage(ChatColor.RED + "가공 작업대를 확인하세요. " + String.join(", ", processing.stations().keySet()));
            return null;
        }
        if (!processing.research().isBlank() && !ReconstructionPolicy.researchComplete(run, processing.research())) {
            player.sendMessage(ChatColor.RED + "선행 연구가 필요합니다. " + processing.research());
            return null;
        }
        int slots = craftSlots(run, holder.stationType, holder.stationId);
        long queued = run.reconstruction.crafting.entrySet().stream()
                .filter(work -> holder.stationId.equals(work.getValue().stationId))
                .filter(work -> work.getValue().processedMillis < work.getValue().durationMillis)
                .filter(work -> {
                    RunSnapshot.ResourceTransactionState row = run.resourceTransactions.get(work.getKey());
                    return row != null && Set.of("RESERVED", "PROCESSING").contains(row.state);
                }).count();
        int waitingLimit = "FAC-P01".equals(holder.stationType) || "FAC-P04".equals(holder.stationType)
                || "FAC-R01".equals(holder.stationType) ? 4 : 24;
        if (queued >= slots + waitingLimit) {
            player.sendMessage(ChatColor.RED + "가공 작업대의 예약 칸이 모두 찼습니다.");
            return null;
        }
        ReconstructionState.TimedCraft work = new ReconstructionState.TimedCraft();
        work.stationType = holder.stationType;
        work.stationId = holder.stationId;
        work.durationMillis = seconds * 1_000L;
        return work;
    }

    private int craftSlots(RunSnapshot run, String type, String stationId) {
        if ("FAC-P01".equals(type) || "FAC-P04".equals(type) || "FAC-R01".equals(type)) return 1;
        RunSnapshot.FacilityInstanceState station = run.facilities.get(stationId);
        if (station == null) return 0;
        return FacilityPolicy.workSlots(production.facilitiesById().get(type).workSlots(), station.level);
    }

    private boolean validCraftStation(RunSnapshot run, Player player, String type, String stationId, boolean starting) {
        if (stationId == null) return false;
        if ("FAC-P01".equals(type) || "FAC-P04".equals(type)) {
            if (player == null || !player.isOnline() || !runs.isRunningMember(player)) return false;
            RunSnapshot.PlayerState owner = run.players.get(player.getUniqueId().toString());
            if (owner == null || !"ACTIVE".equals(owner.lifeState)) return false;
            String itemId = production.facilitiesById().get(type).itemId();
            for (ItemStack item : player.getInventory().getContents()) {
                if (item == null || !itemId.equals(codex.itemId(item))) continue;
                String identity = item.getItemMeta().getPersistentDataContainer().get(portableStationKey, PersistentDataType.STRING);
                if (stationId.equals(identity)) return true;
            }
            return false;
        }
        RunSnapshot.FacilityInstanceState station = run.facilities.get(stationId);
        if (station == null || !type.equals(station.facilityType) || station.hp <= 0.0
                || !("FAC-R01".equals(type) ? "READY" : "ACTIVE").equals(station.state)) return false;
        org.bukkit.World world = Bukkit.getWorld(station.world);
        if (world == null || !world.isChunkLoaded(station.x >> 4, station.z >> 4)) return false;
        return !starting || world.equals(player.getWorld()) && player.getLocation().distanceSquared(
                new org.bukkit.Location(world, station.x + 0.5, station.y + 0.5, station.z + 0.5)) <= 64.0;
    }

    public void tickReconstructionCraft() {
        RunSnapshot run = runs.current().orElse(null);
        long now = runs.clockNowMillis();
        long delta = lastTimedCraftTick == 0L ? 0L : Math.max(0L, Math.min(2_000L, now - lastTimedCraftTick));
        lastTimedCraftTick = now;
        if (run == null || !"RUNNING".equals(run.state) || delta == 0L || run.reconstruction.crafting.isEmpty()) return;
        Map<String, Integer> occupied = new java.util.HashMap<>();
        List<String> advance = new ArrayList<>();
        List<String> ready = new ArrayList<>();
        for (Map.Entry<String, ReconstructionState.TimedCraft> entry : run.reconstruction.crafting.entrySet()) {
            RunSnapshot.ResourceTransactionState transaction = run.resourceTransactions.get(entry.getKey());
            if (transaction == null || !"PROCESSING".equals(transaction.state)) continue;
            ReconstructionState.TimedCraft work = entry.getValue();
            if (work.processedMillis >= work.durationMillis) {
                ready.add(entry.getKey());
            } else if (validCraftStation(run, Bukkit.getPlayer(UUID.fromString(transaction.ownerUuid)),
                    work.stationType, work.stationId, false)
                    && occupied.merge(work.stationId, 1, Integer::sum) <= craftSlots(run, work.stationType, work.stationId)) {
                advance.add(entry.getKey());
                if (work.processedMillis + delta >= work.durationMillis) ready.add(entry.getKey());
            }
        }
        if (!advance.isEmpty()) runs.mutateAtomically(snapshot -> {
            for (String id : advance) {
                ReconstructionState.TimedCraft work = snapshot.reconstruction.crafting.get(id);
                work.processedMillis = Math.min(work.durationMillis, work.processedMillis + delta);
            }
        });
        for (String id : ready) {
            RunSnapshot.ResourceTransactionState transaction = runs.current().orElseThrow().resourceTransactions.get(id);
            Player player = Bukkit.getPlayer(UUID.fromString(transaction.ownerUuid));
            if (player != null && player.isOnline()) commitCraftOutput(player, transaction);
        }
    }

    private void materializeCommittedCraftOutput(Player player, RunSnapshot.ResourceTransactionState transaction) {
        if (FinalProgressionRules.KEY_RECIPE.equals(transaction.costId)) {
            finalKeys.reconcile(player);
            return;
        }
        switch (transaction.outputType) {
            case "MATERIAL" -> codex.materializeCommittedResource(player, transaction.outputId);
            case "ITEM" -> codex.flushPending(player);
            case "EQUIPMENT" -> equipment.reconcilePendingRewards(player);
            case "VIRTUAL" -> { }
            default -> throw new IllegalStateException("Unknown committed craft output " + transaction.outputType);
        }
    }

    private void removeCraftInputs(Inventory inventory, Map<Integer, Integer> consumedByGridSlot) {
        for (Map.Entry<Integer, Integer> consumed : consumedByGridSlot.entrySet()) {
            int inventorySlot = INPUTS[consumed.getKey()];
            ItemStack item = inventory.getItem(inventorySlot);
            if (item == null || item.getAmount() < consumed.getValue()) {
                throw new IllegalStateException("예약된 제작 입력이 사라졌습니다.");
            }
            item.setAmount(item.getAmount() - consumed.getValue());
            if (item.getAmount() <= 0) inventory.setItem(inventorySlot, null);
        }
    }

    private java.util.Optional<ProductionRecipePolicy.Match> productionMatch(Player player, Inventory inventory) {
        CraftHolder holder = inventory.getHolder() instanceof CraftHolder value ? value : null;
        List<ProductionRecipePolicy.GridCell> grid = productionGrid(inventory);
        String fingerprint = ProductionRecipePolicy.identityFingerprint(grid);
        if (holder != null && !fingerprint.equals(holder.gridFingerprint)) {
            holder.gridFingerprint = fingerprint;
            holder.selectedRecipeIndex = 0;
            holder.selectedRecipeId = null;
        }
        int selected = holder == null ? 0 : holder.selectedRecipeIndex;
        java.util.Optional<ProductionRecipePolicy.Match> result = ProductionRecipePolicy.match(productionRecipes, grid,
                this::tagValue, (proof, amount) -> proofPresent(player, proof, amount),
                holder == null ? null : holder.selectedRecipeId, selected);
        if (holder != null) result.ifPresent(match -> holder.selectedRecipeId = match.recipe().id());
        return result;
    }

    private List<ProductionRecipePolicy.GridCell> productionGrid(Inventory inventory) {
        List<ProductionRecipePolicy.GridCell> result = new ArrayList<>(9);
        for (int slot : INPUTS) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType().isAir()) result.add(ProductionRecipePolicy.GridCell.emptyCell());
            else result.add(new ProductionRecipePolicy.GridCell(codex.itemId(item), item.getType().name(), item.getAmount()));
        }
        return result;
    }

    private int tagValue(String tag, ProductionRecipePolicy.GridCell cell) {
        return RecipeTagCatalog.value(tag, cell.itemId());
    }

    private boolean proofPresent(Player player, String proof, int amount) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        if (FinalProgressionRules.KEY.equals(proof)) return amount == 1 && finalKeys.holds(player, snapshot);
        if (survival.interruptCore().proof().id().equals(proof)) return survival.hasInterruptProof(snapshot, amount);
        if ("VALID_OBSERVATION".equals(proof)) return survival.observedPatterns(snapshot) >= amount;
        if ("THREE_CATEGORY_RECORD".equals(proof)) return snapshot.reconstruction.observationsOf("PURIFY_REACTION") >= 3;
        if (codex.countItem(player, proof) >= amount || snapshot.resources.getOrDefault(proof, 0) >= amount) return true;
        if (snapshot.committedKeys.contains("proof:" + proof) || snapshot.committedKeys.contains(proof)) return true;
        if (proof.endsWith("_ACTIVE")) {
            String facilityType = proof.substring(0, proof.length() - "_ACTIVE".length());
            if (FacilityStateAccess.active(snapshot, facilityType)) return true;
            return snapshot.facility != null && snapshot.facility.active && facilityType.equals(snapshot.facility.id);
        }
        return false;
    }

    private int recipeFirstDay(ProductionContentCatalog.RecipeEntry recipe) {
        if (FinalProgressionRules.KEY_RECIPE.equals(recipe.id())) return FinalProgressionRules.S1.keyDay();
        ProductionContentCatalog.CatalogEntry output = production.itemsById().get(recipe.outputId());
        if (survival.overridesRecipe(recipe.id())) return recipe.minimumDay();
        if (output != null) return output.firstDay();
        String facilityType = recipe.outputId().contains("@")
                ? recipe.outputId().substring(0, recipe.outputId().indexOf('@')) : recipe.outputId();
        ProductionContentCatalog.FacilityEntry facility = production.facilitiesById().get(facilityType);
        if (facility != null) return facility.firstDay();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("D(\\d{1,2})").matcher(recipe.id());
        return matcher.find() ? Math.min(50, Integer.parseInt(matcher.group(1))) : 1;
    }

    private Material productionRewardMaterial(ProductionContentCatalog.RecipeEntry recipe) {
        ProductionContentCatalog.CatalogEntry output = production.itemsById().get(recipe.outputId());
        if (output == null) return Material.BEACON;
        Material material = Material.matchMaterial(output.displayMaterial());
        return material == null || material.isAir() ? Material.PAPER : material;
    }

    private String productionName(String outputId) {
        ProductionContentCatalog.CatalogEntry output = production.itemsById().get(outputId);
        return output == null ? outputId : output.name();
    }

    private boolean returnCraftInput(Player player, ItemStack returned) {
        ItemStack remaining = returned.clone();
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
            ItemStack placed = remaining.clone();
            int moved = Math.min(placed.getMaxStackSize(), remaining.getAmount());
            placed.setAmount(moved);
            player.getInventory().setItem(slot, placed);
            remaining.setAmount(remaining.getAmount() - moved);
        }
        if (remaining.getAmount() <= 0) return false;
        org.bukkit.entity.Item dropped = player.getWorld().dropItem(player.getLocation(), remaining.clone());
        dropped.setOwner(player.getUniqueId());
        dropped.setPickupDelay(0);
        dropped.setUnlimitedLifetime(true);
        return true;
    }

    private void showClock(Player player) {
        RunSnapshot snapshot = runs.current().orElseThrow();
        long now = runs.clockNowMillis();
        long dayStarted = snapshot.seasonDay == null ? snapshot.checkpointStartedAtEpochMs
                : snapshot.seasonDay.startedAtEpochMs;
        long elapsedSeconds = snapshot.seasonDay == null ? Math.max(0L, (now - dayStarted) / 1000L)
                : DayClockPolicy.elapsedSinceStart(snapshot.seasonDay, now) / 1000L;
        long duration = Math.max(60L, plugin.getConfig().getLong("season.day-duration-seconds", 1200L));
        String next = snapshot.day >= 50 ? "최종 목표 단계 · 자동 완료 없음"
                : "다음 Day까지 최소 " + formatDuration(Math.max(0L, duration - elapsedSeconds));
        player.sendMessage(ChatColor.GOLD + "[생존 시계] Day " + snapshot.day + " · 경과 " + formatDuration(elapsedSeconds)
                + " · " + next + " · 상태 " + (snapshot.seasonDay == null ? "UNKNOWN" : snapshot.seasonDay.state));
    }

    private static String formatDuration(long seconds) {
        return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60L, seconds % 60L);
    }

    private List<String> grid(Inventory inventory) {
        List<String> result = new ArrayList<>(9);
        for (int slot : INPUTS) result.add(codex.itemId(inventory.getItem(slot)));
        return result;
    }

    private void transferLedger(Player player, String id, ClickType click, int page) {
        RunSnapshot snapshot = runs.current().orElse(null);
        boolean prototypeDepot = snapshot != null && snapshot.facility != null && snapshot.facility.active;
        boolean productionDepot = snapshot != null && FacilityStateAccess.active(snapshot, "FAC-S16");
        if (snapshot == null || !snapshot.sharedLedgerUnlocked || (!prototypeDepot && !productionDepot)) {
            player.closeInventory();
            player.sendMessage(ChatColor.RED + "공용 물류고가 비활성화되어 원장 거래를 중단했습니다.");
            return;
        }
        boolean deposit = click.isLeftClick();
        boolean withdraw = click.isRightClick();
        if (!deposit && !withdraw) return;
        if (deposit) {
            int amount = click.isShiftClick() ? codex.countResource(player, id) : 1;
            RunSnapshot.PlayerState owner = runs.playerState(player.getUniqueId()).orElseThrow();
            if (amount <= 0 || owner.personalResources.getOrDefault(id, 0) < amount) {
                player.sendMessage(ChatColor.RED + "개인 자원이 부족합니다."); return;
            }
            String key = "ledger-deposit:" + UUID.randomUUID();
            boolean committed = runs.commitOnceAtomically(key, "LEDGER_COMMITTED",
                    "{\"resource\":\"" + id + "\",\"direction\":\"PERSONAL_TO_SHARED\",\"amount\":" + amount + "}", run -> {
                        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                        int personalAfter = state.personalResources.getOrDefault(id, 0) - amount;
                        if (personalAfter < 0) throw new IllegalStateException("Personal resource changed during deposit");
                        PersonalResourcePolicy.debit(state, id, amount, personalAfter, Map.of());
                        run.resources.merge(id, amount, Math::addExact);
                    });
            if (!committed) { player.sendMessage(ChatColor.RED + "공용 원장 입금이 커밋되지 않았습니다."); return; }
            codex.reconcilePersonalResources(player);
        } else {
            int balance = runs.current().orElseThrow().resources.getOrDefault(id, 0);
            int amount = click.isShiftClick() ? Math.min(64, balance) : 1;
            if (amount <= 0 || balance < amount) {
                player.sendMessage(ChatColor.RED + "공용 자원이 부족합니다."); return;
            }
            String key = "ledger-withdraw:" + UUID.randomUUID();
            boolean committed = runs.commitOnceAtomically(key, "LEDGER_COMMITTED",
                    "{\"resource\":\"" + id + "\",\"direction\":\"SHARED_TO_PERSONAL\",\"amount\":" + amount + "}", run -> {
                        int sharedAfter = run.resources.getOrDefault(id, 0) - amount;
                        if (sharedAfter < 0) throw new IllegalStateException("Shared resource changed during withdrawal");
                        run.resources.put(id, sharedAfter);
                        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
                        int personalAfter = Math.addExact(state.personalResources.getOrDefault(id, 0), amount);
                        PersonalResourcePolicy.credit(state, id, amount, personalAfter, Map.of());
                    });
            if (!committed) { player.sendMessage(ChatColor.RED + "공용 원장 출금이 커밋되지 않았습니다."); return; }
            codex.reconcilePersonalResources(player);
            codex.discover(player, id, "LEDGER_WITHDRAW");
        }
        openLedger(player, page);
    }

    private int countLogs(Player player) {
        int count = 0;
        for (int slot = 1; slot <= 35; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != null && Tag.LOGS.isTagged(item.getType())) count += item.getAmount();
        }
        return count;
    }

    private void takeLogs(Player player, int amount) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        int remaining = amount;
        for (int i = 1; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || !Tag.LOGS.isTagged(item.getType())) continue;
            int take = Math.min(remaining, item.getAmount()); item.setAmount(item.getAmount() - take); remaining -= take;
            if (item.getAmount() <= 0) contents[i] = null;
        }
        player.getInventory().setStorageContents(contents);
    }

    private ProductionContentCatalog.MaterialEntry findNaturalResource(Material material, int day) {
        Set<String> normalizationIds = RawNormalizationPolicy.definitions().stream()
                .map(RawNormalizationPolicy.Definition::outputId).collect(java.util.stream.Collectors.toSet());
        return production.materialsById().values().stream()
                .filter(resource -> normalizationIds.contains(resource.id()))
                .filter(resource -> "HARVEST".equals(resource.acquisitionKind()) && resource.firstDay() <= day)
                .filter(resource -> resource.harvestSources().stream().anyMatch(source -> harvestSourceMatches(source, material)))
                .max(Comparator.comparingInt(ProductionContentCatalog.MaterialEntry::firstDay)
                        .thenComparingInt(resource -> resourceTier(resource.tier())))
                .orElse(null);
    }

    private boolean harvestSourceMatches(String source, Material material) {
        if ("#LOGS".equals(source)) return Tag.LOGS.isTagged(material);
        Material configured = Material.matchMaterial(source.toUpperCase(Locale.ROOT));
        return material.equals(configured);
    }

    private boolean toolMatchesSource(ItemStack tool, Material source) {
        String name = tool == null ? "AIR" : tool.getType().name();
        if (requiresPickaxe(source)) return name.endsWith("_PICKAXE");
        if (Tag.LOGS.isTagged(source)) return name.endsWith("_AXE");
        if (source == Material.COBWEB) return name.endsWith("_SWORD") || tool != null && tool.getType() == Material.SHEARS;
        return name.endsWith("_HOE") || tool != null && tool.getType() == Material.SHEARS;
    }

    private boolean requiresPickaxe(Material source) {
        String name = source.name();
        return name.endsWith("_ORE") || name.contains("STONE") || name.contains("DEEPSLATE")
                || source == Material.AMETHYST_CLUSTER;
    }

    private int toolTier(ItemStack tool) {
        if (tool == null || tool.getType().isAir()) return -1;
        String templateId = equipment.equipmentTemplateId(tool);
        if (templateId != null) {
            if (templateId.startsWith("EQL-UT-RI-")) return 3;
            if (templateId.startsWith("EQL-UT-RS-")) return 4;
            if (templateId.startsWith("EQL-UT-HD-")) return 5;
            if (templateId.startsWith("EQL-UT-RC-")) return 6;
            ProductionContentCatalog.CatalogEntry entry = production.itemsById().get(templateId);
            if (entry != null && "PK".equals(entry.equipmentType())) return dayToolTier(entry.firstDay());
        }
        String itemId = codex.itemId(tool);
        if (Set.of("TOOL-CRUDE-PICKAXE", "TOOL-CRUDE-AXE").contains(itemId)) return 0;
        if (Set.of("TOOL-STONE-PICKAXE", "TOOL-STONE-AXE").contains(itemId)) return 1;
        if (Set.of("TOOL-IRON-PICKAXE", "TOOL-IRON-AXE").contains(itemId)) return 2;
        String name = tool.getType().name();
        if (name.startsWith("WOODEN_") || name.startsWith("GOLDEN_")) return 0;
        if (name.startsWith("STONE_")) return 1;
        if (name.startsWith("IRON_") || name.startsWith("DIAMOND_") || name.startsWith("NETHERITE_")
                || tool.getType() == Material.SHEARS) return 2;
        return -1;
    }

    private int dayToolTier(int firstDay) {
        if (firstDay >= 41) return 6;
        if (firstDay >= 31) return 5;
        if (firstDay >= 21) return 4;
        if (firstDay >= 11) return 3;
        return 2;
    }

    private int resourceTier(String tier) {
        if (tier == null || !tier.startsWith("T")) return 6;
        try { return Integer.parseInt(tier.substring(1)); }
        catch (NumberFormatException ignored) { return 6; }
    }

    private String toolTierName(int tier) {
        return switch (tier) {
            case 0 -> "목재";
            case 1 -> "석재";
            case 2 -> "철";
            case 3 -> "강화 철";
            case 4 -> "공명";
            case 5 -> "경화";
            default -> "재건";
        };
    }

    private void markFacility(Block block) {
        block.setType(Material.BARREL, false);
        if (block.getState() instanceof TileState tile) {
            tile.getPersistentDataContainer().set(facilityKey, PersistentDataType.STRING, "COMMON_RESOURCE_DEPOT");
            tile.update(true, false);
        }
    }

    private boolean isFacility(Block block) {
        return block != null && block.getState() instanceof TileState tile
                && "COMMON_RESOURCE_DEPOT".equals(tile.getPersistentDataContainer().get(facilityKey, PersistentDataType.STRING));
    }

    private Material rewardMaterial(PrototypeContent.RecipeDefinition recipe) {
        return switch (recipe.rewardType()) {
            case "EQUIPMENT" -> Material.matchMaterial(content.weapon(recipe.rewardId()).material());
            case "ITEM", "QUICK_ITEM" -> Material.matchMaterial(content.item(recipe.rewardId()).material());
            case "FACILITY" -> Material.BARREL;
            default -> Material.PAPER;
        };
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material == null || material.isAir() ? Material.PAPER : material);
        ItemMeta meta = item.getItemMeta(); meta.setDisplayName(name); meta.setLore(lore); item.setItemMeta(meta); return item;
    }

    static final class CraftHolder implements InventoryHolder {
        private final UUID owner;
        private final String stationType;
        private final String stationId;
        private int selectedRecipeIndex;
        private String selectedRecipeId;
        private String gridFingerprint = "";
        private CraftHolder(UUID owner, String stationType, String stationId) {
            this.owner = owner;
            this.stationType = stationType;
            this.stationId = stationId;
        }
        @Override public Inventory getInventory() { return null; }
    }
    private static final class RawHolder implements InventoryHolder {
        private final UUID owner;
        private final Map<Integer, RawNormalizationPolicy.Definition> bySlot = new java.util.LinkedHashMap<>();
        private RawHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return null; }
    }
    private static final class UnlockHolder implements InventoryHolder {
        private final UUID owner; private UnlockHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return null; }
    }
    private static final class LedgerHolder implements InventoryHolder {
        private final UUID owner; private final int page;
        private final Map<Integer, String> resourceBySlot = new java.util.HashMap<>();
        private LedgerHolder(UUID owner, int page) { this.owner = owner; this.page = page; }
        @Override public Inventory getInventory() { return null; }
    }
}
