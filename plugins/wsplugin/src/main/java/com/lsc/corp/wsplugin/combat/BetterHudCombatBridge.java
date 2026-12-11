package com.lsc.corp.wsplugin.combat;

import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.player.SkillLoadoutService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import kr.toxicity.hud.api.BetterHud;
import kr.toxicity.hud.api.manager.PlaceholderManager;
import kr.toxicity.hud.api.manager.PlayerManager;
import kr.toxicity.hud.api.placeholder.HudPlaceholder;
import kr.toxicity.hud.api.placeholder.PlaceholderContainer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class BetterHudCombatBridge {
    private static final int UPDATE_INTERVAL_TICKS = 2;
    private static final String COMBAT_HUD_NAME = "wildsurvival_combat";
    private static final String[] WEAPON_SLOTS = {"w1", "w2", "w3"};
    private static final String[] COMMON_SLOTS = {"c1", "c2", "c3", "c4"};

    private final CombatService combat;
    private final EquipmentService equipment;
    private final SkillLoadoutService skills;
    private final RunService runs;
    private final Plugin hudPlugin;
    private final PlayerManager hudPlayers;
    private final BukkitTask updateTask;
    private volatile Map<UUID, HudState> snapshots = Map.of();

    private BetterHudCombatBridge(JavaPlugin plugin, RunService runs, EquipmentService equipment,
                                  SkillLoadoutService skills, CombatService combat) {
        this.combat = combat;
        this.equipment = equipment;
        this.skills = skills;
        this.runs = runs;
        hudPlugin = plugin.getServer().getPluginManager().getPlugin("BetterHud");
        var api = BetterHud.getInstance();
        hudPlayers = api.getPlayerManager();
        registerPlaceholders(api.getPlaceholderManager());
        updateTask = plugin.getServer().getScheduler()
                .runTaskTimer(plugin, this::update, 1L, UPDATE_INTERVAL_TICKS);
    }

    public static BetterHudCombatBridge enable(JavaPlugin plugin, RunService runs, EquipmentService equipment,
                                               SkillLoadoutService skills, CombatService combat) {
        return new BetterHudCombatBridge(plugin, runs, equipment, skills, combat);
    }

    public void close() {
        updateTask.cancel();
        snapshots = Map.of();
    }

    public boolean isDisplaying(Player player) {
        UUID id = player.getUniqueId();
        if (hudPlugin == null || !hudPlugin.isEnabled() || !snapshots.containsKey(id)) return false;
        var viewer = hudPlayers.getHudPlayer(id);
        return viewer != null && viewer.isHudEnabled()
                && viewer.getHuds().stream().anyMatch(hud -> COMBAT_HUD_NAME.equals(hud.getName()));
    }

    private void registerPlaceholders(PlaceholderManager manager) {
        var booleans = manager.getBooleanContainer();
        var numbers = manager.getNumberContainer();
        var strings = manager.getStringContainer();
        add(booleans, "ws_combat_active", HudState::active);
        add(booleans, "ws_weapon_visible", HudState::weaponVisible);
        add(numbers, "ws_hp_pct", state -> state.hp().fraction());
        add(numbers, "ws_ap_pct", state -> state.ap().fraction());
        add(numbers, "ws_level", HudState::level);
        add(strings, "ws_hp_text", state -> state.hp().text());
        add(strings, "ws_ap_text", state -> state.ap().text());
        registerSlots(strings, numbers, WEAPON_SLOTS);
        registerSlots(strings, numbers, COMMON_SLOTS);
    }

    private void registerSlots(PlaceholderContainer<String> strings, PlaceholderContainer<Number> numbers,
                               String[] slots) {
        for (String slot : slots) {
            add(strings, "ws_" + slot + "_skill", state -> state.skill(slot).id());
            add(numbers, "ws_" + slot + "_cooldown", state -> state.skill(slot).cooldownSeconds());
        }
    }

    private <T> void add(PlaceholderContainer<T> container, String id, Function<HudState, T> value) {
        container.addPlaceholder(id, HudPlaceholder.of((args, event) -> player ->
                value.apply(snapshots.getOrDefault(player.uuid(), HudState.INACTIVE))));
    }

    // BetterHud may render off-thread. Only the server thread reads Bukkit or mutable run state.
    private void update() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"RUNNING".equals(run.state)) {
            snapshots = Map.of();
            return;
        }
        long now = System.nanoTime();
        Map<UUID, HudState> next = new HashMap<>();
        for (Player player : runs.onlineMembers()) {
            UUID id = player.getUniqueId();
            RunSnapshot.PlayerState state = run.players.get(id.toString());
            if (state == null) continue;
            boolean weaponVisible = player.getInventory().getHeldItemSlot() == 0;
            Map<String, Skill> slots = new HashMap<>();
            if (weaponVisible) {
                readSlots(slots, WEAPON_SLOTS, skills.readWeaponLoadout(state, equipment.resolveWeaponId(player)), id, now);
            }
            readSlots(slots, COMMON_SLOTS, skills.readCommonLoadout(state), id, now);
            next.put(id, new HudState(true, weaponVisible, health(player, state), new Meter(state.ap, state.maxAp),
                    state.level, Map.copyOf(slots)));
        }
        snapshots = Map.copyOf(next);
    }

    private void readSlots(Map<String, Skill> slots, String[] keys, Map<Integer, String> loadout,
                           UUID player, long now) {
        for (int index = 0; index < keys.length; index++) {
            String id = loadout.get(index + 1);
            if (id != null) slots.put(keys[index], new Skill(id, combat.skillCooldownSeconds(player, id, now)));
        }
    }

    private static Meter health(Player player, RunSnapshot.PlayerState state) {
        if (CombatService.isDowned(state.lifeState)) {
            return new Meter(state.downedHp, state.downedMaxHp);
        }
        AttributeInstance maximum = player.getAttribute(Attribute.MAX_HEALTH);
        return new Meter(player.getHealth(), maximum == null ? 0.0 : maximum.getValue());
    }

    private record HudState(boolean active, boolean weaponVisible, Meter hp, Meter ap, int level,
                            Map<String, Skill> slots) {
        private static final HudState INACTIVE = new HudState(false, false, Meter.ZERO, Meter.ZERO, 0, Map.of());

        Skill skill(String key) {
            return slots.getOrDefault(key, Skill.EMPTY);
        }
    }

    private record Meter(double value, double maximum) {
        private static final Meter ZERO = new Meter(0.0, 0.0);

        double fraction() {
            return maximum > 0.0 ? Math.clamp(value / maximum, 0.0, 1.0) : 0.0;
        }

        String text() {
            return Math.round(value) + "/" + Math.round(maximum);
        }
    }

    private record Skill(String id, long cooldownSeconds) {
        private static final Skill EMPTY = new Skill("", 0L);
    }
}
