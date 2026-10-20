package com.livingyuji.modmail.models;

import java.util.UUID;

public class Ticket {
    private final String id;
    private final UUID ownerUuid;
    private final String ownerName;
    private TicketCategory category;
    private TicketPriority priority;
    private TicketStatus status;
    private UUID assignedStaffUuid;
    private String assignedStaffName;
    private String initialMessage;
    private final long createdAt;
    private long updatedAt;
    private long closedAt;

    public Ticket(String id, UUID ownerUuid, String ownerName, TicketCategory category,
                  TicketPriority priority, TicketStatus status, UUID assignedStaffUuid,
                  String assignedStaffName, String initialMessage, long createdAt,
                  long updatedAt, long closedAt) {
        this.id = id;
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName;
        this.category = category;
        this.priority = priority;
        this.status = status;
        this.assignedStaffUuid = assignedStaffUuid;
        this.assignedStaffName = assignedStaffName;
        this.initialMessage = initialMessage;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.closedAt = closedAt;
    }

    public String getId() {
        return id;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public TicketCategory getCategory() {
        return category;
    }

    public void setCategory(TicketCategory category) {
        this.category = category;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public void setPriority(TicketPriority priority) {
        this.priority = priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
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

    public String getInitialMessage() {
        return initialMessage;
    }

    public void setInitialMessage(String initialMessage) {
        this.initialMessage = initialMessage;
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

    public long getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(long closedAt) {
        this.closedAt = closedAt;
    }

    public boolean isOpen() {
        return status != null && status.isActive();
    }
}
