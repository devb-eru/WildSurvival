package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Runs the discovery-only rescue exercise without using player death or the Day encounter ledger. */
public final class MockRescueDiscovery implements Listener {
    private static final int STEP_TICKS = 5;
    private static final MockRescueRules RULES = MockRescueRules.S1;
    private final JavaPlugin plugin;
    private final RunService runs;
    private final DiscoveryService discoveries;
    private Exercise exercise;

    public MockRescueDiscovery(JavaPlugin plugin, RunService runs, DiscoveryService discoveries) {
        this.plugin = plugin;
        this.runs = runs;
        this.discoveries = discoveries;
    }

    static boolean available(RunSnapshot run) {
        return RULES.available(run);
    }

    public void request(Player player, boolean cancel) {
        Bukkit.getScheduler().runTask(plugin, () -> requestNow(player, cancel));
    }

    private void requestNow(Player player, boolean cancel) {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !available(run) || !active(run, player)) return;
        if (exercise != null) {
            if (cancel) reset(ChatColor.YELLOW + "모의 구조를 중단했습니다. 같은 날 다시 요청할 수 있습니다.");
            else describe(player);
            return;
        }
        if (cancel) return;
        Route route = chooseRoute(player.getLocation());
        if (route == null) {
            player.sendMessage(ChatColor.YELLOW + "운반 통로가 필요합니다. 안전한 열린 지형에서 다시 요청하세요.");
            return;
        }
        long eligible = runs.onlineMembers().stream().filter(member -> active(run, member)).count();
        exercise = new Exercise(run.runId, run.day, eligible > 1, route,
                marker(route.start(), Material.IRON_BARS, "결박 장치 · 클릭해서 중단"),
                marker(route.destination(), Material.EMERALD_BLOCK, "가상 구조 도착점"));
        player.closeInventory();
        describe(player);
    }

    private void describe(Player player) {
        Location start = exercise.route.start();
        Location destination = exercise.route.destination();
        player.sendMessage(ChatColor.AQUA + "[모의 구조] 결박 중단 " + coords(start)
                + " · 대상 도착점 " + coords(destination));
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || exercise == null
                || !exercise.target.getUniqueId().equals(event.getRightClicked().getUniqueId())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !available(run) || !active(run, player)
                || !within(player.getLocation(), exercise.route.start(), RULES.interactionRadius())) return;
        if (exercise.breaker == null) {
            exercise.breaker = player.getUniqueId();
            exercise.target.getEquipment().setHelmet(new ItemStack(Material.LEATHER_HELMET));
            exercise.target.setCustomName(ChatColor.AQUA + "가상 구조 대상 · 클릭해서 운반");
            player.sendMessage(ChatColor.GREEN + "결박이 끊어졌습니다. 대상을 도착점까지 운반하세요.");
            return;
        }
        if (exercise.carrier != null) return;
        if (exercise.cooperative && exercise.breaker.equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "결박을 중단한 동료는 운반자를 보호하세요.");
            return;
        }
        exercise.carrier = player.getUniqueId();
        exercise.damageAt = run.players.get(exercise.carrier.toString()).lastDamageAtEpochMs;
        exercise.previous = player.getLocation();
        player.sendMessage(ChatColor.AQUA + "가상 대상을 운반하고 10초 동안 보호하세요.");
    }

    public void tick() {
        if (exercise == null) return;
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !exercise.runId.equals(run.runId) || exercise.day != run.day || !available(run)
                || !exercise.target.isValid() || !exercise.destination.isValid()) {
            cleanup();
            return;
        }
        if (exercise.breaker != null && !active(run, Bukkit.getPlayer(exercise.breaker))) {
            reset(ChatColor.YELLOW + "결박을 끊은 참가자가 이탈했습니다. 모의 구조를 다시 요청하세요.");
            return;
        }
        if (exercise.carrier == null) return;
        Player player = Bukkit.getPlayer(exercise.carrier);
        if (!active(run, player) || run.players.get(exercise.carrier.toString()).lastDamageAtEpochMs != exercise.damageAt
                || !within(player.getLocation(), exercise.previous, 4.0)
                || !within(player.getLocation(), exercise.route.destination(), RULES.carryDistance() + 3.0)) {
            reset(ChatColor.YELLOW + "대상을 안전하게 지키지 못했습니다. 모의 구조를 다시 요청하세요.");
            return;
        }
        Location current = player.getLocation();
        if (exercise.cooperative && !within(Bukkit.getPlayer(exercise.breaker).getLocation(), current, 8.0)) {
            reset(ChatColor.YELLOW + "운반자가 보호 범위를 벗어났습니다. 모의 구조를 다시 요청하세요.");
            return;
        }
        exercise.previous = current;
        exercise.target.teleport(current.clone().add(0, 0.1, 0));
        exercise.carriedTicks += STEP_TICKS;
        if (exercise.carriedTicks < RULES.carryTicks() || !within(current, exercise.route.destination(), RULES.extractionRadius())) return;
        discoveries.recordEvidence(RULES.discovery(), RULES.eventId() + "_VIRTUAL_RESCUE_COMPLETED", player, true);
        cleanup();
    }

    public void cleanup() {
        if (exercise == null) return;
        exercise.target.remove();
        exercise.destination.remove();
        exercise = null;
    }

    private void reset(String message) {
        cleanup();
        runs.broadcast(message);
    }

    private static Route chooseRoute(Location origin) {
        World world = origin.getWorld();
        Location feet = new Location(world, origin.getBlockX() + 0.5, origin.getBlockY(), origin.getBlockZ() + 0.5);
        for (int startOffset = 0; startOffset <= 2; startOffset++) {
            for (int axis = 0; axis < 4; axis++) {
                int dx = axis == 0 ? 1 : axis == 1 ? -1 : 0;
                int dz = axis == 2 ? 1 : axis == 3 ? -1 : 0;
                Location start = feet.clone().add(-dz * startOffset, 0, dx * startOffset);
                Location end = start.clone().add(dx * RULES.carryDistance(), 0, dz * RULES.carryDistance());
                boolean clear = true;
                for (int step = 0; step <= RULES.carryDistance(); step++) {
                    if (!standable(start.clone().add(dx * step, 0, dz * step))) { clear = false; break; }
                }
                if (clear) return new Route(start, end);
            }
        }
        return findUnevenRoute(feet);
    }

    private static Route findUnevenRoute(Location start) {
        if (!standable(start)) return null;
        var found = new HashSet<Location>();
        var pending = new ArrayDeque<Location>();
        found.add(start);
        pending.add(start);
        Location farthest = start;
        int searchRadius = RULES.carryDistance() + 2;
        int[][] neighbors = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!pending.isEmpty() && found.size() < 160) {
            Location current = pending.removeFirst();
            for (int[] delta : neighbors) {
                for (int rise = -1; rise <= 1; rise++) {
                    Location next = current.clone().add(delta[0], rise, delta[1]);
                    if (next.distanceSquared(start) > searchRadius * searchRadius
                            || !standable(next) || !found.add(next)) continue;
                    if (next.distanceSquared(start) > farthest.distanceSquared(start)) farthest = next;
                    if (next.distanceSquared(start) >= RULES.carryDistance() * RULES.carryDistance()) return new Route(start, next);
                    pending.addLast(next);
                }
            }
        }
        return farthest.distanceSquared(start) >= 9 ? new Route(start, farthest) : null;
    }

    private static boolean standable(Location point) {
        World world = point.getWorld();
        if (!world.getWorldBorder().isInside(point) || !world.isChunkLoaded(point.getBlockX() >> 4, point.getBlockZ() >> 4)) return false;
        var block = point.getBlock();
        return block.getRelative(0, -1, 0).getType().isSolid() && block.getType().isAir()
                && block.getRelative(0, 1, 0).getType().isAir();
    }

    private static ArmorStand marker(Location location, Material icon, String name) {
        return location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setGravity(false);
            stand.setVisible(false);
            stand.setInvulnerable(true);
            stand.setPersistent(false);
            stand.setSmall(true);
            stand.getEquipment().setHelmet(new ItemStack(icon));
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.isHand() || slot.isArmor()) stand.addEquipmentLock(slot, ArmorStand.LockType.ADDING_OR_CHANGING);
            }
            stand.setCustomName(ChatColor.AQUA + name);
            stand.setCustomNameVisible(true);
        });
    }

    private static boolean active(RunSnapshot run, Player player) {
        if (player == null || !player.isOnline()) return false;
        String id = player.getUniqueId().toString();
        RunSnapshot.PlayerState member = run.players.get(id);
        return run.registeredPlayers.contains(id) && member != null && "ACTIVE".equals(member.lifeState);
    }

    private static boolean within(Location first, Location second, double radius) {
        return first.getWorld().equals(second.getWorld()) && first.distanceSquared(second) <= radius * radius;
    }

    private static String coords(Location location) {
        return location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }

    private record Route(Location start, Location destination) { }

    private static final class Exercise {
        final String runId;
        final int day;
        final boolean cooperative;
        final Route route;
        final ArmorStand target;
        final ArmorStand destination;
        UUID breaker;
        UUID carrier;
        long damageAt;
        Location previous;
        int carriedTicks;

        Exercise(String runId, int day, boolean cooperative, Route route, ArmorStand target, ArmorStand destination) {
            this.runId = runId;
            this.day = day;
            this.cooperative = cooperative;
            this.route = route;
            this.target = target;
            this.destination = destination;
        }
    }
}
