package com.livingyuji.modmail.models;

import java.util.UUID;

public class CaseNote {
    private final long id;
    private final String caseId;
    private final CaseType caseType;
    private final UUID authorUuid;
    private final String authorName;
    private final String note;
    private final long timestamp;

    public CaseNote(long id, String caseId, CaseType caseType, UUID authorUuid, String authorName, String note, long timestamp) {
        this.id = id;
        this.caseId = caseId;
        this.caseType = caseType;
        this.authorUuid = authorUuid;
        this.authorName = authorName;
        this.note = note;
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

    public UUID getAuthorUuid() {
        return authorUuid;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getNote() {
        return note;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
