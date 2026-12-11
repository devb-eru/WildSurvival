package com.lsc.corp.wsplugin.ui;

import com.lsc.corp.wsplugin.combat.AmmoService;
import com.lsc.corp.wsplugin.economy.EconomyService;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.PrototypeCommand;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.player.PlayerStatService;
import com.lsc.corp.wsplugin.player.SkillLoadoutService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.tutorial.TutorialService;
import com.lsc.corp.wsplugin.world.DiscoveryService;
import com.lsc.corp.wsplugin.story.StoryService;
import com.lsc.corp.wsplugin.finale.FinalService;
import com.lsc.corp.wsplugin.research.ResearchService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import org.bukkit.plugin.java.JavaPlugin;

public final class PlayerMenuService implements Listener {
    private static final int SEASON_PAGE_SIZE = 36;
    private final RunService runs;
    private final EconomyService economy;
    private final ItemCodexService codex;
    private final PlayerStatService stats;
    private final EquipmentService equipment;
    private final SkillLoadoutService skills;
    private final GrowthService growth;
    private final TutorialService tutorial;
    private final DiscoveryService discoveries;
    private final StoryService story;
    private final FinalService finale;
    private final ResearchService research;
    private final PartyAmmoMenu partyAmmo;
    private final GuiPresentation gui;

    public PlayerMenuService(RunService runs, EconomyService economy, ItemCodexService codex,
                             PlayerStatService stats, EquipmentService equipment, SkillLoadoutService skills,
                             GrowthService growth, TutorialService tutorial, DiscoveryService discoveries,
                             StoryService story, FinalService finale, ResearchService research, AmmoService ammo,
                             GuiPresentation gui) {
        this.runs = runs; this.economy = economy; this.codex = codex;
        this.stats = stats; this.equipment = equipment; this.growth = growth;
        this.skills = skills;
        this.tutorial = tutorial;
        this.discoveries = discoveries;
        this.story = story;
        this.finale = finale;
        this.research = research;
        this.partyAmmo = new PartyAmmoMenu(runs, ammo, this::open, gui);
        this.gui = gui;
    }

    public void open(Player player) {
        RunSnapshot current = runs.current().orElse(null);
        if (PrototypeCommand.canManageSeason(player)) {
            if (current == null || RunSnapshot.isTerminalState(current.state)) {
                openSeasonSetup(player, Set.of(player.getUniqueId()), 0);
                return;
            }
            if ("SEASON_1".equals(current.runType) && "LOBBY".equals(current.state)) {
                openSeasonLobby(player, current);
                return;
            }
        }
        if (!runs.isMember(player)) { player.sendMessage(ChatColor.RED + "현재 회차 멤버가 아닙니다."); return; }
        RunSnapshot run = runs.current().orElseThrow();
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        Inventory inventory = gui.createInventory(player, new MenuHolder(player.getUniqueId()),
                GuiPresentation.Screen.PLAYER_MENU, ChatColor.DARK_AQUA + "WildSurvival 플레이어 메뉴");
        inventory.setItem(4, named(Material.PLAYER_HEAD, ChatColor.GOLD + player.getName(), List.of(
                ChatColor.WHITE + "Lv." + state.level + "  AP " + Math.round(state.ap) + "/" + Math.round(state.maxAp),
                ChatColor.GRAY + "Shift+F로 열기")));
        gui.setIcon(player, inventory, 19, named(Material.CRAFTING_TABLE, ChatColor.AQUA + "Craft",
                List.of(run.craftUnlocked ? ChatColor.GREEN + "해금됨" : ChatColor.RED + "원목 4개로 해금")), "menu_craft");
        gui.setIcon(player, inventory, 21, named(Material.KNOWLEDGE_BOOK, ChatColor.AQUA + "아이템 도감", List.of(ChatColor.GRAY + "고정 ID 항목 확인")), "menu_codex");
        gui.setIcon(player, inventory, 23, named(Material.NETHER_STAR, ChatColor.AQUA + "스탯 찍기", List.of(ChatColor.GRAY + "남은 포인트와 효과 확인")), "menu_stats");
        gui.setIcon(player, inventory, 25, named(Material.IRON_CHESTPLATE, ChatColor.AQUA + "장비 장착",
                List.of(ChatColor.GRAY + "주무기·보조무기·방어구·장신구·부적", ChatColor.GRAY + "Q1~Q4 커스텀 소모품 바인딩")), "menu_equipment");
        gui.setIcon(player, inventory, 27, named(Material.BLAZE_POWDER, ChatColor.LIGHT_PURPLE + "스킬",
                List.of(ChatColor.GRAY + "W1~W3 무기 스킬 · C1~C4 공용 액티브")), "menu_skills");
        gui.setIcon(player, inventory, 29, named(Material.AMETHYST_SHARD, ChatColor.LIGHT_PURPLE + "증강",
                List.of(ChatColor.GRAY + "보유 개인·파티 증강 확인", ChatColor.YELLOW + "미선택 증강이 있으면 선택 화면 표시")), "menu_augments");
        gui.setIcon(player, inventory, 31, named(Material.BARREL, ChatColor.GREEN + "공용 자원 원장",
                List.of(run.sharedLedgerUnlocked ? ChatColor.GREEN + "저장소 가동 중" : ChatColor.RED + "공용 보급 저장소 제작·설치 필요")), "menu_ledger");
        gui.setIcon(player, inventory, 33, named(Material.COMPARATOR, ChatColor.YELLOW + "설정",
                List.of(ChatColor.GRAY + "피해량 표시·도감/증강/스킬 설명")), "menu_settings");
        gui.setIcon(player, inventory, 35, named(Material.BOOK, ChatColor.GOLD + "초반 생존 길잡이", List.of(ChatColor.GRAY + "L키 Advancement 탭 안내")), "menu_guide");
        gui.setIcon(player, inventory, 37, named(Material.SPYGLASS, ChatColor.LIGHT_PURPLE + "발견 기록",
                List.of(ChatColor.GRAY + "파티 공유 단서·가설·실험·해금 확인")), "discovery_observation_needed");
        gui.setIcon(player, inventory, 39, named(Material.WRITTEN_BOOK, ChatColor.GOLD + "Story 기록",
                List.of(ChatColor.GRAY + "재생된 장면·선택 기록 확인")), "world:story_record");
        gui.setIcon(player, inventory, 41, named(Material.BEACON, ChatColor.GOLD + "첫 재건 신호",
                List.of(ChatColor.GRAY + "Day 50 Final 조건·단계·확정 확인")), "world:research_reconstruction");
        gui.setIcon(player, inventory, 43, named(Material.LECTERN, ChatColor.GREEN + "파티 연구",
                List.of(ChatColor.GRAY + "연구 상태·비교 입력·비용·해금 확인")), "world:research_facility");
        gui.setIcon(player, inventory, 45, named(Material.PLAYER_HEAD, ChatColor.GREEN + "파티",
                List.of(ChatColor.GRAY + "탄약 전달")), "menu_party");
        gui.setIcon(player, inventory, 49, named(Material.BARRIER, ChatColor.RED + "닫기", List.of()), "close");
        player.openInventory(inventory);
    }

    private void openSeasonSetup(Player player, Set<UUID> selected, int requestedPage) {
        List<? extends Player> online = Bukkit.getOnlinePlayers().stream()
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        int pages = Math.max(1, (online.size() + SEASON_PAGE_SIZE - 1) / SEASON_PAGE_SIZE);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        SeasonSetupHolder holder = new SeasonSetupHolder(player.getUniqueId(), new LinkedHashSet<>(selected), page);
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.SEASON_SETUP,
                ChatColor.DARK_AQUA + "Season 1 회차 생성");
        inventory.setItem(4, named(Material.BOOK, ChatColor.GOLD + "참가자 " + selected.size()
                + "/" + runs.maximumSeasonPlayers(), List.of(ChatColor.GRAY + "혼자 또는 한 팀으로 시작합니다.",
                ChatColor.GRAY + "생성할 때 참가 명단을 확정합니다.")));
        for (int index = page * SEASON_PAGE_SIZE; index < Math.min(online.size(), (page + 1) * SEASON_PAGE_SIZE); index++) {
            Player candidate = online.get(index);
            int slot = 9 + index % SEASON_PAGE_SIZE;
            UUID id = candidate.getUniqueId();
            holder.candidates.put(slot, id);
            boolean included = selected.contains(id);
            inventory.setItem(slot, named(included ? Material.LIME_DYE : Material.GRAY_DYE,
                    (included ? ChatColor.GREEN : ChatColor.GRAY) + candidate.getName(),
                    List.of(included ? "참가 명단에 포함" : "클릭하여 참가자 추가")));
        }
        if (page > 0) inventory.setItem(45, named(Material.ARROW, ChatColor.YELLOW + "이전 페이지", List.of()));
        inventory.setItem(47, named(Material.CRAFTING_TABLE, ChatColor.GREEN + "회차 생성", List.of()));
        inventory.setItem(49, named(Material.BARRIER, ChatColor.RED + "닫기", List.of()));
        if (page + 1 < pages) inventory.setItem(53, named(Material.ARROW, ChatColor.YELLOW + "다음 페이지", List.of()));
        player.openInventory(inventory);
    }

    private void openSeasonLobby(Player player, RunSnapshot run) {
        Inventory inventory = gui.createInventory(player, new SeasonLobbyHolder(player.getUniqueId(), run.runId), GuiPresentation.Screen.SEASON_LOBBY,
                ChatColor.DARK_AQUA + "Season 1 시작 대기");
        List<String> roster = run.registeredPlayers.stream().map(run.players::get)
                .map(member -> member.lastKnownName).toList();
        inventory.setItem(4, named(Material.PLAYER_HEAD, ChatColor.GOLD + "등록 참가자 " + roster.size() + "명", roster));
        inventory.setItem(13, named(Material.LIME_DYE, ChatColor.GREEN + "Day 1 시작",
                List.of(ChatColor.GRAY + "등록 참가자 전원이 접속하고 인벤토리를 비워야 합니다.")));
        inventory.setItem(22, named(Material.BARRIER, ChatColor.RED + "닫기", List.of()));
        player.openInventory(inventory);
    }

    public void openSettings(Player player) {
        RunSnapshot.PlayerState state = runs.playerState(player.getUniqueId()).orElseThrow();
        Inventory inventory = gui.createInventory(player, new SettingsHolder(player.getUniqueId()), GuiPresentation.Screen.SETTINGS,
                ChatColor.DARK_GRAY + "WildSurvival 설정");
        gui.setIcon(player, inventory, 11, toggle(Material.ARMOR_STAND, "피해량 표시", state.damageNumbersEnabled),
                state.damageNumbersEnabled ? "toggle_on" : "toggle_off");
        gui.setIcon(player, inventory, 15,
                toggle(Material.WRITABLE_BOOK, "상세 설명(도감·증강·스킬)", state.detailedTooltips),
                state.detailedTooltips ? "toggle_on" : "toggle_off");
        inventory.setItem(22, named(Material.OAK_DOOR, ChatColor.RED + "뒤로", List.of()));
        player.openInventory(inventory);
    }

    public void openCodex(Player player) { codex.open(player); }

    public void openStats(Player player) { stats.open(player); }

    public void openSkills(Player player) { skills.open(player); }

    public void openGuide(Player player) { tutorial.showGuide(player); }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (partyAmmo.handleClick(event)) return;
        if (event.getInventory().getHolder() instanceof SeasonSetupHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())
                    || !PrototypeCommand.canManageSeason(player)) return;
            Bukkit.getScheduler().runTask(JavaPlugin.getProvidingPlugin(PlayerMenuService.class),
                    () -> handleSeasonSetup(player, event.getInventory(), holder, event.getRawSlot()));
            return;
        }
        if (event.getInventory().getHolder() instanceof SeasonLobbyHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())
                    || !PrototypeCommand.canManageSeason(player)) return;
            Bukkit.getScheduler().runTask(JavaPlugin.getProvidingPlugin(PlayerMenuService.class),
                    () -> handleSeasonLobby(player, event.getInventory(), holder, event.getRawSlot()));
            return;
        }
        if (event.getInventory().getHolder() instanceof MenuHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
            switch (event.getRawSlot()) {
                case 19 -> economy.openCraft(player); case 21 -> codex.open(player); case 23 -> stats.open(player);
                case 25 -> equipment.open(player); case 27 -> skills.open(player); case 29 -> growth.openAugments(player);
                case 31 -> economy.openLedger(player); case 33 -> openSettings(player); case 35 -> tutorial.showGuide(player);
                case 37 -> discoveries.open(player);
                case 39 -> story.open(player);
                case 41 -> finale.open(player);
                case 43 -> research.open(player);
                case 45 -> Bukkit.getScheduler().runTask(JavaPlugin.getProvidingPlugin(PlayerMenuService.class), () -> {
                    if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == holder) {
                        partyAmmo.open(player);
                    }
                });
                case 49 -> player.closeInventory();
                default -> { }
            }
            return;
        }
        if (event.getInventory().getHolder() instanceof SettingsHolder holder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
            if (event.getRawSlot() == 11) runs.mutate(run -> {
                RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString()); state.damageNumbersEnabled = !state.damageNumbersEnabled;
            });
            else if (event.getRawSlot() == 15) runs.mutate(run -> {
                RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString()); state.detailedTooltips = !state.detailedTooltips;
            });
            else if (event.getRawSlot() == 22) { open(player); return; }
            openSettings(player);
        }
    }

    @EventHandler public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof MenuHolder || holder instanceof SettingsHolder
                || holder instanceof SeasonSetupHolder || holder instanceof SeasonLobbyHolder
                || partyAmmo.owns(event.getInventory())) event.setCancelled(true);
    }

    private void handleSeasonSetup(Player player, Inventory inventory, SeasonSetupHolder holder, int slot) {
        if (!player.isOnline() || !PrototypeCommand.canManageSeason(player)
                || !player.getOpenInventory().getTopInventory().equals(inventory)) return;
        if (slot == 49) {
            player.closeInventory();
        } else if (slot == 45 || slot == 53) {
            openSeasonSetup(player, holder.selected, holder.page + (slot == 45 ? -1 : 1));
        } else if (slot == 47) {
            List<Player> roster = new ArrayList<>();
            for (UUID id : holder.selected) {
                Player member = Bukkit.getPlayer(id);
                if (member == null || !member.isOnline()) {
                    player.sendMessage(ChatColor.RED + "접속이 끊긴 참가자가 있습니다. 참가 명단을 다시 선택하세요.");
                    openSeasonSetup(player, Set.of(player.getUniqueId()), 0);
                    return;
                }
                roster.add(member);
            }
            try {
                openSeasonLobby(player, runs.create(roster));
            } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
                player.sendMessage(ChatColor.RED + exception.getMessage());
            }
        } else {
            UUID candidate = holder.candidates.get(slot);
            if (candidate == null || candidate.equals(holder.owner)) return;
            if (!holder.selected.remove(candidate)) {
                if (holder.selected.size() >= runs.maximumSeasonPlayers()) {
                    player.sendMessage(ChatColor.RED + "참가자는 최대 " + runs.maximumSeasonPlayers() + "명입니다.");
                    return;
                }
                holder.selected.add(candidate);
            }
            openSeasonSetup(player, holder.selected, holder.page);
        }
    }

    private void handleSeasonLobby(Player player, Inventory inventory, SeasonLobbyHolder holder, int slot) {
        if (!player.isOnline() || !PrototypeCommand.canManageSeason(player)
                || !player.getOpenInventory().getTopInventory().equals(inventory)) return;
        if (slot == 22) {
            player.closeInventory();
            return;
        }
        if (slot != 13) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !holder.runId.equals(run.runId) || !"LOBBY".equals(run.state)) {
            open(player);
            return;
        }
        try {
            runs.start();
            player.closeInventory();
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            player.sendMessage(ChatColor.RED + exception.getMessage());
        }
    }

    private ItemStack toggle(Material material, String name, boolean enabled) {
        return named(material, (enabled ? ChatColor.GREEN : ChatColor.RED) + name + ": " + (enabled ? "ON" : "OFF"), List.of(ChatColor.GRAY + "클릭하여 전환"));
    }
    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta(); meta.setDisplayName(name); meta.setLore(lore); item.setItemMeta(meta); return item;
    }
    private static final class MenuHolder implements InventoryHolder {
        private final UUID owner; private MenuHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return null; }
    }
    private static final class SettingsHolder implements InventoryHolder {
        private final UUID owner; private SettingsHolder(UUID owner) { this.owner = owner; }
        @Override public Inventory getInventory() { return null; }
    }
    private static final class SeasonSetupHolder implements InventoryHolder {
        private final UUID owner;
        private final Set<UUID> selected;
        private final int page;
        private final Map<Integer, UUID> candidates = new LinkedHashMap<>();

        private SeasonSetupHolder(UUID owner, Set<UUID> selected, int page) {
            this.owner = owner;
            this.selected = selected;
            this.page = page;
        }

        @Override public Inventory getInventory() { return null; }
    }

    private record SeasonLobbyHolder(UUID owner, String runId) implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}
