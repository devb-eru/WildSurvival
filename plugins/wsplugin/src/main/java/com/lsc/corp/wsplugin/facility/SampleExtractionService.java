package com.lsc.corp.wsplugin.facility;

import com.google.gson.JsonObject;
import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.combat.SkillVfx;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import com.lsc.corp.wsplugin.ui.HudTheme;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

final class SampleExtractionService {
    static final String TOOL_ID = "WSI-PORTABLE-SAMPLE_EXTRACTOR";
    private static final Set<String> CONTAMINATED_NODES = Set.of("NODE-D10-BLOOM", "NODE-D10-RIFT");
    private static final Set<String> CONTAMINATED_ACTIVITIES = Set.of("EVT-E05", "EVT-C01");
    private static final double RANGE_SQUARED = 9.0;
    private static final String TISSUE = "WSR-TISSUE";

    private final JavaPlugin plugin;
    private final RunService runs;
    private final ProductionContentCatalog production;
    private final ItemCodexService codex;
    private final NamespacedKey toolInstanceKey;
    private final NamespacedKey nodeKey;
    private final NamespacedKey activityKey;
    private final Map<UUID, Channel> channels = new HashMap<>();
    private CombatService combat;
    private SkillVfx effects;

    SampleExtractionService(JavaPlugin plugin, RunService runs, ProductionContentCatalog production,
                            ItemCodexService codex, NamespacedKey toolInstanceKey) {
        this.plugin = plugin;
        this.runs = runs;
        this.production = production;
        this.codex = codex;
        this.toolInstanceKey = toolInstanceKey;
        this.nodeKey = new NamespacedKey(plugin, "resource_node_instance");
        this.activityKey = new NamespacedKey(plugin, "early_activity_id");
    }

    void setCombatService(CombatService combat) {
        this.combat = combat;
    }

    void setSkillVfx(SkillVfx effects) {
        this.effects = effects;
    }

    boolean isTool(ItemStack item) {
        return TOOL_ID.equals(codex.itemId(item));
    }

    void begin(Player player, Block block, Entity entity, String toolInstance) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || combat == null || !combat.allowsContextAction(player)) return;
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        if (state == null) return;
        if (channels.containsKey(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "이미 표본을 채취하고 있습니다.");
            return;
        }
        Source source = entity != null ? entitySource(run, entity) : blockSource(run, block);
        Location point = source == null ? null : source.locate().apply(run);
        if (toolInstance == null || !validTarget(player, source, point)) {
            player.sendMessage(ChatColor.YELLOW + "3블록 안의 광물, 적 또는 오염 지점을 우클릭하세요.");
            return;
        }
        if (run.committedKeys.contains(commitKey(source))) {
            player.sendMessage(ChatColor.YELLOW + "이미 등록한 표본입니다.");
            return;
        }
        Channel channel = new Channel(run.runId, source, player.getLocation(), toolInstance,
                player.getInventory().getHeldItemSlot(), state.lastDamageAtEpochMs);
        channels.put(player.getUniqueId(), channel);
        if (effects != null) effects.sampleStart(player.getEyeLocation(), point);
        showProgress(player, 0, source.ticks());
        new BukkitRunnable() {
            private int elapsed;

            @Override
            public void run() {
                if (channels.get(player.getUniqueId()) != channel || !advance(player, channel, ++elapsed)) cancel();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private boolean advance(Player player, Channel channel, int elapsed) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !channel.runId().equals(run.runId) || !player.isOnline()
                || !combat.allowsContextAction(player)) {
            channels.remove(player.getUniqueId());
            return false;
        }
        RunSnapshot.PlayerState state = run.players.get(player.getUniqueId().toString());
        if (state == null || state.lastDamageAtEpochMs != channel.lastDamageAtStart()) {
            return interrupt(player, "피격으로 표본 채취가 중단됐습니다.");
        }
        if (!player.getWorld().equals(channel.start().getWorld())
                || player.getLocation().distanceSquared(channel.start()) > 0.000001) {
            return interrupt(player, "이동으로 표본 채취가 중단됐습니다.");
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (player.getInventory().getHeldItemSlot() != channel.slot() || !isTool(held)
                || !channel.toolInstance().equals(held.getPersistentDataContainer()
                .get(toolInstanceKey, PersistentDataType.STRING))) {
            return interrupt(player, "채취 도구가 바뀌어 중단됐습니다.");
        }
        Source source = channel.source();
        Location point = source.locate().apply(run);
        if (!validTarget(player, source, point)) return interrupt(player, "표본 대상에 닿을 수 없어 중단됐습니다.");
        if (elapsed >= source.ticks()) {
            channels.remove(player.getUniqueId());
            complete(player, run, source, point);
            return false;
        }
        if (elapsed % 10 == 0) {
            if (effects != null) effects.sampleProgress(player.getEyeLocation(), point);
            showProgress(player, elapsed, source.ticks());
        }
        return true;
    }

    void moved(Player player, Location from, Location to) {
        if (!channels.containsKey(player.getUniqueId()) || to == null) return;
        if (!from.getWorld().equals(to.getWorld()) || from.distanceSquared(to) > 0.000001) {
            interrupt(player, "이동으로 표본 채취가 중단됐습니다.");
        }
    }

    boolean interrupt(Player player, String message) {
        if (channels.remove(player.getUniqueId()) != null && message != null) player.sendMessage(ChatColor.YELLOW + message);
        return false;
    }

    private void complete(Player player, RunSnapshot run, Source source, Location point) {
        String playerId = player.getUniqueId().toString();
        JsonObject payload = new JsonObject();
        payload.addProperty("player", playerId);
        payload.addProperty("source", source.key());
        payload.addProperty("resourceId", source.resourceId());
        payload.addProperty("amount", 1);
        long recordedAt = runs.clockNowMillis();
        boolean saved = runs.commitOnceAtomically(commitKey(source), "SAMPLE_PHENOMENON", payload.toString(), snapshot -> {
            if (snapshot.fieldSamples == null) snapshot.fieldSamples = new LinkedHashMap<>();
            snapshot.fieldSamples.put(source.key(), new RunSnapshot.FieldSample(playerId, source.resourceId(),
                    1, run.day, recordedAt));
            snapshot.players.get(playerId).discoveredItemIds.add(source.resourceId());
        });
        if (!saved) {
            player.sendMessage(ChatColor.YELLOW + "이미 등록한 표본입니다.");
            return;
        }
        if (effects != null) effects.context(SkillVfx.SAMPLE, player.getEyeLocation(), point);
        ProductionContentCatalog.MaterialEntry material = production.materialsById().get(source.resourceId());
        player.sendMessage(ChatColor.GREEN + "[표본 등록] " + material.name() + " 1개를 기록했습니다.");
    }

    private Source blockSource(RunSnapshot run, Block block) {
        if (block == null) return null;
        Material type = block.getType();
        if (!type.name().endsWith("_ORE") && type != Material.AMETHYST_CLUSTER) return null;
        return production.materialsById().values().stream()
                .filter(material -> material.firstDay() <= run.day && "HARVEST".equals(material.acquisitionKind()))
                .filter(material -> material.harvestSources().contains(type.name()))
                .sorted(Comparator.comparing(ProductionContentCatalog.MaterialEntry::id))
                .findFirst()
                .map(material -> new Source("block:" + block.getWorld().getUID() + ":" + block.getX() + ":"
                        + block.getY() + ":" + block.getZ(), material.id(), 40, null,
                        ignored -> block.getType() == type ? block.getLocation().add(0.5, 0.5, 0.5) : null))
                .orElse(null);
    }

    private Source entitySource(RunSnapshot run, Entity entity) {
        String nodeId = entity.getPersistentDataContainer().get(nodeKey, PersistentDataType.STRING);
        if (nodeId != null) {
            RunSnapshot.ResourceNodeState node = run.resourceNodes.get(nodeId);
            if (node == null || !CONTAMINATED_NODES.contains(node.eventId)) return null;
            return contamination("node:" + nodeId, entity, candidate -> {
                RunSnapshot.ResourceNodeState current = candidate.resourceNodes.get(nodeId);
                return current != null && current.day == candidate.day && "ACTIVE".equals(current.state)
                        && entity.getUniqueId().toString().equals(current.markerUuid);
            });
        }
        String activityId = entity.getPersistentDataContainer().get(activityKey, PersistentDataType.STRING);
        if (activityId != null) {
            ProductionContentCatalog.EventEntry event = production.eventsById().get(activityId);
            if (event == null || event.payload() == null || !event.payload().has("originalEventId")
                    || !CONTAMINATED_ACTIVITIES.contains(event.payload().get("originalEventId").getAsString())) return null;
            return contamination("activity:" + activityId, entity, candidate -> {
                RunSnapshot.ActivityState current = candidate.activities.get(activityId);
                return current != null && current.day == candidate.day && "ACTIVE".equals(current.state)
                        && entity.getUniqueId().toString().equals(current.markerUuid);
            });
        }
        if (!(entity instanceof LivingEntity living) || entity instanceof Player || !combat.isManagedCombatEntity(living)) return null;
        ProductionContentCatalog.EnemyEntry enemy = production.enemiesById().get(combat.inspectCombatEntity(living).enemyId());
        if (enemy == null) return null;
        String material = sampleForStatus(enemy.statusId());
        if (!available(run, material)) material = TISSUE;
        if (!available(run, material)) return null;
        return new Source("enemy:" + living.getUniqueId(), material, 80, entity,
                ignored -> live(entity) ? living.getLocation().add(0, living.getHeight() * 0.65, 0) : null);
    }

    private Source contamination(String key, Entity entity, java.util.function.Predicate<RunSnapshot> active) {
        if (!production.materialsById().containsKey(TISSUE)) return null;
        return new Source(key, TISSUE, 60, entity,
                run -> live(entity) && active.test(run) ? entity.getLocation().add(0, 0.4, 0) : null);
    }

    private boolean available(RunSnapshot run, String id) {
        ProductionContentCatalog.MaterialEntry material = production.materialsById().get(id);
        return material != null && material.firstDay() <= run.day;
    }

    private static String sampleForStatus(String status) {
        if (status == null) return TISSUE;
        return switch (status) {
            case "POISON" -> "WSR-TOXIN_SAMPLE";
            case "BURN" -> "WSR-THERMAL_SAMPLE";
            case "BLEED" -> "WSR-HEMATIC_SAMPLE";
            case "SLOW", "WEAKNESS", "SILENCE", "DISARM" -> "WSR-NEURAL_SAMPLE";
            default -> TISSUE;
        };
    }

    private static boolean live(Entity entity) {
        return entity.isValid() && !entity.isDead();
    }

    private static boolean validTarget(Player player, Source source, Location point) {
        Location eye = player.getEyeLocation();
        if (point == null || !eye.getWorld().equals(point.getWorld()) || eye.distanceSquared(point) > RANGE_SQUARED) {
            return false;
        }
        if (source.entity() != null) return player.hasLineOfSight(source.entity());
        Vector direction = point.toVector().subtract(eye.toVector());
        if (direction.lengthSquared() < 0.000001) return false;
        var ray = eye.getWorld().rayTraceBlocks(eye, direction, direction.length());
        return ray != null && point.getBlock().equals(ray.getHitBlock());
    }

    private static String commitKey(Source source) {
        return "sample-extraction:" + source.key();
    }

    private static void showProgress(Player player, int elapsed, int total) {
        int filled = elapsed * 8 / total;
        Component progress = Component.text("표본 채취  ", HudTheme.PARCHMENT)
                .append(Component.text("━".repeat(filled), HudTheme.AMBER))
                .append(Component.text("━".repeat(8 - filled), HudTheme.PEWTER))
                .append(Component.text("  " + elapsed * 100 / total + "%", HudTheme.PARCHMENT));
        ActionBarService.notice(player, progress, 11);
    }

    private record Source(String key, String resourceId, int ticks, Entity entity, Function<RunSnapshot, Location> locate) { }

    private record Channel(String runId, Source source, Location start, String toolInstance, int slot,
                           long lastDamageAtStart) { }
}
