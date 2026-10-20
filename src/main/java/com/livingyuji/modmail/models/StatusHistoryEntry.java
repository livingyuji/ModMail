package com.livingyuji.modmail.models;

import java.util.UUID;

public class StatusHistoryEntry {
    private final long id;
    private final String caseId;
    private final CaseType caseType;
    private final UUID actorUuid;
    private final String actorName;
    private final String previousStatus;
    private final String newStatus;
    private final String reason;
    private final long timestamp;

    public StatusHistoryEntry(long id, String caseId, CaseType caseType, UUID actorUuid,
                              String actorName, String previousStatus, String newStatus,
                              String reason, long timestamp) {
        this.id = id;
        this.caseId = caseId;
        this.caseType = caseType;
        this.actorUuid = actorUuid;
        this.actorName = actorName;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getCaseId() {
        return caseId;
    }

    public CaseType getCaseType() {
        return caseType;
    }

    public UUID getActorUuid() {
        return actorUuid;
    }

    public String getActorName() {
        return actorName;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public String getReason() {
        return reason;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
