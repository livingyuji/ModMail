package com.livingyuji.modmail.listeners;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.storage.DatabaseService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

public class PlayerJoinListener implements Listener {
    private final Plugin plugin;
    private final DatabaseService database;
    private final MessageConfig messages;

    public PlayerJoinListener(Plugin plugin, DatabaseService database, MessageConfig messages) {
        this.plugin = plugin;
        this.database = database;
        this.messages = messages;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check for offline ticket replies asynchronously
        database.getAndClearUnreadNotifications(player.getUniqueId()).thenAccept(unreadTickets -> {
            if (unreadTickets != null && !unreadTickets.isEmpty()) {
                // Schedule private notification on the main thread after a short join delay
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) {
                        player.sendMessage(messages.format("unread-notification", "count", String.valueOf(unreadTickets.size())));
                    }
                }, 40L); // 2 seconds delay
            }
        });
    }
}
