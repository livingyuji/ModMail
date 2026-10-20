package com.livingyuji.modmail.models;

import java.util.UUID;

public class AuditLogEntry {
    private final long id;
    private final String action;
    private final UUID actorUuid;
    private final String actorName;
    private final String targetId;
    private final String details;
    private final long timestamp;

    public AuditLogEntry(long id, String action, UUID actorUuid, String actorName, String targetId, String details, long timestamp) {
        this.id = id;
        this.action = action;
        this.actorUuid = actorUuid;
        this.actorName = actorName;
        this.targetId = targetId;
        this.details = details;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getAction() {
        return action;
    }

    public UUID getActorUuid() {
        return actorUuid;
    }

    public String getActorName() {
        return actorName;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getDetails() {
        return details;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
