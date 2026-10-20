package com.livingyuji.modmail;

import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.util.TranscriptUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class TicketWorkflowTest {

    @Test
    @DisplayName("Ticket status transitions obey strict workflow rules")
    void testStatusTransitions() {
        // OPEN can transition to CLAIMED, IN_PROGRESS, CLOSED
        assertTrue(TicketStatus.OPEN.canTransitionTo(TicketStatus.CLAIMED));
        assertTrue(TicketStatus.OPEN.canTransitionTo(TicketStatus.IN_PROGRESS));
        assertTrue(TicketStatus.OPEN.canTransitionTo(TicketStatus.CLOSED));
        assertFalse(TicketStatus.OPEN.canTransitionTo(TicketStatus.OPEN)); // Cannot transition to self

        // CLAIMED can transition to IN_PROGRESS, WAITING_FOR_PLAYER, RESOLVED, CLOSED, OPEN
        assertTrue(TicketStatus.CLAIMED.canTransitionTo(TicketStatus.IN_PROGRESS));
        assertTrue(TicketStatus.CLAIMED.canTransitionTo(TicketStatus.WAITING_FOR_PLAYER));
        assertTrue(TicketStatus.CLAIMED.canTransitionTo(TicketStatus.RESOLVED));

        // CLOSED can only transition back to OPEN or IN_PROGRESS (reopening)
        assertTrue(TicketStatus.CLOSED.canTransitionTo(TicketStatus.OPEN));
        assertTrue(TicketStatus.CLOSED.canTransitionTo(TicketStatus.IN_PROGRESS));
        assertFalse(TicketStatus.CLOSED.canTransitionTo(TicketStatus.RESOLVED));
        assertFalse(TicketStatus.CLOSED.canTransitionTo(TicketStatus.WAITING_FOR_PLAYER));
    }

    @Test
    @DisplayName("Internal notes are strictly marked non-visible to players")
    void testInternalNotesPrivacy() {
        assertTrue(MessageType.PLAYER_REPLY.isVisibleToPlayer());
        assertTrue(MessageType.STAFF_REPLY.isVisibleToPlayer());
        assertFalse(MessageType.INTERNAL_NOTE.isVisibleToPlayer(),
                "Internal staff notes must NEVER be flagged as visible to players!");
        assertFalse(MessageType.SYSTEM_EVENT.isVisibleToPlayer());
    }

    @Test
    @DisplayName("Ticket transcript correctly excludes internal notes when requested for players")
    void testTranscriptPrivacyFiltering() {
        UUID ownerUuid = UUID.randomUUID();
        Ticket ticket = new Ticket("TICK-000001", ownerUuid, "Player1", TicketCategory.GENERAL_SUPPORT,
                TicketPriority.MEDIUM, TicketStatus.OPEN, null, null, "Help me",
                System.currentTimeMillis(), System.currentTimeMillis(), 0);

        List<TicketMessage> messages = new ArrayList<>();
        messages.add(new TicketMessage(1, "TICK-000001", ownerUuid, "Player1", MessageType.PLAYER_REPLY, "Public message", System.currentTimeMillis()));
        messages.add(new TicketMessage(2, "TICK-000001", UUID.randomUUID(), "Mod1", MessageType.INTERNAL_NOTE, "CONFIDENTIAL STAFF NOTE", System.currentTimeMillis()));

        // Public export (includeInternal = false)
        String publicTranscript = TranscriptUtil.buildTicketTranscript(ticket, messages, new ArrayList<>(), new ArrayList<>(), false);
        assertTrue(publicTranscript.contains("Public message"));
        assertFalse(publicTranscript.contains("CONFIDENTIAL STAFF NOTE"),
                "Public transcript must never expose internal staff notes!");

        // Staff export (includeInternal = true)
        String staffTranscript = TranscriptUtil.buildTicketTranscript(ticket, messages, new ArrayList<>(), new ArrayList<>(), true);
        assertTrue(staffTranscript.contains("Public message"));
        assertTrue(staffTranscript.contains("CONFIDENTIAL STAFF NOTE"));
    }
}
