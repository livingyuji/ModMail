package com.livingyuji.modmail.models;

import org.bukkit.Material;

public enum ReportCategory {
    HACKING_OR_CHEATING("Hacking or Cheating", Material.BOW, "Combat hacks, movement hacks, x-ray"),
    HARASSMENT("Harassment", Material.WITHER_SKELETON_SKULL, "Targeted harassment or bullying"),
    CHAT_ABUSE("Chat Abuse", Material.WRITABLE_BOOK, "Profanity, toxicity, or spamming"),
    SCAMMING("Scamming", Material.GOLD_INGOT, "Trade deception or scamming players"),
    BUG_ABUSE("Bug Abuse", Material.REDSTONE, "Abusing server glitches for unfair advantage"),
    EXPLOITING("Exploiting", Material.TNT, "Duplication, economy or permission exploits"),
    GRIEFING("Griefing", Material.FLINT_AND_STEEL, "Unauthorized destruction or stealing"),
    INAPPROPRIATE_BEHAVIOUR("Inappropriate Behaviour", Material.SKELETON_SKULL, "Disrespectful, offensive, or NSFW content"),
    OTHER("Other", Material.PAPER, "Other player violations");

    private final String displayName;
    private final Material icon;
    private final String description;

    ReportCategory(String displayName, Material icon, String description) {
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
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

    public static ReportCategory fromString(String text) {
        if (text == null) return OTHER;
        for (ReportCategory category : values()) {
            if (category.name().equalsIgnoreCase(text) || category.displayName.equalsIgnoreCase(text)) {
                return category;
            }
        }
        return OTHER;
    }
}
