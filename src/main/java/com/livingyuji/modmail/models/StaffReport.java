package com.livingyuji.modmail.models;

import java.util.UUID;

public class StaffReport {
    private final String id;
    private final UUID reporterUuid;
    private final String reporterName;
    private final String accusedStaffName;
    private final String category;
    private final String description;
    private final String incidentTime;
    private final String evidenceUrl;
    private final String witnessNames;
    private StaffReportStatus status;
    private UUID assignedOpUuid;
    private String assignedOpName;
    private String resolutionNote;
    private final long createdAt;
    private long updatedAt;

    public StaffReport(String id, UUID reporterUuid, String reporterName, String accusedStaffName,
                       String category, String description, String incidentTime,
                       String evidenceUrl, String witnessNames, StaffReportStatus status,
                       UUID assignedOpUuid, String assignedOpName, String resolutionNote,
                       long createdAt, long updatedAt) {
        this.id = id;
        this.reporterUuid = reporterUuid;
        this.reporterName = reporterName;
        this.accusedStaffName = accusedStaffName;
        this.category = category;
        this.description = description;
        this.incidentTime = incidentTime;
        this.evidenceUrl = evidenceUrl;
        this.witnessNames = witnessNames;
        this.status = status;
        this.assignedOpUuid = assignedOpUuid;
        this.assignedOpName = assignedOpName;
        this.resolutionNote = resolutionNote;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public UUID getReporterUuid() {
        return reporterUuid;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getAccusedStaffName() {
        return accusedStaffName;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getIncidentTime() {
        return incidentTime;
    }

    public String getEvidenceUrl() {
        return evidenceUrl;
    }

    public String getWitnessNames() {
        return witnessNames;
    }

    public StaffReportStatus getStatus() {
        return status;
    }

    public void setStatus(StaffReportStatus status) {
        this.status = status;
    }

    public UUID getAssignedOpUuid() {
        return assignedOpUuid;
    }

    public void setAssignedOpUuid(UUID assignedOpUuid) {
        this.assignedOpUuid = assignedOpUuid;
    }

    public String getAssignedOpName() {
        return assignedOpName;
    }

    public void setAssignedOpName(String assignedOpName) {
        this.assignedOpName = assignedOpName;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isPending() {
        return status != null && status.isActive();
    }
}
