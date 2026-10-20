package com.livingyuji.modmail.listeners;

import com.livingyuji.modmail.services.InputSessionService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class ChatInputListener implements Listener {
    private final org.bukkit.plugin.Plugin plugin;
    private final InputSessionService inputService;

    public ChatInputListener(org.bukkit.plugin.Plugin plugin, InputSessionService inputService) {
        this.plugin = plugin;
        this.inputService = inputService;
    }

    public ChatInputListener(InputSessionService inputService) {
        this(null, inputService);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPaperChat(io.papermc.paper.event.player.AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!inputService.hasActiveSession(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        String message = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        processInput(player, message);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!inputService.hasActiveSession(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        String message = event.getMessage().trim();
        processInput(player, message);
    }

    private void processInput(Player player, String message) {
        if (!inputService.hasActiveSession(player.getUniqueId())) {
            return;
        }

        if (message.equalsIgnoreCase("cancel") || message.equalsIgnoreCase("/modmail cancel") || message.equalsIgnoreCase("abort")) {
            inputService.cancelSession(player);
            return;
        }

        InputSessionService.InputSession session = inputService.getSession(player.getUniqueId());
        if (session != null) {
            inputService.removeSession(player.getUniqueId());
            if (plugin != null) {
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        session.getCallback().accept(message);
                    } catch (Throwable t) {
                        plugin.getLogger().log(java.util.logging.Level.SEVERE, "[ModMail] Error handling input session callback", t);
                    }
                });
            } else {
                session.getCallback().accept(message);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        inputService.removeSession(event.getPlayer().getUniqueId());
    }
}
