package com.livingyuji.modmail.models;

public enum MessageType {
    PLAYER_REPLY("Player Reply", true),
    STAFF_REPLY("Staff Reply", true),
    INTERNAL_NOTE("Internal Staff Note", false),
    SYSTEM_EVENT("System Event", false);

    private final String displayName;
    private final boolean visibleToPlayer;

    MessageType(String displayName, boolean visibleToPlayer) {
        this.displayName = displayName;
        this.visibleToPlayer = visibleToPlayer;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isVisibleToPlayer() {
        return visibleToPlayer;
    }
}
