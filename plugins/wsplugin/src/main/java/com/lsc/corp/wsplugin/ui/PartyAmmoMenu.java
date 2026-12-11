package com.lsc.corp.wsplugin.ui;

import com.lsc.corp.wsplugin.combat.AmmoService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

final class PartyAmmoMenu {
    private final RunService runs;
    private final AmmoService ammo;
    private final Consumer<Player> openPlayerMenu;
    private final GuiPresentation gui;

    PartyAmmoMenu(RunService runs, AmmoService ammo, Consumer<Player> openPlayerMenu, GuiPresentation gui) {
        this.runs = runs;
        this.ammo = ammo;
        this.openPlayerMenu = openPlayerMenu;
        this.gui = gui;
    }

    void open(Player player) {
        open(player, null, null, 1);
    }

    private void open(Player player, UUID recipientId, String itemId, int amount) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !runs.isRunningMember(player)) {
            player.sendMessage(ChatColor.RED + "진행 중인 회차에서 파티 메뉴를 열 수 있습니다.");
            return;
        }
        List<Player> recipients = runs.onlineMembers().stream()
                .filter(member -> !member.equals(player))
                .filter(member -> "ACTIVE".equals(run.players.get(member.getUniqueId().toString()).lifeState))
                .toList();
        UUID selectedRecipient = recipients.stream().map(Player::getUniqueId)
                .filter(id -> id.equals(recipientId)).findFirst().orElse(null);
        List<AmmoService.AmmoBalance> balances = ammo.transferableBalances(player);
        AmmoService.AmmoBalance selectedAmmo = balances.stream().filter(value -> value.itemId().equals(itemId))
                .findFirst().orElseGet(() -> balances.isEmpty() ? null : balances.getFirst());
        int selectedAmount = selectedAmmo == null ? 0 : Math.clamp(amount, 1, selectedAmmo.amount());
        Holder holder = new Holder(player.getUniqueId(), run.runId, selectedRecipient, selectedAmmo, selectedAmount);
        Inventory inventory = gui.createInventory(player, holder, GuiPresentation.Screen.PARTY_AMMO,
                ChatColor.DARK_AQUA + "파티 · 탄약 전달");

        if (recipients.isEmpty()) {
            inventory.setItem(4, item(Material.GRAY_DYE, ChatColor.GRAY + "접속 중인 파티원이 없습니다"));
        }
        for (int index = 0; index < recipients.size(); index++) {
            Player recipient = recipients.get(index);
            int slot = 5 - recipients.size() + 2 * index;
            boolean selected = recipient.getUniqueId().equals(selectedRecipient);
            holder.recipients.put(slot, recipient.getUniqueId());
            inventory.setItem(slot, item(Material.PLAYER_HEAD,
                    (selected ? ChatColor.GREEN : ChatColor.WHITE) + recipient.getName(), "받는 파티원"));
        }

        if (balances.isEmpty()) {
            inventory.setItem(22, item(Material.GRAY_DYE, ChatColor.GRAY + "원장에 전달할 탄약이 없습니다"));
        }
        for (int index = 0; index < balances.size(); index++) {
            AmmoService.AmmoBalance balance = balances.get(index);
            int slot = 23 - balances.size() + 2 * index;
            holder.balances.put(slot, balance);
            inventory.setItem(slot, item(Material.ARROW,
                    (balance.equals(selectedAmmo) ? ChatColor.GREEN : ChatColor.WHITE) + balance.name(),
                    "원장 잔량 " + balance.amount() + "발"));
        }

        if (selectedAmmo != null) {
            inventory.setItem(29, item(Material.RED_DYE, ChatColor.RED + "−10발"));
            inventory.setItem(30, item(Material.RED_DYE, ChatColor.RED + "−1발"));
            inventory.setItem(31, item(Material.PAPER, ChatColor.WHITE + "전달 수량 " + selectedAmount + "발"));
            inventory.setItem(32, item(Material.LIME_DYE, ChatColor.GREEN + "+1발"));
            inventory.setItem(33, item(Material.LIME_DYE, ChatColor.GREEN + "+10발"));
            if (selectedRecipient != null) {
                inventory.setItem(49, item(Material.LIME_DYE, ChatColor.GREEN + "전달", selectedAmmo.name()));
            }
        }
        inventory.setItem(45, item(Material.OAK_DOOR, ChatColor.YELLOW + "뒤로"));
        player.openInventory(inventory);
    }

    boolean owns(Inventory inventory) {
        return inventory.getHolder() instanceof Holder;
    }

    boolean handleClick(InventoryClickEvent event) {
        Inventory inventory = event.getInventory();
        if (!(inventory.getHolder() instanceof Holder holder)) return false;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (event.getClick() == ClickType.LEFT && slot >= 0 && slot < inventory.getSize()
                && event.getWhoClicked() instanceof Player player && holder.owner.equals(player.getUniqueId())) {
            Bukkit.getScheduler().runTask(JavaPlugin.getProvidingPlugin(PartyAmmoMenu.class),
                    () -> click(player, inventory, holder, slot));
        }
        return true;
    }

    private void click(Player player, Inventory inventory, Holder holder, int slot) {
        if (!player.isOnline() || !player.getOpenInventory().getTopInventory().equals(inventory)) return;
        AmmoService.AmmoBalance selected = holder.selectedAmmo;
        String itemId = selected == null ? null : selected.itemId();
        if (slot == 45) {
            openPlayerMenu.accept(player);
        } else if (holder.recipients.containsKey(slot)) {
            open(player, holder.recipients.get(slot), itemId, holder.amount);
        } else if (holder.balances.containsKey(slot)) {
            open(player, holder.recipient, holder.balances.get(slot).itemId(), 1);
        } else if (selected != null) {
            int adjustment = switch (slot) {
                case 29 -> -10;
                case 30 -> -1;
                case 32 -> 1;
                case 33 -> 10;
                default -> 0;
            };
            if (adjustment != 0) {
                int amount = Math.clamp((long) holder.amount + adjustment, 1, selected.amount());
                open(player, holder.recipient, itemId, amount);
            } else if (slot == 49 && holder.recipient != null) {
                try {
                    ammo.transfer(player, holder.recipient, holder.runId, itemId, holder.amount);
                } catch (IllegalArgumentException | IllegalStateException failure) {
                    player.sendMessage(ChatColor.RED + failure.getMessage());
                }
                open(player, holder.recipient, itemId, 1);
            }
        }
    }

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    private record Holder(UUID owner, String runId, UUID recipient, AmmoService.AmmoBalance selectedAmmo,
                          int amount, Map<Integer, UUID> recipients, Map<Integer, AmmoService.AmmoBalance> balances)
            implements InventoryHolder {
        private Holder(UUID owner, String runId, UUID recipient, AmmoService.AmmoBalance selectedAmmo, int amount) {
            this(owner, runId, recipient, selectedAmmo, amount, new LinkedHashMap<>(), new LinkedHashMap<>());
        }

        @Override public Inventory getInventory() { return null; }
    }
}
