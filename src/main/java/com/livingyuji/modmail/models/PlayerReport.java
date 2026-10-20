package com.livingyuji.modmail.models;

import java.util.UUID;

public class PlayerReport {
    private final String id;
    private final UUID reporterUuid;
    private final String reporterName;
    private final UUID accusedUuid;
    private final String accusedName;
    private final ReportCategory category;
    private final String description;
    private final String incidentTime;
    private final String evidenceUrl;
    private final String witnessNames;
    private ReportStatus status;
    private TicketPriority priority;
    private UUID assignedStaffUuid;
    private String assignedStaffName;
    private String actionTaken;
    private final long createdAt;
    private long updatedAt;

    public PlayerReport(String id, UUID reporterUuid, String reporterName, UUID accusedUuid,
                        String accusedName, ReportCategory category, String description,
                        String incidentTime, String evidenceUrl, String witnessNames,
                        ReportStatus status, TicketPriority priority, UUID assignedStaffUuid,
                        String assignedStaffName, String actionTaken, long createdAt, long updatedAt) {
        this.id = id;
        this.reporterUuid = reporterUuid;
        this.reporterName = reporterName;
        this.accusedUuid = accusedUuid;
        this.accusedName = accusedName;
        this.category = category;
        this.description = description;
        this.incidentTime = incidentTime;
        this.evidenceUrl = evidenceUrl;
        this.witnessNames = witnessNames;
        this.status = status;
        this.priority = priority != null ? priority : TicketPriority.MEDIUM;
        this.assignedStaffUuid = assignedStaffUuid;
        this.assignedStaffName = assignedStaffName;
        this.actionTaken = actionTaken;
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

    public UUID getAccusedUuid() {
        return accusedUuid;
    }

    public String getAccusedName() {
        return accusedName;
    }

    public ReportCategory getCategory() {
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

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public void setPriority(TicketPriority priority) {
        this.priority = priority;
    }

    public UUID getAssignedStaffUuid() {
        return assignedStaffUuid;
    }

    public void setAssignedStaffUuid(UUID assignedStaffUuid) {
        this.assignedStaffUuid = assignedStaffUuid;
    }

    public String getAssignedStaffName() {
        return assignedStaffName;
    }

    public void setAssignedStaffName(String assignedStaffName) {
        this.assignedStaffName = assignedStaffName;
    }

    public String getActionTaken() {
        return actionTaken;
    }

    public void setActionTaken(String actionTaken) {
        this.actionTaken = actionTaken;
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
