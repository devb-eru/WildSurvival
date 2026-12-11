package com.lsc.corp.wsplugin.story;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.entity.EntityPresentationService;
import com.lsc.corp.wsplugin.finale.FinalCompletionPolicy;
import com.lsc.corp.wsplugin.finale.FinalProgressionRules;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import com.lsc.corp.wsplugin.world.SurvivalProgressionRules;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.BookMeta;

public final class StoryService implements Listener {
    private static final int[] ENTRY_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final Map<String, String> BOSS_STORY_IDS = Map.of(
            "BOSS-D10", "BOSS-001", "BOSS-D20", "BOSS-002", "BOSS-D30", "BOSS-003", "BOSS-D40", "BOSS-004");
    private static final Map<String, String> BOSS_PARTS = Map.of(
            "BOSS-D10", "A", "BOSS-D20", "B", "BOSS-D30", "C", "BOSS-D40", "D");
    private static final Map<String, BossScenePresentation> BOSS_SCENE_PRESENTATIONS = Map.of(
            "ST2-D20-AMALGAM-BEFORE", new BossScenePresentation(
                    "BOSS-D20", "ACTIVE", "neural-junction", null),
            "ST2-D20-AMALGAM-AFTER", new BossScenePresentation(
                    "BOSS-D20", "DEFEATED", "boss-damage", "fracture"),
            "ST3-D30-HEART-BEFORE", new BossScenePresentation(
                    "BOSS-D30", "ACTIVE", "corruption-rebuild", "reconstruct"),
            "ST3-D30-HEART-AFTER", new BossScenePresentation(
                    "BOSS-D30", "DEFEATED", "boss-damage", "fracture"),
            "ST4-D40-DEMOLISHER-AFTER", new BossScenePresentation(
                    "BOSS-D40", "DEFEATED", "boss-damage", "fracture"));
    private static final Map<String, WorldScene> WORLD_SCENES = Map.of(
            "ST2-D11-REMAINING-RESPONSE", new WorldScene("PRES-ST2-D11", "overlap_signal_reveal", "EV20-11-TRIAGE",
                    List.of(Material.SCULK, Material.POLISHED_TUFF, Material.WHITE_WOOL)),
            "ST2-D12-STITCHED-TERMINATION", new WorldScene("PRES-ST2-D12", "stitched_reaction", "EV20-12-TOXIC-FIRE",
                    List.of(Material.POLISHED_BLACKSTONE, Material.LIME_TERRACOTTA, Material.ORANGE_TERRACOTTA)),
            "ST2-D14-RESCUER-MARK", new WorldScene("PRES-ST2-D14", "rescue_feint_and_lunge", "EV20-14-RESCUE-BIND",
                    List.of(Material.DEEPSLATE_TILES, Material.DARK_OAK_FENCE, Material.WHITE_WOOL)),
            "ST2-D16-BREATHING-CLOUD", new WorldScene("PRES-ST2-D16", "membrane_breath", "EV20-16-BREATHING-FOG",
                    List.of(Material.SCULK, Material.GRAY_STAINED_GLASS, Material.LIGHT_GRAY_STAINED_GLASS)),
            "ST2-D20-AMALGAM-BEFORE", new WorldScene("PRES-ST2-D20", "summon_spread", null, List.of()),
            "ST2-D20-AMALGAM-AFTER", new WorldScene("PRES-ST2-D20", "suture_rejoin", null, List.of()),
            "ST3-D22-SAME-BODY-DIFFERENT-ANSWER", new WorldScene("PRES-ST3-D22", "overwrite_face", null,
                    List.of(Material.DEEPSLATE, Material.EXPOSED_COPPER, Material.OXIDIZED_COPPER)),
            "ST3-D30-HEART-BEFORE", new WorldScene("PRES-ST3-D30", "feeding_line_draw", null, List.of()),
            "ST3-D30-HEART-AFTER", new WorldScene("PRES-ST3-D30", "lens_detach", null, List.of()));
    private static final String MIMIC_MUTATION = "ED50-MIMIC-MUTATION";
    private static final String MIMIC_OBSERVED = SurvivalProgressionRules.standard().patternKey(MIMIC_MUTATION);
    private static final int SCENE_PRESENTATION_TICKS = 60;
    private static final double SCENE_PRESENTATION_RANGE_SQUARED = 32.0 * 32.0;

    private static final String FINAL_COMPLETION_SCENE = "ST5-FINAL-COMPLETE";
    private static final Title.Times SCENE_TITLE_TIMES = Title.Times.times(
            Duration.ofMillis(250), Duration.ofMillis(2500), Duration.ofMillis(500));

    private final RunService runs;
    private final ProductionContentCatalog production;
    private final GuiPresentation gui;
    private final List<ProductionContentCatalog.StorySceneEntry> ordered;
    private EntityPresentationService entityPresentations;

    public StoryService(RunService runs, ProductionContentCatalog production, GuiPresentation gui) {
        this.runs = runs;
        this.production = production;
        this.gui = gui;
        this.ordered = production.storyScenesById().values().stream()
                .sorted(Comparator.comparingInt((ProductionContentCatalog.StorySceneEntry value) ->
                                StoryTriggerPolicy.priority(value.priority()))
                        .thenComparing(ProductionContentCatalog.StorySceneEntry::id)).toList();
    }

    public void setEntityPresentations(EntityPresentationService entityPresentations) {
        this.entityPresentations = entityPresentations;
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null) return;
        if (FinalCompletionPolicy.committed(run)) {
            commitFinalPresentation(run);
            presentNext(true);
        } else if ("RUNNING".equals(run.state)) {
            reconcileFacts(run);
            presentNext(false);
        }
    }

    public void trigger(String event, String reference) {
        String normalizedReference = reference == null ? "" : reference;
        for (ProductionContentCatalog.StorySceneEntry scene : ordered) {
            if (!StoryTriggerPolicy.matches(scene, event, normalizedReference)) continue;
            if (FinalCompletionPolicy.STORY_SCENES.contains(scene.id())) continue;
            runs.commitOnce("story-queue:" + scene.id(), "STORY_SCENE_QUEUED",
                    "{\"sceneId\":\"" + scene.id() + "\",\"trigger\":\"" + scene.triggerKey() + "\"}",
                    run -> run.story.queuedSceneIds.add(scene.id()));
        }
    }

    public void unlockLog(String logId) {
        if (!production.storyLogsById().containsKey(logId)) throw new IllegalArgumentException("Unknown Story log " + logId);
        runs.commitOnce("story-log:" + logId, "STORY_LOG_UNLOCKED", "{\"logId\":\"" + logId + "\"}",
                run -> run.story.unlockedLogIds.add(logId));
    }

    public void open(Player player) {
        if (!runs.isMember(player)) {
            player.sendMessage(ChatColor.RED + "현재 회차 멤버가 아닙니다.");
            return;
        }
        open(player, 0);
    }

    private void open(Player player, int requestedPage) {
        RunSnapshot run = runs.current().orElseThrow();
        List<ProductionContentCatalog.StorySceneEntry> visible = ordered.stream()
                .filter(scene -> !FinalCompletionPolicy.STORY_SCENES.contains(scene.id())
                        || FinalCompletionPolicy.committed(run))
                .filter(scene -> run.story.playedSceneIds.contains(scene.id())
                        || run.story.queuedSceneIds.contains(scene.id())).toList();
        int pageCount = Math.max(1, (visible.size() + ENTRY_SLOTS.length - 1) / ENTRY_SLOTS.length);
        int page = Math.max(0, Math.min(pageCount - 1, requestedPage));
        Inventory inventory = Bukkit.createInventory(new StoryHolder(player.getUniqueId(), page), 54,
                ChatColor.DARK_BLUE + "Story 기록");
        int start = page * ENTRY_SLOTS.length;
        for (int local = 0; local < ENTRY_SLOTS.length && start + local < visible.size(); local++) {
            ProductionContentCatalog.StorySceneEntry scene = visible.get(start + local);
            boolean played = run.story.playedSceneIds.contains(scene.id());
            gui.setIcon(player, inventory, ENTRY_SLOTS[local], render(scene, played),
                    played ? "world:story_read" : "world:story_scene");
        }
        gui.setIcon(player, inventory, 4, named(Material.WRITTEN_BOOK, ChatColor.GOLD + "Season 1 기록 "
                        + run.story.playedSceneIds.size() + "/" + ordered.size(), List.of(
                ChatColor.GRAY + "Story 표현 실패는 전투·연구·Final 원장을 되돌리지 않습니다.",
                ChatColor.WHITE + "페이지 " + (page + 1) + "/" + pageCount)), "world:story_record");
        gui.setIcon(player, inventory, 46, named(Material.MAP, ChatColor.AQUA + "선택 기록 " + run.story.unlockedLogIds.size()
                + "/" + production.storyLogsById().size(), new ArrayList<>(run.story.unlockedLogIds)), "world:story_record");
        if (FinalCompletionPolicy.committed(run)) {
            gui.setIcon(player, inventory, 48, named(Material.WRITTEN_BOOK, ChatColor.GOLD + FinalProgressionRules.S1.completionTitle(),
                    List.of(ChatColor.GRAY + "완료 결과를 엽니다.")), "world:story_ending");
        }
        if (page > 0) {
            gui.setIcon(player, inventory, 45, named(Material.ARROW, ChatColor.YELLOW + "이전 페이지", List.of()),
                    "world:navigation_back");
        }
        gui.setIcon(player, inventory, 49, named(Material.OAK_DOOR, ChatColor.RED + "닫기", List.of()), "close");
        if (page + 1 < pageCount) {
            gui.setIcon(player, inventory, 53, named(Material.ARROW, ChatColor.YELLOW + "다음 페이지", List.of()), "next");
        }
        player.openInventory(inventory);
    }

    private void reconcileFacts(RunSnapshot run) {
        trigger("RUN_STATE_CHANGED", "ACTIVE");
        trigger("REGISTERED_MEMBERS_SPAWNED", "");
        for (RunSnapshot.DiscoveryNodeState state : run.discoveryNodes.values()) {
            if ("C30".equals(state.discoveryId)) continue;
            if (state.firstClueAtEpochMs > 0 || "CLUE".equals(state.state)) {
                trigger("DISCOVERY", state.discoveryId + ":CLUE_FOUND");
            }
            if ("DISCOVERED".equals(state.state) || "MASTERED".equals(state.state)) {
                trigger("DISCOVERY", state.discoveryId + ":DISCOVERED");
                trigger("DISCOVERY", state.discoveryId + ":COMPLETE");
            }
        }
        var response = run.discoveryNodes.get("C08");
        if (run.day >= 12 && response != null && response.evidence.stream().anyMatch(value -> value.startsWith("SURVIVED:"))) {
            trigger("STATUS_REACTION_FIRST_RECORDED", "");
        }
        if (run.committedKeys.contains(MIMIC_OBSERVED)) trigger("SKILL", MIMIC_MUTATION + ":OBSERVED");
        if (run.boss != null && "ACTIVE".equals(run.boss.state)) {
            String storyId = BOSS_STORY_IDS.get(run.boss.bossId);
            if (storyId != null) trigger("BOSS_STATE", storyId + ":ACTIVE");
        }
        for (String bossId : run.defeatedBossIds) {
            String part = BOSS_PARTS.get(bossId);
            if (part != null) {
                trigger("BOSS_REWARD", "PART_" + part + ":COMMITTED");
                trigger("BOSS_REWARD_STEP", "B" + bossId.substring(bossId.length() - 2) + "-RW-PART-" + part);
            }
        }
        for (RunSnapshot.PlayerState player : run.players.values()) {
            if (player.level >= 35) trigger("LEVEL_REACHED", "35");
            if (player.level >= 45) trigger("LEVEL_REACHED", "45");
            if (player.resolvedPersonalMilestones.contains(3)) trigger("PERSONAL_AUGMENT_SELECTED", "LEVEL_3");
            if (player.resolvedPersonalMilestones.contains(15)) trigger("AUGMENT_TIER_LOCKED", "LEVEL_15");
        }
        if (run.seasonDay != null && run.seasonDay.activeEventId != null) {
            trigger("EVENT", run.seasonDay.activeEventId + ":ACTIVE");
            trigger("EVENT", run.seasonDay.activeEventId + ":OBJECTIVE");
        }
        if (run.finalObjective != null) {
            trigger("FINAL_STATE", run.finalObjective.state);
            if (run.finalObjective.stage == 1) trigger("FINAL_STATE", "ACTIVE_STAGE_1");
        }
    }

    private void commitFinalPresentation(RunSnapshot run) {
        String id = run.finalObjective.result.completionId;
        if (run.finalObjective.seasonBridgeSnapshot != null
                && run.finalObjective.completedTransactionSteps.contains(FinalCompletionPolicy.PRESENTATION)) return;
        runs.commitOnceAtomically(id + ":completed-presentation", "FINAL_COMPLETION_PRESENTATION",
                "{\"step\":\"F50-TX-06\"}", snapshot -> {
                    RunSnapshot.FinalResultState result = snapshot.finalObjective.result;
                    RunSnapshot.SeasonBridgeState bridge = new RunSnapshot.SeasonBridgeState();
                    bridge.snapshotId = result.completionId;
                    bridge.completedDay = result.completedDay;
                    bridge.memberLifeStates.putAll(result.memberLifeStates);
                    bridge.selectedStoryLogs.addAll(snapshot.story.unlockedLogIds);
                    bridge.responseHeaders.addAll(result.responseHeaders);
                    snapshot.finalObjective.seasonBridgeSnapshot = bridge;
                    ordered.stream().map(ProductionContentCatalog.StorySceneEntry::id)
                            .filter(FinalCompletionPolicy.STORY_SCENES::contains)
                            .filter(scene -> !snapshot.story.playedSceneIds.contains(scene))
                            .forEach(snapshot.story.queuedSceneIds::add);
                    snapshot.finalObjective.completedTransactionSteps.add(FinalCompletionPolicy.PRESENTATION);
                });
    }

    private void presentNext(boolean completed) {
        RunSnapshot run = runs.current().orElseThrow();
        var players = runs.onlineMembers();
        if (players.isEmpty()) return;
        ProductionContentCatalog.StorySceneEntry scene = ordered.stream()
                .filter(value -> FinalCompletionPolicy.STORY_SCENES.contains(value.id()) == completed)
                .filter(value -> run.story.queuedSceneIds.contains(value.id()))
                .filter(value -> !run.story.playedSceneIds.contains(value.id())).findFirst().orElse(null);
        if (scene == null) return;
        if (!runs.commitOnceAtomically("story-present:" + scene.id(), "STORY_SCENE_PRESENTED",
                "{\"sceneId\":\"" + scene.id() + "\"}", snapshot -> {
                    snapshot.story.activeSceneId = scene.id();
                    snapshot.story.queuedSceneIds.remove(scene.id());
                    snapshot.story.playedSceneIds.add(scene.id());
                    snapshot.story.sequence++;
                })) return;
        String body = scene.payloadText().isBlank() ? "기록 신호가 수신되었습니다." : scene.payloadText();
        GuiPresentation.Notice notice = FINAL_COMPLETION_SCENE.equals(scene.id())
                ? GuiPresentation.Notice.FINAL_COMPLETE : GuiPresentation.Notice.STORY_SCENE;
        Component title = Component.text("WildSurvival", NamedTextColor.GOLD);
        Component subtitle = Component.text(body, NamedTextColor.WHITE);
        for (Player player : players) {
            player.showTitle(Title.title(gui.notice(player, notice, title), subtitle, SCENE_TITLE_TIMES));
            player.sendMessage(ChatColor.DARK_AQUA + "[Story] " + ChatColor.WHITE + body
                    + (scene.payloadText().isBlank() ? ChatColor.DARK_GRAY + " (" + scene.payloadKey() + ")" : ""));
        }
        runs.mutateAtomically(snapshot -> snapshot.story.activeSceneId = null);
        if (BOSS_SCENE_PRESENTATIONS.containsKey(scene.id())) presentBossScene(run.boss, scene.id(), players);
        else presentFieldScene(run, scene.id(), players);
    }

    private void presentFieldScene(RunSnapshot run, String sceneId, List<Player> players) {
        WorldScene scene = WORLD_SCENES.get(sceneId);
        if (entityPresentations == null || scene == null) return;
        Location site = scene.activity() == null ? null : run.activities.values().stream()
                .filter(activity -> activity.day == run.day && scene.activity().equals(activity.activityId))
                .filter(activity -> activity.world != null)
                .map(activity -> new Location(Bukkit.getWorld(activity.world), activity.x, activity.y, activity.z, 180, 0))
                .filter(Location::isWorldLoaded).findFirst().orElse(null);
        for (Player player : players) {
            Location anchor = nearby(player, site) ? site : localSceneAnchor(player);
            if (anchor == null) continue;
            try {
                entityPresentations.worldStory(player, anchor, scene.model(), scene.clip(),
                        SCENE_PRESENTATION_TICKS + 20, scene.reduced());
            } catch (RuntimeException exception) {
                Bukkit.getLogger().log(Level.WARNING, "Story field presentation failed for " + sceneId, exception);
            }
        }
    }

    private static Location localSceneAnchor(Player player) {
        Location origin = player.getLocation();
        var direction = origin.getDirection().setY(0);
        if (direction.lengthSquared() < 1e-6) return null;
        direction.normalize();
        for (int distance : new int[]{3, 2, 1}) {
            Location point = origin.clone().add(direction.clone().multiply(distance));
            point.setPitch(0);
            point.setYaw(origin.getYaw() + 180);
            if (!point.getWorld().isChunkLoaded(point.getBlockX() >> 4, point.getBlockZ() >> 4)) continue;
            if (point.getBlock().isPassable() && point.clone().add(0, 1, 0).getBlock().isPassable()
                    && point.clone().add(0, -1, 0).getBlock().getType().isSolid()) return point;
        }
        return null;
    }

    private static boolean nearby(Player player, Location anchor) {
        return anchor != null && player.getWorld().equals(anchor.getWorld())
                && player.getLocation().distanceSquared(anchor) <= SCENE_PRESENTATION_RANGE_SQUARED
                && anchor.getWorld().isChunkLoaded(anchor.getBlockX() >> 4, anchor.getBlockZ() >> 4);
    }

    private void presentBossScene(RunSnapshot.BossState boss, String sceneId, List<Player> players) {
        BossScenePresentation cue = BOSS_SCENE_PRESENTATIONS.get(sceneId);
        if (entityPresentations == null || cue == null || boss == null || boss.world == null
                || !cue.bossId().equals(boss.bossId) || !cue.bossState().equals(boss.state)) return;
        World world = Bukkit.getWorld(boss.world);
        if (world == null) return;
        Location anchor = bossSceneAnchor(boss, world);
        if (anchor == null || !world.isChunkLoaded(anchor.getBlockX() >> 4, anchor.getBlockZ() >> 4)) return;
        WorldScene scene = WORLD_SCENES.get(sceneId);
        for (Player player : players) {
            if (!nearby(player, anchor)) continue;
            try {
                if (scene != null && "FULL".equals(entityPresentations.storyMode(player))) {
                    entityPresentations.worldStory(player, anchor, scene.model(), scene.clip(),
                            SCENE_PRESENTATION_TICKS, scene.reduced());
                } else {
                    entityPresentations.story(player, anchor, cue.model(), cue.animation(), SCENE_PRESENTATION_TICKS);
                }
            } catch (RuntimeException exception) {
                Bukkit.getLogger().log(Level.WARNING, "Story entity presentation failed for " + sceneId, exception);
            }
        }
    }

    private record WorldScene(String model, String clip, String activity, List<Material> reduced) {}

    private static Location bossSceneAnchor(RunSnapshot.BossState boss, World world) {
        if (!"ACTIVE".equals(boss.state)) return new Location(world, boss.x, boss.y, boss.z);
        if (boss.entityUuid == null) return null;
        UUID bossUuid;
        try {
            bossUuid = UUID.fromString(boss.entityUuid);
        } catch (IllegalArgumentException exception) {
            return null;
        }
        Entity entity = Bukkit.getEntity(bossUuid);
        if (entity == null || !entity.isValid() || !world.equals(entity.getWorld())) return null;
        Location anchor = entity.getLocation();
        if ("BOSS-D20".equals(boss.bossId)) {
            return anchor.add(0.0, entity.getHeight() * 0.40, 0.0);
        }
        var facing = anchor.getDirection().setY(0.0);
        if (facing.lengthSquared() > 0.001) {
            anchor.add(facing.normalize().multiply(entity.getWidth() * 0.5 + 0.5));
        }
        return anchor.add(0.0, 0.05, 0.0);
    }

    private ItemStack render(ProductionContentCatalog.StorySceneEntry scene, boolean played) {
        String body = scene.payloadText().isBlank() ? "본문 현지화 대기 · " + scene.payloadKey() : scene.payloadText();
        return named(played ? Material.WRITTEN_BOOK : Material.BOOK,
                (played ? ChatColor.GOLD : ChatColor.YELLOW) + scene.id(), List.of(
                        ChatColor.DARK_GRAY + scene.sceneGroup() + " · " + scene.priority(),
                        ChatColor.GRAY + body,
                        ChatColor.DARK_GRAY + "Trigger: " + scene.triggerKey()));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof StoryHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !holder.owner.equals(player.getUniqueId())) return;
        if (event.getRawSlot() == 45) open(player, holder.page - 1);
        else if (event.getRawSlot() == 53) open(player, holder.page + 1);
        else if (event.getRawSlot() == 48 && runs.isMember(player)) {
            RunSnapshot run = runs.current().orElseThrow();
            if (FinalCompletionPolicy.committed(run)) player.openBook(resultBook(run.finalObjective.result));
        }
        else if (event.getRawSlot() == 49) player.closeInventory();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof StoryHolder) event.setCancelled(true);
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta(); meta.setDisplayName(name); meta.setLore(lore); item.setItemMeta(meta);
        return item;
    }

    private static ItemStack resultBook(RunSnapshot.FinalResultState result) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setAuthor("ARK-0");
        meta.setTitle(FinalProgressionRules.S1.completionTitle());
        meta.addPage("첫 재건 신호 송신 완료\nDay " + result.completedDay
                        + "\n등록 인원 " + result.memberLifeStates.size()
                        + "\n생존 상태 " + result.memberLifeStates.values(),
                "중간 보스\n" + String.join("\n", result.defeatedBossIds)
                        + "\n재건 부품 " + String.join(", ", result.reconstructionPartIds),
                "파티 증강\n" + String.join("\n", result.partyAugmentIds),
                "수신 헤더\n" + String.join("\n", result.responseHeaders));
        book.setItemMeta(meta);
        return book;
    }

    private static final class StoryHolder implements InventoryHolder {
        private final UUID owner;
        private final int page;
        private StoryHolder(UUID owner, int page) { this.owner = owner; this.page = page; }
        @Override public Inventory getInventory() { return null; }
    }

    private record BossScenePresentation(String bossId, String bossState, String model, String animation) { }
}
