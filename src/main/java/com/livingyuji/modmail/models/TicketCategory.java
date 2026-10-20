package com.livingyuji.modmail.models;

import org.bukkit.Material;

public enum TicketCategory {
    GENERAL_SUPPORT("General Support", Material.BOOK, "General server questions and help", false, false),
    BUG_REPORT("Bug Report", Material.REDSTONE_TORCH, "Report gameplay bugs or glitches", false, false),
    PLAYER_REPORT("Player Report", Material.IRON_SWORD, "Report a player for rule violations", true, false),
    APPEAL("Appeal", Material.GOLDEN_APPLE, "Appeal a punishment or mute", false, false),
    STORE_PAYMENT("Store or Payment Issue", Material.EMERALD, "Billing, donation, or rank issues", false, false),
    ACCOUNT_ISSUE("Account Issue", Material.NAME_TAG, "Account recovery and sync problems", false, false),
    STAFF_COMPLAINT("Staff Complaint", Material.NETHER_STAR, "Confidential staff misconduct complaint", false, true),
    OTHER("Other", Material.PAPER, "Other miscellaneous issues", false, false);

    private final String displayName;
    private final Material icon;
    private final String description;
    private final boolean routesToPlayerReport;
    private final boolean routesToStaffReport;

    TicketCategory(String displayName, Material icon, String description, boolean routesToPlayerReport, boolean routesToStaffReport) {
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
        this.routesToPlayerReport = routesToPlayerReport;
        this.routesToStaffReport = routesToStaffReport;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }

    public boolean isRoutesToPlayerReport() {
        return routesToPlayerReport;
    }

    public boolean isRoutesToStaffReport() {
        return routesToStaffReport;
    }

    public static TicketCategory fromString(String text) {
        if (text == null) return OTHER;
        for (TicketCategory category : values()) {
            if (category.name().equalsIgnoreCase(text) || category.displayName.equalsIgnoreCase(text)) {
                return category;
            }
        }
        return OTHER;
    }
}
