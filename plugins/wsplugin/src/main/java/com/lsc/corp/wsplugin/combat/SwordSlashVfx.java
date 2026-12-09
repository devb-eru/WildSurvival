package com.lsc.corp.wsplugin.combat;

import java.net.URI;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Plays the optional resource-pack animation for the existing guard cut. */
public final class SwordSlashVfx implements Listener {
    public static final UUID PACK_ID = UUID.fromString("d6b84e5f-2a97-4bc8-833a-4f5810861cee");
    private static final int FRAME_COUNT = 8;
    private static final int FIRST_FRAME_TICKS = 2;
    private static final int MAX_ACTIVE = 32;
    private static final double VIEW_DISTANCE = 24.0;
    private static final double MODEL_HALF_ANGLE = Math.toRadians(35.0);
    private static final Color IMPACT_COLOR = Color.fromRGB(255, 184, 91);

    private final Plugin plugin;
    private final List<ItemStack> frames;
    private final Set<UUID> loadedPack = new HashSet<>();
    private final Map<ItemDisplay, Integer> active = new HashMap<>();
    private BukkitTask ticker;

    public SwordSlashVfx(Plugin plugin) {
        this.plugin = plugin;
        this.frames = IntStream.rangeClosed(1, FRAME_COUNT).mapToObj(SwordSlashVfx::createFrame).toList();
    }

    public Set<UUID> play(Player caster, Location origin, Vector direction, double range, double arcDegrees,
                          List<? extends LivingEntity> hitTargets) {
        World world = caster.getWorld();
        if (loadedPack.isEmpty() || !world.equals(origin.getWorld()) || active.size() >= MAX_ACTIVE
                || direction.isZero() || !Double.isFinite(range) || range <= 0.0
                || !Double.isFinite(arcDegrees) || arcDegrees <= 0.0 || arcDegrees >= 180.0) {
            return Set.of();
        }
        var viewers = world.getNearbyPlayers(origin, VIEW_DISTANCE, viewer ->
                loadedPack.contains(viewer.getUniqueId())
                        && viewer.getLocation().distanceSquared(origin) <= VIEW_DISTANCE * VIEW_DISTANCE
                        && viewer.canSee(caster));
        if (viewers.isEmpty()) return Set.of();

        Location anchor = origin.clone();
        anchor.setYaw(0.0f);
        anchor.setPitch(0.0f);
        ItemDisplay display = world.spawn(anchor, ItemDisplay.class, entity -> {
            entity.setVisibleByDefault(false);
            entity.setPersistent(false);
            entity.setGravity(false);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            entity.setTransformation(transform(direction, range, arcDegrees));
            entity.setItemStack(frames.getFirst());
        });
        active.put(display, 0);
        for (Player viewer : viewers) viewer.showEntity(plugin, display);
        if (ticker == null) ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::advance, 1L, 1L);

        for (LivingEntity target : hitTargets) {
            if (!world.equals(target.getWorld())) continue;
            Location impact = target.getLocation().add(0, target.getHeight() * 0.62, 0);
            for (Player viewer : viewers) viewer.spawnParticle(Particle.FLASH, impact, 1, IMPACT_COLOR);
        }
        return Set.copyOf(viewers.stream().map(Player::getUniqueId).toList());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        var serverPack = plugin.getServer().getServerResourcePack();
        if (serverPack == null || !PACK_ID.equals(serverPack.getId()) || !player.hasResourcePack()) return;

        // Paper copies CONFIG pack status to the player but emits the UUID-specific event only in GAME.
        ResourcePackInfo info;
        try {
            info = ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(serverPack.getUrl()), serverPack.getHash());
        } catch (IllegalArgumentException invalid) {
            plugin.getLogger().warning("Invalid Skill VFX resource pack URL or SHA-1. Using vanilla skill effects.");
            return;
        }
        ResourcePackRequest request = ResourcePackRequest.resourcePackRequest().packs(info)
                .required(false).replace(false).build();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.sendResourcePacks(request);
        });
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        if (!PACK_ID.equals(event.getID())) return;
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            loadedPack.add(playerId);
        } else if (loadedPack.remove(playerId)) {
            for (ItemDisplay display : active.keySet()) {
                if (display.isValid()) player.hideEntity(plugin, display);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        loadedPack.remove(event.getPlayer().getUniqueId());
    }

    public void close() {
        stopTicker();
        for (ItemDisplay display : active.keySet()) display.remove();
        active.clear();
        loadedPack.clear();
    }

    private void advance() {
        var iterator = active.entrySet().iterator();
        while (iterator.hasNext()) {
            var animation = iterator.next();
            ItemDisplay display = animation.getKey();
            int age = animation.getValue() + 1;
            // Hold the first frame long enough for initial entity tracking before updating its model.
            int frame = age - FIRST_FRAME_TICKS + 1;
            if (!display.isValid() || frame >= frames.size()) {
                display.remove();
                iterator.remove();
            } else {
                animation.setValue(age);
                if (frame > 0) display.setItemStack(frames.get(frame));
            }
        }
        if (active.isEmpty()) stopTicker();
    }

    private void stopTicker() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
    }

    private static ItemStack createFrame(int number) {
        ItemStack frame = ItemStack.of(Material.PAPER);
        String path = String.format(Locale.ROOT, "vfx/guard_cut_%02d", number);
        frame.editMeta(meta -> meta.setItemModel(new NamespacedKey("wildsurvival", path)));
        return frame;
    }

    private static Transformation transform(Vector direction, double range, double arcDegrees) {
        float yaw = (float) Math.atan2(direction.getX(), direction.getZ());
        float pitch = (float) Math.atan2(-direction.getY(), Math.hypot(direction.getX(), direction.getZ()));
        float width = (float) (range * Math.tan(Math.toRadians(arcDegrees / 2.0)) / Math.tan(MODEL_HALF_ANGLE));
        // The Java 26.2 item-display renderer applies its own half-turn around Y.
        return new Transformation(new Vector3f(), new Quaternionf().rotationYXZ(yaw, pitch, 0),
                new Vector3f(width, 1.0f, (float) range), new Quaternionf().rotationY((float) Math.PI));
    }
}
