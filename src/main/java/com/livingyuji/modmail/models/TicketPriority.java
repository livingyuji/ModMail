package com.livingyuji.modmail.models;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;

public enum TicketPriority {
    LOW("Low", ChatColor.GRAY, Material.GRAY_DYE, 1),
    MEDIUM("Medium", ChatColor.YELLOW, Material.YELLOW_DYE, 2),
    HIGH("High", ChatColor.GOLD, Material.ORANGE_DYE, 3),
    URGENT("Urgent", ChatColor.RED, Material.RED_DYE, 4);

    private final String displayName;
    private final ChatColor color;
    private final Material icon;
    private final int level;

    TicketPriority(String displayName, ChatColor color, Material icon, int level) {
        this.displayName = displayName;
        this.color = color;
        this.icon = icon;
        this.level = level;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatColor getColor() {
        return color;
    }

    public Material getIcon() {
        return icon;
    }

    public int getLevel() {
        return level;
    }

    public String getFormatted() {
        return color + displayName;
    }

    public static TicketPriority fromString(String text) {
        if (text == null) return MEDIUM;
        for (TicketPriority priority : values()) {
            if (priority.name().equalsIgnoreCase(text) || priority.displayName.equalsIgnoreCase(text)) {
                return priority;
            }
        }
        return MEDIUM;
    }
}
