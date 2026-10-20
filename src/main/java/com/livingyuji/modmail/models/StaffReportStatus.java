package com.livingyuji.modmail.models;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;

public enum StaffReportStatus {
    PENDING("Pending OP Review", ChatColor.RED, Material.RED_CONCRETE, true),
    UNDER_INVESTIGATION("Under OP Investigation", ChatColor.GOLD, Material.ORANGE_CONCRETE, true),
    RESOLVED("Resolved by OP", ChatColor.GREEN, Material.LIME_CONCRETE, false),
    DISMISSED("Dismissed", ChatColor.GRAY, Material.GRAY_CONCRETE, false),
    CLOSED("Closed", ChatColor.DARK_GRAY, Material.BLACK_CONCRETE, false);

    private final String displayName;
    private final ChatColor color;
    private final Material icon;
    private final boolean active;

    StaffReportStatus(String displayName, ChatColor color, Material icon, boolean active) {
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

    public static StaffReportStatus fromString(String text) {
        if (text == null) return PENDING;
        for (StaffReportStatus status : values()) {
            if (status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)) {
                return status;
            }
        }
        return PENDING;
    }
}
