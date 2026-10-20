package com.livingyuji.modmail.models;

import java.util.UUID;

public class TicketMessage {
    private final long id;
    private final String ticketId;
    private final UUID senderUuid;
    private final String senderName;
    private final MessageType messageType;
    private final String content;
    private final long timestamp;

    public TicketMessage(long id, String ticketId, UUID senderUuid, String senderName, MessageType messageType, String content, long timestamp) {
        this.id = id;
        this.ticketId = ticketId;
        this.senderUuid = senderUuid;
        this.senderName = senderName;
        this.messageType = messageType;
        this.content = content;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public UUID getSenderUuid() {
        return senderUuid;
    }

    public String getSenderName() {
        return senderName;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public String getContent() {
        return content;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
