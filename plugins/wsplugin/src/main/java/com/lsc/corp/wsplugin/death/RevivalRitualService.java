package com.lsc.corp.wsplugin.death;

import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.economy.ResourceLedger;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import com.lsc.corp.wsplugin.status.StatusService;
import com.lsc.corp.wsplugin.world.SurvivalProgressionRules;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Safe FAC-S11 ritual. The reserved item is consumed only with the durable revival result. */
public final class RevivalRitualService implements Listener {
    private static final Set<String> FINAL_COMBAT = Set.of(
            "ACTIVATING", "ACTIVE_STAGE_1", "ACTIVE_STAGE_2", "ACTIVE_STAGE_3", "RESOLVING");

    private final RunService runs;
    private final ItemCodexService codex;
    private final BooleanSupplier combatActive;
    private final StatusService statuses;
    private final GuiPresentation gui;
    private final SurvivalProgressionRules rules = SurvivalProgressionRules.standard();

    public RevivalRitualService(RunService runs, ItemCodexService codex, BooleanSupplier combatActive,
                               StatusService statuses, GuiPresentation gui) {
        this.runs = runs;
        this.codex = codex;
        this.combatActive = combatActive;
        this.statuses = statuses;
        this.gui = gui;
    }

    public void open(Player caster, String facilityId) {
        RunSnapshot run = runs.current().orElse(null);
        if (availableClinic(run, caster, facilityId) == null) {
            caster.sendMessage(ChatColor.RED + "Day 21 이후 안전하게 가동 중인 치료소에서 부활할 수 있습니다. C16과 Day 20 격파 증명이 필요합니다.");
            return;
        }
        List<String> targets = run.registeredPlayers.stream().filter(id -> availableTarget(run, id)).toList();
        RitualHolder holder = new RitualHolder(caster.getUniqueId(), facilityId, targets);
        holder.inventory = gui.createInventory(caster, holder, GuiPresentation.Screen.REVIVAL_RITUAL,
                ChatColor.DARK_AQUA + "재생 신호 의식");
        for (int index = 0; index < targets.size(); index++) {
            RunSnapshot.PlayerState player = run.players.get(targets.get(index));
            ItemStack icon = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.AQUA + (player.lastKnownName == null ? player.uuid : player.lastKnownName));
            meta.setLore(List.of("좌클릭 · 개인 코어", "우클릭 · FAC-S16 공용 코어", "시전 10초 · 코어 1개"));
            icon.setItemMeta(meta);
            holder.inventory.setItem(11 + index, icon);
        }
        if (targets.isEmpty()) caster.sendMessage(ChatColor.YELLOW + "이 회차에서 복귀할 수 있는 사망자가 없습니다.");
        caster.openInventory(holder.inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof RitualHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player caster) || !holder.caster.equals(caster.getUniqueId())) return;
        int index = event.getRawSlot() - 11;
        if (index < 0 || index >= holder.targets.size()) return;
        start(caster, holder.facilityId, holder.targets.get(index),
                event.isRightClick() ? ResourceLedger.Scope.SHARED : ResourceLedger.Scope.PERSONAL);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof RitualHolder) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof RitualHolder && event.getPlayer() instanceof Player player) {
            interrupt(player, "GUI_CLOSED");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (interrupt(event.getPlayer(), "ITEM_DROP")) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (interrupt(event.getPlayer(), "ITEM_SWAP")) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        interrupt(event.getPlayer(), "CASTER_DISCONNECTED");
    }

    public boolean interruptCombatAction(Player player) {
        return interrupt(player, "CASTER_ACTION");
    }

    public void onDamage(Player caster, double effectiveDamage) {
        if (effectiveDamage >= rules.revivalRitual().minimumInterruptDamage()) interrupt(caster, "CASTER_DAMAGED");
    }

    public void restore() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null) return;
        run.revivalRituals.values().stream().filter(value -> "RESERVED".equals(value.state))
                .toList().forEach(value -> cancel(value, "SERVER_RESTART"));
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || run.revivalRituals.isEmpty()) return;
        for (RunSnapshot.RevivalRitualState ritual : List.copyOf(run.revivalRituals.values())) {
            if ("RESERVED".equals(ritual.state)) tickChannel(ritual);
            if ("RETURN_PENDING".equals(ritual.state)) returnPlayer(ritual);
        }
    }

    private void start(Player caster, String facilityId, String target, ResourceLedger.Scope scope) {
        RunSnapshot run = runs.current().orElse(null);
        RunSnapshot.FacilityInstanceState clinic = availableClinic(run, caster, facilityId);
        if (clinic == null || !availableTarget(run, target) || safeOutput(clinic) == null
                || activeReservation(run, caster.getUniqueId()) != null
                || run.revivalRituals.values().stream().anyMatch(value -> "RESERVED".equals(value.state)
                && (target.equals(value.targetUuid) || facilityId.equals(value.facilityId)))) {
            caster.sendMessage(ChatColor.RED + "현재 조건에서는 부활 의식을 시작할 수 없습니다.");
            return;
        }
        String coreId = rules.revivalCore().itemId();
        int amount = rules.revivalRitual().coreCount();
        boolean shared = scope == ResourceLedger.Scope.SHARED;
        if (shared ? !FacilityStateAccess.active(run, "FAC-S16") || run.resources.getOrDefault(coreId, 0) < amount
                : codex.countItem(caster, coreId) < amount) {
            caster.sendMessage(ChatColor.YELLOW + "선택한 원천에 재생 신호 코어가 없습니다.");
            return;
        }
        long now = runs.clockNowMillis();
        Location start = caster.getLocation();
        var ritual = new RunSnapshot.RevivalRitualState();
        ritual.id = "revival-ritual:" + run.runId + ":" + UUID.randomUUID();
        ritual.casterUuid = caster.getUniqueId().toString();
        ritual.targetUuid = target;
        ritual.remainsId = run.players.get(target).remainsId;
        ritual.facilityId = facilityId;
        ritual.scope = scope.name();
        ritual.state = "RESERVED";
        ritual.completionAt = now + rules.revivalRitual().durationSeconds() * 1_000L;
        storeLocation(ritual, start);
        runs.commitOnceAtomically(ritual.id + ":reserve", "REVIVAL_RITUAL_RESERVED", "{}", candidate -> {
            if (shared && ResourceLedger.reserve(candidate, ritual.id, coreId, target, scope,
                    ritual.casterUuid, Map.of(coreId, amount), now) != ResourceLedger.ReserveResult.RESERVED) {
                throw new IllegalStateException("공용 재생 신호 코어 예약 실패");
            }
            candidate.revivalRituals.put(ritual.id, ritual);
        });
        caster.sendMessage(ChatColor.GOLD + "재생 신호 의식 시작 · 10초 동안 자리를 지키세요.");
    }

    private void tickChannel(RunSnapshot.RevivalRitualState ritual) {
        RunSnapshot run = runs.current().orElseThrow();
        Player caster = player(ritual.casterUuid);
        RunSnapshot.FacilityInstanceState clinic = caster == null ? null : availableClinic(run, caster, ritual.facilityId);
        Location start = location(ritual);
        double movement = rules.revivalRitual().maximumMovementBlocks();
        if (clinic == null || !availableTarget(run, ritual.targetUuid)
                || !Objects.equals(ritual.remainsId, run.players.get(ritual.targetUuid).remainsId)
                || start == null || !caster.getWorld().equals(start.getWorld())
                || caster.getLocation().distanceSquared(start) > movement * movement
                || !(caster.getOpenInventory().getTopInventory().getHolder() instanceof RitualHolder)
                || (shared(ritual) && !FacilityStateAccess.active(run, "FAC-S16"))
                || (!shared(ritual) && codex.countItem(caster, rules.revivalCore().itemId()) < rules.revivalRitual().coreCount())) {
            cancel(ritual, "CHANNEL_INTERRUPTED");
            return;
        }
        if (runs.clockNowMillis() < ritual.completionAt) return;
        Location output = safeOutput(clinic);
        if (output == null) {
            cancel(ritual, "OUTPUT_UNSAFE");
            return;
        }
        complete(caster, ritual, output);
    }

    private void complete(Player caster, RunSnapshot.RevivalRitualState ritual, Location output) {
        long now = runs.clockNowMillis();
        if (shared(ritual)) {
            runs.commitOnceAtomically(ritual.id + ":finish", "REVIVAL_RITUAL_COMMITTED", "{}", candidate -> {
                ResourceLedger.beginProcessing(candidate, ritual.id, now);
                ResourceLedger.commit(candidate, ritual.id, now, run -> settleReturn(run, ritual.id, output, now));
            });
        } else if (!codex.takeRegisteredItemWithRunMutation(caster, rules.revivalCore().itemId(),
                rules.revivalRitual().coreCount(), candidate -> settleReturn(candidate, ritual.id, output, now))) {
            cancel(ritual, "CORE_UNAVAILABLE");
            return;
        }
        caster.sendMessage(ChatColor.GREEN + "재생 신호 의식이 완료되었습니다.");
        returnPlayer(runs.current().orElseThrow().revivalRituals.get(ritual.id));
    }

    private void settleReturn(RunSnapshot run, String ritualId, Location output, long now) {
        RunSnapshot.RevivalRitualState ritual = run.revivalRituals.get(ritualId);
        RunSnapshot.PlayerState target = run.players.get(ritual.targetUuid);
        target.lifeState = "ACTIVE";
        target.resurrectionUsedCount++;
        target.pendingResurrectionType = "FACILITY_RITUAL";
        target.ap = rules.revivalRitual().returnedAp();
        target.injuryStacks = rules.revivalRitual().returnedInjuryStacks();
        target.downedAtEpochMs = 0L;
        target.downedGraceUntilEpochMs = 0L;
        target.downedHp = 0;
        target.downedMaxHp = 0;
        target.downedInventory = null;
        target.reviveProgress = 0;
        target.reviveContributions.clear();
        target.reviveProtectionUntilEpochMs = 0L;
        target.reviveTailProtectionUntilEpochMs = 0L;
        target.world = output.getWorld().getName();
        target.x = output.getX();
        target.y = output.getY();
        target.z = output.getZ();
        ritual.state = "RETURN_PENDING";
        storeLocation(ritual, output);
        runs.updatePartyWipeGrace(run, now);
    }

    private void returnPlayer(RunSnapshot.RevivalRitualState ritual) {
        RunSnapshot run = runs.current().orElseThrow();
        Player target = player(ritual.targetUuid);
        if (!"RUNNING".equals(run.state) || target == null || !target.isOnline()
                || run.pendingOfflineDeathInventories.contains(ritual.targetUuid)) return;
        if (!"ACTIVE".equals(run.players.get(ritual.targetUuid).lifeState)) return;
        Location output = location(ritual);
        if (output == null) return;
        if (!safe(output)) {
            RunSnapshot.FacilityInstanceState clinic = FacilityStateAccess.instances(run).get(ritual.facilityId);
            output = clinic == null ? null : safeOutput(clinic);
        }
        if (output == null || !target.teleport(output)) return;
        target.setGameMode(GameMode.SURVIVAL);
        statuses.clearOnDeath(target);
        double maxHealth = Objects.requireNonNull(target.getAttribute(Attribute.MAX_HEALTH)).getValue();
        target.setHealth(maxHealth * rules.revivalRitual().returnedHealthFraction());
        target.saveData();
        runs.commitOnceAtomically(ritual.id + ":return", "REVIVAL_RITUAL_RETURNED", "{}", candidate -> {
            RunSnapshot.PlayerState restored = candidate.players.get(ritual.targetUuid);
            restored.ap = rules.revivalRitual().returnedAp();
            restored.ritualProtectionUntilEpochMs = runs.clockNowMillis()
                    + rules.revivalRitual().protectionSeconds() * 1_000L;
            restored.pendingResurrectionType = null;
            candidate.revivalRituals.get(ritual.id).state = "RETURNED";
        });
    }

    private boolean interrupt(Player caster, String reason) {
        RunSnapshot.RevivalRitualState ritual = activeReservation(runs.current().orElse(null), caster.getUniqueId());
        if (ritual == null) return false;
        cancel(ritual, reason);
        return true;
    }

    private void cancel(RunSnapshot.RevivalRitualState ritual, String reason) {
        boolean cancelled = runs.commitOnceAtomically(ritual.id + ":cancel", "REVIVAL_RITUAL_CANCELLED",
                "{\"reason\":\"" + reason + "\"}", candidate -> {
                    if (shared(ritual)) ResourceLedger.cancelReservation(candidate, ritual.id, reason);
                    candidate.revivalRituals.get(ritual.id).state = "CANCELLED";
                });
        Player caster = player(ritual.casterUuid);
        if (cancelled && caster != null) caster.sendMessage(ChatColor.YELLOW + "재생 신호 의식이 중단되었습니다. 코어는 사용하지 않았습니다.");
    }

    private RunSnapshot.FacilityInstanceState availableClinic(RunSnapshot run, Player caster, String facilityId) {
        var rule = rules.revivalRitual();
        RunSnapshot.PlayerState actor = run == null ? null : run.players.get(caster.getUniqueId().toString());
        if (run == null || !"RUNNING".equals(run.state) || run.day < rule.minimumDay()
                || !run.registeredPlayers.contains(caster.getUniqueId().toString())
                || actor == null || !"ACTIVE".equals(actor.lifeState)
                || !run.discoveryIds.contains(rule.requiredDiscovery())
                || !run.defeatedBossIds.contains(rule.requiredEncounterResult()) || !run.reconstructionPartIds.contains("B")
                || combatActive.getAsBoolean() || run.encounters.values().stream().anyMatch(value -> "RESIDUAL".equals(value.state))
                || run.finalObjective != null && FINAL_COMBAT.contains(run.finalObjective.state)
                || statuses.blocksMovement(caster) || statuses.blocksWeaponSkill(caster)) return null;
        RunSnapshot.FacilityInstanceState clinic = FacilityStateAccess.instances(run).get(facilityId);
        if (clinic == null || !rule.facilityId().equals(clinic.facilityType) || !"ACTIVE".equals(clinic.state)
                || clinic.level < rule.minimumFacilityLevel() || clinic.hp <= 0
                || FacilityStateAccess.expired(clinic, runs.clockNowMillis())) return null;
        Location center = new Location(Bukkit.getWorld(clinic.world), clinic.x + .5, clinic.y + .5, clinic.z + .5);
        return center.getWorld() != null && caster.getWorld().equals(center.getWorld())
                && caster.getLocation().distanceSquared(center) <= 4.5 * 4.5 ? clinic : null;
    }

    private boolean availableTarget(RunSnapshot run, String uuid) {
        RunSnapshot.PlayerState player = run.players.get(uuid);
        if (!run.registeredPlayers.contains(uuid) || player == null || !"DEAD".equals(player.lifeState)
                || player.resurrectionUsedCount >= rules.revivalRitual().maximumUsesPerTargetPerRun()
                || player.remainsId == null) return false;
        RunSnapshot.RemainsState remains = run.remains.get(player.remainsId);
        return remains != null && uuid.equals(remains.ownerUuid);
    }

    private static RunSnapshot.RevivalRitualState activeReservation(RunSnapshot run, UUID caster) {
        if (run == null) return null;
        return run.revivalRituals.values().stream()
                .filter(ritual -> "RESERVED".equals(ritual.state) && caster.toString().equals(ritual.casterUuid))
                .findFirst().orElse(null);
    }

    private static boolean shared(RunSnapshot.RevivalRitualState ritual) {
        return ResourceLedger.Scope.SHARED.name().equals(ritual.scope);
    }

    private static Player player(String uuid) {
        return Bukkit.getPlayer(UUID.fromString(uuid));
    }

    private static Location location(RunSnapshot.RevivalRitualState ritual) {
        World world = Bukkit.getWorld(ritual.world);
        return world == null ? null : new Location(world, ritual.x, ritual.y, ritual.z);
    }

    private static void storeLocation(RunSnapshot.RevivalRitualState ritual, Location location) {
        ritual.world = location.getWorld().getName();
        ritual.x = location.getX();
        ritual.y = location.getY();
        ritual.z = location.getZ();
    }

    private static Location safeOutput(RunSnapshot.FacilityInstanceState facility) {
        World world = Bukkit.getWorld(facility.world);
        if (world == null) return null;
        for (int radius = 0; radius <= 3; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    for (int y : new int[] {0, 1, -1}) {
                        Location candidate = new Location(world, facility.x + x + .5, facility.y + y, facility.z + z + .5);
                        if (safe(candidate)) return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static boolean safe(Location location) {
        return location.getBlock().isPassable() && !location.getBlock().isLiquid()
                && location.clone().add(0, 1, 0).getBlock().isPassable()
                && location.clone().subtract(0, 1, 0).getBlock().getType().isSolid();
    }

    private static final class RitualHolder implements InventoryHolder {
        private final UUID caster;
        private final String facilityId;
        private final List<String> targets;
        private Inventory inventory;

        private RitualHolder(UUID caster, String facilityId, List<String> targets) {
            this.caster = caster;
            this.facilityId = facilityId;
            this.targets = targets;
        }

        @Override public Inventory getInventory() {
            return inventory;
        }
    }
}
