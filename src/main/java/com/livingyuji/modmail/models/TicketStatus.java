package com.livingyuji.modmail.models;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;

import java.util.EnumSet;
import java.util.Set;

public enum TicketStatus {
    OPEN("Open", ChatColor.GREEN, Material.LIME_CONCRETE, true),
    CLAIMED("Claimed", ChatColor.AQUA, Material.LIGHT_BLUE_CONCRETE, true),
    IN_PROGRESS("In Progress", ChatColor.GOLD, Material.ORANGE_CONCRETE, true),
    WAITING_FOR_PLAYER("Waiting for Player", ChatColor.YELLOW, Material.YELLOW_CONCRETE, true),
    RESOLVED("Resolved", ChatColor.DARK_GREEN, Material.GREEN_CONCRETE, false),
    CLOSED("Closed", ChatColor.DARK_RED, Material.RED_CONCRETE, false);

    private final String displayName;
    private final ChatColor color;
    private final Material icon;
    private final boolean active;

    TicketStatus(String displayName, ChatColor color, Material icon, boolean active) {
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

    public boolean canTransitionTo(TicketStatus target) {
        if (target == null || target == this) {
            return false;
        }

        return switch (this) {
            case OPEN -> EnumSet.of(CLAIMED, IN_PROGRESS, CLOSED).contains(target);
            case CLAIMED -> EnumSet.of(OPEN, IN_PROGRESS, WAITING_FOR_PLAYER, RESOLVED, CLOSED).contains(target);
            case IN_PROGRESS -> EnumSet.of(CLAIMED, WAITING_FOR_PLAYER, RESOLVED, CLOSED).contains(target);
            case WAITING_FOR_PLAYER -> EnumSet.of(IN_PROGRESS, RESOLVED, CLOSED).contains(target);
            case RESOLVED -> EnumSet.of(CLOSED, OPEN, IN_PROGRESS).contains(target);
            case CLOSED -> EnumSet.of(OPEN, IN_PROGRESS).contains(target);
        };
    }

    public static TicketStatus fromString(String text) {
        if (text == null) return OPEN;
        for (TicketStatus status : values()) {
            if (status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)) {
                return status;
            }
        }
        return OPEN;
    }
}
