package com.lsc.corp.wsplugin.entity;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import com.lsc.corp.wsplugin.combat.SwordSlashVfx;
import com.lsc.corp.wsplugin.ui.ActionBarService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BoundingBox;
import org.joml.Matrix4f;

/** Viewer-scoped resource-pack presentation. The owning encounter still controls gameplay. */
public final class EntityPresentationService implements Listener {
    private static final double VIEW_RANGE = 36.0;
    private static final int MAX_DISPLAYS = 640;
    private static final int PREVIEW_TICKS = 140;
    private static final String DOWNED_BEACON = "player-downed-rescue-beacon";
    private static final Set<String> FULL_BODY_RIGS = Set.of("EN-D17-01", "ENT-B10-CORE", "ENT-B10-ECHO", "ENT-B30-RIFT-SPORE");
    private static final Key GLYPH_FONT = Key.key("wildsurvival", "entity_glyphs");

    private final JavaPlugin plugin;
    private final NamespacedKey storyMode;
    private final EntityArtCatalog catalog;
    private final VanillaBodyVisibility bodyVisibility;
    private final Set<UUID> loaded = new HashSet<>();
    private final Map<String, ItemStack> items = new HashMap<>();
    private final Map<OwnerRig, RigView> attachments = new HashMap<>();
    private final Map<String, WorldView> worldViews = new HashMap<>();
    private final List<RigView> transientRigs = new ArrayList<>();
    private final List<SceneProp> sceneProps = new ArrayList<>();
    private final Map<OwnerGlyph, GlyphView> glyphViews = new HashMap<>();
    private final Map<UUID, DownedPose> ownedPoses = new HashMap<>();
    private int displayCount;
    private long tick;

    public EntityPresentationService(JavaPlugin plugin) {
        this.plugin = plugin;
        storyMode = new NamespacedKey(plugin, "story_presentation");
        catalog = loadCatalog(plugin);
        bodyVisibility = VanillaBodyVisibility.create(plugin.getLogger());
    }

    private static EntityArtCatalog loadCatalog(JavaPlugin plugin) {
        try {
            return EntityArtCatalog.load(plugin.getResource("entity/entity-rigs.json.gz"));
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Entity art unavailable. Keeping vanilla presentation.", failure);
            return new EntityArtCatalog(Map.of(), Map.of(), Map.of(), Map.of());
        }
    }

    public void attach(Entity owner, String id) {
        var rig = rigFor(id);
        if (rig == null) return;
        var key = new OwnerRig(owner.getUniqueId(), id);
        attachments.computeIfAbsent(key, ignored -> new RigView(owner, null, rig, Set.of(), 0, 0,
                bodyVisibility != null && FULL_BODY_RIGS.contains(id)));
    }

    public void play(Entity owner, String id, String clip) {
        attach(owner, id);
        RigView view = attachments.get(new OwnerRig(owner.getUniqueId(), id));
        if (view != null) view.play(clip, false);
    }

    public void telegraph(Entity owner, String id, String actionId) {
        attach(owner, id);
        RigView view = attachments.get(new OwnerRig(owner.getUniqueId(), id));
        if (view == null) return;
        String label = actionId.toLowerCase(Locale.ROOT).replace('-', '_');
        String chosen = TelegraphArt.resolve(label, view.rig.clips().keySet());
        if (chosen != null) view.play(chosen, true);
    }

    public void flash(Location anchor, String id, String clip, int ticks) {
        spawnTemporary(anchor, id, clip, ticks, Set.of());
    }

    public void syncWorldRigs(Map<String, WorldRig> placements) {
        worldViews.entrySet().removeIf(entry -> {
            if (placements.containsKey(entry.getKey())) return false;
            entry.getValue().clear();
            return true;
        });
        for (var entry : placements.entrySet()) {
            WorldRig pose = entry.getValue();
            WorldView previous = worldViews.get(entry.getKey());
            if (previous != null && previous.pose().samePlacement(pose)) continue;
            if (previous != null) previous.clear();
            var rig = rigFor(pose.model());
            if (rig == null) {
                worldViews.remove(entry.getKey());
                continue;
            }
            var view = new RigView(null, pose.anchor().clone(), rig, Set.of(), 0, 0, false);
            view.play(pose.clip(), false);
            view.started -= Math.max(0, pose.elapsedTicks());
            worldViews.put(entry.getKey(), new WorldView(pose, view));
        }
    }

    public record WorldRig(String model, Location anchor, String clip, long elapsedTicks) {
        private boolean samePlacement(WorldRig other) {
            return model.equals(other.model) && anchor.equals(other.anchor)
                    && Objects.equals(clip, other.clip);
        }
    }

    private record WorldView(WorldRig pose, RigView view) implements Visual {
        public boolean advance() { return view.advance(); }
        public void clear() { view.clear(); }
    }

    private boolean spawnTemporary(Location anchor, String id, String clip, int ticks, Set<UUID> viewers) {
        var rig = rigFor(id);
        if (rig == null || ticks <= 0 || anchor.getWorld() == null || transientRigs.size() >= 80) return false;
        var view = new RigView(null, anchor.clone(), rig, viewers, tick + ticks, 0, false);
        view.play(clip, false);
        transientRigs.add(view);
        return true;
    }

    public void glyph(Entity owner, String glyphId, int ticks) {
        String character = catalog.glyphs().get(glyphId);
        if (character == null || ticks <= 0) return;
        var key = new OwnerGlyph(owner.getUniqueId(), glyphId);
        var view = glyphViews.computeIfAbsent(key, ignored -> new GlyphView(owner, character));
        view.expires = tick + ticks;
    }

    public void clearGlyph(Entity owner, String glyphId) {
        GlyphView view = glyphViews.remove(new OwnerGlyph(owner.getUniqueId(), glyphId));
        if (view != null) view.clear();
    }

    public void story(Player viewer, Location anchor, String cue, String clip, int ticks) {
        if (!viewer.isOnline() || viewer.getWorld() != anchor.getWorld()) return;
        spawnTemporary(anchor, "story-" + cue + "-" + storyMode(viewer).toLowerCase(Locale.ROOT), clip, ticks,
                Set.of(viewer.getUniqueId()));
    }

    public void worldStory(Player viewer, Location anchor, String model, String clip, int ticks,
                           List<Material> reduced) {
        if (!viewer.isOnline() || !viewer.getWorld().equals(anchor.getWorld()) || !loadedChunk(anchor)) return;
        if ("FULL".equals(storyMode(viewer)) && hasPack(viewer)
                && spawnTemporary(anchor, model, clip, ticks, Set.of(viewer.getUniqueId()))) return;
        for (int i = 0; i < reduced.size() && displayCount < MAX_DISPLAYS; i++) {
            Material material = reduced.get(i);
            float width = i == 0 ? 0.9f : 0.42f;
            float height = i == 0 ? 0.23f : 0.69f;
            float x = i == 0 ? -0.45f : i == 1 ? -0.44f : 0.03f;
            float y = i == 0 ? 0 : 0.23f;
            var transform = new Matrix4f().translation(x, y, -width * 0.5f).scale(width, height, width);
            BlockDisplay display = anchor.getWorld().spawn(displayLocation(anchor), BlockDisplay.class, entity -> {
                entity.setVisibleByDefault(false);
                entity.setPersistent(false);
                entity.setGravity(false);
                entity.setBlock(material.createBlockData());
                entity.setTransformationMatrix(transform);
            });
            viewer.showEntity(plugin, display);
            sceneProps.add(new SceneProp(viewer, display, tick + ticks));
            displayCount++;
        }
    }

    public String storyMode(Player player) {
        String saved = player.getPersistentDataContainer().get(storyMode, org.bukkit.persistence.PersistentDataType.STRING);
        return "REDUCED".equals(saved) ? "REDUCED" : "FULL";
    }

    public boolean setStoryMode(Player player, String value) {
        String selected = value.toUpperCase(Locale.ROOT);
        if (!selected.equals("FULL") && !selected.equals("REDUCED")) return false;
        player.getPersistentDataContainer().set(storyMode, org.bukkit.persistence.PersistentDataType.STRING, selected);
        return true;
    }

    public boolean preview(Player viewer, String id, String clip) {
        if (!loaded.contains(viewer.getUniqueId())) return false;
        if (catalog.glyphs().containsKey(id)) {
            previewGlyph(viewer, catalog.glyphs().get(id));
            return true;
        }
        if (catalog.entityGlyphs().containsKey(id)) {
            var variants = catalog.entityGlyphs().get(id);
            String single = variants.get(clip == null ? "" : clip.toUpperCase(Locale.ROOT));
            if (single != null) {
                previewGlyph(viewer, catalog.glyphs().get(single));
                return true;
            }
            if (rigFor(id) == null) {
                String text = String.join(" ", variants.values().stream().map(catalog.glyphs()::get).toList());
                previewGlyph(viewer, text);
                return true;
            }
        }
        var anchor = viewer.getLocation();
        var forward = anchor.getDirection().setY(0);
        if (forward.lengthSquared() < 1e-6) return false;
        anchor.add(forward.normalize().multiply(3.5));
        anchor.setPitch(0);
        anchor.setYaw(anchor.getYaw() + 180);
        var rig = rigFor(id);
        var animation = rig == null || clip == null ? null : rig.clips().get(clip);
        int duration = animation == null ? PREVIEW_TICKS : Math.max(PREVIEW_TICKS, animation.ticks() + 20);
        return spawnTemporary(anchor, id, clip, duration, Set.of(viewer.getUniqueId()));
    }

    private static void previewGlyph(Player viewer, String text) {
        ActionBarService.important(viewer, Component.text(text).font(GLYPH_FONT), 55);
    }

    public List<String> previewIds() {
        var names = new HashSet<>(catalog.models().keySet());
        names.addAll(catalog.entities().keySet());
        names.addAll(catalog.glyphs().keySet());
        return names.stream().sorted().toList();
    }

    public boolean hasPack(Player player) {
        return loaded.contains(player.getUniqueId());
    }

    public void downed(Player owner, boolean active) {
        if (!active) {
            RigView old = attachments.remove(new OwnerRig(owner.getUniqueId(), DOWNED_BEACON));
            if (old != null) old.clear();
            restorePose(owner);
            return;
        }
        var rig = rigFor(DOWNED_BEACON);
        if (rig != null) {
            var key = new OwnerRig(owner.getUniqueId(), DOWNED_BEACON);
            attachments.computeIfAbsent(key, ignored -> {
                var view = new RigView(owner, null, rig, Set.of(), 0, 1.05, false);
                view.play("downed_marker", false);
                return view;
            });
        }
        if (ownedPoses.containsKey(owner.getUniqueId()) || owner.hasFixedPose() || owner.isInWater()
                || owner.isGliding() || !owner.isOnGround()) return;
        var pose = new DownedPose(owner.getPose(), owner.getWidth(), owner.getHeight());
        if (!owner.wouldCollideUsing(pose.roomAt(owner.getLocation()))) {
            ownedPoses.put(owner.getUniqueId(), pose);
            owner.setPose(Pose.SWIMMING, true);
        }
    }

    public void help(Player owner, List<Player> viewers) {
        var audience = Set.copyOf(viewers.stream().map(Player::getUniqueId).toList());
        if (audience.isEmpty()) return;
        spawnTemporary(owner.getLocation().add(0, 1.05, 0), DOWNED_BEACON, "help_ping", 60, audience);
    }

    private void restorePose(Player player) {
        DownedPose stored = ownedPoses.remove(player.getUniqueId());
        if (stored != null && player.hasFixedPose() && player.getPose() == Pose.SWIMMING) {
            Pose pose = player.wouldCollideUsing(stored.roomAt(player.getLocation())) ? Pose.SWIMMING : stored.previous();
            player.setPose(pose, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void keepDownedClearance(PlayerMoveEvent event) {
        var pose = ownedPoses.get(event.getPlayer().getUniqueId());
        Location next = event.getTo();
        if (pose == null || next == null || next.getWorld() != event.getFrom().getWorld()
                || (next.getX() == event.getFrom().getX() && next.getZ() == event.getFrom().getZ())) return;
        if (event.getPlayer().wouldCollideUsing(pose.roomAt(next))) event.setTo(event.getFrom());
    }

    private record DownedPose(Pose previous, double width, double height) {
        BoundingBox roomAt(Location location) {
            double radius = Math.max(0.001, width / 2.0 - 0.001);
            double y = location.getY() + 0.001;
            return new BoundingBox(location.getX() - radius, y, location.getZ() - radius,
                    location.getX() + radius, y + Math.max(0.001, height - 0.002), location.getZ() + radius);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        var pack = plugin.getServer().getServerResourcePack();
        if (pack != null && SwordSlashVfx.PACK_ID.equals(pack.getId()) && event.getPlayer().hasResourcePack()) {
            loaded.add(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        if (!SwordSlashVfx.PACK_ID.equals(event.getID())) return;
        UUID viewer = event.getPlayer().getUniqueId();
        switch (event.getStatus().name()) {
            case "SUCCESSFULLY_LOADED" -> loaded.add(viewer);
            case "DECLINED", "FAILED_DOWNLOAD", "INVALID_URL", "FAILED_RELOAD", "DISCARDED" -> loaded.remove(viewer);
            default -> { }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        loaded.remove(event.getPlayer().getUniqueId());
        remove(event.getPlayer());
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        remove(event.getEntity());
    }

    @EventHandler
    public void onUnload(EntitiesUnloadEvent event) {
        for (Entity entity : event.getEntities()) remove(entity);
    }

    public void remove(Entity owner) {
        attachments.entrySet().removeIf(entry -> {
            if (!entry.getKey().owner().equals(owner.getUniqueId())) return false;
            entry.getValue().clear();
            return true;
        });
        glyphViews.entrySet().removeIf(entry -> {
            if (!entry.getKey().owner().equals(owner.getUniqueId())) return false;
            entry.getValue().clear();
            return true;
        });
        if (owner instanceof Player player) restorePose(player);
    }

    public void tick() {
        tick++;
        advance(attachments.values().iterator());
        advance(transientRigs.iterator());
        advance(worldViews.values().iterator());
        advance(sceneProps.iterator());
        advance(glyphViews.values().iterator());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerTickEnd(ServerTickEndEvent event) {
        // Synchronize after vanilla has broadcast this tick's entity metadata.
        for (RigView view : attachments.values()) {
            if (view.replacesBody && !view.seen.isEmpty()) view.syncBaseBody();
        }
    }

    private <View extends Visual> void advance(Iterator<View> views) {
        while (views.hasNext()) {
            var view = views.next();
            if (!view.advance()) {
                view.clear();
                views.remove();
            }
        }
    }

    public void close() {
        attachments.values().forEach(RigView::clear);
        transientRigs.forEach(RigView::clear);
        worldViews.values().forEach(WorldView::clear);
        sceneProps.forEach(SceneProp::clear);
        glyphViews.values().forEach(GlyphView::clear);
        attachments.clear();
        transientRigs.clear();
        worldViews.clear();
        sceneProps.clear();
        glyphViews.clear();
        plugin.getServer().getOnlinePlayers().forEach(this::restorePose);
        ownedPoses.clear();
        loaded.clear();
    }

    private EntityArtCatalog.Rig rigFor(String id) {
        var primary = catalog.models().get(id);
        if (primary != null) return primary;
        List<String> models = catalog.entities().get(id);
        return models == null || models.isEmpty() ? null : catalog.models().get(models.getFirst());
    }

    private List<Player> viewers(Location where, Entity owner, Set<UUID> explicit) {
        if (loaded.isEmpty()) return List.of();
        return List.copyOf(where.getWorld().getNearbyPlayers(where, VIEW_RANGE, viewer ->
                loaded.contains(viewer.getUniqueId()) && (explicit.isEmpty() || explicit.contains(viewer.getUniqueId()))
                        && (owner == null || viewer.canSee(owner))
                        && viewer.getLocation().distanceSquared(where) <= VIEW_RANGE * VIEW_RANGE));
    }

    private void audience(Display display, Set<UUID> old, List<Player> current) {
        var next = new HashSet<UUID>();
        for (Player player : current) {
            next.add(player.getUniqueId());
            if (!old.contains(player.getUniqueId())) player.showEntity(plugin, display);
        }
        for (UUID viewer : old) {
            if (next.contains(viewer)) continue;
            Player player = plugin.getServer().getPlayer(viewer);
            if (player != null) player.hideEntity(plugin, display);
        }
        old.clear();
        old.addAll(next);
    }

    private static boolean loadedChunk(Location where) {
        return where.getWorld().isChunkLoaded(where.getBlockX() >> 4, where.getBlockZ() >> 4);
    }

    private static Location displayLocation(Location source) {
        Location location = source.clone();
        location.setYaw(0);
        location.setPitch(0);
        return location;
    }

    private TextDisplay spawnText(Location point, Component text, boolean background) {
        var display = point.getWorld().spawn(displayLocation(point), TextDisplay.class, entity -> {
            entity.setVisibleByDefault(false);
            entity.setPersistent(false);
            entity.setGravity(false);
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setDefaultBackground(background);
            entity.setShadowed(true);
            entity.setTeleportDuration(1);
            entity.text(text);
        });
        displayCount++;
        return display;
    }

    private ItemStack stack(String key) {
        return items.computeIfAbsent(key, id -> {
            var stack = new ItemStack(Material.PAPER);
            stack.editMeta(meta -> meta.setItemModel(NamespacedKey.fromString(id)));
            return stack;
        });
    }

    private record OwnerRig(UUID owner, String id) {}
    private record OwnerGlyph(UUID owner, String glyph) {}
    private interface Visual {
        boolean advance();
        void clear();
    }

    private final class SceneProp implements Visual {
        private final Player viewer;
        private final BlockDisplay display;
        private final long expires;

        private SceneProp(Player viewer, BlockDisplay display, long expires) {
            this.viewer = viewer;
            this.display = display;
            this.expires = expires;
        }

        public boolean advance() {
            return tick < expires && display.isValid() && viewer.isOnline() && viewer.getWorld().equals(display.getWorld());
        }

        public void clear() {
            display.remove();
            displayCount--;
        }
    }

    private final class GlyphView implements Visual {
        private final Entity owner;
        private final Component text;
        private final Set<UUID> seen = new HashSet<>();
        private TextDisplay display;
        private long expires;

        private GlyphView(Entity owner, String value) {
            this.owner = owner;
            text = Component.text(value).font(GLYPH_FONT);
        }

        public boolean advance() {
            if (!owner.isValid() || owner.isDead() || tick >= expires) return false;
            Location point = owner.getLocation().add(0, owner.getHeight() + 0.52, 0);
            if (!loadedChunk(point)) return false;
            List<Player> viewers = viewers(point, owner, Set.of());
            if (viewers.isEmpty()) {
                clear();
                return true;
            }
            if (display == null || !display.isValid()) {
                clear();
                if (displayCount >= MAX_DISPLAYS) return true;
                display = spawnText(point, text, false);
            } else if (!display.getWorld().equals(point.getWorld())) {
                clear();
                return true;
            } else {
                display.teleport(displayLocation(point));
            }
            audience(display, seen, viewers);
            return true;
        }

        public void clear() {
            if (display != null) {
                display.remove();
                display = null;
                displayCount--;
            }
            seen.clear();
        }
    }

    private final class RigView implements Visual {
        private final Entity owner;
        private final Location anchor;
        private final EntityArtCatalog.Rig rig;
        private final Set<UUID> explicit;
        private final long expires;
        private final double height;
        private final boolean replacesBody;
        private final List<ItemDisplay> parts = new ArrayList<>();
        private final List<Set<UUID>> seen = new ArrayList<>();
        private final Set<UUID> masked = new HashSet<>();
        private final Set<UUID> nameplateSeen = new HashSet<>();
        private Byte originalFlags;
        private TextDisplay nameplate;
        private Component nameplateText;
        private EntityArtCatalog.Clip clip;
        private EntityArtCatalog.Clip locomotion;
        private long started;
        private long locomotionStart;
        private boolean resetAtEnd;
        private Location renderedAt;
        private float[][] renderedFrame;

        private RigView(Entity owner, Location anchor, EntityArtCatalog.Rig rig, Set<UUID> explicit,
                        long expires, double height, boolean replacesBody) {
            this.owner = owner;
            this.anchor = anchor;
            this.rig = rig;
            this.explicit = explicit;
            this.expires = expires;
            this.height = height;
            this.replacesBody = replacesBody;
        }

        private void play(String name, boolean reset) {
            if (name == null) return;
            EntityArtCatalog.Clip candidate = rig.clips().get(name);
            if (candidate == null) return;
            clip = candidate;
            started = tick;
            resetAtEnd = reset;
        }

        public boolean advance() {
            if ((expires > 0 && tick >= expires) || (owner != null && (!owner.isValid() || owner.isDead()))) return false;
            Location where = owner == null ? anchor : owner.getLocation().add(0, height, 0);
            if (!loadedChunk(where)) return false;
            var viewers = viewers(where, owner, explicit);
            if (viewers.isEmpty()) {
                clear();
                return true;
            }
            if (!parts.isEmpty() && parts.stream().anyMatch(part -> !part.isValid() || part.getWorld() != where.getWorld())) {
                clear();
            }
            if (parts.isEmpty() && displayCount + rig.parts().size() > MAX_DISPLAYS) return true;

            long elapsed = tick - started;
            if (clip != null && elapsed > clip.ticks() && (resetAtEnd || "once".equals(clip.loop()))) clip = null;
            float[][] frame = clip == null ? locomotionFrame() : clip.at(elapsed);
            var origin = displayLocation(where);
            World world = origin.getWorld();
            boolean spawn = parts.isEmpty();
            boolean moved = renderedAt == null || !world.equals(renderedAt.getWorld())
                    || renderedAt.distanceSquared(where) > 0.000025;
            boolean changedPose = spawn || renderedFrame != frame || renderedAt == null
                    || Math.abs(renderedAt.getYaw() - where.getYaw()) >= 0.1f;
            if (!spawn && !moved && !changedPose && tick % 4 != 0) return true;
            Matrix4f yaw = changedPose ? new Matrix4f().rotationY((float) Math.toRadians(180.0 - where.getYaw())) : null;
            for (int i = 0; i < rig.parts().size(); i++) {
                var model = rig.parts().get(i);
                Matrix4f matrix = changedPose
                        ? new Matrix4f(yaw).mul(new Matrix4f().set(frame == null ? model.rest() : frame[i])) : null;
                ItemDisplay display;
                if (spawn) {
                    display = world.spawn(origin, ItemDisplay.class, item -> {
                        item.setVisibleByDefault(false);
                        item.setPersistent(false);
                        item.setGravity(false);
                        item.setBillboard(Display.Billboard.FIXED);
                        item.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                        item.setInterpolationDuration(1);
                        item.setTeleportDuration(1);
                        item.setItemStack(stack(model.item()));
                        item.setTransformationMatrix(matrix);
                    });
                    parts.add(display);
                    seen.add(new HashSet<>());
                    displayCount++;
                } else {
                    display = parts.get(i);
                    if (moved) display.teleport(origin);
                    if (changedPose) {
                        display.setInterpolationDelay(0);
                        display.setTransformationMatrix(matrix);
                    }
                }
                audience(display, seen.get(i), viewers);
            }
            if (moved || changedPose) renderedAt = where;
            renderedFrame = frame;
            return true;
        }

        private float[][] locomotionFrame() {
            if (!replacesBody) return null;
            var velocity = owner.getVelocity();
            double speedSquared = velocity.getX() * velocity.getX() + velocity.getZ() * velocity.getZ();
            var next = rig.clips().get("idle");
            if (speedSquared > 0.0009) {
                next = rig.clips().getOrDefault("walk", rig.clips().get("stagger_walk"));
                if (speedSquared > 0.09) next = rig.clips().getOrDefault("run", next);
            }
            if (next != locomotion) {
                locomotion = next;
                locomotionStart = tick;
            }
            return locomotion == null ? null : locomotion.at(tick - locomotionStart);
        }

        private void syncBaseBody() {
            var visible = seen.getFirst();
            var tracked = owner.getTrackedBy();
            if (tracked.isEmpty()) {
                masked.clear();
                clearNameplate();
                return;
            }
            Byte flags = bodyVisibility.flags(owner);
            if (flags == null) return;
            var sendMask = new ArrayList<Player>();
            var restore = new ArrayList<Player>();
            var current = new HashSet<UUID>();
            boolean refresh = !flags.equals(originalFlags) || tick % 20 == 0;
            for (Player viewer : tracked) {
                UUID id = viewer.getUniqueId();
                if (visible.contains(id) && loaded.contains(id)) {
                    current.add(id);
                    if (refresh || !masked.contains(id)) sendMask.add(viewer);
                } else if (masked.contains(id)) {
                    restore.add(viewer);
                }
            }
            if (!bodyVisibility.send(owner, restore, flags, false) || !bodyVisibility.send(owner, sendMask, flags, true)) {
                return;
            }
            masked.clear();
            masked.addAll(current);
            originalFlags = flags;
            syncNameplate(tracked.stream().filter(player -> masked.contains(player.getUniqueId())).toList());
        }

        private void syncNameplate(List<Player> viewers) {
            Component text = owner.isCustomNameVisible() ? owner.customName() : null;
            if (viewers.isEmpty() || text == null) {
                clearNameplate();
                return;
            }
            Location point = owner.getLocation().add(0, owner.getHeight() + 0.35, 0);
            if (nameplate == null || !nameplate.isValid() || !nameplate.getWorld().equals(point.getWorld())) {
                clearNameplate();
                if (displayCount >= MAX_DISPLAYS) return;
                nameplate = spawnText(point, text, true);
                nameplateText = text;
            } else {
                if (!text.equals(nameplateText)) {
                    nameplate.text(text);
                    nameplateText = text;
                }
                if (nameplate.getLocation().distanceSquared(point) > 0.000025) {
                    nameplate.teleport(displayLocation(point));
                }
            }
            audience(nameplate, nameplateSeen, viewers);
        }

        private void clearNameplate() {
            if (nameplate != null) {
                nameplate.remove();
                nameplate = null;
                nameplateText = null;
                displayCount--;
            }
            nameplateSeen.clear();
        }

        public void clear() {
            if (!masked.isEmpty()) {
                Byte flags = bodyVisibility.flags(owner);
                if (flags != null) {
                    var restore = owner.getTrackedBy().stream().filter(player -> masked.contains(player.getUniqueId())).toList();
                    bodyVisibility.send(owner, restore, flags, false);
                }
                masked.clear();
            }
            clearNameplate();
            parts.forEach(Entity::remove);
            displayCount -= parts.size();
            parts.clear();
            seen.clear();
            renderedAt = null;
            renderedFrame = null;
        }
    }
}
