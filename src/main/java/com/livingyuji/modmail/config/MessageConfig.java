package com.livingyuji.modmail.config;

import com.livingyuji.modmail.util.TextUtil;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;

public class MessageConfig {
    private final Map<String, String> messages = new HashMap<>();
    private String prefix = "&8[&bModMail&8]&r ";

    public MessageConfig() {
        loadDefaults();
    }

    private void loadDefaults() {
        messages.put("no-permission", "&cYou do not have permission to execute this command.");
        messages.put("player-only", "&cThis command can only be executed by in-game players.");
        messages.put("ticket-created", "&aYour ticket &e%id% &ahas been submitted successfully! Staff will assist you shortly.");
        messages.put("ticket-limit-reached", "&cYou already have %limit% open tickets. Please wait until your existing tickets are resolved.");
        messages.put("ticket-cooldown", "&cPlease wait %seconds% seconds before creating another ticket.");
        messages.put("ticket-not-found", "&cTicket &e%id% &cwas not found.");
        messages.put("ticket-closed", "&eTicket &a%id% &ehas been closed by &f%actor%&e.");
        messages.put("ticket-reopened", "&eTicket &a%id% &ehas been reopened by &f%actor%&e.");
        messages.put("ticket-claimed", "&eTicket &a%id% &ehas been claimed by &b%staff%&e.");
        messages.put("ticket-assigned", "&eTicket &a%id% &ehas been assigned to &b%staff%&e.");
        messages.put("reply-sent", "&aReply added to ticket &e%id%&a.");
        messages.put("note-added", "&bInternal staff note added to ticket &e%id%&b.");
        messages.put("report-submitted", "&aPlayer report &e%id% &ahas been submitted for review. Thank you!");
        messages.put("report-cooldown", "&cPlease wait %seconds% seconds before submitting another report.");
        messages.put("report-self-denied", "&cYou cannot report yourself!");
        messages.put("report-not-found", "&cReport &e%id% &cwas not found.");
        messages.put("staff-report-submitted", "&aConfidential staff complaint &e%id% &ahas been securely submitted to Server Operators.");
        messages.put("staff-report-denied", "&cUnknown command or insufficient permission.");
        messages.put("input-prompt-ticket", "&ePlease type your ticket description in chat (or type &c/modmail cancel&e to cancel):");
        messages.put("input-prompt-report-desc", "&ePlease type the incident description in chat (or type &ccancel&e to cancel):");
        messages.put("input-prompt-report-evidence", "&ePlease type evidence link / URL (or type &cskip&e / &ccancel&e):");
        messages.put("input-prompt-reply", "&ePlease type your reply in chat (or type &ccancel&e to abort):");
        messages.put("input-cancelled", "&eInput session cancelled.");
        messages.put("input-cancel-hint", "&7Type &c/modmail cancel &7or &ccancel &7to abort.");
        messages.put("input-invalid-username", "&cInvalid username format. Please re-enter username (or type &ccancel&c):");
        messages.put("input-invalid-desc", "&cDescription must be between 5 and 2000 characters. Please re-enter (or type &ccancel&c):");
        messages.put("input-timed-out", "&cInput session timed out due to inactivity.");
        messages.put("unread-notification", "&eYou have &a%count% &eunread reply/replies from server staff on your tickets! Use &b/modmail mytickets &eto view.");
    }

    public void load(FileConfiguration config) {
        if (config == null) return;
        this.prefix = config.getString("messages.prefix", this.prefix);
        for (String key : messages.keySet()) {
            if (config.contains("messages." + key)) {
                messages.put(key, config.getString("messages." + key));
            }
        }
    }

    public String getPrefix() {
        return TextUtil.colorize(prefix);
    }

    public String get(String key) {
        String msg = messages.getOrDefault(key, "&7[Message " + key + " not configured]");
        return TextUtil.colorize(prefix + msg);
    }

    public String getRaw(String key) {
        return messages.getOrDefault(key, "");
    }

    public String format(String key, String... placeholders) {
        String raw = messages.getOrDefault(key, "&7[" + key + "]");
        if (placeholders != null && placeholders.length > 0) {
            for (int i = 0; i < placeholders.length - 1; i += 2) {
                raw = raw.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
            }
        }
        return TextUtil.colorize(prefix + raw);
    }
}
