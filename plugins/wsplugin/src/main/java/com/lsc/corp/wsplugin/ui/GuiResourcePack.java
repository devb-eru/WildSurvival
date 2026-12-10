package com.lsc.corp.wsplugin.ui;

import com.lsc.corp.wsplugin.combat.SwordSlashVfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Tracks the combined GUI pack using the existing server pack's ID and its configured content hash. */
public final class GuiResourcePack implements Listener {
    private final boolean configured;
    private final Set<UUID> loadedPlayers = new HashSet<>();

    public GuiResourcePack(JavaPlugin plugin) {
        String expectedHash = plugin.getConfig().getString("gui-resource-pack.sha1", "").strip();
        var serverPack = plugin.getServer().getServerResourcePack();
        configured = expectedHash.matches("(?i)[0-9a-f]{40}")
                && serverPack != null
                && SwordSlashVfx.PACK_ID.equals(serverPack.getId())
                && expectedHash.equalsIgnoreCase(serverPack.getHash());
        if (!expectedHash.isEmpty() && !configured) {
            plugin.getLogger().warning("GUI pack SHA-1 must match the configured WildSurvival server resource pack.");
        }
    }

    public boolean isLoaded(Player player) {
        return loadedPlayers.contains(player.getUniqueId());
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        if (!configured || !SwordSlashVfx.PACK_ID.equals(event.getID())) return;
        UUID id = event.getPlayer().getUniqueId();
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            loadedPlayers.add(id);
        } else {
            loadedPlayers.remove(id);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        loadedPlayers.remove(event.getPlayer().getUniqueId());
    }
}
