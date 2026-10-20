package com.livingyuji.modmail.models;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;

public enum ReportStatus {
    PENDING("Pending", ChatColor.YELLOW, Material.YELLOW_CONCRETE, true),
    UNDER_REVIEW("Under Review", ChatColor.AQUA, Material.LIGHT_BLUE_CONCRETE, true),
    NEEDS_INFORMATION("Needs Information", ChatColor.GOLD, Material.ORANGE_CONCRETE, true),
    ACTION_TAKEN("Action Taken", ChatColor.GREEN, Material.LIME_CONCRETE, false),
    REJECTED("Rejected", ChatColor.RED, Material.RED_CONCRETE, false),
    CLOSED("Closed", ChatColor.DARK_GRAY, Material.GRAY_CONCRETE, false);

    private final String displayName;
    private final ChatColor color;
    private final Material icon;
    private final boolean active;

    ReportStatus(String displayName, ChatColor color, Material icon, boolean active) {
        this.displayName = displayName;
        this.color = color;
        this.icon = icon;
        this.active = active;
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

    public boolean isActive() {
        return active;
    }

    public String getFormatted() {
        return color + displayName;
    }

    public boolean canTransitionTo(ReportStatus target) {
        if (target == null || target == this) return false;
        return true; // Reports can move between investigation states, closed can be reopened if permitted
    }

    public static ReportStatus fromString(String text) {
        if (text == null) return PENDING;
        for (ReportStatus status : values()) {
            if (status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)) {
                return status;
            }
        }
        return PENDING;
    }
}
