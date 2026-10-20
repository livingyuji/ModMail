package com.livingyuji.modmail.services;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class InputSessionService {
    public enum InputType {
        TICKET_DESCRIPTION,
        PLAYER_REPORT_ACCUSED,
        PLAYER_REPORT_DESCRIPTION,
        PLAYER_REPORT_EVIDENCE,
        STAFF_REPORT_ACCUSED,
        STAFF_REPORT_DESCRIPTION,
        STAFF_REPORT_EVIDENCE,
        TICKET_REPLY,
        TICKET_NOTE,
        REPORT_NOTE,
        STAFF_REPORT_NOTE,
        REPORT_ACTION_TAKEN
    }

    public static class InputSession {
        private final UUID playerUuid;
        private final InputType type;
        private final String targetId;
        private final Object contextData;
        private final long expiryTime;
        private final Consumer<String> callback;

        public InputSession(UUID playerUuid, InputType type, String targetId, Object contextData, long timeoutSeconds, Consumer<String> callback) {
            this.playerUuid = playerUuid;
            this.type = type;
            this.targetId = targetId;
            this.contextData = contextData;
            this.expiryTime = System.currentTimeMillis() + (timeoutSeconds * 1000L);
            this.callback = callback;
        }

        public UUID getPlayerUuid() { return playerUuid; }
        public InputType getType() { return type; }
        public String getTargetId() { return targetId; }
        public Object getContextData() { return contextData; }
        public boolean isExpired() { return System.currentTimeMillis() > expiryTime; }
        public Consumer<String> getCallback() { return callback; }
    }

    private final org.bukkit.plugin.Plugin plugin;
    private final ModMailConfig config;
    private final MessageConfig messages;
    private final Map<UUID, InputSession> activeSessions = new ConcurrentHashMap<>();

    public InputSessionService(org.bukkit.plugin.Plugin plugin, ModMailConfig config, MessageConfig messages) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
    }

    public InputSessionService(ModMailConfig config, MessageConfig messages) {
        this(null, config, messages);
    }

    public void startSession(Player player, InputType type, String targetId, Object contextData, String prompt, Consumer<String> callback) {
        if (player == null) return;
        InputSession session = new InputSession(player.getUniqueId(), type, targetId, contextData, config.getInputTimeoutSeconds(), callback);
        activeSessions.put(player.getUniqueId(), session);

        // Safely close inventory on the main thread without triggering AsyncCatcher
        Runnable closeInv = () -> {
            try {
                if (player.isOnline()) {
                    player.closeInventory();
                }
            } catch (Exception ignored) {}
        };
        try {
            if (org.bukkit.Bukkit.getServer() == null || org.bukkit.Bukkit.isPrimaryThread()) {
                closeInv.run();
            } else if (plugin != null) {
                org.bukkit.Bukkit.getScheduler().runTask(plugin, closeInv);
            }
        } catch (Throwable ignored) {
            closeInv.run();
        }

        player.sendMessage(prompt);
        player.sendMessage(messages.get("input-cancel-hint"));
    }

    public boolean hasActiveSession(UUID playerUuid) {
        InputSession session = activeSessions.get(playerUuid);
        if (session == null) return false;
        if (session.isExpired()) {
            activeSessions.remove(playerUuid);
            return false;
        }
        return true;
    }

    public InputSession getSession(UUID playerUuid) {
        InputSession session = activeSessions.get(playerUuid);
        if (session != null && session.isExpired()) {
            activeSessions.remove(playerUuid);
            return null;
        }
        return session;
    }

    public boolean cancelSession(Player player) {
        if (player == null) return false;
        InputSession removed = activeSessions.remove(player.getUniqueId());
        if (removed != null) {
            player.sendMessage(messages.get("input-cancelled"));
            return true;
        }
        return false;
    }

    public void removeSession(UUID playerUuid) {
        activeSessions.remove(playerUuid);
    }

    public void cleanupExpired() {
        long now = System.currentTimeMillis();
        activeSessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }
}
